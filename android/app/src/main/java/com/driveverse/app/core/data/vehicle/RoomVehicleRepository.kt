package com.driveverse.app.core.data.vehicle

import com.driveverse.app.core.database.OdometerReadingEntity
import com.driveverse.app.core.database.UserAccountDao
import com.driveverse.app.core.database.UserProfileEntity
import com.driveverse.app.core.database.VehicleDao
import com.driveverse.app.core.database.VehicleEntity
import com.driveverse.app.core.database.VehicleWithLatestOdometer
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.database.VehicleDeletionJobEntity
import androidx.room.withTransaction
import com.driveverse.app.core.domain.account.AccountInputValidator
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.vehicle.VehicleDraft
import com.driveverse.app.core.domain.vehicle.VehicleFailureCode
import com.driveverse.app.core.domain.vehicle.VehicleInputValidator
import com.driveverse.app.core.domain.vehicle.VehicleProfile
import com.driveverse.app.core.domain.vehicle.VehicleRepository
import com.driveverse.app.core.domain.vehicle.VehicleResult
import com.driveverse.app.core.domain.vehicle.VehicleValidationResult
import com.driveverse.app.core.domain.vehicle.VehicleGarageState
import com.driveverse.app.core.domain.vehicle.FuelType
import com.driveverse.app.core.domain.vehicle.TransmissionType
import com.driveverse.app.core.domain.vehicle.VehicleType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

@Singleton
class RoomVehicleRepository @Inject constructor(
    private val authRepository: AuthRepository,
    private val vehicleDao: VehicleDao,
    private val userAccountDao: UserAccountDao,
    private val database: DriveVerseDatabase,
    private val documentFiles: VehicleDocumentFiles,
    private val notices: com.driveverse.app.core.integration.notifications.LocalVehicleNotifications? = null,
) : VehicleRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override val garage: Flow<VehicleGarageState> = authRepository.authState
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(VehicleGarageState.SignedOut)
            } else {
                vehicleDao.observeVehicles(user.uid).map { rows ->
                    if (authRepository.currentUser()?.uid != user.uid) VehicleGarageState.SignedOut
                    else VehicleGarageState.SignedIn(rows.map { it.toDomain() })
                }.onStart {
                    emit(VehicleGarageState.Loading)
                    resumeVehicleDeletions(user.uid)
                }
            }
        }
        .catch { emit(VehicleGarageState.StorageError) }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeVehicle(vehicleId: String): Flow<VehicleProfile?> = authRepository.authState
        .flatMapLatest { user ->
            if (user == null || vehicleId.isBlank()) {
                flowOf(null)
            } else {
                vehicleDao.observeVehicle(user.uid, vehicleId).map { row ->
                    if (authRepository.currentUser()?.uid != user.uid) null else row?.toDomain()
                }
            }
        }

    override suspend fun createVehicle(draft: VehicleDraft): VehicleResult<VehicleProfile> {
        val uid = activeUid() ?: return VehicleResult.Failure(VehicleFailureCode.NOT_AUTHENTICATED)
        val normalized = validDraft(draft) ?: return VehicleResult.Failure(VehicleFailureCode.INVALID_INPUT)
        return safely {
            if (!isStillOwner(uid)) return@safely VehicleResult.Failure(VehicleFailureCode.NOT_AUTHENTICATED)
            ensureProfile(uid)
            val now = System.currentTimeMillis()
            val vehicleId = UUID.randomUUID().toString()
            val vehicle = normalized.toEntity(vehicleId, uid, now, now)
            val reading = normalized.initialOdometerKm?.let { value ->
                OdometerReadingEntity(
                    readingId = UUID.randomUUID().toString(),
                    ownerUid = uid,
                    vehicleId = vehicleId,
                    readingTenthsKm = value.movePointRight(1).setScale(0, RoundingMode.UNNECESSARY).longValueExact(),
                    recordedAtMs = now,
                    source = INITIAL_SOURCE,
                )
            }
            database.withTransaction {
                vehicleDao.insertVehicleWithInitialOdometer(vehicle, reading)
                val schedules = MaintenanceScheduleStore(database.vehicleMaintenanceDao())
                schedules.expiry(uid, vehicleId, "INSURANCE", vehicle.insuranceExpiryDate)
                schedules.expiry(uid, vehicleId, "PUC", vehicle.pucExpiryDate)
            }
            val latest = reading?.readingTenthsKm?.let { BigDecimal.valueOf(it, 1) }
            VehicleResult.Success(vehicle.toDomain(latest))
        }
    }

    override suspend fun updateVehicle(vehicleId: String, draft: VehicleDraft): VehicleResult<Unit> {
        val uid = activeUid() ?: return VehicleResult.Failure(VehicleFailureCode.NOT_AUTHENTICATED)
        if (vehicleId.isBlank()) return VehicleResult.Failure(VehicleFailureCode.NOT_FOUND)
        val normalized = validDraft(draft.copy(initialOdometerKm = null)) ?: return VehicleResult.Failure(VehicleFailureCode.INVALID_INPUT)
        return safely {
            if (!isStillOwner(uid)) return@safely VehicleResult.Failure(VehicleFailureCode.NOT_AUTHENTICATED)
            database.withTransaction {
                val existing = vehicleDao.getVehicle(uid, vehicleId) ?: return@withTransaction VehicleResult.Failure(VehicleFailureCode.NOT_FOUND)
                val logs = database.vehicleM2Dao().fuel(uid, vehicleId)
                if (logs.isNotEmpty() && (normalized.fuelType == FuelType.ELECTRIC || logs.any {
                        !com.driveverse.app.core.domain.vehicle.VehicleM2Rules.compatible(
                            requireNotNull(normalized.vehicleType), null, FuelType.valueOf(it.fuelType),
                        )
                    })) return@withTransaction VehicleResult.Failure(VehicleFailureCode.INVALID_INPUT)
                val updated = normalized.toEntity(vehicleId, uid, existing.createdAtMs, maxOf(existing.createdAtMs, System.currentTimeMillis()))
                if (vehicleDao.updateVehicle(updated) != 1) VehicleResult.Failure(VehicleFailureCode.NOT_FOUND)
                else {
                    val schedules = MaintenanceScheduleStore(database.vehicleMaintenanceDao())
                    if (existing.insuranceExpiryDate != updated.insuranceExpiryDate) schedules.expiry(uid, vehicleId, "INSURANCE", updated.insuranceExpiryDate)
                    if (existing.pucExpiryDate != updated.pucExpiryDate) schedules.expiry(uid, vehicleId, "PUC", updated.pucExpiryDate)
                    if (normalized.fuelType == FuelType.ELECTRIC) {
                        database.vehicleMaintenanceDao().reminders(uid, vehicleId)
                            .filter { it.kind == "SERVICE" && it.status == "ACTIVE" &&
                                !com.driveverse.app.core.domain.vehicle.ServiceCategory.valueOf(it.key).appliesTo(FuelType.ELECTRIC) }
                            .forEach { schedules.change(it, it.date, it.tenthsKm, "CANCELLED", null) }
                    }
                    VehicleResult.Success(Unit)
                }
            }
        }
    }

    override suspend fun deleteVehicle(vehicleId: String): VehicleResult<Unit> {
        val uid = activeUid() ?: return VehicleResult.Failure(VehicleFailureCode.NOT_AUTHENTICATED)
        if (vehicleId.isBlank()) return VehicleResult.Failure(VehicleFailureCode.NOT_FOUND)
        return safely {
            if (!isStillOwner(uid)) return@safely VehicleResult.Failure(VehicleFailureCode.NOT_AUTHENTICATED)
            withContext(Dispatchers.IO) {
                documentFiles.locked {
                    if (!isStillOwner(uid)) return@locked VehicleResult.Failure(VehicleFailureCode.NOT_AUTHENTICATED)
                    val jobs = database.vehicleM2Dao().vehicleDeletionJobs(uid)
                    if (vehicleDao.getVehicle(uid, vehicleId) == null && jobs.none { it.vehicleId == vehicleId })
                        return@locked VehicleResult.Failure(VehicleFailureCode.NOT_FOUND)
                    database.vehicleM2Dao().markVehicleDeleting(VehicleDeletionJobEntity(uid, vehicleId))
                    notices?.cancelVehicle(uid, vehicleId)
                    documentFiles.deleteVehicle(uid, vehicleId)
                    val deleted = vehicleDao.deleteVehicle(uid, vehicleId)
                    if (deleted == 1) VehicleResult.Success(Unit) else VehicleResult.Failure(VehicleFailureCode.NOT_FOUND)
                }
            }
        }
    }

    private suspend fun resumeVehicleDeletions(uid: String) = withContext(Dispatchers.IO) {
        documentFiles.locked {
            if (!isStillOwner(uid)) return@locked
            for (job in database.vehicleM2Dao().vehicleDeletionJobs(uid)) {
                if (!isStillOwner(uid)) return@locked
                documentFiles.deleteVehicle(uid, job.vehicleId)
                notices?.cancelVehicle(uid, job.vehicleId)
                vehicleDao.deleteVehicle(uid, job.vehicleId)
            }
        }
    }

    private fun activeUid(): String? = authRepository.currentUser()?.uid?.takeIf { it.isNotBlank() }

    private suspend fun isStillOwner(uid: String): Boolean = authRepository.currentUser()?.uid == uid

    private suspend fun ensureProfile(uid: String) {
        val current = authRepository.currentUser()?.takeIf { it.uid == uid } ?: throw IllegalStateException("Authentication changed")
        val now = System.currentTimeMillis()
        val name = AccountInputValidator.normalizeDisplayName(current.displayName.orEmpty()) ?: "DriveVerse user"
        userAccountDao.insertProfileIfMissing(UserProfileEntity(uid, name, null, now, now))
    }

    private fun validDraft(draft: VehicleDraft): VehicleDraft? = when (val result = VehicleInputValidator.validate(draft)) {
        is VehicleValidationResult.Valid -> result.draft
        is VehicleValidationResult.Invalid -> null
    }

    private suspend fun <T> safely(block: suspend () -> VehicleResult<T>): VehicleResult<T> = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        VehicleResult.Failure(VehicleFailureCode.STORAGE_FAILURE)
    }

    private fun VehicleDraft.toEntity(
        vehicleId: String,
        ownerUid: String,
        createdAtMs: Long,
        updatedAtMs: Long,
    ) = VehicleEntity(
        vehicleId = vehicleId,
        ownerUid = ownerUid,
        vehicleType = requireNotNull(vehicleType).name,
        nickname = nickname,
        manufacturer = manufacturer,
        model = model,
        variant = variant,
        manufacturingYear = manufacturingYear,
        registrationNumber = registrationNumber,
        fuelType = fuelType?.name,
        engineCapacityCc = engineCapacityCc,
        fuelCapacityMilliunits = fuelCapacity?.movePointRight(3)?.setScale(0, RoundingMode.UNNECESSARY)?.longValueExact(),
        purchaseDate = purchaseDate?.toString(),
        colour = colour,
        transmissionType = transmissionType?.name,
        registrationDate = registrationDate?.toString(),
        registrationExpiryDate = registrationExpiryDate?.toString(),
        insuranceProvider = insuranceProvider,
        insurancePolicyNumber = insurancePolicyNumber,
        insuranceStartDate = insuranceStartDate?.toString(),
        insuranceExpiryDate = insuranceExpiryDate?.toString(),
        pucNumber = pucNumber,
        pucIssueDate = pucIssueDate?.toString(),
        pucExpiryDate = pucExpiryDate?.toString(),
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
    )

    private fun VehicleWithLatestOdometer.toDomain(): VehicleProfile = vehicle.toDomain(
        latestOdometerTenthsKm?.let { BigDecimal.valueOf(it, 1) },
    )

    private fun VehicleEntity.toDomain(odometerKm: BigDecimal?): VehicleProfile = VehicleProfile(
        vehicleId = vehicleId,
        vehicleType = VehicleType.valueOf(vehicleType),
        nickname = nickname,
        manufacturer = manufacturer,
        model = model,
        variant = variant,
        manufacturingYear = manufacturingYear,
        registrationNumber = registrationNumber,
        fuelType = fuelType?.let(FuelType::valueOf),
        engineCapacityCc = engineCapacityCc,
        fuelCapacity = fuelCapacityMilliunits?.let { BigDecimal.valueOf(it, 3) },
        currentOdometerKm = odometerKm,
        purchaseDate = purchaseDate?.let(LocalDate::parse),
        colour = colour,
        transmissionType = transmissionType?.let(TransmissionType::valueOf),
        registrationDate = registrationDate?.let(LocalDate::parse),
        registrationExpiryDate = registrationExpiryDate?.let(LocalDate::parse),
        insuranceProvider = insuranceProvider,
        insurancePolicyNumber = insurancePolicyNumber,
        insuranceStartDate = insuranceStartDate?.let(LocalDate::parse),
        insuranceExpiryDate = insuranceExpiryDate?.let(LocalDate::parse),
        pucNumber = pucNumber,
        pucIssueDate = pucIssueDate?.let(LocalDate::parse),
        pucExpiryDate = pucExpiryDate?.let(LocalDate::parse),
    )

    private companion object {
        const val INITIAL_SOURCE = "INITIAL"
    }
}
