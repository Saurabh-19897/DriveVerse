package com.driveverse.app.core.data.account

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Durable local receipt written only after Firebase Auth confirms identity deletion. */
interface AccountDeletionConfirmationJournal {
    suspend fun recordConfirmedDeletion(ownerUid: String): Boolean
    suspend fun hasConfirmedDeletion(ownerUid: String): Boolean
    suspend fun clearConfirmedDeletion(ownerUid: String): Boolean
}

@Singleton
class SharedPreferencesAccountDeletionConfirmationJournal @Inject constructor(
    @ApplicationContext context: Context,
) : AccountDeletionConfirmationJournal {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override suspend fun recordConfirmedDeletion(ownerUid: String): Boolean = withContext(Dispatchers.IO) {
        preferences.edit().putBoolean(preferenceKey(ownerUid), true).commit()
    }

    override suspend fun hasConfirmedDeletion(ownerUid: String): Boolean = withContext(Dispatchers.IO) {
        preferences.getBoolean(preferenceKey(ownerUid), false)
    }

    override suspend fun clearConfirmedDeletion(ownerUid: String): Boolean = withContext(Dispatchers.IO) {
        preferences.edit().remove(preferenceKey(ownerUid)).commit()
    }

    private fun preferenceKey(ownerUid: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(ownerUid.toByteArray(Charsets.UTF_8))
            .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }
        return KEY_PREFIX + digest
    }

    private companion object {
        const val PREFERENCES_NAME = "driveverse_account_deletion_receipts"
        const val KEY_PREFIX = "confirmed_"
    }
}
