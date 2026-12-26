package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.auth.signOutRider
import com.example.data.DeliveryOrder
import com.example.data.OrderStatus
import com.example.data.RiderProfile
import com.example.ui.components.CancelOrderDialog
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.NewDeliveryDialog
import com.example.ui.components.OtpVerificationDialog
import com.example.ui.components.TipEditorDialog
import com.example.ui.state.RiderViewModel
import com.example.ui.state.UiState

enum class RiderTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    ORDERS("Orders", Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping),
    EARNINGS("Earnings", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun RiderShell(
    viewModel: RiderViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val deliveriesState by viewModel.deliveriesState.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val selectedOrderId by viewModel.selectedOrderId.collectAsStateWithLifecycle()
    val ordersFilter by viewModel.ordersFilter.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(RiderTab.HOME) }
    var showNewDeliveryDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var otpDialogOrder by remember { mutableStateOf<DeliveryOrder?>(null) }
    var cancelDialogOrder by remember { mutableStateOf<DeliveryOrder?>(null) }
    var tipDialogOrder by remember { mutableStateOf<DeliveryOrder?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val profile: RiderProfile? = (profileState as? UiState.Success)?.data
    val deliveries: List<DeliveryOrder> = (deliveriesState as? UiState.Success)?.data ?: emptyList()
    val selectedOrder = deliveries.firstOrNull { it.id == selectedOrderId }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (selectedOrder == null && (currentTab == RiderTab.HOME || currentTab == RiderTab.ORDERS)) {
                    ExtendedFloatingActionButton(
                        onClick = { showNewDeliveryDialog = true },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = "Add new delivery job") },
                        text = { Text("New Job") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_new_delivery")
                    )
                }
            },
            bottomBar = {
                if (!useRail && selectedOrder == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        RiderTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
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
                if (useRail && selectedOrder == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        RiderTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)

                    when {
                        profileState is UiState.Loading || deliveriesState is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }

                        profileState is UiState.Error -> {
                            ErrorBannerState(
                                message = (profileState as UiState.Error).message,
                                modifier = Modifier.padding(24.dp)
                            )
                        }

                        deliveriesState is UiState.Error -> {
                            ErrorBannerState(
                                message = (deliveriesState as UiState.Error).message,
                                modifier = Modifier.padding(24.dp)
                            )
                        }

                        selectedOrder != null && profile != null -> {
                            OrderDetailScreen(
                                order = selectedOrder,
                                currencySymbol = profile.currencySymbol,
                                isOnline = profile.online,
                                isMutating = isMutating,
                                onBack = { viewModel.selectOrder(null) },
                                onAdvanceOrder = { ord, next -> viewModel.advanceOrder(ord, next) },
                                onRequestOtp = { otpDialogOrder = it },
                                onRequestCancel = { cancelDialogOrder = it },
                                onRequestTipEdit = { tipDialogOrder = it },
                                onDelete = { ord -> viewModel.deleteOrder(ord) },
                                modifier = contentModifier
                            )
                        }

                        profile != null -> {
                            Crossfade(targetState = currentTab, label = "tabCrossfade") { tab ->
                                when (tab) {
                                    RiderTab.HOME -> HomeScreen(
                                        profile = profile,
                                        deliveries = deliveries,
                                        isMutating = isMutating,
                                        onToggleOnline = { viewModel.toggleOnline(profile.online) },
                                        onAcceptOrder = { ord -> viewModel.advanceOrder(ord, OrderStatus.ASSIGNED) },
                                        onAdvanceOrder = { ord, next -> viewModel.advanceOrder(ord, next) },
                                        onRequestOtp = { otpDialogOrder = it },
                                        onRequestCancel = { cancelDialogOrder = it },
                                        onOpenOrderDetail = { viewModel.selectOrder(it.id) },
                                        onRequestSampleDispatch = { viewModel.requestSampleDispatch() },
                                        onOpenNewDelivery = { showNewDeliveryDialog = true },
                                        modifier = contentModifier
                                    )
                                    RiderTab.ORDERS -> OrdersScreen(
                                        deliveries = deliveries,
                                        filter = ordersFilter,
                                        currencySymbol = profile.currencySymbol,
                                        onFilterChange = { viewModel.setOrdersFilter(it) },
                                        onOrderClick = { viewModel.selectOrder(it.id) },
                                        modifier = contentModifier
                                    )
                                    RiderTab.EARNINGS -> EarningsScreen(
                                        profile = profile,
                                        deliveries = deliveries,
                                        modifier = contentModifier
                                    )
                                    RiderTab.PROFILE -> ProfileScreen(
                                        profile = profile,
                                        isMutating = isMutating,
                                        onToggleOnline = { viewModel.toggleOnline(profile.online) },
                                        onEditProfile = { showEditProfileDialog = true },
                                        onSignOut = {
                                            signOutRider(credentialManager = credentialManager, scope = scope)
                                        },
                                        modifier = contentModifier
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showNewDeliveryDialog && profile != null) {
        NewDeliveryDialog(
            currencySymbol = profile.currencySymbol,
            onDismiss = { showNewDeliveryDialog = false },
            onSubmit = { input, startActive ->
                viewModel.createNewDelivery(input, startActive = startActive) {
                    showNewDeliveryDialog = false
                }
            }
        )
    }

    if (showEditProfileDialog && profile != null) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, phone, vehicle, number, zone, currency, target ->
                viewModel.saveProfile(
                    displayName = name,
                    phone = phone,
                    vehicleType = vehicle,
                    vehicleNumber = number,
                    zone = zone,
                    currencySymbol = currency,
                    dailyTarget = target
                ) {
                    showEditProfileDialog = false
                }
            }
        )
    }

    otpDialogOrder?.let { order ->
        OtpVerificationDialog(
            order = order,
            onDismiss = { otpDialogOrder = null },
            onVerified = {
                viewModel.advanceOrder(order, OrderStatus.DELIVERED)
                otpDialogOrder = null
            }
        )
    }

    cancelDialogOrder?.let { order ->
        CancelOrderDialog(
            order = order,
            onDismiss = { cancelDialogOrder = null },
            onConfirmCancel = { reason ->
                viewModel.advanceOrder(order, OrderStatus.CANCELLED, cancelReason = reason)
                cancelDialogOrder = null
            }
        )
    }

    tipDialogOrder?.let { order ->
        TipEditorDialog(
            order = order,
            currencySymbol = profile?.currencySymbol ?: "₹",
            onDismiss = { tipDialogOrder = null },
            onSaveTip = { tip ->
                viewModel.updateTip(order, tip) {
                    tipDialogOrder = null
                }
            }
        )
    }
}

@Composable
private fun ErrorBannerState(message: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(20.dp)
        )
    }
}
