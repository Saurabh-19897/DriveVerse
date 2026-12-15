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
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "service_records",
    foreignKeys = [
        ForeignKey(entity = VehicleEntity::class, parentColumns = ["owner_uid", "vehicle_id"], childColumns = ["owner_uid", "vehicle_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = OdometerReadingEntity::class, parentColumns = ["owner_uid", "vehicle_id", "reading_id"], childColumns = ["owner_uid", "vehicle_id", "reading_id"]),
    ],
    indices = [Index(value = ["owner_uid", "vehicle_id", "service_id"], unique = true),
        Index(value = ["owner_uid", "vehicle_id", "service_date"]), Index(value = ["owner_uid", "vehicle_id", "reading_id"])],
)
data class ServiceRecordEntity(
    @PrimaryKey @ColumnInfo(name = "service_id") val id: String,
    @ColumnInfo(name = "owner_uid") val owner: String,
    @ColumnInfo(name = "vehicle_id") val vehicle: String,
    @ColumnInfo(name = "service_date") val date: String,
    val category: String,
    val description: String?,
    val centre: String?,
    @ColumnInfo(name = "reading_id") val readingId: String?,
    @ColumnInfo(name = "next_date") val nextDate: String?,
    @ColumnInfo(name = "next_tenths_km") val nextTenthsKm: Long?,
    val notes: String?,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)

@Entity(
    tableName = "maintenance_expenses",
    foreignKeys = [
        ForeignKey(entity = VehicleEntity::class, parentColumns = ["owner_uid", "vehicle_id"], childColumns = ["owner_uid", "vehicle_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ServiceRecordEntity::class, parentColumns = ["owner_uid", "vehicle_id", "service_id"], childColumns = ["owner_uid", "vehicle_id", "service_id"]),
    ],
    indices = [Index(value = ["owner_uid", "vehicle_id", "expense_date"]), Index(value = ["owner_uid", "vehicle_id", "service_id"], unique = true)],
)
data class MaintenanceExpenseEntity(
    @PrimaryKey @ColumnInfo(name = "expense_id") val id: String,
    @ColumnInfo(name = "owner_uid") val owner: String,
    @ColumnInfo(name = "vehicle_id") val vehicle: String,
    @ColumnInfo(name = "expense_date") val date: String,
    val category: String,
    val description: String,
    @ColumnInfo(name = "amount_minor") val minor: Long,
    val currency: String,
    @ColumnInfo(name = "service_id") val serviceId: String?,
    val notes: String?,
)

@Entity(
    tableName = "vehicle_reminders",
    foreignKeys = [
        ForeignKey(entity = VehicleEntity::class, parentColumns = ["owner_uid", "vehicle_id"], childColumns = ["owner_uid", "vehicle_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ServiceRecordEntity::class, parentColumns = ["owner_uid", "vehicle_id", "service_id"], childColumns = ["owner_uid", "vehicle_id", "source_service_id"]),
    ],
    indices = [Index(value = ["owner_uid", "vehicle_id", "reminder_id"], unique = true),
        Index(value = ["owner_uid", "vehicle_id", "kind", "schedule_key"], unique = true),
        Index(value = ["owner_uid", "vehicle_id", "source_service_id"])],
)
data class VehicleReminderEntity(
    @PrimaryKey @ColumnInfo(name = "reminder_id") val id: String,
    @ColumnInfo(name = "owner_uid") val owner: String,
    @ColumnInfo(name = "vehicle_id") val vehicle: String,
    val kind: String,
    @ColumnInfo(name = "schedule_key") val key: String,
    @ColumnInfo(name = "due_date") val date: String?,
    @ColumnInfo(name = "due_tenths_km") val tenthsKm: Long?,
    val status: String,
    val revision: Long,
    @ColumnInfo(name = "source_service_id") val sourceServiceId: String?,
)

@Entity(
    tableName = "reminder_deliveries", primaryKeys = ["owner_uid", "vehicle_id", "reminder_id", "revision", "offset_key"],
    foreignKeys = [ForeignKey(entity = VehicleReminderEntity::class, parentColumns = ["owner_uid", "vehicle_id", "reminder_id"],
        childColumns = ["owner_uid", "vehicle_id", "reminder_id"], onDelete = ForeignKey.CASCADE)],
)
data class ReminderDeliveryEntity(
    @ColumnInfo(name = "owner_uid") val owner: String,
    @ColumnInfo(name = "vehicle_id") val vehicle: String,
    @ColumnInfo(name = "reminder_id") val reminderId: String,
    val revision: Long,
    @ColumnInfo(name = "offset_key") val offset: String,
    @ColumnInfo(name = "delivered_at_ms") val deliveredAt: Long,
)

data class ReminderSnapshot(
    @androidx.room.Embedded val reminder: VehicleReminderEntity,
    @ColumnInfo(name = "latest") val latest: Long?,
)

@Dao
interface VehicleMaintenanceDao {
    @Query("SELECT * FROM service_records WHERE owner_uid = :uid AND vehicle_id = :vehicle ORDER BY service_date DESC, created_at_ms DESC, service_id DESC")
    fun observeServices(uid: String, vehicle: String): Flow<List<ServiceRecordEntity>>
    @Query("SELECT * FROM service_records WHERE owner_uid = :uid AND vehicle_id = :vehicle ORDER BY service_date DESC, created_at_ms DESC, service_id DESC")
    suspend fun services(uid: String, vehicle: String): List<ServiceRecordEntity>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertService(row: ServiceRecordEntity)
    @Update suspend fun updateService(row: ServiceRecordEntity): Int
    @Query("DELETE FROM service_records WHERE owner_uid = :uid AND vehicle_id = :vehicle AND service_id = :id")
    suspend fun deleteService(uid: String, vehicle: String, id: String): Int

    @Query("SELECT * FROM maintenance_expenses WHERE owner_uid = :uid AND vehicle_id = :vehicle ORDER BY expense_date DESC, expense_id DESC")
    fun observeExpenses(uid: String, vehicle: String): Flow<List<MaintenanceExpenseEntity>>
    @Query("SELECT * FROM maintenance_expenses WHERE owner_uid = :uid AND vehicle_id = :vehicle ORDER BY expense_date DESC, expense_id DESC")
    suspend fun expenses(uid: String, vehicle: String): List<MaintenanceExpenseEntity>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertExpense(row: MaintenanceExpenseEntity)
    @Update suspend fun updateExpense(row: MaintenanceExpenseEntity): Int
    @Query("DELETE FROM maintenance_expenses WHERE owner_uid = :uid AND vehicle_id = :vehicle AND expense_id = :id")
    suspend fun deleteExpense(uid: String, vehicle: String, id: String): Int

    @Query("SELECT * FROM vehicle_reminders WHERE owner_uid = :uid AND vehicle_id = :vehicle ORDER BY kind, schedule_key")
    fun observeReminders(uid: String, vehicle: String): Flow<List<VehicleReminderEntity>>
    @Query("SELECT * FROM vehicle_reminders WHERE owner_uid = :uid AND vehicle_id = :vehicle")
    suspend fun reminders(uid: String, vehicle: String): List<VehicleReminderEntity>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertReminder(row: VehicleReminderEntity)
    @Update suspend fun updateReminder(row: VehicleReminderEntity): Int

    @Query("""SELECT r.*, (SELECT o.reading_tenths_km FROM odometer_readings o
        WHERE o.owner_uid = r.owner_uid AND o.vehicle_id = r.vehicle_id ORDER BY o.recorded_at_ms DESC LIMIT 1) AS latest
        FROM vehicle_reminders r WHERE r.owner_uid = :uid AND r.status = 'ACTIVE'
        AND NOT EXISTS (SELECT 1 FROM vehicle_deletion_jobs j WHERE j.owner_uid = r.owner_uid AND j.vehicle_id = r.vehicle_id)""")
    fun observeActive(uid: String): Flow<List<ReminderSnapshot>>
    @Query("""SELECT r.*, (SELECT o.reading_tenths_km FROM odometer_readings o
        WHERE o.owner_uid = r.owner_uid AND o.vehicle_id = r.vehicle_id ORDER BY o.recorded_at_ms DESC LIMIT 1) AS latest
        FROM vehicle_reminders r WHERE r.owner_uid = :uid AND r.status = 'ACTIVE'
        AND NOT EXISTS (SELECT 1 FROM vehicle_deletion_jobs j WHERE j.owner_uid = r.owner_uid AND j.vehicle_id = r.vehicle_id)""")
    suspend fun active(uid: String): List<ReminderSnapshot>
    @Query("SELECT * FROM reminder_deliveries WHERE owner_uid = :uid AND vehicle_id = :vehicle AND reminder_id = :id AND revision = :revision")
    suspend fun deliveries(uid: String, vehicle: String, id: String, revision: Long): List<ReminderDeliveryEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertDelivery(row: ReminderDeliveryEntity): Long
    @Query("DELETE FROM reminder_deliveries WHERE owner_uid = :uid AND vehicle_id = :vehicle AND reminder_id = :id")
    suspend fun clearDeliveries(uid: String, vehicle: String, id: String)
}
