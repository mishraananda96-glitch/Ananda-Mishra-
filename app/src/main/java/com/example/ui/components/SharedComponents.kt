package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DayEarningPoint
import com.example.data.DeliveryOrder
import com.example.data.OrderStatus
import com.example.data.RiderFormatters
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainerLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SkyInfo

@Composable
fun BundledAsyncImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun OrderStatusPill(
    status: OrderStatus,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when (status) {
        OrderStatus.AVAILABLE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        OrderStatus.ASSIGNED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        OrderStatus.AT_PICKUP -> AmberContainerLight to Color(0xFF7C3F05)
        OrderStatus.PICKED_UP -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        OrderStatus.DELIVERED -> EmeraldPrimary.copy(alpha = 0.14f) to EmeraldPrimary
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = status.shortLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RouteMapPreviewCard(
    zoneLabel: String,
    activeOrder: DeliveryOrder?,
    isOnline: Boolean,
    height: Dp = 186.dp,
    modifier: Modifier = Modifier
) {
    val routeColor = MaterialTheme.colorScheme.primary
    val accentColor = AmberAccent

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BundledAsyncImage(
                resId = R.drawable.img_city_map_bg,
                contentDescription = "City delivery zone map",
                modifier = Modifier.fillMaxSize()
            )

            // Soft vignette scrim for sharp foreground legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                EmeraldDeep.copy(alpha = 0.08f),
                                EmeraldDeep.copy(alpha = 0.02f),
                                EmeraldDeep.copy(alpha = 0.45f)
                            )
                        )
                    )
            )

            // Custom Canvas overlay: surge ring + route arc + live rider/pickup/drop nodes
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Zone demand pulse circles
                drawCircle(
                    color = if (isOnline) routeColor.copy(alpha = 0.14f) else Color.Gray.copy(alpha = 0.12f),
                    radius = h * 0.34f,
                    center = Offset(w * 0.68f, h * 0.40f)
                )
                drawCircle(
                    color = accentColor.copy(alpha = if (isOnline) 0.16f else 0.06f),
                    radius = h * 0.19f,
                    center = Offset(w * 0.28f, h * 0.56f)
                )

                val pickupPt = Offset(w * 0.22f, h * 0.60f)
                val riderPt = when (activeOrder?.parsedStatus) {
                    OrderStatus.ASSIGNED -> Offset(w * 0.34f, h * 0.48f)
                    OrderStatus.AT_PICKUP -> pickupPt
                    OrderStatus.PICKED_UP -> Offset(w * 0.56f, h * 0.30f)
                    else -> Offset(w * 0.52f, h * 0.48f)
                }
                val dropPt = Offset(w * 0.78f, h * 0.34f)

                if (activeOrder != null) {
                    val path = Path().apply {
                        moveTo(pickupPt.x, pickupPt.y)
                        cubicTo(
                            w * 0.38f, h * 0.22f,
                            w * 0.58f, h * 0.20f,
                            dropPt.x, dropPt.y
                        )
                    }
                    // Route glow shadow
                    drawPath(
                        path = path,
                        color = routeColor.copy(alpha = 0.28f),
                        style = Stroke(width = 18f, cap = StrokeCap.Round)
                    )
                    // Dashed crisp route line
                    drawPath(
                        path = path,
                        color = routeColor,
                        style = Stroke(
                            width = 8f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
                        )
                    )

                    // Pickup marker
                    drawCircle(color = Color.White, radius = 16f, center = pickupPt)
                    drawCircle(color = accentColor, radius = 10f, center = pickupPt)

                    // Drop marker
                    drawCircle(color = Color.White, radius = 16f, center = dropPt)
                    drawCircle(color = routeColor, radius = 10f, center = dropPt)
                }

                // Rider beacon
                drawCircle(
                    color = (if (isOnline) EmeraldBright else Color.Gray).copy(alpha = 0.32f),
                    radius = 28f,
                    center = riderPt
                )
                drawCircle(color = Color.White, radius = 16f, center = riderPt)
                drawCircle(
                    color = if (isOnline) EmeraldPrimary else Color(0xFF64748B),
                    radius = 10f,
                    center = riderPt
                )
            }

            // Top left badge
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) EmeraldPrimary else Color.Gray)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isOnline) zoneLabel else "Offline · $zoneLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Top right high-demand / ETA pill
            Surface(
                shape = RoundedCornerShape(50),
                color = if (activeOrder != null) EmeraldDeep else AmberAccent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Text(
                    text = if (activeOrder != null) {
                        "${activeOrder.etaMinutes} min · ${RiderFormatters.distance(activeOrder.distanceKm)}"
                    } else if (isOnline) {
                        "High Demand"
                    } else {
                        "Standby"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Bottom route legend strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (activeOrder != null) {
                    MapLegBadge(
                        icon = Icons.Rounded.Storefront,
                        text = activeOrder.merchantName,
                        tint = AmberAccent,
                        modifier = Modifier.weight(1f)
                    )
                    MapLegBadge(
                        icon = Icons.Rounded.LocationOn,
                        text = activeOrder.customerName,
                        tint = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    MapLegBadge(
                        icon = Icons.Rounded.LocalShipping,
                        text = if (isOnline) "Scanning nearby pickup hubs" else "Go online to view live routes",
                        tint = EmeraldPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MapLegBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WeeklyEarningsBarChart(
    points: List<DayEarningPoint>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val maxVal = (points.maxOfOrNull { it.amount } ?: 0.0).coerceAtLeast(100.0)
    val activeBarColor = MaterialTheme.colorScheme.primary
    val idleBarColor = MaterialTheme.colorScheme.surfaceVariant
    val todayKey = RiderFormatters.todayDayKey()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEach { point ->
                val isToday = point.dayKey == todayKey
                val ratio = (point.amount / maxVal).toFloat().coerceIn(0f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (point.amount > 0.0) {
                        Text(
                            text = RiderFormatters.money(currencySymbol, point.amount),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) activeBarColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    ) {
                        val barWidth = size.width * 0.72f
                        val left = (size.width - barWidth) / 2f
                        // Background track
                        drawRoundRect(
                            color = idleBarColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        // Filled value bar
                        val fillHeight = (size.height * ratio).coerceAtLeast(if (point.amount > 0.0) 14f else 0f)
                        if (fillHeight > 0f) {
                            drawRoundRect(
                                color = if (isToday) activeBarColor else activeBarColor.copy(alpha = 0.62f),
                                topLeft = Offset(left, size.height - fillHeight),
                                size = Size(barWidth, fillHeight),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = point.dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyOrdersState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionContent: @Composable (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        BundledAsyncImage(
            resId = R.drawable.img_empty_orders,
            contentDescription = title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(168.dp)
                .clip(RoundedCornerShape(20.dp))
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionContent != null) {
            Spacer(Modifier.height(16.dp))
            actionContent()
        }
    }
}

fun launchMapsNavigation(context: Context, address: String) {
    val encoded = Uri.encode(address)
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        val fallback = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
        )
        runCatching { context.startActivity(fallback) }
    }
}

fun launchPhoneDialer(context: Context, phone: String) {
    val clean = phone.filter { it.isDigit() || it == '+' }
    if (clean.isBlank()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
    runCatching { context.startActivity(intent) }
}
