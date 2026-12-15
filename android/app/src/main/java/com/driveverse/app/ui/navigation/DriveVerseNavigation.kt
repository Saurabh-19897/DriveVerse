package com.driveverse.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navOptions
import com.driveverse.app.AppViewModel
import com.driveverse.app.AccountViewModel
import com.driveverse.app.VehicleViewModel
import com.driveverse.app.VehicleM2ViewModel
import com.driveverse.app.VehicleMaintenanceViewModel
import com.driveverse.app.VehicleHistoryViewModel
import com.driveverse.app.core.domain.vehicle.HistoryKind
import com.driveverse.app.ui.screens.VehicleHistoryScreen
import com.driveverse.app.ui.screens.VehicleMaintenanceScreen
import com.driveverse.app.ui.screens.VehicleM2Screen
import com.driveverse.app.ui.components.BottomDestination
import com.driveverse.app.ui.components.DriveVerseScaffold
import com.driveverse.app.ui.components.DriveVerseTopAppBar
import com.driveverse.app.ui.screens.ConvoyScreen
import com.driveverse.app.ui.screens.AccountScreen
import com.driveverse.app.ui.screens.FeaturePlaceholderScreen
import com.driveverse.app.ui.screens.HomeDashboardScreen
import com.driveverse.app.ui.screens.OnboardingScreen
import com.driveverse.app.ui.screens.SplashScreen
import com.driveverse.app.ui.screens.TripsScreen
import com.driveverse.app.ui.screens.VehiclesScreen
import com.driveverse.app.ui.screens.VehicleDetailsScreen
import com.driveverse.app.ui.screens.VehicleFormScreen
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.launch
import com.driveverse.app.core.domain.vehicle.VehicleResult

sealed class DriveVerseDestination(val route: String) {
    data object Splash : DriveVerseDestination("splash")
    data object Onboarding : DriveVerseDestination("onboarding")
    data object Home : DriveVerseDestination("home")
    data object Vehicles : DriveVerseDestination("vehicles")
    data object Trips : DriveVerseDestination("trips")
    data object Convoy : DriveVerseDestination("convoy")
    data object Profile : DriveVerseDestination("profile")
    data object VehicleAdd : DriveVerseDestination("vehicles/add")
    data object VehicleDetails : DriveVerseDestination("vehicles/{vehicleId}") {
        const val ARG_VEHICLE_ID = "vehicleId"
        fun createRoute(vehicleId: String): String = "vehicles/${URLEncoder.encode(vehicleId, StandardCharsets.UTF_8.name())}"
    }
    data object VehicleEdit : DriveVerseDestination("vehicles/{vehicleId}/edit") {
        const val ARG_VEHICLE_ID = "vehicleId"
        fun createRoute(vehicleId: String): String = "vehicles/${URLEncoder.encode(vehicleId, StandardCharsets.UTF_8.name())}/edit"
    }
    data object VehicleManage : DriveVerseDestination("vehicles/{vehicleId}/manage/{section}?recordId={recordId}") {
        fun createRoute(id: String, section: String, recordId: String? = null): String {
            val base = "vehicles/${URLEncoder.encode(id, StandardCharsets.UTF_8.name())}/manage/$section"
            return if (recordId == null) base else "$base?recordId=${URLEncoder.encode(recordId, StandardCharsets.UTF_8.name())}"
        }
    }
    data object VehicleHistory : DriveVerseDestination("vehicles/{vehicleId}/history") {
        fun createRoute(id: String) = "vehicles/${URLEncoder.encode(id, StandardCharsets.UTF_8.name())}/history"
    }
    data object Module : DriveVerseDestination("module/{moduleId}") {
        const val ARG_MODULE_ID = "moduleId"
        fun createRoute(moduleId: String): String =
            "module/${URLEncoder.encode(moduleId, StandardCharsets.UTF_8.name())}"

        fun decode(moduleId: String): String = URLDecoder.decode(moduleId, StandardCharsets.UTF_8.name())
    }
}

private val mainDestinations = listOf(
    BottomDestination("home", "Home", Icons.Default.Home),
    BottomDestination("vehicles", "Vehicles", Icons.Default.DirectionsCar),
    BottomDestination("trips", "Trips", Icons.Default.Map),
    BottomDestination("convoy", "Convoy", Icons.Default.Groups),
    BottomDestination("profile", "Profile", Icons.Default.AccountCircle),
)

@Composable
fun DriveVerseApp(
    viewModel: AppViewModel,
    accountViewModel: AccountViewModel,
    vehicleViewModel: VehicleViewModel,
    vehicleM2ViewModel: VehicleM2ViewModel,
    vehicleMaintenanceViewModel: VehicleMaintenanceViewModel,
    vehicleHistoryViewModel: VehicleHistoryViewModel,
    modifier: Modifier = Modifier,
    initialNotificationRoute: String? = null,
    onNotificationRouteConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val onboardingComplete by viewModel.onboardingComplete.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = (currentRoute != null && currentRoute in mainDestinations.map { it.key }) || currentRoute == DriveVerseDestination.Module.route
    val showVehicleTopBar = currentRoute in setOf(
        DriveVerseDestination.VehicleAdd.route,
        DriveVerseDestination.VehicleDetails.route,
        DriveVerseDestination.VehicleEdit.route,
        DriveVerseDestination.VehicleManage.route,
        DriveVerseDestination.VehicleHistory.route,
    )
    val showTopBar = showBottomBar || showVehicleTopBar
    val vehicleState by vehicleViewModel.state.collectAsState()

    LaunchedEffect(onboardingComplete) {
        if (onboardingComplete != null && currentRoute == DriveVerseDestination.Splash.route) {
            navController.navigate(
                if (onboardingComplete == true) DriveVerseDestination.Home.route else DriveVerseDestination.Onboarding.route,
            ) {
                popUpTo(DriveVerseDestination.Splash.route) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(initialNotificationRoute, onboardingComplete) {
        val target = initialNotificationRoute
        if (target != null && onboardingComplete != null) {
            if (onboardingComplete == true && target in setOf("home", "vehicles", "trips")) {
                navController.navigateTopLevel(target)
            } else if (onboardingComplete == true && target.matches(Regex("vehicles/[0-9a-f-]{36}/manage/reminders"))) {
                navController.navigateTopLevel("vehicles")
                navController.navigate(target)
            }
            onNotificationRouteConsumed()
        }
    }

    DriveVerseScaffold(
        modifier = modifier,
        topBar = {
            if (showTopBar) {
                DriveVerseTopAppBar(
                    title = when (currentRoute) {
                        DriveVerseDestination.Home.route -> "DriveVerse"
                        DriveVerseDestination.Vehicles.route -> "Vehicles"
                        DriveVerseDestination.Trips.route -> "Trips"
                        DriveVerseDestination.Convoy.route -> "Convoy"
                        DriveVerseDestination.Profile.route -> "Profile"
                        DriveVerseDestination.VehicleAdd.route -> "Add vehicle"
                        DriveVerseDestination.VehicleDetails.route -> "Vehicle details"
                        DriveVerseDestination.VehicleEdit.route -> "Edit vehicle"
                        DriveVerseDestination.VehicleManage.route -> "Vehicle management"
                        DriveVerseDestination.VehicleHistory.route -> "History and statistics"
                        else -> "DriveVerse"
                    },
                    canNavigateBack = currentRoute == DriveVerseDestination.Module.route || showVehicleTopBar,
                    onBack = { navController.popBackStack() },
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                DriveVerseBottomNavigation(
                    destinations = mainDestinations,
                    selectedRoute = currentRoute,
                    onSelect = { destination -> navController.navigateTopLevel(destination) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DriveVerseDestination.Splash.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(DriveVerseDestination.Splash.route) { SplashScreen() }
            composable(DriveVerseDestination.Onboarding.route) {
                OnboardingScreen(onComplete = {
                    viewModel.completeOnboarding()
                    navController.navigate(DriveVerseDestination.Home.route) {
                        popUpTo(DriveVerseDestination.Onboarding.route) { inclusive = true }
                        launchSingleTop = true
                    }
                })
            }
            composable(DriveVerseDestination.Home.route) {
                HomeDashboardScreen(
                    onOpenModule = { navController.navigate(DriveVerseDestination.Module.createRoute(it)) },
                    vehicleState = vehicleState,
                    onOpenVehicles = { navController.navigateTopLevel(DriveVerseDestination.Vehicles.route) },
                    onOpenVehicle = { navController.navigate(DriveVerseDestination.VehicleDetails.createRoute(it)) },
                    onOpenProfile = { navController.navigateTopLevel(DriveVerseDestination.Profile.route) },
                )
            }
            composable(DriveVerseDestination.Vehicles.route) {
                VehiclesScreen(
                    state = vehicleState,
                    onAddVehicle = { navController.navigate(DriveVerseDestination.VehicleAdd.route) },
                    onOpenVehicle = { navController.navigate(DriveVerseDestination.VehicleDetails.createRoute(it)) },
                    onOpenProfile = { navController.navigateTopLevel(DriveVerseDestination.Profile.route) },
                    onRetry = vehicleViewModel::reload,
                )
            }
            composable(DriveVerseDestination.VehicleAdd.route) {
                val scope = rememberCoroutineScope()
                VehicleFormScreen(
                    editingVehicle = null,
                    editing = false,
                    loading = vehicleState.loading,
                    signedIn = vehicleState.signedIn,
                    busy = vehicleState.busy,
                    errorMessage = vehicleState.errorMessage,
                    fieldErrors = vehicleState.fieldErrors,
                    onSave = { draft -> scope.launch {
                        val result = vehicleViewModel.createVehicle(draft)
                        if (result is VehicleResult.Success) {
                            vehicleViewModel.selectVehicle(result.value.vehicleId)
                            navController.navigate(DriveVerseDestination.VehicleDetails.createRoute(result.value.vehicleId)) {
                                popUpTo(DriveVerseDestination.VehicleAdd.route) { inclusive = true }
                            }
                        }
                    } },
                    onCancel = { navController.popBackStack() },
                )
            }
            composable(
                route = DriveVerseDestination.VehicleDetails.route,
                arguments = listOf(navArgument(DriveVerseDestination.VehicleDetails.ARG_VEHICLE_ID) { type = NavType.StringType }),
            ) { entry ->
                val vehicleId = entry.arguments?.getString(DriveVerseDestination.VehicleDetails.ARG_VEHICLE_ID).orEmpty()
                LaunchedEffect(vehicleId) { vehicleViewModel.selectVehicle(vehicleId) }
                val scope = rememberCoroutineScope()
                VehicleDetailsScreen(
                    vehicle = vehicleState.vehicles.firstOrNull { it.vehicleId == vehicleId },
                    signedIn = vehicleState.signedIn,
                    loading = vehicleState.loading,
                    errorMessage = vehicleState.errorMessage,
                    busy = vehicleState.busy,
                    onEdit = { navController.navigate(DriveVerseDestination.VehicleEdit.createRoute(vehicleId)) },
                    onDelete = { scope.launch {
                        if (vehicleViewModel.deleteVehicle(vehicleId) is VehicleResult.Success) navController.popBackStack()
                    } },
                    onBack = { navController.popBackStack() },
                    onOpenDocuments = { navController.navigate(DriveVerseDestination.VehicleManage.createRoute(vehicleId, "documents")) },
                    onOpenFuel = { navController.navigate(DriveVerseDestination.VehicleManage.createRoute(vehicleId, "fuel")) },
                    onOpenOdometer = { navController.navigate(DriveVerseDestination.VehicleManage.createRoute(vehicleId, "odometer")) },
                    onOpenServices = { navController.navigate(DriveVerseDestination.VehicleManage.createRoute(vehicleId, "services")) },
                    onOpenReminders = { navController.navigate(DriveVerseDestination.VehicleManage.createRoute(vehicleId, "reminders")) },
                    onOpenExpenses = { navController.navigate(DriveVerseDestination.VehicleManage.createRoute(vehicleId, "expenses")) },
                    onOpenHistory = { navController.navigate(DriveVerseDestination.VehicleHistory.createRoute(vehicleId)) },
                )
            }
            composable(
                route = DriveVerseDestination.VehicleEdit.route,
                arguments = listOf(navArgument(DriveVerseDestination.VehicleEdit.ARG_VEHICLE_ID) { type = NavType.StringType }),
            ) { entry ->
                val vehicleId = entry.arguments?.getString(DriveVerseDestination.VehicleEdit.ARG_VEHICLE_ID).orEmpty()
                LaunchedEffect(vehicleId) { vehicleViewModel.selectVehicle(vehicleId) }
                val scope = rememberCoroutineScope()
                VehicleFormScreen(
                    editingVehicle = vehicleState.vehicles.firstOrNull { it.vehicleId == vehicleId },
                    editing = true,
                    loading = vehicleState.loading,
                    signedIn = vehicleState.signedIn,
                    busy = vehicleState.busy,
                    errorMessage = vehicleState.errorMessage,
                    fieldErrors = vehicleState.fieldErrors,
                    onSave = { draft -> scope.launch {
                        if (vehicleViewModel.updateVehicle(vehicleId, draft) is VehicleResult.Success) navController.popBackStack()
                    } },
                    onCancel = { navController.popBackStack() },
                )
            }
            composable(
                route = DriveVerseDestination.VehicleHistory.route,
                arguments = listOf(navArgument("vehicleId") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("vehicleId").orEmpty()
                VehicleHistoryScreen(id, vehicleHistoryViewModel) { kind, recordId ->
                    if (kind == HistoryKind.PROFILE) navController.navigate(DriveVerseDestination.VehicleDetails.createRoute(id))
                    else navController.navigate(DriveVerseDestination.VehicleManage.createRoute(id, kind.section, recordId))
                }
            }
            composable(
                route = DriveVerseDestination.VehicleManage.route,
                arguments = listOf(
                    navArgument("vehicleId") { type = NavType.StringType },
                    navArgument("section") { type = NavType.StringType },
                    navArgument("recordId") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { entry ->
                val id = entry.arguments?.getString("vehicleId").orEmpty()
                val section = entry.arguments?.getString("section").orEmpty()
                val record = entry.arguments?.getString("recordId")
                if (section in setOf("services", "reminders", "expenses")) {
                    VehicleMaintenanceScreen(id, section, vehicleMaintenanceViewModel, editVehicle = {
                        navController.navigate(DriveVerseDestination.VehicleEdit.createRoute(id))
                    }, recordId = record)
                } else VehicleM2Screen(id, section, vehicleM2ViewModel, record)
            }
            composable(DriveVerseDestination.Trips.route) { TripsScreen(onOpenModule = { navController.navigate(DriveVerseDestination.Module.createRoute(it)) }) }
            composable(DriveVerseDestination.Convoy.route) { ConvoyScreen(onOpenModule = { navController.navigate(DriveVerseDestination.Module.createRoute(it)) }) }
            composable(DriveVerseDestination.Profile.route) {
                AccountScreen(
                    viewModel = accountViewModel,
                    themeMode = viewModel.themeMode.collectAsState().value,
                    onThemeChange = viewModel::setThemeMode,
                    onOpenModule = { navController.navigate(DriveVerseDestination.Module.createRoute(it)) },
                )
            }
            composable(
                route = DriveVerseDestination.Module.route,
                arguments = listOf(navArgument(DriveVerseDestination.Module.ARG_MODULE_ID) { type = NavType.StringType }),
            ) { entry ->
                val moduleId = DriveVerseDestination.Module.decode(entry.arguments?.getString(DriveVerseDestination.Module.ARG_MODULE_ID).orEmpty())
                FeaturePlaceholderScreen(moduleId = moduleId)
            }
        }
    }
}

@Composable
private fun DriveVerseBottomNavigation(
    destinations: List<BottomDestination>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
      Row(Modifier.fillMaxWidth().navigationBarsPadding(), horizontalArrangement = Arrangement.SpaceEvenly) {
        destinations.forEach { item ->
            val selected = selectedRoute == item.key
            Column(
                modifier = Modifier.weight(1f).heightIn(min = 64.dp).testTag("nav-${item.key}")
                    .clickable(role = Role.Tab, onClick = { onSelect(item.key) })
                    .semantics { this.selected = selected },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(item.icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(item.label, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
      }
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route, navOptions {
        popUpTo(DriveVerseDestination.Home.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    })
}
