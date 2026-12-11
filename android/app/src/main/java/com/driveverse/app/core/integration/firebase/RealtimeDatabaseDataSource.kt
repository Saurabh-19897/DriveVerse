package com.driveverse.app.core.integration.firebase

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceTokenRecord(
    val deviceKey: String,
    val platform: String,
    val updatedAt: Long,
)

interface RealtimeDatabaseDataSource {
    val connected: Flow<Boolean>
    suspend fun upsertOwnDeviceToken(uid: String, deviceKey: String, token: String)
    suspend fun removeOwnDeviceToken(uid: String, deviceKey: String)
    fun observeOwnDeviceTokens(uid: String): Flow<List<DeviceTokenRecord>>
}

@Singleton
class FirebaseRealtimeDatabaseDataSource @Inject constructor(
    private val database: FirebaseDatabase?,
    private val auth: FirebaseAuth?,
) : RealtimeDatabaseDataSource {
    override val connected: Flow<Boolean> = database?.getReference(".info/connected")?.let { ref ->
        ref.booleanFlow()
    } ?: flowOf(false)

    override suspend fun upsertOwnDeviceToken(uid: String, deviceKey: String, token: String) {
        require(auth?.currentUser?.uid == uid) { "Only the signed-in user can register a device token" }
        val root = requireNotNull(database) { "Realtime Database is not configured" }
        val payload = mapOf(
            "token" to token,
            "platform" to "android",
            "updatedAt" to ServerValue.TIMESTAMP,
        )
        root.getReference("deviceTokens").child(uid).child(deviceKey).setValue(payload).await()
    }

    override suspend fun removeOwnDeviceToken(uid: String, deviceKey: String) {
        require(auth?.currentUser?.uid == uid) { "Only the signed-in user can remove a device token" }
        val root = requireNotNull(database) { "Realtime Database is not configured" }
        root.getReference("deviceTokens").child(uid).child(deviceKey).removeValue().await()
    }

    override fun observeOwnDeviceTokens(uid: String): Flow<List<DeviceTokenRecord>> =
        database?.getReference("deviceTokens")?.child(uid)?.takeIf { auth?.currentUser?.uid == uid }?.let { ref ->
            callbackFlow {
                val listener = object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val records = snapshot.children.mapNotNull { child ->
                            val platform = child.child("platform").getValue(String::class.java) ?: return@mapNotNull null
                            val timestamp = child.child("updatedAt").getValue(Long::class.java) ?: return@mapNotNull null
                            DeviceTokenRecord(child.key.orEmpty(), platform, timestamp)
                        }
                        trySend(records)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        close(IllegalStateException("Realtime Database listener failed"))
                    }
                }
                ref.addValueEventListener(listener)
                awaitClose { ref.removeEventListener(listener) }
            }
        } ?: flowOf(emptyList())

    private fun DatabaseReference.booleanFlow(): Flow<Boolean> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(Boolean::class.java) ?: false)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(false)
            }
        }
        addValueEventListener(listener)
        awaitClose { removeEventListener(listener) }
    }
}
