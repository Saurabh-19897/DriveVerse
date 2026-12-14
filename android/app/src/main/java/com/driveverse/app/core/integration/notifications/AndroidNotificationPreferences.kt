package com.driveverse.app.core.integration.notifications

import com.driveverse.app.core.database.UserAccountDao
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidNotificationPreferences @Inject constructor(
    private val accountDao: UserAccountDao,
) : NotificationPreferences {
    override suspend fun isEnabled(ownerUid: String, category: NotificationCategory): Boolean =
        accountDao.notificationEnabled(ownerUid, category.name) == true

    override suspend fun anyEnabled(ownerUid: String): Boolean =
        accountDao.anyNotificationEnabled(ownerUid) == true
}
