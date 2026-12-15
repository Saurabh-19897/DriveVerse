package com.driveverse.app

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveverse.app.core.data.account.AccountDeletionCoordinator
import com.driveverse.app.core.data.account.AccountDeletionFailureCode
import com.driveverse.app.core.data.account.AccountDeletionResult
import com.driveverse.app.core.data.notifications.DeviceTokenRepository
import com.driveverse.app.core.data.auth.AuthFailureMessages
import com.driveverse.app.core.data.auth.exchangeGoogleIdTokenResult
import com.driveverse.app.core.common.CloudConfigurationProvider
import com.driveverse.app.core.domain.account.AccountDataResult
import com.driveverse.app.core.domain.account.AccountInputValidator
import com.driveverse.app.core.domain.account.PrivacyPreferences
import com.driveverse.app.core.domain.account.UserAccountRepository
import com.driveverse.app.core.domain.account.UserAccountSnapshot
import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.auth.GoogleIdTokenSource
import com.driveverse.app.core.domain.routing.CloudFailureReason
import com.driveverse.app.core.domain.routing.CloudResult
import com.driveverse.app.core.domain.storage.CloudStorageRepository
import com.driveverse.app.core.domain.storage.PrivateAssetReference
import com.driveverse.app.core.domain.storage.PrivateStorageKind
import com.driveverse.app.core.integration.notifications.NotificationPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class AccountUiState(
    val accountLoading: Boolean = true,
    val account: UserAccountSnapshot? = null,
    val busy: Boolean = false,
    val photoLoading: Boolean = false,
    val profilePhoto: Bitmap? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val googleIdTokenSource: GoogleIdTokenSource,
    private val accountRepository: UserAccountRepository,
    private val cloudStorageRepository: CloudStorageRepository,
    private val cloudConfigurationProvider: CloudConfigurationProvider,
    private val deviceTokenRepository: DeviceTokenRepository,
    private val notificationPreferences: NotificationPreferences,
    private val deletionCoordinator: AccountDeletionCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = mutableState.asStateFlow()
    private var loadedPhotoKey: String? = null

    init {
        viewModelScope.launch { deletionCoordinator.recoverCompletedDeletions() }
        viewModelScope.launch {
            accountRepository.currentAccount
                .catch {
                    mutableState.update {
                        it.copy(accountLoading = false, errorMessage = "Saved account data could not be opened on this device.")
                    }
                }
                .collect { account ->
                    mutableState.update { it.copy(accountLoading = false, account = account) }
                    updatePhoto(account)
                }
        }
    }

    fun clearMessage() = mutableState.update { it.copy(errorMessage = null, infoMessage = null) }

    fun showStatusMessage(message: String) = showInfo(message)

    fun refreshNotificationRegistration() = launchAction {
        when (deviceTokenRepository.refreshCurrentDeviceToken()) {
            com.driveverse.app.core.data.notifications.DeviceTokenRegistrationResult.REGISTERED -> showInfo("Notification registration is active on this device.")
            com.driveverse.app.core.data.notifications.DeviceTokenRegistrationResult.NO_AUTHENTICATED_USER -> showInfo("Sign in to register this device for notifications.")
            com.driveverse.app.core.data.notifications.DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE -> showInfo("Notification permission is enabled. Cloud registration is unavailable in this build or environment.")
        }
    }

    fun register(email: String, password: String, displayName: String) = launchAction {
        val normalizedEmail = AccountInputValidator.normalizeEmail(email)
        val normalizedName = AccountInputValidator.normalizeDisplayName(displayName)
        when {
            !AccountInputValidator.validEmail(normalizedEmail) -> showError("Enter a valid email address.")
            normalizedName == null -> showError("Name must be between 1 and 60 characters.")
            !AccountInputValidator.validPassword(password) -> showError("Use a password between 8 and 128 characters.")
            else -> when (val result = authRepository.registerWithEmail(normalizedEmail, password, normalizedName)) {
                is AuthResult.Success -> showInfo(
                    if (result.value.emailVerificationSent == true) {
                        "Account created. Check your email to verify your address."
                    } else {
                        "Account created. Verification email could not be sent; use Resend verification when online."
                    },
                )
                is AuthResult.Failure -> showError(authFailureMessage(result.error.code))
            }
        }
    }

    fun signIn(email: String, password: String) = launchAction {
        val normalizedEmail = AccountInputValidator.normalizeEmail(email)
        if (!AccountInputValidator.validEmail(normalizedEmail)) {
            showError("Enter a valid email address.")
        } else if (password.isEmpty()) {
            showError("Enter your password.")
        } else {
            when (val result = authRepository.signInWithEmail(normalizedEmail, password)) {
                is AuthResult.Success -> showInfo("Signed in.")
                is AuthResult.Failure -> showError(authFailureMessage(result.error.code))
            }
        }
    }

    fun signInWithGoogle(activity: Activity) = launchAction {
        when (val result = exchangeGoogleIdTokenResult(googleIdTokenSource.requestIdToken(activity), authRepository)) {
            is AuthResult.Success -> showInfo("Signed in with Google.")
            is AuthResult.Failure -> showError(authFailureMessage(result.error.code))
        }
    }

    fun requestPasswordReset(email: String) = launchAction {
        val normalizedEmail = AccountInputValidator.normalizeEmail(email)
        if (!AccountInputValidator.validEmail(normalizedEmail)) {
            showError("Enter a valid email address.")
        } else {
            when (val result = authRepository.requestPasswordReset(normalizedEmail)) {
                is AuthResult.Success -> showInfo(PASSWORD_RESET_CONFIRMATION)
                is AuthResult.Failure -> if (result.error.code == AuthFailureCode.CONFIGURATION_MISSING) {
                    showError(authFailureMessage(result.error.code))
                } else {
                    showInfo(PASSWORD_RESET_CONFIRMATION)
                }
            }
        }
    }

    fun resendVerification() = launchAction {
        when (val result = authRepository.sendEmailVerification()) {
            is AuthResult.Success -> showInfo("Verification email sent.")
            is AuthResult.Failure -> showError(authFailureMessage(result.error.code))
        }
    }

    fun checkEmailVerification() = launchAction {
        when (val result = authRepository.reloadCurrentUser()) {
            is AuthResult.Failure -> showError(authFailureMessage(result.error.code))
            is AuthResult.Success -> {
                mutableState.update { current ->
                    current.copy(account = current.account?.copy(authUser = result.value))
                }
                if (result.value.emailVerified) showInfo("Email verified.")
                else showInfo("Email is not verified yet. Open the latest message from DriveVerse, then check again.")
            }
        }
    }

    fun saveDisplayName(value: String) = launchAction {
        when (val result = accountRepository.updateDisplayName(value)) {
            is AccountDataResult.Success -> showInfo("Profile saved on this device.")
            is AccountDataResult.Failure -> showError(accountDataMessage(result.code))
        }
    }

    fun setNotificationPreference(category: String, enabled: Boolean) = launchAction {
        when (val result = accountRepository.setNotificationPreference(category, enabled)) {
            is AccountDataResult.Failure -> showError(accountDataMessage(result.code))
            is AccountDataResult.Success -> {
                val uid = authRepository.currentUser()?.uid
                if (uid != null) {
                    if (enabled) {
                        deviceTokenRepository.refreshCurrentDeviceToken()
                    } else if (!notificationPreferences.anyEnabled(uid)) {
                        deviceTokenRepository.unregisterCurrentDeviceToken()
                    }
                }
                showInfo("Notification preference saved on this device.")
            }
        }
    }

    fun setPrivacyPreferences(value: PrivacyPreferences) = launchAction {
        when (val result = accountRepository.setPrivacyPreferences(value)) {
            is AccountDataResult.Success -> showInfo("Privacy preference saved on this device.")
            is AccountDataResult.Failure -> showError(accountDataMessage(result.code))
        }
    }

    fun addEmergencyContact(name: String, phone: String, relationship: String) = launchAction {
        val normalizedPhone = AccountInputValidator.normalizePhoneNumber(phone)
        val normalizedName = AccountInputValidator.normalizeDisplayName(name)
        val normalizedRelationship = AccountInputValidator.normalizeRelationship(relationship)
        if (normalizedName == null || normalizedPhone == null ||
            (relationship.isNotBlank() && normalizedRelationship == null)
        ) {
            showError("Check the contact name, phone number, and relationship.")
        } else {
            when (val result = accountRepository.addEmergencyContact(normalizedName, normalizedPhone, normalizedRelationship)) {
                is AccountDataResult.Success -> showInfo("Emergency contact saved on this device.")
                is AccountDataResult.Failure -> showError(accountDataMessage(result.code))
            }
        }
    }

    fun removeEmergencyContact(contactId: String) = launchAction {
        when (val result = accountRepository.removeEmergencyContact(contactId)) {
            is AccountDataResult.Success -> showInfo("Emergency contact removed.")
            is AccountDataResult.Failure -> showError(accountDataMessage(result.code))
        }
    }

    fun uploadProfilePhoto(uri: Uri) = launchAction {
        val account = mutableState.value.account ?: return@launchAction showError("Sign in to add a profile photo.")
        val selected = withContext(Dispatchers.IO) { copyPhotoToTemporaryFile(uri) }
            ?: return@launchAction showError("Choose a JPEG, PNG, or WebP image up to 2 MiB.")
        try {
            when (val upload = cloudStorageRepository.upload(selected.file, selected.mimeType, PrivateStorageKind.PROFILE_PHOTO)) {
                is CloudResult.Failure -> showError(cloudFailureMessage(upload.reason))
                is CloudResult.Success -> {
                    when (val save = accountRepository.updateProfilePhotoPath(upload.value.objectPath)) {
                        is AccountDataResult.Failure -> {
                            cloudStorageRepository.delete(upload.value)
                            showError(accountDataMessage(save.code))
                        }
                        is AccountDataResult.Success -> {
                            save.value?.takeIf { it != upload.value.objectPath }?.let { oldPath ->
                                cloudStorageRepository.delete(PrivateAssetReference(PrivateStorageKind.PROFILE_PHOTO, oldPath))
                                deletePhotoCache(account.authUser.uid, oldPath)
                            }
                            cachePhoto(account.authUser.uid, upload.value.objectPath, selected.file)
                            mutableState.update { it.copy(profilePhoto = decodeSampledBitmap(selected.file)) }
                            showInfo("Profile photo saved.")
                        }
                    }
                }
            }
        } finally {
            selected.file.delete()
        }
    }

    fun removeProfilePhoto() = launchAction {
        val account = mutableState.value.account ?: return@launchAction showError("Sign in to update your profile photo.")
        val path = account.profile.profilePhotoPath ?: return@launchAction showInfo("No profile photo is saved.")
        when (val result = cloudStorageRepository.delete(PrivateAssetReference(PrivateStorageKind.PROFILE_PHOTO, path))) {
            is CloudResult.Failure -> showError(cloudFailureMessage(result.reason))
            is CloudResult.Success -> when (val saved = accountRepository.updateProfilePhotoPath(null)) {
                is AccountDataResult.Failure -> showError(accountDataMessage(saved.code))
                is AccountDataResult.Success -> {
                    deletePhotoCache(account.authUser.uid, path)
                    mutableState.update { it.copy(profilePhoto = null) }
                    showInfo("Profile photo removed.")
                }
            }
        }
    }

    fun deleteAccountWithPassword(password: String) = launchAction {
        if (password.isEmpty()) return@launchAction showError("Enter your password to continue.")
        when (val result = authRepository.reauthenticateWithPassword(password)) {
            is AuthResult.Failure -> showError(authFailureMessage(result.error.code))
            is AuthResult.Success -> deleteAccount()
        }
    }

    fun deleteAccountWithGoogle(activity: Activity) = launchAction {
        when (val token = googleIdTokenSource.requestIdToken(activity)) {
            is AuthResult.Failure -> showError(authFailureMessage(token.error.code))
            is AuthResult.Success -> when (val result = authRepository.reauthenticateWithGoogleIdToken(token.value)) {
                is AuthResult.Failure -> showError(authFailureMessage(result.error.code))
                is AuthResult.Success -> deleteAccount()
            }
        }
    }

    fun signOut() = launchAction {
        val uid = authRepository.currentUser()?.uid
        when (val result = authRepository.signOut()) {
            is AuthResult.Success -> {
                uid?.let(::clearPhotoCache)
                mutableState.update { it.copy(profilePhoto = null) }
                showInfo("Signed out. Your local account data remains available when you sign in again.")
            }
            is AuthResult.Failure -> showError(authFailureMessage(result.error.code))
        }
    }

    private suspend fun deleteAccount() {
        val uid = authRepository.currentUser()?.uid
        when (val result = deletionCoordinator.deleteCurrentAccount()) {
            AccountDeletionResult.Deleted -> {
                uid?.let(::clearPhotoCache)
                mutableState.update { it.copy(profilePhoto = null) }
                showInfo("Account deleted and this device's profile data removed.")
                googleIdTokenSource.clearCredentialState()
            }
            is AccountDeletionResult.Failure -> {
                val message = when (result.code) {
                    AccountDeletionFailureCode.NOT_AUTHENTICATED -> "Sign in again before deleting this account."
                    AccountDeletionFailureCode.PROFILE_CLEANUP_PENDING -> "The private profile photo could not be removed. Your account is still active; retry when online."
                    AccountDeletionFailureCode.DEVICE_TOKEN_CLEANUP_PENDING -> "This device's notification registration could not be removed. Your account is still active; retry when online."
                    AccountDeletionFailureCode.FIREBASE_DELETE_FAILED -> result.authFailure?.let(::authFailureMessage)
                        ?: "Firebase could not delete this account. Your account data remains available; retry after reauthenticating."
                    AccountDeletionFailureCode.LOCAL_CLEANUP_PENDING -> "The account identity was removed, but local cleanup is pending and will retry on this device."
                }
                showError(message)
            }
        }
    }

    private suspend fun updatePhoto(account: UserAccountSnapshot?) {
        val path = account?.profile?.profilePhotoPath
        val key = if (account != null && path != null) "${account.authUser.uid}:$path" else null
        if (key == loadedPhotoKey) return
        loadedPhotoKey = key
        mutableState.update { it.copy(profilePhoto = null) }
        if (account == null || path == null) return
        mutableState.update { it.copy(photoLoading = true) }
        val bitmap = withContext(Dispatchers.IO) { loadPhoto(account.authUser.uid, path) }
        mutableState.update { it.copy(profilePhoto = bitmap, photoLoading = false) }
    }

    private suspend fun loadPhoto(uid: String, objectPath: String): Bitmap? {
        val cache = photoCacheFile(uid, objectPath)
        if (cache.isFile) return decodeSampledBitmap(cache)
        val grant = when (
            val result = cloudStorageRepository.downloadGrant(
                PrivateAssetReference(PrivateStorageKind.PROFILE_PHOTO, objectPath),
            )
        ) {
            is CloudResult.Success -> result.value
            is CloudResult.Failure -> return null
        }
        return try {
            val imageUrl = URL(grant.signedUrl)
            val trustedBase = URL(cloudConfigurationProvider.value.supabaseUrl)
            if (imageUrl.protocol != trustedBase.protocol ||
                !imageUrl.host.equals(trustedBase.host, ignoreCase = true) ||
                effectivePort(imageUrl) != effectivePort(trustedBase)
            ) return null
            val connection = imageUrl.openConnection() as HttpURLConnection
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.instanceFollowRedirects = false
            connection.connect()
            if (connection.responseCode !in 200..299) return null
            val bytes = connection.inputStream.use { input -> readBounded(input, PROFILE_PHOTO_MAX_BYTES) } ?: return null
            cache.parentFile?.mkdirs()
            cache.writeBytes(bytes)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, sampledOptions(bytes))
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun runBusyAction(block: suspend () -> Unit) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, errorMessage = null, infoMessage = null) }
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            showError("The request could not be completed. Check your connection and try again.")
        } finally {
            mutableState.update { it.copy(busy = false) }
        }
    }

    private fun launchAction(block: suspend AccountViewModel.() -> Unit) {
        viewModelScope.launch { runBusyAction { block() } }
    }

    private fun showError(message: String) = mutableState.update { it.copy(errorMessage = message, infoMessage = null) }
    private fun showInfo(message: String) = mutableState.update { it.copy(infoMessage = message, errorMessage = null) }

    private fun authFailureMessage(code: AuthFailureCode): String = AuthFailureMessages.message(code)

    private fun accountDataMessage(code: com.driveverse.app.core.domain.account.AccountDataFailureCode): String = when (code) {
        com.driveverse.app.core.domain.account.AccountDataFailureCode.NOT_AUTHENTICATED -> "Sign in to update account data."
        com.driveverse.app.core.domain.account.AccountDataFailureCode.INVALID_INPUT -> "Check the entered details and try again."
        com.driveverse.app.core.domain.account.AccountDataFailureCode.CONTACT_LIMIT_REACHED -> "You can save up to five emergency contacts."
        com.driveverse.app.core.domain.account.AccountDataFailureCode.STORAGE_FAILURE -> "Saved account data could not be updated on this device."
    }

    private fun cloudFailureMessage(reason: CloudFailureReason): String = when (reason) {
        CloudFailureReason.AUTHENTICATION_REQUIRED -> "Sign in again to update the profile photo."
        CloudFailureReason.RATE_LIMITED -> "Photo storage is temporarily rate limited. Try again later."
        CloudFailureReason.INVALID_REQUEST -> "Choose a supported image up to 2 MiB."
        CloudFailureReason.CONFIGURATION_MISSING -> "Private photo storage is not configured in this local environment."
        else -> "The photo service is unavailable. Your saved profile is unchanged."
    }

    private suspend fun copyPhotoToTemporaryFile(uri: Uri): SelectedPhoto? = withContext(Dispatchers.IO) {
        val mimeType = context.contentResolver.getType(uri)?.substringBefore(';')?.trim()?.lowercase()
            ?.takeIf { it in PrivateStorageKind.PROFILE_PHOTO.mimeTypes } ?: return@withContext null
        val temporary = File.createTempFile("driveverse-photo-", ".tmp", context.cacheDir)
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            input.use { source ->
                temporary.outputStream().use { destination ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > PROFILE_PHOTO_MAX_BYTES) return@withContext null
                        destination.write(buffer, 0, read)
                    }
                }
            }
            if (!temporary.isFile || temporary.length() !in 1..PROFILE_PHOTO_MAX_BYTES) return@withContext null
            SelectedPhoto(temporary, mimeType)
        } finally {
            // The selected file survives only when returned to the upload flow.
            if (!temporary.exists() || temporary.length() !in 1..PROFILE_PHOTO_MAX_BYTES) temporary.delete()
        }
    }

    private fun cachePhoto(uid: String, objectPath: String, source: File) {
        runCatching {
            val target = photoCacheFile(uid, objectPath)
            target.parentFile?.mkdirs()
            source.copyTo(target, overwrite = true)
        }
    }

    private fun deletePhotoCache(uid: String, objectPath: String) {
        runCatching { photoCacheFile(uid, objectPath).delete() }
    }

    private fun clearPhotoCache(uid: String) {
        runCatching {
            val prefix = sha256(uid).take(24) + "-"
            File(context.filesDir, PROFILE_PHOTO_CACHE_DIR).listFiles()
                .orEmpty()
                .filter { it.name.startsWith(prefix) }
                .forEach(File::delete)
        }
    }

    private fun photoCacheFile(uid: String, objectPath: String): File {
        val name = "${sha256(uid).take(24)}-${sha256(objectPath).take(24)}.bin"
        return File(File(context.filesDir, PROFILE_PHOTO_CACHE_DIR), name)
    }

    private fun decodeSampledBitmap(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight)
        }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    private fun sampledOptions(bytes: ByteArray): BitmapFactory.Options {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        return BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight)
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (width / sample > 512 || height / sample > 512) sample *= 2
        return sample
    }

    private fun readBounded(input: java.io.InputStream, maxBytes: Long): ByteArray? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) return null
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray())
        .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }

    private fun effectivePort(url: URL): Int = when {
        url.port != -1 -> url.port
        url.protocol.equals("https", ignoreCase = true) -> 443
        else -> 80
    }

    private data class SelectedPhoto(val file: File, val mimeType: String)

    private companion object {
        const val PASSWORD_RESET_CONFIRMATION =
            "If an account uses this address, a reset email will be sent. Check your inbox or try again when online."
        const val PROFILE_PHOTO_MAX_BYTES = 2L * 1024 * 1024
        const val PROFILE_PHOTO_CACHE_DIR = "driveverse_profile_photos"
    }
}
