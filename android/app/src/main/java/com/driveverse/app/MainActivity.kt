package com.driveverse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import com.driveverse.app.ui.navigation.DriveVerseApp
import com.driveverse.app.ui.theme.DriveVerseTheme
import dagger.hilt.android.AndroidEntryPoint
import com.driveverse.app.core.integration.notifications.DriveVerseMessagingService
import com.driveverse.app.core.integration.notifications.NotificationDestination

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @javax.inject.Inject lateinit var vehicleReminders: com.driveverse.app.core.integration.notifications.VehicleReminderCoordinator
    private val viewModel: AppViewModel by viewModels()
    private val accountViewModel: AccountViewModel by viewModels()
    private val vehicleViewModel: VehicleViewModel by viewModels()
    private val vehicleM2ViewModel: VehicleM2ViewModel by viewModels()
    private val vehicleMaintenanceViewModel: VehicleMaintenanceViewModel by viewModels()
    private val vehicleHistoryViewModel: VehicleHistoryViewModel by viewModels()
    private var notificationRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        notificationRoute = routeFromIntent(intent)
        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            DriveVerseTheme(themeMode = themeMode) {
                DriveVerseApp(
                    viewModel = viewModel,
                    accountViewModel = accountViewModel,
                    vehicleViewModel = vehicleViewModel,
                    vehicleM2ViewModel = vehicleM2ViewModel,
                    vehicleMaintenanceViewModel = vehicleMaintenanceViewModel,
                    vehicleHistoryViewModel = vehicleHistoryViewModel,
                    initialNotificationRoute = notificationRoute,
                    onNotificationRouteConsumed = { notificationRoute = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        notificationRoute = routeFromIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        vehicleReminders.requestRefresh()
    }

    private fun routeFromIntent(intent: android.content.Intent?): String? = when (
        intent?.getStringExtra(DriveVerseMessagingService.EXTRA_DESTINATION)
    ) {
        NotificationDestination.HOME.name -> "home"
        NotificationDestination.TRIPS.name -> "trips"
        NotificationDestination.VEHICLES.name -> intent.getStringExtra("vehicle_reminder_id")
            ?.takeIf { runCatching { java.util.UUID.fromString(it).toString() == it }.getOrDefault(false) }
            ?.let { com.driveverse.app.ui.navigation.DriveVerseDestination.VehicleManage.createRoute(it, "reminders") } ?: "vehicles"
        else -> null
    }
}
