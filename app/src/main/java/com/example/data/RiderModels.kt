package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

enum class VehicleType(val label: String) {
    BIKE("Motorbike"),
    SCOOTER("Scooter"),
    EV("Electric EV"),
    BICYCLE("Bicycle");

    companion object {
        fun safeParse(raw: String?): VehicleType =
            entries.firstOrNull { it.name == raw } ?: SCOOTER
    }
}

enum class CurrencyOption(val symbol: String, val label: String) {
    INR("₹", "INR (₹)"),
    BDT("৳", "BDT (৳)"),
    USD("$", "USD ($)");

    companion object {
        fun safeParse(raw: String?): CurrencyOption =
            entries.firstOrNull { it.symbol == raw } ?: INR
    }
}

enum class OrderStatus(val label: String, val shortLabel: String) {
    AVAILABLE("New Dispatch", "New"),
    ASSIGNED("Heading to Pickup", "To Pickup"),
    AT_PICKUP("At Store", "At Store"),
    PICKED_UP("Out for Delivery", "Delivering"),
    DELIVERED("Delivered", "Delivered"),
    CANCELLED("Cancelled", "Cancelled");

    val isActive: Boolean
        get() = this == ASSIGNED || this == AT_PICKUP || this == PICKED_UP

    val isTerminal: Boolean
        get() = this == DELIVERED || this == CANCELLED

    companion object {
        fun safeParse(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class PaymentMode(val label: String) {
    PREPAID("Prepaid"),
    COD("Cash on Delivery");

    companion object {
        fun safeParse(raw: String?): PaymentMode =
            entries.firstOrNull { it.name == raw } ?: PREPAID
    }
}

@Keep
@IgnoreExtraProperties
data class RiderProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Rider Partner",
    val email: String = "",
    val phone: String = "",
    val vehicleType: String = VehicleType.SCOOTER.name,
    val vehicleNumber: String = "",
    val zone: String = "Central City Zone",
    val currencySymbol: String = CurrencyOption.INR.symbol,
    val dailyTarget: Double = 1200.0,
    val online: Boolean = false,
    val shiftStartedAtMs: Long = 0L,
    val rating: Double = 4.9,
    val acceptanceRate: Int = 96,
    val totalDeliveries: Long = 0L,
    val totalEarnings: Double = 0.0,
    val totalDistanceKm: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderCode: String = "",
    val status: String = OrderStatus.AVAILABLE.name,
    val merchantName: String = "",
    val pickupAddress: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val dropAddress: String = "",
    val itemSummary: String = "",
    val itemCount: Long = 1L,
    val distanceKm: Double = 2.0,
    val baseFare: Double = 40.0,
    val bonusAmount: Double = 0.0,
    val tipAmount: Double = 0.0,
    val totalPayout: Double = 40.0,
    val paymentMode: String = PaymentMode.PREPAID.name,
    val codAmount: Double = 0.0,
    val otpCode: String = "1234",
    val etaMinutes: Long = 18L,
    val completedDayKey: String = "",
    val notes: String? = null,
    val cancelReason: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus
        get() = OrderStatus.safeParse(status)

    val parsedPaymentMode: PaymentMode
        get() = PaymentMode.safeParse(paymentMode)
}

data class NewDeliveryInput(
    val merchantName: String,
    val pickupAddress: String,
    val customerName: String,
    val customerPhone: String,
    val dropAddress: String,
    val itemSummary: String,
    val itemCount: Int,
    val distanceKm: Double,
    val baseFare: Double,
    val bonusAmount: Double,
    val paymentMode: PaymentMode,
    val codAmount: Double,
    val etaMinutes: Int,
    val notes: String
)

data class DayEarningPoint(
    val dayKey: String,
    val dayLabel: String,
    val amount: Double,
    val tripCount: Int
)

object RiderFormatters {
    fun todayDayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun lastSevenDays(): List<Pair<String, String>> {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("EEE", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        return (0 until 7).map {
            val date = cal.time
            val pair = keyFmt.format(date) to labelFmt.format(date)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            pair
        }
    }

    fun money(symbol: String, amount: Double): String {
        val rounded = (amount * 100).roundToInt() / 100.0
        return if (rounded % 1.0 == 0.0) {
            "$symbol${rounded.toInt()}"
        } else {
            String.format(Locale.US, "%s%.2f", symbol, rounded)
        }
    }

    fun distance(km: Double): String = String.format(Locale.US, "%.1f km", km)

    fun elapsedShift(startedAtMs: Long, nowMs: Long): String {
        if (startedAtMs <= 0L || nowMs <= startedAtMs) return "0m"
        val totalMin = ((nowMs - startedAtMs) / 60_000L).coerceAtLeast(0L)
        val hours = totalMin / 60L
        val mins = totalMin % 60L
        return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
    }

    fun timestampLabel(timestamp: Timestamp?): String {
        val date = (timestamp ?: Timestamp.now()).toDate()
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(date)
    }

    fun generateOrderCode(): String = "CR-${Random.nextInt(1000, 9999)}"

    fun generateOtp(): String = Random.nextInt(1000, 9999).toString()
}

object SampleDispatchTemplates {
    fun nextDispatch(indexSeed: Int): NewDeliveryInput {
        val templates = listOf(
            NewDeliveryInput(
                merchantName = "Royal Biryani House",
                pickupAddress = "Park Street Crossing, Block B",
                customerName = "Sourav Ghosh",
                customerPhone = "+91 9830044512",
                dropAddress = "Ballygunge Place, Flat 3A",
                itemSummary = "2x Special Biryani, 2x Borhani",
                itemCount = 4,
                distanceKm = 3.8,
                baseFare = 52.0,
                bonusAmount = 18.0,
                paymentMode = PaymentMode.PREPAID,
                codAmount = 0.0,
                etaMinutes = 21,
                notes = "Ring bell twice, leave with security if unavailable."
            ),
            NewDeliveryInput(
                merchantName = "FreshMart Groceries",
                pickupAddress = "Sector V Tech Hub, Ground Floor",
                customerName = "Ananya Roy",
                customerPhone = "+91 9831198702",
                dropAddress = "New Town Action Area I, Tower 4",
                itemSummary = "Organic Produce Box, Milk, Bread",
                itemCount = 6,
                distanceKm = 5.4,
                baseFare = 68.0,
                bonusAmount = 25.0,
                paymentMode = PaymentMode.COD,
                codAmount = 485.0,
                etaMinutes = 28,
                notes = "Keep dairy bag upright. Collect exact cash or UPI."
            ),
            NewDeliveryInput(
                merchantName = "MedCare Pharmacy 24x7",
                pickupAddress = "Gariahat Road, Opp. Market Gate",
                customerName = "Debasis Paul",
                customerPhone = "+91 9748221034",
                dropAddress = "Lake Gardens, Lane 7, House 14",
                itemSummary = "Prescription Wellness Pack",
                itemCount = 2,
                distanceKm = 2.5,
                baseFare = 42.0,
                bonusAmount = 15.0,
                paymentMode = PaymentMode.PREPAID,
                codAmount = 0.0,
                etaMinutes = 14,
                notes = "Priority medical parcel — hand directly to customer."
            ),
            NewDeliveryInput(
                merchantName = "Chai & Bake Studio",
                pickupAddress = "Camac Street Plaza, Unit 12",
                customerName = "Megha Mukherjee",
                customerPhone = "+91 9874102938",
                dropAddress = "Alipore Court Road, Apt 8C",
                itemSummary = "Masala Chai Flask, 4x Butter Croissants",
                itemCount = 5,
                distanceKm = 4.6,
                baseFare = 58.0,
                bonusAmount = 22.0,
                paymentMode = PaymentMode.COD,
                codAmount = 340.0,
                etaMinutes = 24,
                notes = "Hot beverage sealed — handle gently."
            )
        )
        return templates[indexSeed % templates.size]
    }
}
