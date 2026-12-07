package com.driveverse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.driveverse.app.R
import com.driveverse.app.core.common.DriveVerseFormatters
import com.driveverse.app.core.datastore.AppThemeMode
import com.driveverse.app.ui.components.AchievementCard
import com.driveverse.app.ui.components.ConvoyMemberCard
import com.driveverse.app.ui.components.DashboardCard
import com.driveverse.app.ui.components.DriveVerseProgressIndicator
import com.driveverse.app.ui.components.EmptyState
import com.driveverse.app.ui.components.EmergencyActionButton
import com.driveverse.app.ui.components.ExpenseCard
import com.driveverse.app.ui.components.PrimaryButton
import com.driveverse.app.ui.components.PitStopCard
import com.driveverse.app.ui.components.PushToTalkButton
import com.driveverse.app.ui.components.SectionHeader
import com.driveverse.app.ui.components.SecondaryButton
import com.driveverse.app.ui.components.StatisticCard
import com.driveverse.app.ui.components.StatusBadge
import com.driveverse.app.ui.components.TripCard
import com.driveverse.app.ui.components.VehicleCard
import com.driveverse.app.ui.theme.DriveVerseColors
import java.util.Locale

private object PreviewContent {
    const val Label = "PREVIEW DATA"
    const val Vehicle = "2023 Toyota Urban Cruiser"
    const val Trip = "Weekend in the Western Ghats"
    const val Convoy = "Monsoon Miles · 4 members"
}

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(DriveVerseColors.DeepNavy, DriveVerseColors.MidnightBlue)),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_driveverse_mark),
                contentDescription = "DriveVerse road and navigation mark",
                modifier = Modifier.size(112.dp),
                tint = Color.Unspecified,
            )
            Text("DriveVerse", style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.brand_tagline), color = Color(0xFFD7E5FF), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(24.dp), color = Color(0xFF67DDF0), strokeWidth = 2.dp,
            )
        }
    }
}

private data class OnboardingPage(val title: String, val message: String, val symbol: String)

private val onboardingPages = listOf(
    OnboardingPage("Plan your journey.", "Bring the route, stops, vehicle details and trip notes together in one calm place.", "⌁"),
    OnboardingPage("Stay connected with your convoy.", "Keep your group organized with clear trip and member context when you need it.", "◎"),
    OnboardingPage("Manage your vehicle and travel safely.", "Keep maintenance reminders and safety information close at hand, with privacy in your control.", "↗"),
)

@Composable
fun OnboardingScreen(onComplete: () -> Unit, modifier: Modifier = Modifier) {
    var page by remember { mutableIntStateOf(0) }
    val current = onboardingPages[page]
    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onComplete) { Text("Skip") }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(200.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(DriveVerseColors.ElectricBlue, DriveVerseColors.Cyan))),
                contentAlignment = Alignment.Center,
            ) {
                Text(current.symbol, color = Color.White, style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Light)
            }
            Spacer(Modifier.height(36.dp))
            Text(current.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(current.message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            DriveVerseProgressIndicator((page + 1) / onboardingPages.size.toFloat())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${page + 1} of ${onboardingPages.size}", style = MaterialTheme.typography.labelLarge)
                PrimaryButton(
                    text = if (page == onboardingPages.lastIndex) "Get started" else "Continue",
                    onClick = { if (page == onboardingPages.lastIndex) onComplete() else page++ },
                )
            }
        }
    }
}

@Composable
fun HomeDashboardScreen(onOpenModule: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Good evening, Alex", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Your next great drive starts here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            StatusBadge(PreviewContent.Label, Modifier.padding(top = 8.dp))
        }
        Card(colors = CardDefaults.cardColors(containerColor = DriveVerseColors.MidnightBlue)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Explore, contentDescription = null, tint = Color(0xFF67DDF0), modifier = Modifier.size(30.dp))
                    Column {
                        Text("UP NEXT · PREVIEW", style = MaterialTheme.typography.labelMedium, color = Color(0xFF67DDF0), fontWeight = FontWeight.Bold)
                        Text(PreviewContent.Trip, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Text("Pune  →  Mahabaleshwar", color = Color(0xFFE6EEFC), style = MaterialTheme.typography.bodyLarge)
                Text("Saturday · 7:30 AM  ·  121 km planned", color = Color(0xFFB9C7DB))
                PrimaryButton("View trip preview", { onOpenModule("trips") })
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Your garage", actionLabel = "See all") { onOpenModule("vehicles") }
            VehicleCard(PreviewContent.Vehicle, "Service check in 18 days · preview record", leading = { Icon(Icons.Default.DirectionsCar, null, tint = MaterialTheme.colorScheme.primary) })
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Quick actions")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction("Trips", Icons.Default.Map, { onOpenModule("trips") }, Modifier.weight(1f))
                QuickAction("Convoy", Icons.Default.Groups, { onOpenModule("convoy") }, Modifier.weight(1f))
                QuickAction("Expenses", Icons.Default.Tune, { onOpenModule("expenses") }, Modifier.weight(1f))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Convoy overview", actionLabel = "Open") { onOpenModule("convoy") }
            ConvoyMemberCard(PreviewContent.Convoy, "Member overview · sample content only", leading = { Icon(Icons.Default.Groups, null, tint = MaterialTheme.colorScheme.primary) })
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Travel at a glance")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatisticCard("Trips planned", "06", Modifier.weight(1f))
                StatisticCard("Distance logged", DriveVerseFormatters.distance(1284.6, Locale.US), Modifier.weight(1f))
            }
            Text("Preview statistics · not connected to trip records", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("A little vehicle care")
            PitStopCard("Maintenance reminder", "Sample reminder · inspect tyre pressure before a long drive", leading = { Icon(Icons.Default.LocalGasStation, null, tint = MaterialTheme.colorScheme.tertiary) })
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Recent achievements", actionLabel = "Explore") { onOpenModule("achievements") }
            AchievementCard("First light", "A sample journey badge · preview only", leading = { Icon(Icons.Default.EmojiEvents, null, tint = DriveVerseColors.Amber) })
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EmergencyActionButton()
            Text("Visual preview only · does not contact anyone or send an emergency request.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun VehiclesScreen(onOpenModule: (String) -> Unit, modifier: Modifier = Modifier) {
    var showEmpty by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Your vehicles", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Keep the essentials for every ride together.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            StatusBadge(PreviewContent.Label)
        }
        PrimaryButton("Add a vehicle", { onOpenModule("vehicles/add") }, Modifier.fillMaxWidth())
        if (showEmpty) {
            EmptyState("No vehicles yet", "Your vehicle list will appear here after this foundation phase.", action = {
                SecondaryButton("Return to preview", { showEmpty = false })
            })
        } else {
            VehicleCard(PreviewContent.Vehicle, "SUV · Added for display preview · sample only", leading = { Icon(Icons.Default.DirectionsCar, null, tint = MaterialTheme.colorScheme.primary) })
            VehicleCard("2019 Royal Enfield Himalayan", "Motorcycle · Preview record", leading = { Icon(Icons.Default.DirectionsCar, null, tint = MaterialTheme.colorScheme.primary) })
        }
        SectionHeader("Maintenance reminders")
        DashboardCard("Tyre pressure check", "Before your next long drive · sample reminder", leading = { Icon(Icons.Default.Tune, null, tint = MaterialTheme.colorScheme.tertiary) })
        SecondaryButton(if (showEmpty) "Show preview vehicles" else "Preview empty state", { showEmpty = !showEmpty }, Modifier.fillMaxWidth())
        Text("Sample vehicles are not saved as real vehicle records.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun TripsScreen(onOpenModule: (String) -> Unit, modifier: Modifier = Modifier) {
    var selected by remember { mutableIntStateOf(0) }
    val tabs = listOf("Upcoming", "Active", "Completed")
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Trips", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("A little more room for the road ahead.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            StatusBadge(PreviewContent.Label)
        }
        PrimaryButton("Create a trip", { onOpenModule("trips/create") }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEachIndexed { index, label ->
                if (selected == index) {
                    Button(onClick = { selected = index }, modifier = Modifier.weight(1f)) { Text(label) }
                } else {
                    OutlinedButton(onClick = { selected = index }, modifier = Modifier.weight(1f)) { Text(label) }
                }
            }
        }
        when (selected) {
            0 -> TripCard(PreviewContent.Trip, "Saturday · Pune to Mahabaleshwar · preview trip", leading = { Icon(Icons.Default.Explore, null, tint = MaterialTheme.colorScheme.primary) })
            1 -> EmptyState("No active trips", "Active trip information will appear here when that future feature is implemented.")
            else -> TripCard("Coastal morning run", "Completed sample · Konkan coast · preview", leading = { Icon(Icons.Default.Map, null, tint = MaterialTheme.colorScheme.tertiary) })
        }
        Text("Trips are preview content; no trip data is created or synchronized.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ConvoyScreen(onOpenModule: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Convoy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Keep your group and the plan in view.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            StatusBadge(PreviewContent.Label)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton("Create convoy", { onOpenModule("convoy/create") }, Modifier.weight(1f))
            SecondaryButton("Join convoy", { onOpenModule("convoy/join") }, Modifier.weight(1f))
        }
        OutlinedButton(onClick = { onOpenModule("convoy/qr") }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Default.QrCodeScanner, null)
            Spacer(Modifier.width(8.dp))
            Text("QR code entry point")
        }
        DashboardCard(PreviewContent.Convoy, "Planned start Saturday · 7:30 AM · preview summary", leading = { Icon(Icons.Default.Groups, null, tint = MaterialTheme.colorScheme.primary) })
        SectionHeader("Members · preview")
        ConvoyMemberCard("Alex Morgan", "Trip organizer · sample member", leading = { Avatar("A") })
        ConvoyMemberCard("Samira Khan", "Ready to go · sample member", leading = { Avatar("S") })
        PushToTalkButton(Modifier.fillMaxWidth())
        Text("Convoy creation, invitations, QR joining, member state and voice are not active in Phase 02.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ProfileScreen(
    themeMode: AppThemeMode,
    onThemeChange: (AppThemeMode) -> Unit,
    onOpenModule: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Avatar("A", Modifier.size(62.dp))
            Column {
                Text("Alex Morgan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Profile preview · not signed in", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        StatusBadge(PreviewContent.Label)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatisticCard("Trips", "12", Modifier.weight(1f))
            StatisticCard("Distance", "2,460 km", Modifier.weight(1f))
        }
        SectionHeader("Appearance")
        Text("Theme preference is stored on this device.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
                if (themeMode == mode) {
                    Button(onClick = { onThemeChange(mode) }, modifier = Modifier.weight(1f).testTag("theme-${mode.name}").semantics { selected = true }) { Text(mode.label()) }
                } else {
                    OutlinedButton(onClick = { onThemeChange(mode) }, modifier = Modifier.weight(1f).testTag("theme-${mode.name}")) { Text(mode.label()) }
                }
            }
        }
        SectionHeader("Your DriveVerse")
        DashboardCard("Achievements", "Preview badges and travel stats", leading = { Icon(Icons.Default.EmojiEvents, null, tint = DriveVerseColors.Amber) })
        DashboardCard("Settings", "Preferences and app information", leading = { Icon(Icons.Default.Settings, null, tint = MaterialTheme.colorScheme.primary) })
        DashboardCard("Privacy preferences", "No account or location is active", leading = { Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.tertiary) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onOpenModule("achievements") }) { Text("Achievements") }
            TextButton(onClick = { onOpenModule("settings") }) { Text("Settings") }
            TextButton(onClick = { onOpenModule("privacy") }) { Text("Privacy") }
        }
        Text("No user profile, identity, or travel statistics are stored in this preview.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun FeaturePlaceholderScreen(moduleId: String, modifier: Modifier = Modifier) {
    val title = moduleId.split('/', '-', '_').filter(String::isNotBlank).joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        StatusBadge("FOUNDATION PREVIEW")
        Text(title.ifBlank { "Feature" }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("This destination is part of the approved DriveVerse module map.", style = MaterialTheme.typography.bodyLarge)
        EmptyState("Not implemented yet", "Business behavior for this module belongs to a later authorized phase. This screen does not connect to a cloud service or simulate a successful operation.")
        DashboardCard("Available now", "Navigation and visual foundation only", leading = { Icon(Icons.Default.Favorite, null, tint = MaterialTheme.colorScheme.primary) })
    }
}

@Composable
private fun QuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Avatar(initial: String, modifier: Modifier = Modifier) {
    Box(modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
        Text(initial, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
    }
}

private fun AppThemeMode.label(): String = when (this) {
    AppThemeMode.SYSTEM -> "System"
    AppThemeMode.LIGHT -> "Light"
    AppThemeMode.DARK -> "Dark"
}

@Preview(showBackground = true)
@Composable
private fun OnboardingPreview() { OnboardingScreen(onComplete = {}) }

@Preview(showBackground = true)
@Composable
private fun HomeDashboardPreview() { HomeDashboardScreen(onOpenModule = {}) }
