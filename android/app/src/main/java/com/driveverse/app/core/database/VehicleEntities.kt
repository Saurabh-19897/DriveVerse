package com.driveverse.app.core.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "vehicles",
    foreignKeys = [
        ForeignKey(
            entity = UserProfileEntity::class,
            parentColumns = ["owner_uid"],
            childColumns = ["owner_uid"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["owner_uid", "vehicle_id"], unique = true),
        Index(value = ["owner_uid", "updated_at_ms"]),
    ],
)
data class VehicleEntity(
    @PrimaryKey @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    @ColumnInfo(name = "owner_uid") val ownerUid: String,
    @ColumnInfo(name = "vehicle_type") val vehicleType: String,
    val nickname: String,
    val manufacturer: String?,
    val model: String?,
    val variant: String?,
    @ColumnInfo(name = "manufacturing_year") val manufacturingYear: Int?,
    @ColumnInfo(name = "registration_number") val registrationNumber: String?,
    @ColumnInfo(name = "fuel_type") val fuelType: String?,
    @ColumnInfo(name = "engine_capacity_cc") val engineCapacityCc: Int?,
    @ColumnInfo(name = "fuel_capacity_milliunits") val fuelCapacityMilliunits: Long?,
    @ColumnInfo(name = "purchase_date") val purchaseDate: String?,
    val colour: String?,
    @ColumnInfo(name = "transmission_type") val transmissionType: String?,
    @ColumnInfo(name = "registration_date") val registrationDate: String?,
    @ColumnInfo(name = "registration_expiry_date") val registrationExpiryDate: String?,
    @ColumnInfo(name = "insurance_provider") val insuranceProvider: String?,
    @ColumnInfo(name = "insurance_policy_number") val insurancePolicyNumber: String?,
    @ColumnInfo(name = "insurance_start_date") val insuranceStartDate: String?,
    @ColumnInfo(name = "insurance_expiry_date") val insuranceExpiryDate: String?,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
    @ColumnInfo(name = "puc_number") val pucNumber: String? = null,
    @ColumnInfo(name = "puc_issue_date") val pucIssueDate: String? = null,
    @ColumnInfo(name = "puc_expiry_date") val pucExpiryDate: String? = null,
)

@Entity(
    tableName = "odometer_readings",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["owner_uid", "vehicle_id"],
            childColumns = ["owner_uid", "vehicle_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["owner_uid", "vehicle_id", "recorded_at_ms"], unique = true),
        Index(value = ["owner_uid", "vehicle_id", "reading_id"], unique = true),
    ],
)
data class OdometerReadingEntity(
    @PrimaryKey @ColumnInfo(name = "reading_id") val readingId: String,
    @ColumnInfo(name = "owner_uid") val ownerUid: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    @ColumnInfo(name = "reading_tenths_km") val readingTenthsKm: Long,
    @ColumnInfo(name = "recorded_at_ms") val recordedAtMs: Long,
    val source: String,
)

data class VehicleWithLatestOdometer(
    @Embedded val vehicle: VehicleEntity,
    @ColumnInfo(name = "latest_odometer_tenths_km") val latestOdometerTenthsKm: Long?,
)

@Dao
interface VehicleDao {
    @Query(
        """SELECT v.*, (
            SELECT o.reading_tenths_km FROM odometer_readings AS o
            WHERE o.owner_uid = :ownerUid AND o.vehicle_id = v.vehicle_id
            ORDER BY o.recorded_at_ms DESC, o.reading_id DESC LIMIT 1
        ) AS latest_odometer_tenths_km
        FROM vehicles AS v WHERE v.owner_uid = :ownerUid
        AND NOT EXISTS (SELECT 1 FROM vehicle_deletion_jobs j WHERE j.owner_uid = :ownerUid AND j.vehicle_id = v.vehicle_id)
        ORDER BY v.updated_at_ms DESC, v.vehicle_id ASC""",
    )
    fun observeVehicles(ownerUid: String): Flow<List<VehicleWithLatestOdometer>>

    @Query(
        """SELECT v.*, (
            SELECT o.reading_tenths_km FROM odometer_readings AS o
            WHERE o.owner_uid = :ownerUid AND o.vehicle_id = v.vehicle_id
            ORDER BY o.recorded_at_ms DESC, o.reading_id DESC LIMIT 1
        ) AS latest_odometer_tenths_km
        FROM vehicles AS v WHERE v.owner_uid = :ownerUid AND v.vehicle_id = :vehicleId
        AND NOT EXISTS (SELECT 1 FROM vehicle_deletion_jobs j WHERE j.owner_uid = :ownerUid AND j.vehicle_id = v.vehicle_id) LIMIT 1""",
    )
    fun observeVehicle(ownerUid: String, vehicleId: String): Flow<VehicleWithLatestOdometer?>

    @Query("""SELECT * FROM vehicles WHERE owner_uid = :ownerUid AND vehicle_id = :vehicleId
        AND NOT EXISTS (SELECT 1 FROM vehicle_deletion_jobs j WHERE j.owner_uid = :ownerUid AND j.vehicle_id = :vehicleId) LIMIT 1""")
    suspend fun getVehicle(ownerUid: String, vehicleId: String): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVehicle(vehicle: VehicleEntity)

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity): Int

    @Query("DELETE FROM vehicles WHERE owner_uid = :ownerUid AND vehicle_id = :vehicleId")
    suspend fun deleteVehicle(ownerUid: String, vehicleId: String): Int

    @Query("SELECT * FROM odometer_readings WHERE owner_uid = :ownerUid AND vehicle_id = :vehicleId ORDER BY recorded_at_ms, reading_id")
    suspend fun odometerReadings(ownerUid: String, vehicleId: String): List<OdometerReadingEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOdometerReading(reading: OdometerReadingEntity)

    @Query("SELECT * FROM odometer_readings WHERE owner_uid = :ownerUid AND vehicle_id = :vehicleId ORDER BY recorded_at_ms")
    fun observeReadings(ownerUid: String, vehicleId: String): Flow<List<OdometerReadingEntity>>

    @Query("UPDATE odometer_readings SET reading_tenths_km = :value, recorded_at_ms = :time WHERE owner_uid = :ownerUid AND vehicle_id = :vehicleId AND reading_id = :id")
    suspend fun updateReading(ownerUid: String, vehicleId: String, id: String, value: Long, time: Long): Int

    @Query("UPDATE odometer_readings SET source = :source WHERE owner_uid = :ownerUid AND vehicle_id = :vehicleId AND reading_id = :id")
    suspend fun setReadingSource(ownerUid: String, vehicleId: String, id: String, source: String): Int

    @Query("DELETE FROM odometer_readings WHERE owner_uid = :ownerUid AND vehicle_id = :vehicleId AND reading_id = :id")
    suspend fun deleteReading(ownerUid: String, vehicleId: String, id: String): Int

    @Transaction
    suspend fun insertVehicleWithInitialOdometer(vehicle: VehicleEntity, reading: OdometerReadingEntity?) {
        insertVehicle(vehicle)
        if (reading != null) insertOdometerReading(reading)
    }
}
