package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryOrder
import com.example.data.OrderStatus
import com.example.data.PaymentMode
import com.example.data.RiderFormatters
import com.example.data.RiderProfile
import com.example.ui.components.EmptyOrdersState
import com.example.ui.components.WeeklyEarningsBarChart
import com.example.ui.state.RiderViewModel
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono

@Composable
fun EarningsScreen(
    profile: RiderProfile,
    deliveries: List<DeliveryOrder>,
    modifier: Modifier = Modifier
) {
    val currency = profile.currencySymbol
    val todayKey = RiderFormatters.todayDayKey()
    val delivered = remember(deliveries) {
        deliveries.filter { it.parsedStatus == OrderStatus.DELIVERED }
    }
    val sevenDaySeries = remember(deliveries) {
        RiderViewModel.buildSevenDaySeries(deliveries)
    }
    val todayTotal = remember(delivered, todayKey) {
        delivered.filter { it.completedDayKey == todayKey }.sumOf { it.totalPayout }
    }
    val weekTotal = remember(sevenDaySeries) { sevenDaySeries.sumOf { it.amount } }
    val allTimeTotal = maxOf(profile.totalEarnings, delivered.sumOf { it.totalPayout })
    val totalBase = delivered.sumOf { it.baseFare }
    val totalBonus = delivered.sumOf { it.bonusAmount }
    val totalTips = delivered.sumOf { it.tipAmount }
    val totalCodCollected = delivered.filter { it.parsedPaymentMode == PaymentMode.COD }.sumOf { it.codAmount }
    val goalProgress = (todayTotal / profile.dailyTarget.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Earnings & Wallet", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Real-time payout breakdown synced across your trips",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Balance Hero Card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(EmeraldDeep, Color(0xFF0E513D))))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text("LAST 7 DAYS PAYOUT", style = MaterialTheme.typography.labelSmall, color = EmeraldBright)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = RiderFormatters.money(currency, weekTotal),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White
                                )
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.14f)) {
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = AmberBright,
                                    modifier = Modifier.padding(10.dp).size(24.dp)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniWalletStat("Today", RiderFormatters.money(currency, todayTotal), Modifier.weight(1f))
                            MiniWalletStat("All Time", RiderFormatters.money(currency, allTimeTotal), Modifier.weight(1f))
                            MiniWalletStat("COD Cash", RiderFormatters.money(currency, totalCodCollected), Modifier.weight(1f))
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "Daily Target Progress",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    "${RiderFormatters.money(currency, todayTotal)} / ${RiderFormatters.money(currency, profile.dailyTarget)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberBright
                                )
                            }
                            LinearProgressIndicator(
                                progress = { goalProgress },
                                color = EmeraldBright,
                                trackColor = Color.White.copy(alpha = 0.18f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }
        }

        // 7-Day Bar Chart
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("7-Day Earnings", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${sevenDaySeries.sumOf { it.tripCount }} trips",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    WeeklyEarningsBarChart(points = sevenDaySeries, currencySymbol = currency)
                }
            }
        }

        // Breakdown grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BreakdownCard(
                    icon = Icons.Rounded.Payments,
                    label = "Base Fare",
                    value = RiderFormatters.money(currency, totalBase),
                    tint = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
                BreakdownCard(
                    icon = Icons.Rounded.Bolt,
                    label = "Bonuses",
                    value = RiderFormatters.money(currency, totalBonus),
                    tint = AmberAccent,
                    modifier = Modifier.weight(1f)
                )
                BreakdownCard(
                    icon = Icons.Rounded.VolunteerActivism,
                    label = "Tips",
                    value = RiderFormatters.money(currency, totalTips),
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Payout ledger header
        item {
            Text(
                text = "Completed Trips Ledger",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (delivered.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    EmptyOrdersState(
                        title = "No completed trips yet",
                        subtitle = "Complete a delivery with OTP verification to see payouts appear in your ledger."
                    )
                }
            }
        } else {
            items(delivered, key = { it.id }) { order ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = order.merchantName,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "#${order.orderCode} · ${RiderFormatters.distance(order.distanceKm)} · ${RiderFormatters.timestampLabel(order.updatedAt)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+${RiderFormatters.money(currency, order.totalPayout)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                            if (order.tipAmount > 0.0) {
                                Text(
                                    text = "incl. ${RiderFormatters.money(currency, order.tipAmount)} tip",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniWalletStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.11f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun BreakdownCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
