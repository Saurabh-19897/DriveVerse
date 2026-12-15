package com.driveverse.app.core.data.account

import android.content.ContextWrapper
import com.driveverse.app.core.data.notifications.DeviceTokenCleanupResult
import com.driveverse.app.core.data.notifications.DeviceTokenRegistrationResult
import com.driveverse.app.core.data.notifications.DeviceTokenRepository
import com.driveverse.app.core.database.AccountDeletionJobEntity
import com.driveverse.app.core.database.EmergencyContactEntity
import com.driveverse.app.core.database.NotificationPreferenceEntity
import com.driveverse.app.core.database.PrivacyPreferenceEntity
import com.driveverse.app.core.database.UserAccountDao
import com.driveverse.app.core.database.UserProfileEntity
import com.driveverse.app.core.domain.auth.AuthFailure
import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.auth.AuthSession
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.domain.routing.CloudFailureReason
import com.driveverse.app.core.domain.routing.CloudResult
import com.driveverse.app.core.domain.storage.CloudStorageRepository
import com.driveverse.app.core.domain.storage.PrivateAssetDownloadGrant
import com.driveverse.app.core.domain.storage.PrivateAssetReference
import com.driveverse.app.core.domain.storage.PrivateStorageKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AccountDeletionCoordinatorTest {
    @Test
    fun confirmedDeletionRemovesOnlyTargetVehicleFiles() = runBlocking {
        val root = kotlin.io.path.createTempDirectory("driveverse-m2-deletion-test").toFile()
        try {
            val files = com.driveverse.app.core.data.vehicle.VehicleDocumentFiles(TestContext(root))
            fun createFixture(owner: String): File {
                val hash = java.security.MessageDigest.getInstance("SHA-256").digest(owner.toByteArray())
                    .joinToString("") { "%02x".format(it.toInt() and 255) }
                return File(root, "vehicle_documents/$hash/${java.util.UUID.randomUUID()}/${java.util.UUID.randomUUID()}.bin")
                    .apply { parentFile!!.mkdirs(); writeText("synthetic") }
            }
            val target = createFixture(TEST_UID)
            val other = createFixture(OTHER_UID)
            val dao = FakeAccountDao()
            val coordinator = AccountDeletionCoordinator(
                FakeAuthRepository(), dao, FakeStorage(), FakeDeviceTokens(),
                FakeAccountDeletionConfirmationJournal(), TestContext(root), files,
            )
            assertEquals(AccountDeletionResult.Deleted, coordinator.deleteCurrentAccount())
            assertFalse(target.exists())
            assertTrue(other.exists())
        } finally {
            root.deleteRecursively()
        }
    }
    @Test
    fun photoCleanupFailurePreservesRetryJobAndStopsDeletion() = runBlocking {
        val dao = FakeAccountDao().apply {
            profile = UserProfileEntity(TEST_UID, "Sam", "profiles/$TEST_UID/photo.webp", 1L, 1L)
        }
        val auth = FakeAuthRepository()
        val tokens = FakeDeviceTokens()
        val storage = FakeStorage().apply {
            deleteResult = CloudResult.Failure(CloudFailureReason.NETWORK_UNAVAILABLE)
        }

        val result = coordinator(auth, dao, storage, tokens).deleteCurrentAccount()

        assertEquals(
            AccountDeletionResult.Failure(AccountDeletionFailureCode.PROFILE_CLEANUP_PENDING),
            result,
        )
        assertEquals("CLEANUP_PENDING", dao.jobs[TEST_UID]?.phase)
        assertEquals(0, auth.deleteCalls)
        assertEquals(0, tokens.unregisterCalls)
    }

    @Test
    fun photoCleanupNetworkFailureCanBeRetriedAfterRestart() = runBlocking {
        val dao = FakeAccountDao().apply {
            profile = UserProfileEntity(TEST_UID, "Sam", "profiles/$TEST_UID/photo.webp", 1L, 1L)
        }
        val auth = FakeAuthRepository()
        val tokens = FakeDeviceTokens()
        val storage = FakeStorage().apply {
            deleteResult = CloudResult.Failure(CloudFailureReason.NETWORK_UNAVAILABLE)
        }

        val firstAttempt = coordinator(auth, dao, storage, tokens).deleteCurrentAccount()

        assertEquals(
            AccountDeletionResult.Failure(AccountDeletionFailureCode.PROFILE_CLEANUP_PENDING),
            firstAttempt,
        )
        assertEquals("CLEANUP_PENDING", dao.jobs[TEST_UID]?.phase)

        storage.deleteResult = CloudResult.Success(Unit)
        val restartedCoordinator = coordinator(auth, dao, storage, tokens)
        restartedCoordinator.recoverCompletedDeletions()
        val retry = restartedCoordinator.deleteCurrentAccount()

        assertEquals(AccountDeletionResult.Deleted, retry)
        assertEquals(2, storage.deleteCalls)
        assertEquals(1, auth.deleteCalls)
    }

    @Test
    fun tokenCleanupFailurePreventsIdentityDeletion() = runBlocking {
        val dao = FakeAccountDao()
        val auth = FakeAuthRepository()
        val tokens = FakeDeviceTokens().apply { cleanupResult = DeviceTokenCleanupResult.FAILED }

        val result = coordinator(auth, dao, FakeStorage(), tokens).deleteCurrentAccount()

        assertEquals(
            AccountDeletionResult.Failure(AccountDeletionFailureCode.DEVICE_TOKEN_CLEANUP_PENDING),
            result,
        )
        assertEquals("CLEANUP_PENDING", dao.jobs[TEST_UID]?.phase)
        assertEquals(0, auth.deleteCalls)
    }

    @Test
    fun tokenCleanupFailureCanBeRetriedAfterRestart() = runBlocking {
        val dao = FakeAccountDao()
        val auth = FakeAuthRepository()
        val tokens = FakeDeviceTokens().apply { cleanupResult = DeviceTokenCleanupResult.FAILED }
        val storage = FakeStorage()

        val firstAttempt = coordinator(auth, dao, storage, tokens).deleteCurrentAccount()
        assertEquals(
            AccountDeletionResult.Failure(AccountDeletionFailureCode.DEVICE_TOKEN_CLEANUP_PENDING),
            firstAttempt,
        )
        assertEquals(0, auth.deleteCalls)

        tokens.cleanupResult = DeviceTokenCleanupResult.REMOVED
        val restartedCoordinator = coordinator(auth, dao, storage, tokens)
        restartedCoordinator.recoverCompletedDeletions()
        assertEquals(AccountDeletionResult.Deleted, restartedCoordinator.deleteCurrentAccount())
        assertEquals(2, tokens.unregisterCalls)
        assertEquals(1, auth.deleteCalls)
    }

    @Test
    fun authFailurePersistsThePhaseNeededForRetry() = runBlocking {
        val dao = FakeAccountDao()
        val auth = FakeAuthRepository().apply {
            deleteResult = AuthResult.Failure(AuthFailure(AuthFailureCode.REAUTHENTICATION_REQUIRED))
        }

        val result = coordinator(auth, dao, FakeStorage(), FakeDeviceTokens()).deleteCurrentAccount()

        assertEquals(
            AccountDeletionResult.Failure(
                AccountDeletionFailureCode.FIREBASE_DELETE_FAILED,
                AuthFailureCode.REAUTHENTICATION_REQUIRED,
            ),
            result,
        )
        assertEquals("AUTH_DELETE_PENDING", dao.jobs[TEST_UID]?.phase)
        assertNull(dao.deletedUid)
    }

    @Test
    fun firebaseNetworkFailureCanBeRetriedAfterRestart() = runBlocking {
        val dao = FakeAccountDao()
        val confirmationJournal = FakeAccountDeletionConfirmationJournal()
        val auth = FakeAuthRepository().apply {
            deleteResult = AuthResult.Failure(AuthFailure(AuthFailureCode.NETWORK_UNAVAILABLE))
        }
        val storage = FakeStorage()
        val tokens = FakeDeviceTokens()

        val firstAttempt = coordinator(auth, dao, storage, tokens, confirmationJournal).deleteCurrentAccount()

        assertEquals(
            AccountDeletionResult.Failure(
                AccountDeletionFailureCode.FIREBASE_DELETE_FAILED,
                AuthFailureCode.NETWORK_UNAVAILABLE,
            ),
            firstAttempt,
        )
        assertEquals("AUTH_DELETE_PENDING", dao.jobs[TEST_UID]?.phase)

        val restartedCoordinator = coordinator(auth, dao, storage, tokens, confirmationJournal)
        restartedCoordinator.recoverCompletedDeletions()
        assertEquals("AUTH_DELETE_PENDING", dao.jobs[TEST_UID]?.phase)
        assertEquals(0, dao.deleteAccountDataCalls)
        assertTrue("A failed or uncertain Firebase response must not create a success receipt", !confirmationJournal.hasConfirmedDeletion(TEST_UID))

        auth.deleteResult = AuthResult.Success(Unit)
        assertEquals(AccountDeletionResult.Deleted, restartedCoordinator.deleteCurrentAccount())
        assertEquals(2, auth.deleteCalls)
        assertEquals(TEST_UID, dao.deletedUid)
    }

    @Test
    fun uncertainFirebaseNetworkOutcomeDoesNotAssumeIdentityWasDeleted() = runBlocking {
        val dao = FakeAccountDao().apply {
            profile = UserProfileEntity(TEST_UID, "QA", null, 1L, 1L)
        }
        val journal = FakeAccountDeletionConfirmationJournal()
        val auth = FakeAuthRepository().apply {
            deleteResult = AuthResult.Failure(AuthFailure(AuthFailureCode.NETWORK_UNAVAILABLE))
            clearUserOnDeleteFailure = true
        }
        val storage = FakeStorage()
        val tokens = FakeDeviceTokens()

        val result = coordinator(auth, dao, storage, tokens, journal).deleteCurrentAccount()

        assertEquals(
            AccountDeletionResult.Failure(
                AccountDeletionFailureCode.FIREBASE_DELETE_FAILED,
                AuthFailureCode.NETWORK_UNAVAILABLE,
            ),
            result,
        )
        assertNull(auth.currentUser())
        coordinator(auth, dao, storage, tokens, journal).recoverCompletedDeletions()
        assertNull("Uncertain remote outcome must preserve local profile data", dao.deletedUid)
        assertEquals(TEST_UID, dao.profile?.ownerUid)
        assertTrue(!journal.hasConfirmedDeletion(TEST_UID))
    }

    @Test
    fun localCleanupFailureCanBeRecoveredAfterIdentityDeletion() = runBlocking {
        val dao = FakeAccountDao().apply { failNextLocalCleanup = true }
        val auth = FakeAuthRepository()
        val coordinator = coordinator(auth, dao, FakeStorage(), FakeDeviceTokens())

        val firstResult = coordinator.deleteCurrentAccount()
        assertEquals(
            AccountDeletionResult.Failure(AccountDeletionFailureCode.LOCAL_CLEANUP_PENDING),
            firstResult,
        )
        assertEquals("IDENTITY_DELETED", dao.jobs[TEST_UID]?.phase)
        assertNull(auth.currentUser())

        val restartedCoordinator = coordinator(auth, dao, FakeStorage(), FakeDeviceTokens())
        restartedCoordinator.recoverCompletedDeletions()

        assertEquals(TEST_UID, dao.deletedUid)
        assertTrue(dao.jobs.isEmpty())
        assertEquals("A confirmed Firebase deletion must not be repeated during local cleanup recovery", 1, auth.deleteCalls)
    }

    @Test
    fun photoCacheFailureKeepsIdentityDeletedJobForRetry() = runBlocking {
        val dao = FakeAccountDao()
        val auth = FakeAuthRepository()
        val storage = FakeStorage()
        val tokens = FakeDeviceTokens()
        val blockedContext = TestContext(
            File(System.getProperty("java.io.tmpdir"), "driveverse-account-test"),
            failFilesDirectory = true,
        )
        val firstAttempt = AccountDeletionCoordinator(
            auth,
            dao,
            storage,
            tokens,
            FakeAccountDeletionConfirmationJournal(),
            blockedContext,
            com.driveverse.app.core.data.vehicle.VehicleDocumentFiles(blockedContext),
        )

        assertEquals(
            AccountDeletionResult.Failure(AccountDeletionFailureCode.LOCAL_CLEANUP_PENDING),
            firstAttempt.deleteCurrentAccount(),
        )
        assertEquals("IDENTITY_DELETED", dao.jobs[TEST_UID]?.phase)
        assertNull(dao.deletedUid)

        coordinator(auth, dao, storage, tokens).recoverCompletedDeletions()

        assertEquals(TEST_UID, dao.deletedUid)
        assertTrue(dao.jobs.isEmpty())
    }

    @Test
    fun confirmedFirebaseDeletionWithRoomMarkerFailureRecoversOnlyTargetUidAfterRestart() = runBlocking {
        val dao = FakeAccountDao().apply {
            profile = UserProfileEntity(TEST_UID, "QA", null, 1L, 1L)
            otherProfile = UserProfileEntity(OTHER_UID, "Other", null, 1L, 1L)
            failNextIdentityDeletedMarker = true
        }
        val auth = FakeAuthRepository()
        val storage = FakeStorage()
        val tokens = FakeDeviceTokens()

        val journal = FakeAccountDeletionConfirmationJournal()
        val firstResult = coordinator(auth, dao, storage, tokens, journal).deleteCurrentAccount()

        assertEquals(AccountDeletionResult.Failure(AccountDeletionFailureCode.LOCAL_CLEANUP_PENDING), firstResult)
        assertNull("A local marker failure must not report deletion as complete", dao.deletedUid)
        assertEquals("AUTH_DELETE_PENDING", dao.jobs[TEST_UID]?.phase)
        assertNull("Firebase success clears the current session", auth.currentUser())
        assertEquals(1, auth.deleteCalls)

        coordinator(auth, dao, storage, tokens, journal).recoverCompletedDeletions()

        assertEquals("The confirmed target UID should be cleaned after restart", TEST_UID, dao.deletedUid)
        assertEquals("The other UID must remain untouched", OTHER_UID, dao.otherProfile?.ownerUid)
        assertTrue(dao.jobs.isEmpty())
        assertEquals("Firebase deletion must not be repeated", 1, auth.deleteCalls)
        assertTrue(!journal.hasConfirmedDeletion(TEST_UID))
    }

    private fun coordinator(
        auth: FakeAuthRepository,
        dao: FakeAccountDao,
        storage: FakeStorage,
        tokens: FakeDeviceTokens,
        confirmationJournal: FakeAccountDeletionConfirmationJournal = FakeAccountDeletionConfirmationJournal(),
        context: TestContext = TestContext(File(System.getProperty("java.io.tmpdir"), "driveverse-account-test")),
    ): AccountDeletionCoordinator = AccountDeletionCoordinator(
        authRepository = auth,
        accountDao = dao,
        cloudStorageRepository = storage,
        deviceTokenRepository = tokens,
        confirmationJournal = confirmationJournal,
        context = context,
        documentFiles = com.driveverse.app.core.data.vehicle.VehicleDocumentFiles(context),
    )

    private class TestContext(
        private val directory: File,
        private val failFilesDirectory: Boolean = false,
    ) : ContextWrapper(null) {
        override fun getFilesDir(): File {
            if (failFilesDirectory) throw SecurityException("synthetic cache access failure")
            return directory
        }
    }

    private class FakeAuthRepository : AuthRepository {
        private var user: AuthUser? = AuthUser(TEST_UID, "sam@example.test", "Sam", false, setOf("password"))
        var deleteResult: AuthResult<Unit> = AuthResult.Success(Unit)
        var deleteCalls: Int = 0
        var clearUserOnDeleteFailure: Boolean = false

        override val authState: Flow<AuthUser?> = emptyFlow()
        override fun currentUser(): AuthUser? = user
        override suspend fun idToken(forceRefresh: Boolean): AuthResult<String> = AuthResult.Success("test-token")
        override suspend fun registerWithEmail(email: String, password: String, displayName: String): AuthResult<AuthSession> =
            AuthResult.Failure(AuthFailure(AuthFailureCode.UNKNOWN))
        override suspend fun signInWithEmail(email: String, password: String): AuthResult<AuthSession> =
            AuthResult.Failure(AuthFailure(AuthFailureCode.UNKNOWN))
        override suspend fun signInWithGoogleIdToken(idToken: String): AuthResult<AuthSession> =
            AuthResult.Failure(AuthFailure(AuthFailureCode.UNKNOWN))
        override suspend fun requestPasswordReset(email: String): AuthResult<Unit> = AuthResult.Success(Unit)
        override suspend fun sendEmailVerification(): AuthResult<Unit> = AuthResult.Success(Unit)
        override suspend fun reloadCurrentUser(): AuthResult<AuthUser> =
            user?.let { AuthResult.Success(it) } ?: AuthResult.Failure(AuthFailure(AuthFailureCode.UNKNOWN))
        override suspend fun reauthenticateWithPassword(password: String): AuthResult<Unit> = AuthResult.Success(Unit)
        override suspend fun reauthenticateWithGoogleIdToken(idToken: String): AuthResult<Unit> = AuthResult.Success(Unit)
        override suspend fun deleteCurrentUser(): AuthResult<Unit> {
            deleteCalls += 1
            if (deleteResult is AuthResult.Success || clearUserOnDeleteFailure) user = null
            return deleteResult
        }
        override suspend fun signOut(): AuthResult<Unit> = AuthResult.Success(Unit)
    }

    private class FakeAccountDao : UserAccountDao {
        var profile: UserProfileEntity? = null
        var otherProfile: UserProfileEntity? = null
        val jobs = mutableMapOf<String, AccountDeletionJobEntity>()
        var deletedUid: String? = null
        var deleteAccountDataCalls: Int = 0
        var failNextLocalCleanup = false
        var failNextIdentityDeletedMarker = false

        override fun observeProfile(ownerUid: String): Flow<UserProfileEntity?> = emptyFlow()
        override fun observeNotificationPreferences(ownerUid: String): Flow<List<NotificationPreferenceEntity>> = emptyFlow()
        override suspend fun notificationEnabled(ownerUid: String, category: String): Boolean? = null
        override suspend fun anyNotificationEnabled(ownerUid: String): Boolean? = null
        override fun observePrivacyPreferences(ownerUid: String): Flow<PrivacyPreferenceEntity?> = emptyFlow()
        override fun observeEmergencyContacts(ownerUid: String): Flow<List<EmergencyContactEntity>> = emptyFlow()
        override fun observeDeletionJob(ownerUid: String): Flow<AccountDeletionJobEntity?> = emptyFlow()
        override suspend fun insertProfileIfMissing(profile: UserProfileEntity) = Unit
        override suspend fun updateProfile(profile: UserProfileEntity): Int = 1
        override suspend fun upsertPrivacyPreferences(preferences: PrivacyPreferenceEntity) = Unit
        override suspend fun insertPrivacyPreferencesIfMissing(preferences: PrivacyPreferenceEntity) = Unit
        override suspend fun upsertNotificationPreference(preference: NotificationPreferenceEntity) = Unit
        override suspend fun upsertEmergencyContact(contact: EmergencyContactEntity) = Unit
        override suspend fun insertContactIfBelowLimit(contact: EmergencyContactEntity): Boolean = true
        override suspend fun deleteEmergencyContact(ownerUid: String, contactId: String) = Unit
        override suspend fun countEmergencyContacts(ownerUid: String): Int = 0
        override suspend fun getProfile(ownerUid: String): UserProfileEntity? = profile?.takeIf { it.ownerUid == ownerUid }
        override suspend fun getDeletionJob(ownerUid: String): AccountDeletionJobEntity? = jobs[ownerUid]
        override suspend fun upsertDeletionJob(job: AccountDeletionJobEntity) {
            if (job.phase == "IDENTITY_DELETED" && failNextIdentityDeletedMarker) {
                failNextIdentityDeletedMarker = false
                error("synthetic Room marker failure")
            }
            jobs[job.ownerUid] = job
        }
        override suspend fun deleteProfile(ownerUid: String) { if (profile?.ownerUid == ownerUid) profile = null }
        override suspend fun deleteDeletionJob(ownerUid: String) { jobs.remove(ownerUid) }
        override suspend fun deleteAccountData(ownerUid: String) {
            deleteAccountDataCalls += 1
            if (failNextLocalCleanup) {
                failNextLocalCleanup = false
                error("synthetic local cleanup failure")
            }
            deletedUid = ownerUid
            deleteProfile(ownerUid)
            deleteDeletionJob(ownerUid)
        }
        override suspend fun identityDeletedJobs(): List<AccountDeletionJobEntity> =
            jobs.values.filter { it.phase == "IDENTITY_DELETED" }
        override suspend fun deletionJobs(): List<AccountDeletionJobEntity> = jobs.values.toList()
    }

    private class FakeAccountDeletionConfirmationJournal : AccountDeletionConfirmationJournal {
        private val confirmedUids = mutableSetOf<String>()

        override suspend fun recordConfirmedDeletion(ownerUid: String): Boolean {
            confirmedUids.add(ownerUid)
            return true
        }
        override suspend fun hasConfirmedDeletion(ownerUid: String): Boolean = ownerUid in confirmedUids
        override suspend fun clearConfirmedDeletion(ownerUid: String): Boolean {
            confirmedUids.remove(ownerUid)
            return true
        }
    }

    private class FakeDeviceTokens : DeviceTokenRepository {
        var cleanupResult: DeviceTokenCleanupResult = DeviceTokenCleanupResult.NOT_APPLICABLE
        var unregisterCalls: Int = 0
        override suspend fun refreshCurrentDeviceToken(): DeviceTokenRegistrationResult =
            DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
        override suspend fun registerRefreshedToken(token: String): DeviceTokenRegistrationResult =
            DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
        override suspend fun unregisterCurrentDeviceToken(): DeviceTokenCleanupResult {
            unregisterCalls += 1
            return cleanupResult
        }
    }

    private class FakeStorage : CloudStorageRepository {
        var deleteResult: CloudResult<Unit> = CloudResult.Success(Unit)
        var deleteCalls: Int = 0
        override suspend fun upload(file: File, mimeType: String, kind: PrivateStorageKind): CloudResult<PrivateAssetReference> =
            CloudResult.Failure(CloudFailureReason.INVALID_REQUEST)
        override suspend fun downloadGrant(asset: PrivateAssetReference): CloudResult<PrivateAssetDownloadGrant> =
            CloudResult.Failure(CloudFailureReason.INVALID_REQUEST)
        override suspend fun delete(asset: PrivateAssetReference): CloudResult<Unit> {
            deleteCalls += 1
            return deleteResult
        }
    }

    private companion object {
        const val TEST_UID = "firebase-user-001"
        const val OTHER_UID = "firebase-user-002"
    }
}
