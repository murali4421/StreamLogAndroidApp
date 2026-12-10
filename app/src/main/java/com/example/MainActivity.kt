package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.parser.InstalledOttDetector
import com.example.service.ServicePermissionHelper
import com.example.ui.StreamLogViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.CaptureSetupScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MandatoryAccessGateScreen
import com.example.ui.theme.StreamLogTheme
import kotlinx.coroutines.launch

const val ROUTE_HISTORY = "history"
const val ROUTE_SETUP = "setup"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val destinations = listOf(
    NavDestinationItem(
        route = ROUTE_HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    ),
    NavDestinationItem(
        route = ROUTE_SETUP,
        labelRes = R.string.nav_setup,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_setup"
    )
)

class MainActivity : ComponentActivity() {

    private val viewModel: StreamLogViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            StreamLogTheme(darkTheme = uiState.isDarkTheme) {
                StreamLogApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemState(this)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamLogApp(viewModel: StreamLogViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HISTORY

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.DeletedWithUndo -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Removed \"${event.entry.title}\"",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreEntry(event.entry)
                    }
                }
            }
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val isUnlocked = uiState.isMandatoryAccessGranted

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier.testTag("toggle_theme_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle color theme"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (isUnlocked && !useRail) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            if (!isUnlocked) {
                MandatoryAccessGateScreen(
                    engineStatus = uiState.engineStatus,
                    onOpenNotificationSettings = {
                        ServicePermissionHelper.openNotificationListenerSettings(context)
                    },
                    onOpenAccessibilitySettings = {
                        ServicePermissionHelper.openAccessibilitySettings(context)
                    },
                    onRecheckPermissions = {
                        viewModel.refreshSystemState(context)
                    },
                    modifier = Modifier
                        .padding(innerPadding)
                        .widthIn(max = 720.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HISTORY,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 840.dp)
                    ) {
                        composable(ROUTE_HISTORY) {
                            HistoryScreen(
                                uiState = uiState,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onSelectPlatform = viewModel::setPlatformFilter,
                                onSelectTimeFilter = viewModel::setTimeFilter,
                                onToggleCompactMode = viewModel::toggleCompactMode,
                                onPreviousPage = viewModel::previousPage,
                                onNextPage = viewModel::nextPage,
                                onSelectPage = viewModel::goToPage,
                                onOpenVideo = { entry ->
                                    if (!InstalledOttDetector.openWatchedVideo(context, entry)) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("No link or app available to reopen \"${entry.title}\"")
                                        }
                                    }
                                },
                                onDeleteEntry = viewModel::deleteEntry,
                                onNavigateToSetup = { navigateTo(ROUTE_SETUP) }
                            )
                        }

                        composable(ROUTE_SETUP) {
                            CaptureSetupScreen(
                                engineStatus = uiState.engineStatus,
                                installedApps = uiState.installedOttApps,
                                totalEntriesCount = uiState.totalTitles,
                                onOpenNotificationSettings = {
                                    ServicePermissionHelper.openNotificationListenerSettings(context)
                                },
                                onOpenAccessibilitySettings = {
                                    ServicePermissionHelper.openAccessibilitySettings(context)
                                },
                                onLaunchOttApp = { platform ->
                                    if (!InstalledOttDetector.launchOttApp(context, platform)) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Could not launch ${platform.displayName}")
                                        }
                                    }
                                },
                                onRefreshStatus = { viewModel.refreshSystemState(context) },
                                onClearAllHistory = viewModel::clearAllHistory
                            )
                        }
                    }
                }
            }
        }
    }
}
