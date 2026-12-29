package com.sameer.deletedmessageviewer.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.sameer.deletedmessageviewer.ui.MainViewModel
import com.sameer.deletedmessageviewer.ui.screens.DashboardScreen
import com.sameer.deletedmessageviewer.ui.screens.MessageDetailScreen
import com.sameer.deletedmessageviewer.ui.screens.MessageHistoryScreen
import com.sameer.deletedmessageviewer.ui.screens.PermissionSetupScreen
import com.sameer.deletedmessageviewer.ui.screens.SettingsScreen
import com.sameer.deletedmessageviewer.ui.screens.SplashScreen

object AppRoutes {
    const val ROUTE_SPLASH = "splash"
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_HISTORY = "history"
    const val ROUTE_SETUP = "permission_setup"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_DETAIL = "message_detail"
    const val ARG_MESSAGE_ID = "messageId"
    const val ROUTE_DETAIL_PATTERN = "$ROUTE_DETAIL/{$ARG_MESSAGE_ID}"

    fun detailRoute(messageId: Long): String = "$ROUTE_DETAIL/$messageId"
}

private data class BottomTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomTab(
        route = AppRoutes.ROUTE_DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_dashboard"
    ),
    BottomTab(
        route = AppRoutes.ROUTE_HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_history"
    ),
    BottomTab(
        route = AppRoutes.ROUTE_SETUP,
        labelRes = R.string.nav_setup,
        selectedIcon = Icons.Rounded.Security,
        unselectedIcon = Icons.Outlined.Security,
        testTag = "nav_tab_setup"
    ),
    BottomTab(
        route = AppRoutes.ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
)

@Composable
fun DeletedMessageViewerAppContent(
    viewModel: MainViewModel,
    startDestination: String = AppRoutes.ROUTE_SPLASH
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    val systemStatus by viewModel.systemStatus.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val totalCount by viewModel.totalMessageCount.collectAsStateWithLifecycle()
    val latestMessage by viewModel.latestMessage.collectAsStateWithLifecycle()
    val filteredMessages by viewModel.filteredMessages.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-refresh Notification Listener permission status whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiMessage) {
        uiMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeUiMessage()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = if (currentRoute == AppRoutes.ROUTE_SPLASH) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.safeDrawing
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars,
                    modifier = Modifier.testTag("bottom_navigation_bar")
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppRoutes.ROUTE_SPLASH) {
                SplashScreen(
                    onFinished = {
                        navController.navigate(AppRoutes.ROUTE_DASHBOARD) {
                            popUpTo(AppRoutes.ROUTE_SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(AppRoutes.ROUTE_DASHBOARD) {
                DashboardScreen(
                    systemStatus = systemStatus,
                    preferences = preferences,
                    totalCount = totalCount,
                    latestMessage = latestMessage,
                    onOpenHistory = { navigateToTab(AppRoutes.ROUTE_HISTORY) },
                    onOpenSetup = { navigateToTab(AppRoutes.ROUTE_SETUP) },
                    onOpenSettings = { navigateToTab(AppRoutes.ROUTE_SETTINGS) },
                    onOpenMessageDetail = { id -> navController.navigate(AppRoutes.detailRoute(id)) }
                )
            }

            composable(AppRoutes.ROUTE_HISTORY) {
                MessageHistoryScreen(
                    messages = filteredMessages,
                    totalCount = totalCount,
                    filterState = historyFilter,
                    onQueryChange = viewModel::updateSearchQuery,
                    onFilterChange = viewModel::updatePackageFilter,
                    onOpenMessageDetail = { id -> navController.navigate(AppRoutes.detailRoute(id)) },
                    onDeleteMessage = viewModel::deleteMessage,
                    onClearAllHistory = viewModel::clearAllHistory
                )
            }

            composable(AppRoutes.ROUTE_SETUP) {
                PermissionSetupScreen(
                    systemStatus = systemStatus,
                    onRefreshStatus = viewModel::refreshSystemStatus
                )
            }

            composable(AppRoutes.ROUTE_SETTINGS) {
                SettingsScreen(
                    systemStatus = systemStatus,
                    preferences = preferences,
                    totalCount = totalCount,
                    onMonitoringToggle = viewModel::setMonitoringEnabled,
                    onWhatsappToggle = viewModel::setWhatsappEnabled,
                    onWhatsappBusinessToggle = viewModel::setWhatsappBusinessEnabled,
                    onThemeModeChange = viewModel::setThemeMode,
                    onClearAllHistory = viewModel::clearAllHistory
                )
            }

            composable(
                route = AppRoutes.ROUTE_DETAIL_PATTERN,
                arguments = listOf(navArgument(AppRoutes.ARG_MESSAGE_ID) { type = NavType.LongType })
            ) { entry ->
                val messageId = entry.arguments?.getLong(AppRoutes.ARG_MESSAGE_ID) ?: -1L
                val messageFlow = remember(messageId) { viewModel.observeMessageById(messageId) }
                val message by messageFlow.collectAsStateWithLifecycle()
                MessageDetailScreen(
                    message = message,
                    onBack = { navController.popBackStack() },
                    onDelete = viewModel::deleteMessage
                )
            }
        }
    }
}
