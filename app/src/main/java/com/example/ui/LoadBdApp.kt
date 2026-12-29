package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AppLanguage
import com.example.data.LoadBdRepository
import com.example.data.ServiceCategory
import com.example.data.UiState
import com.example.data.VehicleType
import com.example.data.attemptAutoSignIn
import com.example.data.signOutUser
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateBookingSheet
import com.example.ui.screens.DriversScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.TripsScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestination(
    val tab: LoadBdTab,
    val labelEn: String,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val BaseDestinations = listOf(
    NavDestination(LoadBdTab.HOME, "Book", "বুকিং", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(LoadBdTab.TRIPS, "Trips", "ট্রিপ", Icons.Filled.Route, Icons.Outlined.Route, "nav_trips"),
    NavDestination(LoadBdTab.DRIVERS, "Providers", "চালক/হোস্ট", Icons.Filled.LocalShipping, Icons.Outlined.LocalShipping, "nav_drivers"),
    NavDestination(LoadBdTab.LEDGER, "Ledger", "লেনদেন", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_ledger"),
)

private val AdminDestination = NavDestination(
    LoadBdTab.ADMIN,
    "Admin",
    "অ্যাডমিন",
    Icons.Filled.AdminPanelSettings,
    Icons.Outlined.AdminPanelSettings,
    "nav_admin",
)

@Composable
fun LoadBdApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            val viewModel: LoadBdViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        LoadBdViewModel(
                            repository = LoadBdRepository(db),
                            currentUserId = user.uid,
                            authDisplayName = user.displayName.orEmpty(),
                            authEmail = user.email.orEmpty(),
                            authEmailVerified = user.isEmailVerified,
                        )
                    }
                },
            )
            LoadBdMainShell(
                viewModel = viewModel,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onComplete = { currentUser = null },
                    )
                },
            )
        }
    }
}

@Composable
private fun LoadBdMainShell(
    viewModel: LoadBdViewModel,
    onSignOut: () -> Unit,
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val isBn = language == AppLanguage.BN
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedHub by viewModel.selectedHub.collectAsStateWithLifecycle()
    val selectedServiceCategory by viewModel.selectedServiceCategory.collectAsStateWithLifecycle()
    val selectedVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessageBn by viewModel.actionMessageBn.collectAsStateWithLifecycle()

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val locationsState by viewModel.locationsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val availableDriversState by viewModel.availableDriversState.collectAsStateWithLifecycle()
    val myDriverListingState by viewModel.myDriverListingState.collectAsStateWithLifecycle()
    val customerBookingsState by viewModel.customerBookingsState.collectAsStateWithLifecycle()
    val openBookingsState by viewModel.openBookingsState.collectAsStateWithLifecycle()
    val driverAssignedBookingsState by viewModel.driverAssignedBookingsState.collectAsStateWithLifecycle()
    val customerOffersState by viewModel.customerOffersState.collectAsStateWithLifecycle()
    val driverOffersState by viewModel.driverOffersState.collectAsStateWithLifecycle()
    val customerTransactionsState by viewModel.customerTransactionsState.collectAsStateWithLifecycle()
    val driverTransactionsState by viewModel.driverTransactionsState.collectAsStateWithLifecycle()
    val adminBookingsState by viewModel.adminBookingsState.collectAsStateWithLifecycle()
    val adminDriversState by viewModel.adminDriversState.collectAsStateWithLifecycle()
    val adminTransactionsState by viewModel.adminTransactionsState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val myDriverListing = (myDriverListingState as? UiState.Success)?.data
    val dynamicLocations = (locationsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    val destinations = remember(isAdmin) {
        if (isAdmin) BaseDestinations + AdminDestination else BaseDestinations
    }

    var showBookSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var bookSheetCategory by remember { mutableStateOf(ServiceCategory.VEHICLE) }
    var bookSheetVehicle by remember { mutableStateOf(VehicleType.PICKUP) }
    var bookSheetHub by remember { mutableStateOf("Dhaka") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessageBn) {
        val msg = actionMessageBn ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    if (selectedTab != LoadBdTab.HOME) {
        BackHandler { viewModel.selectTab(LoadBdTab.HOME) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        destinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            val label = if (isBn) dest.labelBn else dest.labelEn
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        destinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            val label = if (isBn) dest.labelBn else dest.labelEn
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        LoadBdTab.HOME -> HomeScreen(
                            language = language,
                            profile = profile,
                            authDisplayName = viewModel.authDisplayName,
                            selectedHub = selectedHub,
                            selectedServiceCategory = selectedServiceCategory,
                            selectedVehicle = selectedVehicle,
                            unreadNotificationCount = unreadCount,
                            availableDriversState = availableDriversState,
                            customerBookingsState = customerBookingsState,
                            openBookingsState = openBookingsState,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onOpenNotifications = { showNotificationsSheet = true },
                            onSelectServiceCategory = viewModel::selectServiceCategory,
                            onSelectHub = viewModel::selectHub,
                            onSelectVehicle = viewModel::selectVehicle,
                            onSwitchRole = { role -> viewModel.switchRoleQuickly(role, profile) },
                            onOpenBookSheet = { category, vehicle, hub ->
                                bookSheetCategory = category
                                bookSheetVehicle = vehicle
                                bookSheetHub = hub
                                showBookSheet = true
                            },
                            onOpenTripsTab = { viewModel.selectTab(LoadBdTab.TRIPS) },
                            onOpenDriversTab = { viewModel.selectTab(LoadBdTab.DRIVERS) },
                        )

                        LoadBdTab.TRIPS -> TripsScreen(
                            language = language,
                            currentUserId = viewModel.currentUserId,
                            profile = profile,
                            authDisplayName = viewModel.authDisplayName,
                            myDriverListing = myDriverListing,
                            customerBookingsState = customerBookingsState,
                            openBookingsState = openBookingsState,
                            driverAssignedBookingsState = driverAssignedBookingsState,
                            customerOffersState = customerOffersState,
                            driverOffersState = driverOffersState,
                            isBusy = isBusy,
                            onOpenBookSheet = {
                                bookSheetCategory = selectedServiceCategory
                                bookSheetVehicle = selectedVehicle
                                bookSheetHub = selectedHub
                                showBookSheet = true
                            },
                            onSubmitOffer = viewModel::submitOffer,
                            onAcceptOffer = viewModel::acceptOffer,
                            onRejectOffer = viewModel::rejectOffer,
                            onWithdrawOffer = viewModel::withdrawOffer,
                            onAdvanceBookingStatus = viewModel::advanceBookingStatus,
                            onRecordPayment = viewModel::recordPaymentEntry,
                            onDeleteOpenBooking = viewModel::deleteOpenBooking,
                        )

                        LoadBdTab.DRIVERS -> DriversScreen(
                            language = language,
                            profile = profile,
                            authDisplayName = viewModel.authDisplayName,
                            dynamicLocations = dynamicLocations,
                            availableDriversState = availableDriversState,
                            myDriverListingState = myDriverListingState,
                            isBusy = isBusy,
                            onSaveDriverListing = viewModel::saveDriverListing,
                            onToggleAvailability = viewModel::toggleDriverAvailability,
                            onBookService = { category, vehicle, hub ->
                                bookSheetCategory = category
                                bookSheetVehicle = vehicle
                                bookSheetHub = hub
                                showBookSheet = true
                            },
                        )

                        LoadBdTab.LEDGER -> LedgerScreen(
                            language = language,
                            currentUserId = viewModel.currentUserId,
                            profile = profile,
                            authDisplayName = viewModel.authDisplayName,
                            authEmail = viewModel.authEmail,
                            dynamicLocations = dynamicLocations,
                            customerTransactionsState = customerTransactionsState,
                            driverTransactionsState = driverTransactionsState,
                            isBusy = isBusy,
                            onSaveProfile = viewModel::saveProfile,
                            onSettleTransaction = viewModel::settleTransaction,
                            onSignOut = onSignOut,
                        )

                        LoadBdTab.ADMIN -> AdminScreen(
                            language = language,
                            bookingsState = adminBookingsState,
                            driversState = adminDriversState,
                            transactionsState = adminTransactionsState,
                            locationsState = locationsState,
                            isBusy = isBusy,
                            onVerifyTransaction = viewModel::verifyTransactionAsAdmin,
                            onAddLocation = viewModel::addDynamicLocation,
                            onDeleteLocation = viewModel::deleteDynamicLocation,
                            onSeedGeography = viewModel::seedBangladeshGeography,
                        )
                    }
                }
            }
        }
    }

    if (showBookSheet) {
        val customerName = profile?.displayName?.ifBlank { viewModel.authDisplayName }
            ?: viewModel.authDisplayName.ifBlank { "Bahon Customer" }
        CreateBookingSheet(
            language = language,
            initialServiceCategory = bookSheetCategory,
            initialVehicle = bookSheetVehicle,
            initialPickupHub = bookSheetHub,
            dynamicLocations = dynamicLocations,
            isBusy = isBusy,
            onDismiss = { showBookSheet = false },
            onSubmit = { input ->
                viewModel.createBooking(input = input, customerName = customerName) { ok ->
                    if (ok) showBookSheet = false
                }
            },
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            language = language,
            notifications = notifications,
            onDismiss = { showNotificationsSheet = false },
            onMarkRead = viewModel::markNotificationRead,
            onOpenTrips = { viewModel.selectTab(LoadBdTab.TRIPS) },
        )
    }
}
