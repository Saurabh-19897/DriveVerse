package com.driveverse.app.core.integration.notifications

enum class NotificationCategory(val channelId: String, val titleResource: Int) {
    CONVOY_INVITATION("convoy_invitations", com.driveverse.app.R.string.notification_convoy_invitation),
    LEADER_ANNOUNCEMENT("leader_announcements", com.driveverse.app.R.string.notification_leader_announcement),
    MILESTONE("milestones", com.driveverse.app.R.string.notification_milestone),
    PIT_STOP("pit_stops", com.driveverse.app.R.string.notification_pit_stop),
    VEHICLE_SEPARATION("vehicle_separation", com.driveverse.app.R.string.notification_vehicle_separation),
    EMERGENCY("emergency_alerts", com.driveverse.app.R.string.notification_emergency),
    GROUP_COMMUNICATION("group_communication", com.driveverse.app.R.string.notification_group_communication),
    VEHICLE_MAINTENANCE("vehicle_maintenance", com.driveverse.app.R.string.notification_vehicle_maintenance),
}

enum class NotificationDestination {
    HOME,
    TRIPS,
    VEHICLES,
}

data class SafePushPayload(
    val eventId: String,
    val category: NotificationCategory,
    val destination: NotificationDestination,
)

object NotificationPayloadParser {
    fun parse(data: Map<String, String>): SafePushPayload? {
        val eventId = data["event_id"]?.takeIf { it.matches(Regex("^[A-Za-z0-9_-]{1,128}$")) } ?: return null
        val category = NotificationCategory.entries.firstOrNull { it.name.equals(data["category"], ignoreCase = true) }
            ?: return null
        val destination = when (category) {
            NotificationCategory.VEHICLE_MAINTENANCE -> NotificationDestination.VEHICLES
            NotificationCategory.CONVOY_INVITATION,
            NotificationCategory.LEADER_ANNOUNCEMENT,
            NotificationCategory.MILESTONE,
            NotificationCategory.PIT_STOP,
            NotificationCategory.VEHICLE_SEPARATION,
            NotificationCategory.EMERGENCY,
            NotificationCategory.GROUP_COMMUNICATION -> NotificationDestination.TRIPS
        }
        return SafePushPayload(eventId, category, destination)
    }
}

interface NotificationPreferences {
    suspend fun isEnabled(ownerUid: String, category: NotificationCategory): Boolean
    suspend fun anyEnabled(ownerUid: String): Boolean
}

interface NotificationRouter {
    fun createPendingIntent(
        context: android.content.Context,
        destination: NotificationDestination,
        requestCode: Int,
    ): android.app.PendingIntent
}
