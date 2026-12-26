package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeliveryOrder
import com.example.data.OrderStatus
import com.example.data.PaymentMode
import com.example.data.RiderFormatters
import com.example.data.RiderProfile
import com.example.ui.components.BundledAsyncImage
import com.example.ui.components.EmptyOrdersState
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.RouteMapPreviewCard
import com.example.ui.components.launchMapsNavigation
import com.example.ui.components.launchPhoneDialer
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    profile: RiderProfile,
    deliveries: List<DeliveryOrder>,
    isMutating: Boolean,
    onToggleOnline: () -> Unit,
    onAcceptOrder: (DeliveryOrder) -> Unit,
    onAdvanceOrder: (DeliveryOrder, OrderStatus) -> Unit,
    onRequestOtp: (DeliveryOrder) -> Unit,
    onRequestCancel: (DeliveryOrder) -> Unit,
    onOpenOrderDetail: (DeliveryOrder) -> Unit,
    onRequestSampleDispatch: () -> Unit,
    onOpenNewDelivery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(profile.online) {
        while (profile.online) {
            nowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val todayKey = RiderFormatters.todayDayKey()
    val todayDelivered = remember(deliveries, todayKey) {
        deliveries.filter { it.parsedStatus == OrderStatus.DELIVERED && it.completedDayKey == todayKey }
    }
    val todayEarnings = todayDelivered.sumOf { it.totalPayout }
    val todayDistance = todayDelivered.sumOf { it.distanceKm }
    val activeOrder = remember(deliveries) {
        deliveries.firstOrNull { it.parsedStatus.isActive }
    }
    val availableOrders = remember(deliveries) {
        deliveries.filter { it.parsedStatus == OrderStatus.AVAILABLE }
    }
    val targetProgress = (todayEarnings / profile.dailyTarget.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
    val currency = profile.currencySymbol

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Rider header + Online toggle pill
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    BundledAsyncImage(
                        resId = R.drawable.img_rider_avatar,
                        contentDescription = "Rider profile avatar",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Hello, ${profile.displayName.substringBefore(' ')}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile.zone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val pillColor by animateColorAsState(
                    targetValue = if (profile.online) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                    label = "shiftPill"
                )
                val pillTextColor by animateColorAsState(
                    targetValue = if (profile.online) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "shiftText"
                )
                Surface(
                    onClick = onToggleOnline,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(50),
                    color = pillColor,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("shift_online_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Toggle shift status",
                            tint = pillTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (profile.online) "Online" else "Offline",
                            style = MaterialTheme.typography.labelLarge,
                            color = pillTextColor
                        )
                    }
                }
            }
        }

        // Hero today's earnings & shift KPI card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmeraldDeep, Color(0xFF0E4D3A))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "TODAY'S EARNINGS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBright
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = RiderFormatters.money(currency, todayEarnings),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White,
                                    modifier = Modifier.testTag("home_today_earnings")
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = AmberBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (profile.online) {
                                            "Shift ${RiderFormatters.elapsedShift(profile.shiftStartedAtMs, nowMs)}"
                                        } else "Off Shift",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Target progress
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Daily Goal (${(targetProgress * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = "Target ${RiderFormatters.money(currency, profile.dailyTarget)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberBright
                                )
                            }
                            LinearProgressIndicator(
                                progress = { targetProgress },
                                color = EmeraldBright,
                                trackColor = Color.White.copy(alpha = 0.18f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeroStatTile(
                                icon = Icons.Rounded.Inventory2,
                                label = "Trips",
                                value = "${todayDelivered.size}",
                                modifier = Modifier.weight(1f)
                            )
                            HeroStatTile(
                                icon = Icons.Rounded.Route,
                                label = "Distance",
                                value = RiderFormatters.distance(todayDistance),
                                modifier = Modifier.weight(1f)
                            )
                            HeroStatTile(
                                icon = Icons.Rounded.Star,
                                label = "Rating",
                                value = String.format("%.1f", profile.rating),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Stylized live route / zone preview map
        item {
            RouteMapPreviewCard(
                zoneLabel = profile.zone,
                activeOrder = activeOrder,
                isOnline = profile.online,
                height = 178.dp
            )
        }

        // Active trip card if rider has an accepted order
        if (activeOrder != null) {
            item {
                ActiveDeliveryCard(
                    order = activeOrder,
                    currencySymbol = currency,
                    isMutating = isMutating,
                    onOpenDetail = { onOpenOrderDetail(activeOrder) },
                    onNavigate = {
                        val dest = if (activeOrder.parsedStatus == OrderStatus.PICKED_UP) {
                            activeOrder.dropAddress
                        } else {
                            activeOrder.pickupAddress
                        }
                        launchMapsNavigation(context, dest)
                    },
                    onCall = { launchPhoneDialer(context, activeOrder.customerPhone) },
                    onPrimaryStep = {
                        when (activeOrder.parsedStatus) {
                            OrderStatus.ASSIGNED -> onAdvanceOrder(activeOrder, OrderStatus.AT_PICKUP)
                            OrderStatus.AT_PICKUP -> onAdvanceOrder(activeOrder, OrderStatus.PICKED_UP)
                            OrderStatus.PICKED_UP -> onRequestOtp(activeOrder)
                            else -> Unit
                        }
                    },
                    onCancel = { onRequestCancel(activeOrder) }
                )
            }
        }

        // Section header for incoming dispatch queue
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = AmberAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Dispatch Queue (${availableOrders.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                TextButton(
                    onClick = onRequestSampleDispatch,
                    enabled = !isMutating,
                    modifier = Modifier.testTag("request_sample_dispatch_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Simulate")
                }
            }
        }

        if (availableOrders.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    EmptyOrdersState(
                        title = if (profile.online) "Waiting for nearby orders" else "You're currently offline",
                        subtitle = if (profile.online) {
                            "Tap Simulate to load a sample dispatch or add a real delivery job manually."
                        } else {
                            "Switch Online at the top right to start accepting deliveries in ${profile.zone}."
                        },
                        actionContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = onRequestSampleDispatch,
                                    enabled = !isMutating,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Sample Order")
                                }
                                Button(
                                    onClick = onOpenNewDelivery,
                                    enabled = !isMutating,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Add Job")
                                }
                            }
                        }
                    )
                }
            }
        } else {
            items(availableOrders, key = { it.id }) { order ->
                IncomingDispatchCard(
                    order = order,
                    currencySymbol = currency,
                    isMutating = isMutating,
                    hasActiveOrder = activeOrder != null,
                    onAccept = { onAcceptOrder(order) },
                    onDecline = { onRequestCancel(order) },
                    onOpenDetail = { onOpenOrderDetail(order) }
                )
            }
        }
    }
}

@Composable
private fun HeroStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.10f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ActiveDeliveryCard(
    order: DeliveryOrder,
    currencySymbol: String,
    isMutating: Boolean,
    onOpenDetail: () -> Unit,
    onNavigate: () -> Unit,
    onCall: () -> Unit,
    onPrimaryStep: () -> Unit,
    onCancel: () -> Unit
) {
    val stepIndex = when (order.parsedStatus) {
        OrderStatus.ASSIGNED -> 0
        OrderStatus.AT_PICKUP -> 1
        OrderStatus.PICKED_UP -> 2
        else -> 3
    }
    val actionLabel = when (order.parsedStatus) {
        OrderStatus.ASSIGNED -> "Arrived at Pickup"
        OrderStatus.AT_PICKUP -> "Confirm Pickup"
        OrderStatus.PICKED_UP -> "Verify OTP & Deliver"
        else -> "Open"
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
            .testTag("active_delivery_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "#${order.orderCode}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    OrderStatusPill(status = order.parsedStatus)
                }
                Text(
                    text = RiderFormatters.money(currencySymbol, order.totalPayout),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 3-step active bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("To Store", "Picked Up", "Drop Off").forEachIndexed { idx, label ->
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (idx <= stepIndex) EmeraldPrimary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (idx == stepIndex) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (idx <= stepIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Stop details
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = AmberAccent,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(order.merchantName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            order.pickupAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(order.customerName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            order.dropAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (order.parsedPaymentMode == PaymentMode.COD && order.codAmount > 0.0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Collect Cash (COD): ${RiderFormatters.money(currencySymbol, order.codAmount)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Quick utility buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onNavigate,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Map")
                }
                OutlinedButton(
                    onClick = onCall,
                    enabled = order.customerPhone.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call")
                }
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel order", modifier = Modifier.size(18.dp))
                }
            }

            Button(
                onClick = onPrimaryStep,
                enabled = !isMutating,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("active_order_primary_button")
            ) {
                Icon(
                    imageVector = if (order.parsedStatus == OrderStatus.PICKED_UP) Icons.Rounded.CheckCircle else Icons.Rounded.Navigation,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(actionLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun IncomingDispatchCard(
    order: DeliveryOrder,
    currencySymbol: String,
    isMutating: Boolean,
    hasActiveOrder: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onOpenDetail: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "#${order.orderCode}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (order.parsedPaymentMode == PaymentMode.COD) "COD ${RiderFormatters.money(currencySymbol, order.codAmount)}" else "Prepaid",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = RiderFormatters.money(currencySymbol, order.totalPayout),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
            }

            Text(
                text = "${order.merchantName} → ${order.customerName}",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${RiderFormatters.distance(order.distanceKm)} · ${order.etaMinutes} min · ${order.itemCount} items",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Decline")
                }
                Button(
                    onClick = onAccept,
                    enabled = !isMutating && !hasActiveOrder,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f).height(48.dp).testTag("accept_order_button")
                ) {
                    Text(if (hasActiveOrder) "Finish Active First" else "Accept Order")
                }
            }
        }
    }
}
