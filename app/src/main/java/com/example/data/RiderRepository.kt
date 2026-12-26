package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RiderRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before accessing CholoRider.")
        }
        return uid
    }

    private fun riderDoc(uid: String) = db.collection("riders").document(uid)

    private fun deliveriesCol(uid: String) = riderDoc(uid).collection("deliveries")

    fun observeRiderProfile(uid: String): Flow<RiderProfile?> = flow {
        val path = "riders/$uid"
        emitAll(
            riderDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        RiderProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val logTarget = firestoreError ?: (error as? Exception)
                    if (logTarget != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(logTarget, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDeliveries(uid: String): Flow<List<DeliveryOrder>> = flow {
        val path = "riders/$uid/deliveries"
        emitAll(
            deliveriesCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DeliveryOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val logTarget = firestoreError ?: (error as? Exception)
                    if (logTarget != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(logTarget, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureRiderProfile(
        displayName: String,
        email: String
    ): Result<Unit> {
        var path = "riders/unknown"
        return try {
            val uid = requireUserId()
            val ref = riderDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Rider Partner" }.take(80)
                val safeEmail = email.trim().take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "phone" to "",
                    "vehicleType" to VehicleType.SCOOTER.name,
                    "vehicleNumber" to "",
                    "zone" to "Central City Zone",
                    "currencySymbol" to CurrencyOption.INR.symbol,
                    "dailyTarget" to 1200.0,
                    "online" to false,
                    "shiftStartedAtMs" to 0L,
                    "rating" to 4.9,
                    "acceptanceRate" to 96,
                    "totalDeliveries" to 0L,
                    "totalEarnings" to 0.0,
                    "totalDistanceKm" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setShiftOnline(online: Boolean): Result<Unit> {
        var path = "riders/unknown"
        return try {
            val uid = requireUserId()
            val ref = riderDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "online" to online,
                    "shiftStartedAtMs" to if (online) System.currentTimeMillis() else 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        phone: String,
        vehicleType: VehicleType,
        vehicleNumber: String,
        zone: String,
        currencySymbol: String,
        dailyTarget: Double
    ): Result<Unit> {
        var path = "riders/unknown"
        return try {
            val uid = requireUserId()
            val ref = riderDoc(uid)
            path = ref.path
            val safeName = displayName.trim().ifBlank { "Rider Partner" }.take(80)
            val safePhone = phone.trim().take(24)
            val safeVehicleNumber = vehicleNumber.trim().uppercase().take(24)
            val safeZone = zone.trim().ifBlank { "Central City Zone" }.take(80)
            val safeCurrency = CurrencyOption.safeParse(currencySymbol).symbol
            val safeTarget = dailyTarget.coerceIn(100.0, 100000.0)
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "phone" to safePhone,
                    "vehicleType" to vehicleType.name,
                    "vehicleNumber" to safeVehicleNumber,
                    "zone" to safeZone,
                    "currencySymbol" to safeCurrency,
                    "dailyTarget" to safeTarget,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createDelivery(
        input: NewDeliveryInput,
        initialStatus: OrderStatus = OrderStatus.AVAILABLE
    ): Result<String> {
        var path = "riders/unknown/deliveries"
        return try {
            val uid = requireUserId()
            val ref = deliveriesCol(uid).document()
            path = ref.path
            val baseFare = input.baseFare.coerceIn(0.0, 50000.0)
            val bonus = input.bonusAmount.coerceIn(0.0, 20000.0)
            val cod = if (input.paymentMode == PaymentMode.COD) {
                input.codAmount.coerceIn(0.0, 50000.0)
            } else 0.0
            val payload = mapOf(
                "userId" to uid,
                "orderCode" to RiderFormatters.generateOrderCode(),
                "status" to initialStatus.name,
                "merchantName" to input.merchantName.trim().take(100).ifBlank { "Local Merchant" },
                "pickupAddress" to input.pickupAddress.trim().take(200).ifBlank { "Pickup Point" },
                "customerName" to input.customerName.trim().take(80).ifBlank { "Customer" },
                "customerPhone" to input.customerPhone.trim().take(24),
                "dropAddress" to input.dropAddress.trim().take(200).ifBlank { "Drop Address" },
                "itemSummary" to input.itemSummary.trim().take(200).ifBlank { "Standard Parcel" },
                "itemCount" to input.itemCount.coerceIn(1, 50).toLong(),
                "distanceKm" to input.distanceKm.coerceIn(0.1, 150.0),
                "baseFare" to baseFare,
                "bonusAmount" to bonus,
                "tipAmount" to 0.0,
                "totalPayout" to (baseFare + bonus).coerceIn(0.0, 90000.0),
                "paymentMode" to input.paymentMode.name,
                "codAmount" to cod,
                "otpCode" to RiderFormatters.generateOtp(),
                "etaMinutes" to input.etaMinutes.coerceIn(1, 180).toLong(),
                "completedDayKey" to "",
                "notes" to input.notes.trim().take(300).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun advanceOrderStatus(
        order: DeliveryOrder,
        nextStatus: OrderStatus,
        cancelReason: String? = null
    ): Result<Unit> {
        var path = "riders/unknown/deliveries/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank()) { "Delivery ID must not be blank" }
            val ref = deliveriesCol(uid).document(order.id)
            path = ref.path

            val updateMap = mutableMapOf<String, Any>(
                "status" to nextStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextStatus == OrderStatus.DELIVERED) {
                updateMap["completedDayKey"] = RiderFormatters.todayDayKey()
                val batch = db.batch()
                batch.update(ref, updateMap)
                batch.update(
                    riderDoc(uid),
                    mapOf(
                        "totalDeliveries" to FieldValue.increment(1L),
                        "totalEarnings" to FieldValue.increment(order.totalPayout),
                        "totalDistanceKm" to FieldValue.increment(order.distanceKm),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                if (nextStatus == OrderStatus.CANCELLED && !cancelReason.isNullOrBlank()) {
                    updateMap["cancelReason"] = cancelReason.trim().take(200)
                }
                ref.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTip(order: DeliveryOrder, newTip: Double): Result<Unit> {
        var path = "riders/unknown/deliveries/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank()) { "Delivery ID must not be blank" }
            val ref = deliveriesCol(uid).document(order.id)
            path = ref.path
            val safeTip = newTip.coerceIn(0.0, 20000.0)
            val newTotal = (order.baseFare + order.bonusAmount + safeTip).coerceIn(0.0, 90000.0)
            ref.update(
                mapOf(
                    "tipAmount" to safeTip,
                    "totalPayout" to newTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDelivery(deliveryId: String): Result<Unit> {
        var path = "riders/unknown/deliveries/$deliveryId"
        return try {
            val uid = requireUserId()
            require(deliveryId.isNotBlank()) { "Delivery ID must not be blank" }
            val ref = deliveriesCol(uid).document(deliveryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
