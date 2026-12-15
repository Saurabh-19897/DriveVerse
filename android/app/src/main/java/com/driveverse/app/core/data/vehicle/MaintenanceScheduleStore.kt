package com.driveverse.app.core.data.vehicle

import com.driveverse.app.core.database.ServiceRecordEntity
import com.driveverse.app.core.database.VehicleMaintenanceDao
import com.driveverse.app.core.database.VehicleReminderEntity

/** Called inside the same Room transaction as the source change. */
class MaintenanceScheduleStore(private val dao: VehicleMaintenanceDao) {
    suspend fun expiry(uid: String, vehicle: String, kind: String, date: String?) {
        val old = dao.reminders(uid, vehicle).firstOrNull { it.kind == kind }
        if (old == null) {
            if (date != null) dao.insertReminder(VehicleReminderEntity("${kind.lowercase(java.util.Locale.ROOT)}:$vehicle", uid, vehicle,
                kind, kind, date, null, "ACTIVE", 1, null))
        } else if (old.date != date || (date != null && old.status != "ACTIVE")) {
            change(old, date, null, if (date == null) "CANCELLED" else "ACTIVE", null)
        }
    }

    suspend fun service(uid: String, vehicle: String, category: String, latest: ServiceRecordEntity?, force: Boolean) {
        val old = dao.reminders(uid, vehicle).firstOrNull { it.kind == "SERVICE" && it.key == category }
        if (!force) return
        val date = latest?.nextDate
        val km = latest?.nextTenthsKm
        val source = latest?.id
        if (old == null) {
            if (date != null || km != null) dao.insertReminder(VehicleReminderEntity("service:$vehicle:$category", uid, vehicle,
                "SERVICE", category, date, km, "ACTIVE", 1, source))
        } else if (date == null && km == null) {
            change(old, null, null, "COMPLETED", source)
        } else if (old.date != date || old.tenthsKm != km || old.sourceServiceId != source || old.status != "ACTIVE") {
            change(old, date, km, "ACTIVE", source)
        }
    }

    suspend fun change(old: VehicleReminderEntity, date: String?, km: Long?, status: String, source: String?) {
        dao.clearDeliveries(old.owner, old.vehicle, old.id)
        dao.updateReminder(old.copy(date = date, tenthsKm = km, status = status, sourceServiceId = source, revision = old.revision + 1))
    }
}
