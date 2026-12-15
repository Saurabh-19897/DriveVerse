package com.driveverse.app.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asImageBitmap
import com.driveverse.app.AccountViewModel
import com.driveverse.app.AccountUiState
import com.driveverse.app.core.datastore.AppThemeMode
import com.driveverse.app.core.domain.account.EmergencyContact
import com.driveverse.app.core.domain.account.PrivacyPreferences
import com.driveverse.app.core.integration.notifications.NotificationCategory
import com.driveverse.app.core.integration.notifications.rememberNotificationPermissionRequest
import com.driveverse.app.ui.components.DriveVerseTextField
import com.driveverse.app.ui.components.EmptyState
import com.driveverse.app.ui.components.LoadingScreen
import java.util.Locale

@Composable
fun AccountScreen(
    viewModel: AccountViewModel,
    themeMode: AppThemeMode,
    onThemeChange: (AppThemeMode) -> Unit,
    onOpenModule: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val activity = context.findActivity()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.uploadProfilePhoto(uri)
    }
    val requestNotificationPermission = rememberNotificationPermissionRequest { granted ->
        if (granted) viewModel.refreshNotificationRegistration()
        else viewModel.showStatusMessage("Android notification permission is off. Notification preferences are saved locally.")
    }

    when {
        state.accountLoading -> LoadingScreen(modifier, "Restoring account")
        state.account == null -> SignedOutAccountScreen(
            state = state,
            busy = state.busy,
            themeMode = themeMode,
            onThemeChange = onThemeChange,
            onRegister = viewModel::register,
            onSignIn = viewModel::signIn,
            onGoogleSignIn = { activity?.let(viewModel::signInWithGoogle) },
            onPasswordReset = viewModel::requestPasswordReset,
            modifier = modifier,
        )
        else -> SignedInAccountScreen(
            state = state,
            themeMode = themeMode,
            onThemeChange = onThemeChange,
            onSaveDisplayName = viewModel::saveDisplayName,
            onPickPhoto = { photoPicker.launch("image/*") },
            onResendVerification = viewModel::resendVerification,
            onCheckEmailVerification = viewModel::checkEmailVerification,
            onRemovePhoto = viewModel::removeProfilePhoto,
            onAddContact = viewModel::addEmergencyContact,
            onRemoveContact = viewModel::removeEmergencyContact,
            onNotificationChange = viewModel::setNotificationPreference,
            onPrivacyChange = viewModel::setPrivacyPreferences,
            onRequestNotificationPermission = requestNotificationPermission,
            onSignOut = viewModel::signOut,
            onDeleteWithPassword = viewModel::deleteAccountWithPassword,
            onDeleteWithGoogle = { activity?.let(viewModel::deleteAccountWithGoogle) },
            onOpenModule = onOpenModule,
            modifier = modifier,
        )
    }

    val message = state.errorMessage ?: state.infoMessage
    if (!message.isNullOrBlank() && state.account != null) {
        androidx.compose.material3.Snackbar(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            action = {
                TextButton(onClick = viewModel::clearMessage) { Text("Dismiss") }
            },
        ) { Text(message) }
    }
}

@Composable
private fun SignedOutAccountScreen(
    state: AccountUiState,
    busy: Boolean,
    themeMode: AppThemeMode,
    onThemeChange: (AppThemeMode) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onSignIn: (String, String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onPasswordReset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var createAccount by remember { mutableStateOf(false) }
    var resetPassword by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Your DriveVerse account", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Sign in to manage your account. You can continue using local app features without signing in.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (resetPassword) {
            Text("Reset password", style = MaterialTheme.typography.titleLarge)
            DriveVerseTextField(
                email,
                { email = it },
                "Email",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.testTag("auth-email"),
            )
            Button(onClick = { onPasswordReset(email) }, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("auth-reset")) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp)) else Text("Send reset link")
            }
            TextButton(onClick = { resetPassword = false }) { Text("Back to sign in") }
        } else {
            if (createAccount) {
                Text("Create account", style = MaterialTheme.typography.titleLarge)
                DriveVerseTextField(name, { name = it }, "Display name", modifier = Modifier.testTag("auth-name"))
            } else {
                Text("Sign in", style = MaterialTheme.typography.titleLarge)
            }
            DriveVerseTextField(
                email,
                { email = it },
                "Email",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.testTag("auth-email"),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("auth-password"),
            )
            Button(
                onClick = {
                    if (createAccount) onRegister(email, password, name) else onSignIn(email, password)
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().testTag(if (createAccount) "auth-register" else "auth-sign-in"),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp))
                else Text(if (createAccount) "Create account" else "Sign in")
            }
            OutlinedButton(onClick = onGoogleSignIn, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("auth-google")) {
                Text("Continue with Google")
            }
            if (!createAccount) TextButton(onClick = { resetPassword = true }) { Text("Forgot password?") }
            TextButton(onClick = { createAccount = !createAccount }) {
                Text(if (createAccount) "Already have an account? Sign in" else "Create a new account")
            }
        }
        if (!state.errorMessage.isNullOrBlank()) MessageCard(state.errorMessage, isError = true)
        if (!state.infoMessage.isNullOrBlank()) MessageCard(state.infoMessage, isError = false)
        SectionTitle("Appearance")
        Text("Theme is an app-level preference on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
                if (themeMode == mode) {
                    Button(onClick = { onThemeChange(mode) }, modifier = Modifier.weight(1f).testTag("theme-${mode.name}").semantics { selected = true }) { Text(mode.label()) }
                } else {
                    OutlinedButton(onClick = { onThemeChange(mode) }, modifier = Modifier.weight(1f).testTag("theme-${mode.name}")) { Text(mode.label()) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SignedInAccountScreen(
    state: AccountUiState,
    themeMode: AppThemeMode,
    onThemeChange: (AppThemeMode) -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onResendVerification: () -> Unit,
    onCheckEmailVerification: () -> Unit,
    onRemovePhoto: () -> Unit,
    onAddContact: (String, String, String) -> Unit,
    onRemoveContact: (String) -> Unit,
    onNotificationChange: (String, Boolean) -> Unit,
    onPrivacyChange: (PrivacyPreferences) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteWithPassword: (String) -> Unit,
    onDeleteWithGoogle: () -> Unit,
    onOpenModule: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val account = requireNotNull(state.account)
    var displayName by remember(account.authUser.uid, account.profile.displayName) { mutableStateOf(account.profile.displayName) }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var contactRelationship by remember { mutableStateOf("") }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showReauthentication by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    val hasPasswordProvider = "password" in account.authUser.providerIds
    val hasGoogleProvider = "google.com" in account.authUser.providerIds

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ProfilePhoto(state = state)
            Column(Modifier.weight(1f)) {
                Text(account.profile.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(account.authUser.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Profile and contacts are stored on this device.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (account.authUser.email != null && !account.authUser.emailVerified) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Verify your email", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Email verification is recommended. Local-only features remain available while you verify.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onResendVerification, enabled = !state.busy) { Text("Resend") }
                        OutlinedButton(onClick = onCheckEmailVerification, enabled = !state.busy) { Text("I've verified") }
                    }
                }
            }
        } else if (account.authUser.emailVerified) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Verified account", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (account.deletionPending) {
            MessageCard("Account deletion is pending. Resolve the connection or reauthentication issue, then retry.", isError = true)
            OutlinedButton(onClick = { showReauthentication = true }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Retry account deletion")
            }
        }

        SectionTitle("Profile details")
        DriveVerseTextField(displayName, { displayName = it }, "Display name", modifier = Modifier.testTag("profile-name"))
        Button(onClick = { onSaveDisplayName(displayName) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().testTag("profile-save")) {
            Text("Save profile")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onPickPhoto, enabled = !state.busy, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null)
                Text("  Change photo")
            }
            if (account.profile.profilePhotoPath != null) {
                OutlinedButton(onClick = onRemovePhoto, enabled = !state.busy, modifier = Modifier.weight(1f)) {
                    Text("Remove photo")
                }
            }
        }
        if (state.photoLoading) CircularProgressIndicator(Modifier.size(24.dp))

        SectionTitle("Emergency contacts")
        Text("Saved only on this device. Add up to five contacts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (account.emergencyContacts.isEmpty()) {
            EmptyState("No emergency contacts", "Add a contact you may want to reach while travelling.")
        } else {
            account.emergencyContacts.forEach { contact ->
                EmergencyContactRow(contact, onRemove = { onRemoveContact(contact.contactId) })
            }
        }
        DriveVerseTextField(contactName, { contactName = it }, "Contact name", modifier = Modifier.testTag("contact-name"))
        DriveVerseTextField(
            contactPhone,
            { contactPhone = it },
            "Phone number",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.testTag("contact-phone"),
        )
        DriveVerseTextField(contactRelationship, { contactRelationship = it }, "Relationship (optional)")
        OutlinedButton(
            onClick = {
                onAddContact(contactName, contactPhone, contactRelationship)
                contactName = ""
                contactPhone = ""
                contactRelationship = ""
            },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().testTag("contact-add"),
        ) { Text("Add emergency contact") }

        NotificationPreferencesAccordion(
            preferences = account.notificationPreferences,
            enabled = !state.busy,
            onPreferenceChange = onNotificationChange,
            onRequestNotificationPermission = onRequestNotificationPermission,
        )

        SectionTitle("Privacy settings")
        PreferenceSwitch(
            title = "Share my profile with trip members",
            checked = account.privacyPreferences.shareProfileInTrips,
            enabled = !state.busy,
            testTag = "privacy-profile-sharing",
            onCheckedChange = { onPrivacyChange(account.privacyPreferences.copy(shareProfileInTrips = it)) },
        )
        PreferenceSwitch(
            title = "Use sharing as a future trip default",
            checked = account.privacyPreferences.locationSharingDefault,
            enabled = !state.busy,
            testTag = "privacy-location-default",
            onCheckedChange = { onPrivacyChange(account.privacyPreferences.copy(locationSharingDefault = it)) },
        )
        Text(
            "This setting does not start location collection or grant trip consent. A separate, explicit prompt will be required for every future trip.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionTitle("Appearance")
        Text("Theme is an app-level preference on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
                if (themeMode == mode) Button(onClick = { onThemeChange(mode) }, modifier = Modifier.weight(1f).testTag("theme-${mode.name}").semantics { selected = true }) { Text(mode.label()) }
                else OutlinedButton(onClick = { onThemeChange(mode) }, modifier = Modifier.weight(1f).testTag("theme-${mode.name}")) { Text(mode.label()) }
            }
        }

        SectionTitle("Account")
        OutlinedButton(onClick = onSignOut, enabled = !state.busy, modifier = Modifier.fillMaxWidth().testTag("account-sign-out")) {
            Text("Sign out")
        }
        TextButton(onClick = { showDeleteConfirmation = true }, enabled = !state.busy, modifier = Modifier.testTag("account-delete")) {
            Icon(Icons.Default.DeleteOutline, contentDescription = null)
            Text("  Delete account")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onOpenModule("settings") }) { Text("App settings") }
            TextButton(onClick = { onOpenModule("privacy") }) { Text("Privacy information") }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete this account?") },
            text = {
                Text("This permanently deletes your Firebase identity, this device's profile and contacts, settings, vehicles and odometer readings, private profile photo, and notification registration. You will be asked to reauthenticate. This cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirmation = false; showReauthentication = true }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirmation = false }) { Text("Cancel") } },
        )
    }
    if (showReauthentication) {
        AlertDialog(
            onDismissRequest = { showReauthentication = false; deletePassword = "" },
            title = { Text("Confirm your identity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Reauthenticate to finish account deletion.")
                    if (hasPasswordProvider) {
                        OutlinedTextField(
                            value = deletePassword,
                            onValueChange = { deletePassword = it },
                            label = { Text("Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("delete-password"),
                        )
                    }
                    if (hasGoogleProvider && !hasPasswordProvider) Text("Continue with the Google account used to sign in.")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.busy && (hasGoogleProvider || deletePassword.isNotEmpty()),
                    onClick = {
                        showReauthentication = false
                        if (hasPasswordProvider) {
                            onDeleteWithPassword(deletePassword)
                            deletePassword = ""
                        } else if (hasGoogleProvider) {
                            onDeleteWithGoogle()
                        }
                    },
                ) { Text("Reauthenticate and delete") }
            },
            dismissButton = { TextButton(onClick = { showReauthentication = false; deletePassword = "" }) { Text("Cancel") } },
        )
    }
}

@Composable
internal fun NotificationPreferencesAccordion(
    preferences: Map<String, Boolean>,
    enabled: Boolean,
    onPreferenceChange: (String, Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "notificationPreferencesChevronRotation",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .testTag("notification-preferences-header")
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .semantics(mergeDescendants = true) {
                        stateDescription = if (expanded) "Expanded" else "Collapsed"
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Notification Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Manage your notification settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp).rotate(chevronRotation).testTag("notification-preferences-chevron"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(durationMillis = 220)) + fadeIn(animationSpec = tween(160)),
                exit = shrinkVertically(animationSpec = tween(durationMillis = 220)) + fadeOut(animationSpec = tween(120)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notification-preferences-content")
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Preferences and Android permission both control delivery. Notifications are best-effort.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NotificationCategory.entries.forEach { category ->
                        PreferenceSwitch(
                            title = category.displayLabel(),
                            checked = preferences[category.name] == true,
                            enabled = enabled,
                            testTag = "notification-${category.name.lowercase(Locale.ROOT)}",
                            onCheckedChange = { checked -> onPreferenceChange(category.name, checked) },
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestNotificationPermission,
                        modifier = Modifier.fillMaxWidth().testTag("notification-enable-android"),
                    ) {
                        Text("Enable Android notifications")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePhoto(state: AccountUiState) {
    val bitmap = state.profilePhoto
    Box(
        Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = "Profile photo", modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Default.AccountCircle, contentDescription = "Profile photo", modifier = Modifier.size(58.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun EmergencyContactRow(contact: EmergencyContact, onRemove: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(contact.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(listOfNotNull(contact.phoneNumber, contact.relationship).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = onRemove) { Text("Remove") }
    }
    HorizontalDivider()
}

@Composable
private fun PreferenceSwitch(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().testTag(testTag).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag("$testTag-toggle"),
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
private fun MessageCard(message: String, isError: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Text(
            message,
            Modifier.padding(14.dp),
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private fun NotificationCategory.displayLabel(): String = when (this) {
    NotificationCategory.CONVOY_INVITATION -> "Convoy invitations"
    NotificationCategory.LEADER_ANNOUNCEMENT -> "Trip announcements"
    NotificationCategory.MILESTONE -> "Milestones"
    NotificationCategory.PIT_STOP -> "Pit stop reminders"
    NotificationCategory.VEHICLE_SEPARATION -> "Vehicle separation"
    NotificationCategory.EMERGENCY -> "Safety updates"
    NotificationCategory.GROUP_COMMUNICATION -> "Group communication"
    NotificationCategory.VEHICLE_MAINTENANCE -> "Vehicle maintenance"
}

private fun AppThemeMode.label(): String = when (this) {
    AppThemeMode.SYSTEM -> "System"
    AppThemeMode.LIGHT -> "Light"
    AppThemeMode.DARK -> "Dark"
}

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
