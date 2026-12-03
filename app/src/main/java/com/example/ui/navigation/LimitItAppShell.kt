package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.PinSetupDialog
import com.example.ui.components.PinVerifyDialog
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.viewmodel.LimitItViewModel

object LimitItRoutes {
    const val HOME = "home"
    const val APPS = "apps"
    const val SCHEDULE = "schedule"
    const val STATS = "stats"
    const val ONBOARDING = "onboarding"
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val NAV_ITEMS =
    listOf(
        BottomNavItem(
            route = LimitItRoutes.HOME,
            label = "Home",
            selectedIcon = Icons.Rounded.Home,
            unselectedIcon = Icons.Outlined.Home,
        ),
        BottomNavItem(
            route = LimitItRoutes.APPS,
            label = "Apps",
            selectedIcon = Icons.Rounded.Apps,
            unselectedIcon = Icons.Outlined.Apps,
        ),
        BottomNavItem(
            route = LimitItRoutes.SCHEDULE,
            label = "Schedule",
            selectedIcon = Icons.Rounded.Schedule,
            unselectedIcon = Icons.Outlined.Schedule,
        ),
        BottomNavItem(
            route = LimitItRoutes.STATS,
            label = "Stats",
            selectedIcon = Icons.Rounded.BarChart,
            unselectedIcon = Icons.Outlined.BarChart,
        ),
    )

@Composable
fun LimitItAppShell(viewModel: LimitItViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showNavChrome = currentRoute != LimitItRoutes.ONBOARDING

    // Refresh UsageStats and permission state whenever user returns to LimitIt
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshStatsAndPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val startDest =
        if (!uiState.preferences.onboardingDismissed && !uiState.permissionStatus.allCoreGranted) {
            LimitItRoutes.ONBOARDING
        } else {
            LimitItRoutes.HOME
        }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showNavChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected =
                                navBackStackEntry?.destination?.hierarchy?.any {
                                    it.route == item.route
                                } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector =
                                            if (selected) item.selectedIcon
                                            else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                                colors =
                                    NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor =
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor =
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                modifier = Modifier.testTag("nav_${item.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier =
                    Modifier.fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                if (showNavChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected =
                                navBackStackEntry?.destination?.hierarchy?.any {
                                    it.route == item.route
                                } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector =
                                            if (selected) item.selectedIcon
                                            else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                                colors =
                                    NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                modifier = Modifier.testTag("rail_${item.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = startDest,
                    ) {
                        composable(LimitItRoutes.HOME) {
                            HomeScreen(
                                uiState = uiState,
                                onSelectFocusPreset = viewModel::selectFocusPreset,
                                onStartFocusMode = viewModel::startFocusMode,
                                onToggleBlocking = viewModel::toggleMasterBlocking,
                                onToggleStrictMode = viewModel::requestStrictModeToggle,
                                onChangePinClick = viewModel::openChangePinDialog,
                                onOpenPermissionsClick = {
                                    navController.navigate(LimitItRoutes.ONBOARDING)
                                },
                                onNavigateToApps = { navigateToTab(LimitItRoutes.APPS) },
                            )
                        }

                        composable(LimitItRoutes.APPS) {
                            AppsScreen(
                                uiState = uiState,
                                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                                onFilterChanged = viewModel::onAppFilterChanged,
                                onToggleAppLimited = viewModel::toggleAppLimited,
                                onUpdateAppLimit = viewModel::updateAppLimit,
                            )
                        }

                        composable(LimitItRoutes.SCHEDULE) {
                            ScheduleScreen(
                                uiState = uiState,
                                onSaveSchedule = viewModel::saveSchedule,
                                onToggleSchedule = viewModel::toggleSchedule,
                                onDeleteSchedule = viewModel::deleteSchedule,
                            )
                        }

                        composable(LimitItRoutes.STATS) {
                            StatsScreen(
                                uiState = uiState,
                                onRefreshStats = viewModel::refreshStatsAndPermissions,
                                onOpenPermissions = {
                                    navController.navigate(LimitItRoutes.ONBOARDING)
                                },
                            )
                        }

                        composable(LimitItRoutes.ONBOARDING) {
                            OnboardingScreen(
                                permissionStatus = uiState.permissionStatus,
                                onRefreshPermissions = viewModel::refreshStatsAndPermissions,
                                onContinue = {
                                    viewModel.dismissOnboarding()
                                    navController.navigate(LimitItRoutes.HOME) {
                                        popUpTo(LimitItRoutes.ONBOARDING) { inclusive = true }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showPinSetupDialog) {
        PinSetupDialog(
            onDismiss = viewModel::dismissPinSetupDialog,
            onSavePin = viewModel::saveStrictModePin,
        )
    }

    if (uiState.pendingProtectedAction != null) {
        PinVerifyDialog(
            errorText = uiState.pinError,
            onDismiss = viewModel::dismissPinVerification,
            onSubmitPin = viewModel::submitPinVerification,
        )
    }
}
