package com.driveverse.app.core.data.vehicle

import com.driveverse.app.core.database.DriveVerseDatabase

/** Release a source-owned reading only after its source has been unlinked in the transaction. */
class CanonicalReadingStore(private val db: DriveVerseDatabase) {
    suspend fun release(uid: String, vehicle: String, id: String?) {
        if (id == null) return
        val dao = db.vehicleDao()
        val row = dao.odometerReadings(uid, vehicle).firstOrNull { it.readingId == id } ?: return
        if (row.source == "INITIAL" || row.source == "STANDALONE") return
        val fuel = db.vehicleM2Dao().fuel(uid, vehicle).any { it.readingId == id }
        val service = db.vehicleMaintenanceDao().services(uid, vehicle).any { it.readingId == id }
        val source = when {
            row.source == "FUEL" && fuel -> "FUEL"
            row.source == "SERVICE" && service -> "SERVICE"
            fuel -> "FUEL"
            service -> "SERVICE"
            else -> null
        }
        if (source == null) dao.deleteReading(uid, vehicle, id)
        else if (source != row.source) dao.setReadingSource(uid, vehicle, id, source)
    }
}
