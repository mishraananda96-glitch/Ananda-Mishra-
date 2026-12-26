package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyOption
import com.example.data.DeliveryOrder
import com.example.data.NewDeliveryInput
import com.example.data.PaymentMode
import com.example.data.RiderProfile
import com.example.data.VehicleType
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewDeliveryDialog(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSubmit: (NewDeliveryInput, Boolean) -> Unit
) {
    var merchantName by remember { mutableStateOf("") }
    var pickupAddress by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var dropAddress by remember { mutableStateOf("") }
    var itemSummary by remember { mutableStateOf("") }
    var itemCountText by remember { mutableStateOf("2") }
    var distanceText by remember { mutableStateOf("3.5") }
    var baseFareText by remember { mutableStateOf("50") }
    var bonusText by remember { mutableStateOf("15") }
    var codText by remember { mutableStateOf("0") }
    var etaText by remember { mutableStateOf("20") }
    var notes by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf(PaymentMode.PREPAID) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Delivery Job") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = merchantName,
                    onValueChange = { merchantName = it; errorMsg = null },
                    label = { Text("Pickup Store / Restaurant *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_order_merchant_input")
                )
                OutlinedTextField(
                    value = pickupAddress,
                    onValueChange = { pickupAddress = it; errorMsg = null },
                    label = { Text("Pickup Address *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; errorMsg = null },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Customer Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dropAddress,
                    onValueChange = { dropAddress = it; errorMsg = null },
                    label = { Text("Drop-off Address *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = itemSummary,
                    onValueChange = { itemSummary = it },
                    label = { Text("Parcel Items") },
                    placeholder = { Text("e.g. 2x Meal Box, 1x Drink") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = distanceText,
                        onValueChange = { distanceText = it },
                        label = { Text("Dist (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = itemCountText,
                        onValueChange = { itemCountText = it },
                        label = { Text("Items") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = etaText,
                        onValueChange = { etaText = it },
                        label = { Text("ETA (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = baseFareText,
                        onValueChange = { baseFareText = it },
                        label = { Text("Fare ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bonusText,
                        onValueChange = { bonusText = it },
                        label = { Text("Bonus ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Payment Mode", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMode.entries.forEach { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = { paymentMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                if (paymentMode == PaymentMode.COD) {
                    OutlinedTextField(
                        value = codText,
                        onValueChange = { codText = it },
                        label = { Text("COD Cash to Collect ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Delivery Instructions (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (merchantName.isBlank() || pickupAddress.isBlank() || customerName.isBlank() || dropAddress.isBlank()) {
                        errorMsg = "Please fill all required (*) pickup and drop fields."
                        return@Button
                    }
                    val input = NewDeliveryInput(
                        merchantName = merchantName,
                        pickupAddress = pickupAddress,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        dropAddress = dropAddress,
                        itemSummary = itemSummary.ifBlank { "Standard Delivery Parcel" },
                        itemCount = itemCountText.toIntOrNull()?.coerceIn(1, 50) ?: 1,
                        distanceKm = distanceText.toDoubleOrNull()?.coerceIn(0.1, 150.0) ?: 2.0,
                        baseFare = baseFareText.toDoubleOrNull()?.coerceIn(0.0, 50000.0) ?: 40.0,
                        bonusAmount = bonusText.toDoubleOrNull()?.coerceIn(0.0, 20000.0) ?: 0.0,
                        paymentMode = paymentMode,
                        codAmount = if (paymentMode == PaymentMode.COD) codText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 else 0.0,
                        etaMinutes = etaText.toIntOrNull()?.coerceIn(1, 180) ?: 20,
                        notes = notes
                    )
                    onSubmit(input, true)
                },
                modifier = Modifier.testTag("submit_new_order_button")
            ) {
                Text("Add & Accept")
            }
        }
    )
}

@Composable
fun OtpVerificationDialog(
    order: DeliveryOrder,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    var enteredOtp by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verify Delivery OTP") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Confirm handoff with ${order.customerName} for #${order.orderCode}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Customer PIN: ${order.otpCode}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = enteredOtp,
                    onValueChange = { raw ->
                        enteredOtp = raw.filter { it.isDigit() }.take(6)
                        errorText = null
                    },
                    label = { Text("Enter 4-digit OTP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = errorText != null,
                    modifier = Modifier.fillMaxWidth().testTag("otp_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Back") }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (enteredOtp == order.otpCode) {
                        onVerified()
                    } else {
                        errorText = "OTP does not match. Ask customer for ${order.otpCode}."
                    }
                },
                modifier = Modifier.testTag("confirm_otp_button")
            ) {
                Text("Complete Delivery")
            }
        }
    )
}

@Composable
fun CancelOrderDialog(
    order: DeliveryOrder,
    onDismiss: () -> Unit,
    onConfirmCancel: (String) -> Unit
) {
    val reasons = listOf(
        "Customer unreachable",
        "Store closed / item unavailable",
        "Vehicle issue",
        "Wrong address"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cancel #${order.orderCode}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Select a reason to cancel this trip.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                reasons.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        label = { Text(reason) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep Order") }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmCancel(selectedReason) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_cancel_order_button")
            ) {
                Text("Cancel Order")
            }
        }
    )
}

@Composable
fun TipEditorDialog(
    order: DeliveryOrder,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSaveTip: (Double) -> Unit
) {
    var tipText by remember { mutableStateOf(if (order.tipAmount > 0) order.tipAmount.toInt().toString() else "") }
    val presets = listOf(10.0, 20.0, 30.0, 50.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Customer Tip") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = tipText.toDoubleOrNull() == preset,
                            onClick = { tipText = preset.toInt().toString() },
                            label = { Text("$currencySymbol${preset.toInt()}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = tipText,
                    onValueChange = { tipText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Custom Tip ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = { onSaveTip(tipText.toDoubleOrNull()?.coerceIn(0.0, 20000.0) ?: 0.0) }) {
                Text("Save Tip")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileDialog(
    profile: RiderProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, VehicleType, String, String, String, Double) -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var phone by remember { mutableStateOf(profile.phone) }
    var vehicleType by remember { mutableStateOf(VehicleType.safeParse(profile.vehicleType)) }
    var vehicleNumber by remember { mutableStateOf(profile.vehicleNumber) }
    var zone by remember { mutableStateOf(profile.zone) }
    var currency by remember { mutableStateOf(CurrencyOption.safeParse(profile.currencySymbol)) }
    var dailyTargetText by remember { mutableStateOf(profile.dailyTarget.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Rider Profile") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Vehicle Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VehicleType.entries.forEach { type ->
                        FilterChip(
                            selected = vehicleType == type,
                            onClick = { vehicleType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = vehicleNumber,
                    onValueChange = { vehicleNumber = it.uppercase() },
                    label = { Text("Vehicle Registration No.") },
                    placeholder = { Text("e.g. WB 02 AB 1234") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = zone,
                    onValueChange = { zone = it },
                    label = { Text("Operating Zone / Area") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Preferred Currency", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyOption.entries.forEach { opt ->
                        FilterChip(
                            selected = currency == opt,
                            onClick = { currency = opt },
                            label = { Text(opt.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = dailyTargetText,
                    onValueChange = { dailyTargetText = it.filter { c -> c.isDigit() } },
                    label = { Text("Daily Earnings Target (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = {
                    val target = dailyTargetText.toDoubleOrNull()?.coerceIn(100.0, 100000.0) ?: 1200.0
                    onSave(name, phone, vehicleType, vehicleNumber, zone, currency.symbol, target)
                },
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Save Changes")
            }
        }
    )
}
