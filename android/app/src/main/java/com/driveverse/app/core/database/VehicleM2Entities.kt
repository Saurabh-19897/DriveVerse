package com.driveverse.app.core.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "vehicle_deletion_jobs",
    primaryKeys = ["owner_uid", "vehicle_id"],
    foreignKeys = [ForeignKey(
        entity = VehicleEntity::class,
        parentColumns = ["owner_uid", "vehicle_id"],
        childColumns = ["owner_uid", "vehicle_id"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class VehicleDeletionJobEntity(
    @ColumnInfo(name = "owner_uid") val ownerUid: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
)

@Entity(
    tableName = "vehicle_documents",
    foreignKeys = [ForeignKey(
        entity = VehicleEntity::class,
        parentColumns = ["owner_uid", "vehicle_id"],
        childColumns = ["owner_uid", "vehicle_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["owner_uid", "vehicle_id", "created_at_ms"])],
)
data class VehicleDocumentEntity(
    @PrimaryKey @ColumnInfo(name = "document_id") val documentId: String,
    @ColumnInfo(name = "owner_uid") val ownerUid: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    val category: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "mime_type") val mimeType: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    val state: String,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)

@Entity(
    tableName = "fuel_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["owner_uid", "vehicle_id"],
            childColumns = ["owner_uid", "vehicle_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = OdometerReadingEntity::class,
            parentColumns = ["owner_uid", "vehicle_id", "reading_id"],
            childColumns = ["owner_uid", "vehicle_id", "reading_id"],
        ),
    ],
    indices = [
        Index(value = ["owner_uid", "vehicle_id", "refuelled_at_ms"], unique = true),
        Index(value = ["owner_uid", "vehicle_id", "reading_id"], unique = true),
    ],
)
data class FuelLogEntity(
    @PrimaryKey @ColumnInfo(name = "log_id") val logId: String,
    @ColumnInfo(name = "owner_uid") val ownerUid: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    @ColumnInfo(name = "refuelled_at_ms") val refuelledAtMs: Long,
    @ColumnInfo(name = "fuel_type") val fuelType: String,
    val unit: String,
    @ColumnInfo(name = "quantity_milli") val quantityMilli: Long,
    @ColumnInfo(name = "cost_minor") val costMinor: Long,
    val currency: String,
    @ColumnInfo(name = "full_tank") val fullTank: Boolean,
    @ColumnInfo(name = "reading_id") val readingId: String?,
    val station: String?,
    val notes: String?,
)

@Dao
interface VehicleM2Dao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markVehicleDeleting(job: VehicleDeletionJobEntity)

    @Query("SELECT * FROM vehicle_deletion_jobs WHERE owner_uid = :uid")
    suspend fun vehicleDeletionJobs(uid: String): List<VehicleDeletionJobEntity>

    @Query("SELECT * FROM vehicle_documents WHERE owner_uid = :uid AND vehicle_id = :vehicleId ORDER BY created_at_ms DESC, document_id")
    fun observeDocuments(uid: String, vehicleId: String): Flow<List<VehicleDocumentEntity>>

    @Query("SELECT * FROM vehicle_documents WHERE owner_uid = :uid AND vehicle_id = :vehicleId ORDER BY created_at_ms, document_id")
    suspend fun documents(uid: String, vehicleId: String): List<VehicleDocumentEntity>

    @Query("SELECT * FROM vehicle_documents WHERE owner_uid = :uid AND vehicle_id = :vehicleId AND document_id = :id LIMIT 1")
    suspend fun document(uid: String, vehicleId: String, id: String): VehicleDocumentEntity?

    @Query("SELECT * FROM vehicle_documents WHERE owner_uid = :uid")
    suspend fun ownerDocuments(uid: String): List<VehicleDocumentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDocument(document: VehicleDocumentEntity)

    @Query("UPDATE vehicle_documents SET state = :state WHERE owner_uid = :uid AND vehicle_id = :vehicleId AND document_id = :id")
    suspend fun documentState(uid: String, vehicleId: String, id: String, state: String): Int

    @Query("DELETE FROM vehicle_documents WHERE owner_uid = :uid AND vehicle_id = :vehicleId AND document_id = :id")
    suspend fun deleteDocument(uid: String, vehicleId: String, id: String): Int

    @Query("SELECT * FROM fuel_logs WHERE owner_uid = :uid AND vehicle_id = :vehicleId ORDER BY refuelled_at_ms, log_id")
    fun observeFuel(uid: String, vehicleId: String): Flow<List<FuelLogEntity>>

    @Query("SELECT * FROM fuel_logs WHERE owner_uid = :uid AND vehicle_id = :vehicleId ORDER BY refuelled_at_ms, log_id")
    suspend fun fuel(uid: String, vehicleId: String): List<FuelLogEntity>

    @Query("SELECT * FROM fuel_logs WHERE owner_uid = :uid AND vehicle_id = :vehicleId AND log_id = :id LIMIT 1")
    suspend fun fuelLog(uid: String, vehicleId: String, id: String): FuelLogEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFuel(log: FuelLogEntity)

    @Query("UPDATE fuel_logs SET refuelled_at_ms = :time, fuel_type = :type, unit = :unit, quantity_milli = :quantity, cost_minor = :cost, currency = :currency, full_tank = :full, reading_id = :readingId, station = :station, notes = :notes WHERE owner_uid = :uid AND vehicle_id = :vehicleId AND log_id = :id")
    suspend fun updateFuel(uid: String, vehicleId: String, id: String, time: Long, type: String, unit: String, quantity: Long, cost: Long, currency: String, full: Boolean, readingId: String?, station: String?, notes: String?): Int

    @Query("DELETE FROM fuel_logs WHERE owner_uid = :uid AND vehicle_id = :vehicleId AND log_id = :id")
    suspend fun deleteFuel(uid: String, vehicleId: String, id: String): Int

    @Query("UPDATE fuel_logs SET reading_id = NULL WHERE owner_uid = :uid AND vehicle_id = :vehicleId AND log_id = :id")
    suspend fun unlinkFuelReading(uid: String, vehicleId: String, id: String): Int
}
