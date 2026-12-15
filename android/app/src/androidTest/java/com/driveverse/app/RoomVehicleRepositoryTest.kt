package com.driveverse.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.data.vehicle.RoomVehicleRepository
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.domain.auth.AuthFailure
import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.auth.AuthSession
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.domain.vehicle.FuelType
import com.driveverse.app.core.domain.vehicle.VehicleDraft
import com.driveverse.app.core.domain.vehicle.VehicleFailureCode
import com.driveverse.app.core.domain.vehicle.VehicleGarageState
import com.driveverse.app.core.domain.vehicle.VehicleRepository
import com.driveverse.app.core.domain.vehicle.VehicleResult
import com.driveverse.app.core.domain.vehicle.VehicleType
import com.driveverse.app.core.domain.vehicle.TransmissionType
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomVehicleRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: DriveVerseDatabase
    private lateinit var auth: MutableTestAuthRepository
    private lateinit var repository: VehicleRepository

    @Before
    fun createLocalDatabaseAndRepository() {
        database = Room.inMemoryDatabaseBuilder(context, DriveVerseDatabase::class.java).build()
        auth = MutableTestAuthRepository(ACCOUNT_A)
        repository = RoomVehicleRepository(auth, database.vehicleDao(), database.userAccountDao(), database, com.driveverse.app.core.data.vehicle.VehicleDocumentFiles(context))
    }

    @After
    fun closeDatabase() {
        if (::database.isInitialized) database.close()
    }

    @Test
    fun accountSwitchAndSignOutIsolateLocalVehicleCrudAndRetainRows() = runBlocking {
        val createdA = repository.createVehicle(
            VehicleDraft(VehicleType.CAR, "Shared name", fuelType = FuelType.PETROL, initialOdometerKm = BigDecimal("1234.5")),
        ) as VehicleResult.Success
        val vehicleIdA = createdA.value.vehicleId
        assertEquals(BigDecimal("1234.5"), createdA.value.currentOdometerKm)
        assertEquals(1, database.vehicleDao().odometerReadings(ACCOUNT_A.uid, vehicleIdA).size)
        assertEquals("INITIAL", database.vehicleDao().odometerReadings(ACCOUNT_A.uid, vehicleIdA).single().source)

        val garageA = repository.garage.first { it != VehicleGarageState.Loading }
        assertTrue(garageA is VehicleGarageState.SignedIn)
        assertEquals(listOf(vehicleIdA), (garageA as VehicleGarageState.SignedIn).vehicles.map { it.vehicleId })

        auth.switchTo(ACCOUNT_B)
        val garageB = repository.garage.first { it != VehicleGarageState.Loading }
        assertTrue(garageB is VehicleGarageState.SignedIn)
        assertTrue((garageB as VehicleGarageState.SignedIn).vehicles.isEmpty())
        assertNull(repository.observeVehicle(vehicleIdA).first())
        assertEquals(VehicleFailureCode.NOT_FOUND, (repository.updateVehicle(vehicleIdA, VehicleDraft(VehicleType.CAR, "Changed")) as VehicleResult.Failure).code)
        assertEquals(VehicleFailureCode.NOT_FOUND, (repository.deleteVehicle(vehicleIdA) as VehicleResult.Failure).code)

        val createdB = repository.createVehicle(VehicleDraft(VehicleType.MOTORCYCLE, "Shared name")) as VehicleResult.Success
        assertEquals(1, (repository.garage.first { it != VehicleGarageState.Loading } as VehicleGarageState.SignedIn).vehicles.size)
        assertFalse(createdB.value.vehicleId == vehicleIdA)

        auth.switchTo(null)
        assertEquals(VehicleGarageState.SignedOut, repository.garage.first())
        assertNull(repository.observeVehicle(vehicleIdA).first())
        assertEquals(VehicleFailureCode.NOT_AUTHENTICATED, (repository.createVehicle(VehicleDraft(VehicleType.CAR, "Denied")) as VehicleResult.Failure).code)
        assertEquals(VehicleFailureCode.NOT_AUTHENTICATED, (repository.updateVehicle(vehicleIdA, VehicleDraft(VehicleType.CAR, "Denied")) as VehicleResult.Failure).code)
        assertEquals(VehicleFailureCode.NOT_AUTHENTICATED, (repository.deleteVehicle(vehicleIdA) as VehicleResult.Failure).code)
        assertEquals(2, database.openHelper.writableDatabase.query("SELECT COUNT(*) FROM vehicles").use { cursor -> cursor.moveToFirst(); cursor.getInt(0) })

        auth.switchTo(ACCOUNT_A)
        val restoredA = repository.garage.first { it != VehicleGarageState.Loading } as VehicleGarageState.SignedIn
        assertEquals(listOf(vehicleIdA), restoredA.vehicles.map { it.vehicleId })
        assertEquals(BigDecimal("1234.5"), restoredA.vehicles.single().currentOdometerKm)
    }

    @Test
    fun directAccountSwitchClearsThePreviousGarageBeforeLoadingTheNext() = runBlocking {
        repository.createVehicle(VehicleDraft(VehicleType.CAR, "Owner A car"))
        val events = Channel<VehicleGarageState>(Channel.UNLIMITED)
        val collector = launch { repository.garage.collect { events.send(it) } }
        try {
            withTimeout(5000) {
                assertEquals(VehicleGarageState.Loading, events.receive())
                assertEquals("Owner A car", (events.receive() as VehicleGarageState.SignedIn).vehicles.single().nickname)
                auth.switchTo(ACCOUNT_B)
                assertEquals(VehicleGarageState.Loading, events.receive())
                assertTrue((events.receive() as VehicleGarageState.SignedIn).vehicles.isEmpty())
            }
        } finally {
            collector.cancelAndJoin()
            events.close()
        }
    }

    @Test
    fun ownerCanEditAndDeleteOnlyTheSelectedVehicle() = runBlocking {
        val car = (repository.createVehicle(
            VehicleDraft(VehicleType.CAR, "Shared", initialOdometerKm = BigDecimal("50.0")),
        ) as VehicleResult.Success).value
        val bike = (repository.createVehicle(
            VehicleDraft(VehicleType.MOTORCYCLE, "Shared"),
        ) as VehicleResult.Success).value
        val edit = VehicleDraft(
            VehicleType.CAR, "Edited", manufacturer = "Test maker",
            registrationNumber = "TEST-123", insuranceProvider = "Test insurer",
            insurancePolicyNumber = "TEST-POLICY",
        )
        assertTrue(repository.updateVehicle(car.vehicleId, edit) is VehicleResult.Success)
        val updated = requireNotNull(repository.observeVehicle(car.vehicleId).first())
        assertEquals("Edited", updated.nickname)
        assertEquals("TEST-123", updated.registrationNumber)
        assertEquals("Test insurer", updated.insuranceProvider)
        assertEquals(BigDecimal("50.0"), updated.currentOdometerKm)
        assertTrue(repository.deleteVehicle(car.vehicleId) is VehicleResult.Success)
        assertNull(repository.observeVehicle(car.vehicleId).first())
        assertEquals(bike.vehicleId, repository.observeVehicle(bike.vehicleId).first()?.vehicleId)
        assertTrue(database.vehicleDao().odometerReadings(ACCOUNT_A.uid, car.vehicleId).isEmpty())
    }

    @Test
    fun optionalSpecificationsAndRegistrationInsuranceRoundTrip() = runBlocking {
        val draft = VehicleDraft(
            vehicleType = VehicleType.CAR, nickname = "Complete profile",
            manufacturer = "Maker", model = "Model", variant = "Variant", manufacturingYear = 2020,
            registrationNumber = "TEST-REG", fuelType = FuelType.PETROL, engineCapacityCc = 1500,
            fuelCapacity = BigDecimal("42.125"), initialOdometerKm = BigDecimal("123.4"),
            purchaseDate = LocalDate.of(2020, 3, 1), colour = "Blue", transmissionType = TransmissionType.MANUAL,
            registrationDate = LocalDate.of(2020, 3, 2), registrationExpiryDate = LocalDate.of(2035, 3, 2),
            insuranceProvider = "Test insurer", insurancePolicyNumber = "TEST-POLICY",
            insuranceStartDate = LocalDate.of(2024, 1, 1), insuranceExpiryDate = LocalDate.of(2025, 1, 1),
        )
        val id = (repository.createVehicle(draft) as VehicleResult.Success).value.vehicleId
        val saved = requireNotNull(repository.observeVehicle(id).first())
        assertEquals(draft.manufacturer, saved.manufacturer)
        assertEquals(draft.model, saved.model)
        assertEquals(draft.variant, saved.variant)
        assertEquals(draft.manufacturingYear, saved.manufacturingYear)
        assertEquals(draft.registrationNumber, saved.registrationNumber)
        assertEquals(draft.fuelType, saved.fuelType)
        assertEquals(draft.engineCapacityCc, saved.engineCapacityCc)
        assertEquals(draft.fuelCapacity, saved.fuelCapacity)
        assertEquals(draft.initialOdometerKm, saved.currentOdometerKm)
        assertEquals(draft.purchaseDate, saved.purchaseDate)
        assertEquals(draft.colour, saved.colour)
        assertEquals(draft.transmissionType, saved.transmissionType)
        assertEquals(draft.registrationDate, saved.registrationDate)
        assertEquals(draft.registrationExpiryDate, saved.registrationExpiryDate)
        assertEquals(draft.insuranceProvider, saved.insuranceProvider)
        assertEquals(draft.insurancePolicyNumber, saved.insurancePolicyNumber)
        assertEquals(draft.insuranceStartDate, saved.insuranceStartDate)
        assertEquals(draft.insuranceExpiryDate, saved.insuranceExpiryDate)
        assertTrue(repository.updateVehicle(id, draft.copy(insuranceProvider = null, insuranceStartDate = null)) is VehicleResult.Success)
        val edited = requireNotNull(repository.observeVehicle(id).first())
        assertNull(edited.insuranceProvider)
        assertNull(edited.insuranceStartDate)
        assertEquals(draft.insuranceExpiryDate, edited.insuranceExpiryDate)
        assertEquals(draft.initialOdometerKm, edited.currentOdometerKm)
    }

    @Test
    fun invalidDraftDoesNotPersistAnyVehicleOrReading() = runBlocking {
        val invalid = VehicleDraft(VehicleType.MOTORCYCLE, "Invalid", fuelType = FuelType.DIESEL, initialOdometerKm = BigDecimal("1.0"))
        assertEquals(VehicleFailureCode.INVALID_INPUT, (repository.createVehicle(invalid) as VehicleResult.Failure).code)
        val db = database.openHelper.writableDatabase
        for (table in listOf("vehicles", "odometer_readings")) {
            db.query("SELECT COUNT(*) FROM $table").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }
        }
    }

    @Test
    fun maximumValidSpecificationsPersistWithoutPrecisionLoss() = runBlocking {
        val draft = VehicleDraft(
            VehicleType.CAR, "N".repeat(60), manufacturer = "M".repeat(80), model = "X".repeat(80),
            variant = "V".repeat(80), manufacturingYear = 1885, fuelType = FuelType.PETROL,
            engineCapacityCc = 20_000, fuelCapacity = BigDecimal("500.000"),
            initialOdometerKm = BigDecimal("9999999.9"), colour = "C".repeat(40),
            registrationNumber = "R".repeat(32), insuranceProvider = "I".repeat(100),
            insurancePolicyNumber = "P".repeat(64), transmissionType = TransmissionType.CVT,
        )
        val id = (repository.createVehicle(draft) as VehicleResult.Success).value.vehicleId
        val saved = requireNotNull(repository.observeVehicle(id).first())
        assertEquals(draft.nickname, saved.nickname)
        assertEquals(draft.manufacturer, saved.manufacturer)
        assertEquals(draft.model, saved.model)
        assertEquals(draft.variant, saved.variant)
        assertEquals(draft.manufacturingYear, saved.manufacturingYear)
        assertEquals(draft.engineCapacityCc, saved.engineCapacityCc)
        assertEquals(draft.fuelCapacity, saved.fuelCapacity)
        assertEquals(draft.initialOdometerKm, saved.currentOdometerKm)
        assertEquals(draft.colour, saved.colour)
        assertEquals(draft.registrationNumber, saved.registrationNumber)
        assertEquals(draft.insuranceProvider, saved.insuranceProvider)
        assertEquals(draft.insurancePolicyNumber, saved.insurancePolicyNumber)
        assertEquals(draft.transmissionType, saved.transmissionType)
    }

    @Test
    fun persistedRowsReopenAndRemainScopedAfterSignOut() = runBlocking {
        val name = "m1-reopen-${java.util.UUID.randomUUID()}.db"
        var reopened: DriveVerseDatabase? = null
        try {
            reopened = Room.databaseBuilder(context, DriveVerseDatabase::class.java, name).build()
            val firstRepository = RoomVehicleRepository(auth, reopened.vehicleDao(), reopened.userAccountDao(), reopened, com.driveverse.app.core.data.vehicle.VehicleDocumentFiles(context))
            val car = (firstRepository.createVehicle(
                VehicleDraft(VehicleType.CAR, "Offline car", initialOdometerKm = BigDecimal("123.4")),
            ) as VehicleResult.Success).value
            reopened.close()
            auth.switchTo(null)
            reopened = Room.databaseBuilder(context, DriveVerseDatabase::class.java, name).build()
            val secondRepository = RoomVehicleRepository(auth, reopened.vehicleDao(), reopened.userAccountDao(), reopened, com.driveverse.app.core.data.vehicle.VehicleDocumentFiles(context))
            assertEquals(VehicleGarageState.SignedOut, secondRepository.garage.first())
            auth.switchTo(ACCOUNT_B)
            assertNull(secondRepository.observeVehicle(car.vehicleId).first())
            auth.switchTo(ACCOUNT_A)
            assertEquals(BigDecimal("123.4"), secondRepository.observeVehicle(car.vehicleId).first()?.currentOdometerKm)
        } finally {
            reopened?.close()
            context.deleteDatabase(name)
        }
    }

    class MutableTestAuthRepository(initial: AuthUser?) : AuthRepository {
        private val state = MutableStateFlow(initial)
        private var activeUser: AuthUser? = initial
        override val authState: Flow<AuthUser?> = state
        override fun currentUser(): AuthUser? = activeUser

        fun switchTo(user: AuthUser?) {
            activeUser = user
            state.value = user
        }

        override suspend fun idToken(forceRefresh: Boolean): AuthResult<String> = failure()
        override suspend fun registerWithEmail(email: String, password: String, displayName: String): AuthResult<AuthSession> = failure()
        override suspend fun signInWithEmail(email: String, password: String): AuthResult<AuthSession> = failure()
        override suspend fun signInWithGoogleIdToken(idToken: String): AuthResult<AuthSession> = failure()
        override suspend fun requestPasswordReset(email: String): AuthResult<Unit> = failure()
        override suspend fun sendEmailVerification(): AuthResult<Unit> = failure()
        override suspend fun reloadCurrentUser(): AuthResult<AuthUser> = failure()
        override suspend fun reauthenticateWithPassword(password: String): AuthResult<Unit> = failure()
        override suspend fun reauthenticateWithGoogleIdToken(idToken: String): AuthResult<Unit> = failure()
        override suspend fun deleteCurrentUser(): AuthResult<Unit> { switchTo(null); return AuthResult.Success(Unit) }
        override suspend fun signOut(): AuthResult<Unit> { switchTo(null); return AuthResult.Success(Unit) }

        private fun <T> failure(): AuthResult<T> = AuthResult.Failure(AuthFailure(AuthFailureCode.UNKNOWN))
    }

    private companion object {
        val ACCOUNT_A = AuthUser("synthetic-vehicle-a", "a@example.invalid", "Owner A", true, setOf("password"))
        val ACCOUNT_B = AuthUser("synthetic-vehicle-b", "b@example.invalid", "Owner B", true, setOf("password"))
    }
}
