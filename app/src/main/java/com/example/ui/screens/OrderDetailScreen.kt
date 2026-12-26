package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryOrder
import com.example.data.OrderStatus
import com.example.data.PaymentMode
import com.example.data.RiderFormatters
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.RouteMapPreviewCard
import com.example.ui.components.launchMapsNavigation
import com.example.ui.components.launchPhoneDialer
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono

@Composable
fun OrderDetailScreen(
    order: DeliveryOrder,
    currencySymbol: String,
    isOnline: Boolean,
    isMutating: Boolean,
    onBack: () -> Unit,
    onAdvanceOrder: (DeliveryOrder, OrderStatus) -> Unit,
    onRequestOtp: (DeliveryOrder) -> Unit,
    onRequestCancel: (DeliveryOrder) -> Unit,
    onRequestTipEdit: (DeliveryOrder) -> Unit,
    onDelete: (DeliveryOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler { onBack() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("order_detail_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column {
                        Text(
                            text = "Order #${order.orderCode}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = RiderFormatters.timestampLabel(order.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OrderStatusPill(status = order.parsedStatus)
            }
        }

        // Route Map Card
        item {
            RouteMapPreviewCard(
                zoneLabel = order.merchantName,
                activeOrder = order,
                isOnline = isOnline,
                height = 190.dp
            )
        }

        // Stops Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Storefront, null, tint = AmberAccent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("PICKUP", style = MaterialTheme.typography.labelSmall, color = AmberAccent)
                                Text(order.merchantName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    order.pickupAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { launchMapsNavigation(context, order.pickupAddress) }) {
                            Icon(Icons.Rounded.Directions, contentDescription = "Navigate to pickup", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.LocationOn, null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("DROP-OFF", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                Text(order.customerName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    order.dropAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (order.customerPhone.isNotBlank()) {
                                    Text(
                                        order.customerPhone,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Row {
                            IconButton(
                                onClick = { launchPhoneDialer(context, order.customerPhone) },
                                enabled = order.customerPhone.isNotBlank()
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call customer", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { launchMapsNavigation(context, order.dropAddress) }) {
                                Icon(Icons.Rounded.Directions, contentDescription = "Navigate to drop-off", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Parcel & OTP card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Inventory2, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Parcel (${order.itemCount} items)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(order.itemSummary, style = MaterialTheme.typography.bodyMedium)
                    if (!order.notes.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Note: ${order.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    if (!order.parsedStatus.isTerminal) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Key, null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Handoff OTP", style = MaterialTheme.typography.labelLarge)
                            }
                            Text(
                                text = order.otpCode,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (!order.cancelReason.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Cancelled reason: ${order.cancelReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Payout breakdown card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Payout Breakdown", style = MaterialTheme.typography.titleMedium)
                        if (!order.parsedStatus.isTerminal) {
                            TextButton(onClick = { onRequestTipEdit(order) }) {
                                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tip")
                            }
                        }
                    }
                    PayoutRow("Base Fare", RiderFormatters.money(currencySymbol, order.baseFare))
                    PayoutRow("Distance / Surge Bonus", RiderFormatters.money(currencySymbol, order.bonusAmount))
                    PayoutRow("Customer Tip", RiderFormatters.money(currencySymbol, order.tipAmount))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Rider Payout", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            RiderFormatters.money(currencySymbol, order.totalPayout),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldPrimary
                        )
                    }
                    if (order.parsedPaymentMode == PaymentMode.COD) {
                        Text(
                            text = "Cash on Delivery: collect ${RiderFormatters.money(currencySymbol, order.codAmount)} from customer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberAccent
                        )
                    }
                }
            }
        }

        // Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!order.parsedStatus.isTerminal) {
                    val label = when (order.parsedStatus) {
                        OrderStatus.AVAILABLE -> "Accept Order"
                        OrderStatus.ASSIGNED -> "Arrived at Pickup"
                        OrderStatus.AT_PICKUP -> "Confirm Pickup"
                        OrderStatus.PICKED_UP -> "Verify OTP & Complete Delivery"
                        else -> ""
                    }
                    Button(
                        onClick = {
                            when (order.parsedStatus) {
                                OrderStatus.AVAILABLE -> onAdvanceOrder(order, OrderStatus.ASSIGNED)
                                OrderStatus.ASSIGNED -> onAdvanceOrder(order, OrderStatus.AT_PICKUP)
                                OrderStatus.AT_PICKUP -> onAdvanceOrder(order, OrderStatus.PICKED_UP)
                                OrderStatus.PICKED_UP -> onRequestOtp(order)
                                else -> Unit
                            }
                        },
                        enabled = !isMutating,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("detail_primary_action_button")
                    ) {
                        Icon(
                            if (order.parsedStatus == OrderStatus.PICKED_UP) Icons.Rounded.CheckCircle else Icons.Rounded.Navigation,
                            null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onRequestCancel(order) },
                        enabled = !isMutating,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Cancel Order")
                    }
                }

                TextButton(
                    onClick = { onDelete(order) },
                    enabled = !isMutating,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remove from History")
                }
            }
        }
    }
}

@Composable
private fun PayoutRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
