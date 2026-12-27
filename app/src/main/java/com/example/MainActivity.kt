package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AdminAuthStatus
import com.example.data.AdminConstants
import com.example.data.ZaraAdminRepository
import com.example.ui.auth.AdminAuthScreen
import com.example.ui.auth.UnauthorizedAdminScreen
import com.example.ui.auth.performSignOut
import com.example.ui.components.ZaraLoadingState
import com.example.ui.screens.ActivityHistoryScreen
import com.example.ui.screens.AdManagementScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.SpecialKeyMakerScreen
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NavyCanvas
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ZaraMasterAdminTheme
import com.example.ui.viewmodel.ZaraAdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.FirebaseDatabase

private sealed class AdminDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Command : AdminDestination("command", "Command", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard)
    data object Keys : AdminDestination("keys", "Keys", Icons.Rounded.VpnKey, Icons.Outlined.VpnKey)
    data object Devices : AdminDestination("devices", "Devices", Icons.Rounded.Devices, Icons.Outlined.Devices)
    data object Ads : AdminDestination("ads", "Ads", Icons.Rounded.Campaign, Icons.Outlined.Campaign)
    data object Payments : AdminDestination("payments", "Payments", Icons.Rounded.Payments, Icons.Outlined.Payments)

    companion object {
        val items = listOf(Command, Keys, Devices, Ads, Payments)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZaraMasterAdminTheme {
                ZaraAdminRoot()
            }
        }
    }
}

@Composable
private fun ZaraAdminRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AdminAuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedAdminHost(
                currentUserId = user.uid,
                currentUserEmail = user.email.orEmpty(),
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedAdminHost(
    currentUserId: String,
    currentUserEmail: String,
    onSignedOut: () -> Unit
) {
    val viewModel: ZaraAdminViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val rtdb = FirebaseDatabase.getInstance(AdminConstants.RTDB_URL)
                ZaraAdminViewModel(
                    repository = ZaraAdminRepository(rtdb),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    val authStatus by viewModel.authStatus.collectAsStateWithLifecycle()

    when (val status = authStatus) {
        is AdminAuthStatus.Checking -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NavyVoid),
                contentAlignment = Alignment.Center
            ) {
                ZaraLoadingState("Verifying administrator privileges…")
            }
        }
        is AdminAuthStatus.Unauthorized -> {
            UnauthorizedAdminScreen(
                email = status.email,
                uid = status.uid,
                reason = status.reason,
                onSignedOut = onSignedOut
            )
        }
        is AdminAuthStatus.Authorized -> {
            ZaraAdminConsole(viewModel = viewModel, onSignedOut = onSignedOut)
        }
    }
}

@Composable
private fun ZaraAdminConsole(
    viewModel: ZaraAdminViewModel,
    onSignedOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AdminDestination.Command.route

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val adminConfigState by viewModel.adminConfigState.collectAsStateWithLifecycle()
    val devicesState by viewModel.devicesState.collectAsStateWithLifecycle()
    val pendingPaymentsState by viewModel.pendingPaymentsState.collectAsStateWithLifecycle()
    val dashboardSummary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val selectedDeviceKey by viewModel.selectedDeviceKey.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(NavyVoid)) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = NavyVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NavySurfaceElevated,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = NavyCanvas,
                        tonalElevation = 0.dp
                    ) {
                        AdminDestination.items.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricBlueBright,
                                    selectedTextColor = ElectricBlueBright,
                                    indicatorColor = ElectricBlueContainer,
                                    unselectedIconColor = InkSecondary,
                                    unselectedTextColor = InkSecondary
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = NavyCanvas,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        AdminDestination.items.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricBlueBright,
                                    selectedTextColor = ElectricBlueBright,
                                    indicatorColor = ElectricBlueContainer,
                                    unselectedIconColor = InkSecondary,
                                    unselectedTextColor = InkSecondary
                                ),
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AdminDestination.Command.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AdminDestination.Command.route) {
                        DashboardScreen(
                            adminConfigState = adminConfigState,
                            devicesState = devicesState,
                            pendingPaymentsState = pendingPaymentsState,
                            summary = dashboardSummary,
                            onViewConfigTab = { navigateTo(AdminDestination.Ads.route) },
                            onViewPaymentsTab = { navigateTo(AdminDestination.Payments.route) }
                        )
                    }
                    composable(AdminDestination.Keys.route) {
                        SpecialKeyMakerScreen()
                    }
                    composable(AdminDestination.Devices.route) {
                        DevicesScreen(
                            devicesState = devicesState,
                            selectedDeviceKey = selectedDeviceKey,
                            onSelectDevice = viewModel::selectDevice
                        )
                    }
                    composable(AdminDestination.Ads.route) {
                        AdManagementScreen(
                            adminConfigState = adminConfigState
                        )
                    }
                    composable(AdminDestination.Payments.route) {
                        ActivityHistoryScreen(
                            pendingPaymentsState = pendingPaymentsState,
                            adminEmail = viewModel.currentUserEmail,
                            adminUid = viewModel.currentUserId,
                            onSignOut = {
                                performSignOut(credentialManager, scope, onSignedOut)
                            }
                        )
                    }
                }
            }
        }
    }
}
