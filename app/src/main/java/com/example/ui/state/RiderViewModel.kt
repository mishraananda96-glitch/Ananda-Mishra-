package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DayEarningPoint
import com.example.data.DeliveryOrder
import com.example.data.NewDeliveryInput
import com.example.data.OrderStatus
import com.example.data.RiderFormatters
import com.example.data.RiderProfile
import com.example.data.RiderRepository
import com.example.data.SampleDispatchTemplates
import com.example.data.VehicleType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class OrdersFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled")
}

class RiderViewModel(
    private val repository: RiderRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String
) : ViewModel() {

    private var sampleSeed = 0

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _selectedOrderId = MutableStateFlow<String?>(null)
    val selectedOrderId: StateFlow<String?> = _selectedOrderId.asStateFlow()

    private val _ordersFilter = MutableStateFlow(OrdersFilter.ALL)
    val ordersFilter: StateFlow<OrdersFilter> = _ordersFilter.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val profileState: StateFlow<UiState<RiderProfile>> = repository.observeRiderProfile(currentUserId)
        .map<RiderProfile?, UiState<RiderProfile>> { profile ->
            UiState.Success(
                profile ?: RiderProfile(
                    userId = currentUserId,
                    displayName = initialDisplayName.ifBlank { "Rider Partner" },
                    email = initialEmail
                )
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing rider profile", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load rider profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val deliveriesState: StateFlow<UiState<List<DeliveryOrder>>> = repository.observeDeliveries(currentUserId)
        .map<List<DeliveryOrder>, UiState<List<DeliveryOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing deliveries", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load deliveries."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureRiderProfile(
                displayName = initialDisplayName,
                email = initialEmail
            )
            result.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Could not initialize rider profile.")
            }
        }
    }

    fun selectOrder(orderId: String?) {
        _selectedOrderId.value = orderId
    }

    fun setOrdersFilter(filter: OrdersFilter) {
        _ordersFilter.value = filter
    }

    fun toggleOnline(currentOnline: Boolean) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val target = !currentOnline
            repository.setShiftOnline(target)
                .onSuccess {
                    _messages.tryEmit(
                        if (target) "You are now online and ready for dispatches."
                        else "Shift paused. You are offline."
                    )
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to update shift status.")
                }
            _isMutating.value = false
        }
    }

    fun saveProfile(
        displayName: String,
        phone: String,
        vehicleType: VehicleType,
        vehicleNumber: String,
        zone: String,
        currencySymbol: String,
        dailyTarget: Double,
        onDone: () -> Unit = {}
    ) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.updateProfile(
                displayName = displayName,
                phone = phone,
                vehicleType = vehicleType,
                vehicleNumber = vehicleNumber,
                zone = zone,
                currencySymbol = currencySymbol,
                dailyTarget = dailyTarget
            )
                .onSuccess {
                    _messages.tryEmit("Rider profile updated.")
                    onDone()
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to save profile.")
                }
            _isMutating.value = false
        }
    }

    fun createNewDelivery(
        input: NewDeliveryInput,
        startActive: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val status = if (startActive) OrderStatus.ASSIGNED else OrderStatus.AVAILABLE
            repository.createDelivery(input, initialStatus = status)
                .onSuccess {
                    _messages.tryEmit(
                        if (startActive) "Delivery accepted and added to active trip."
                        else "New delivery added to dispatch queue."
                    )
                    onDone()
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to create delivery.")
                }
            _isMutating.value = false
        }
    }

    fun requestSampleDispatch() {
        if (_isMutating.value) return
        val template = SampleDispatchTemplates.nextDispatch(sampleSeed)
        sampleSeed += 1
        createNewDelivery(template, startActive = false)
    }

    fun advanceOrder(order: DeliveryOrder, nextStatus: OrderStatus, cancelReason: String? = null) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.advanceOrderStatus(order, nextStatus, cancelReason)
                .onSuccess {
                    val msg = when (nextStatus) {
                        OrderStatus.ASSIGNED -> "Order ${order.orderCode} accepted!"
                        OrderStatus.AT_PICKUP -> "Arrived at ${order.merchantName}."
                        OrderStatus.PICKED_UP -> "Pickup confirmed. Head to drop location."
                        OrderStatus.DELIVERED -> "Order ${order.orderCode} delivered! Earnings updated."
                        OrderStatus.CANCELLED -> "Order ${order.orderCode} cancelled."
                        OrderStatus.AVAILABLE -> "Order updated."
                    }
                    _messages.tryEmit(msg)
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to update order status.")
                }
            _isMutating.value = false
        }
    }

    fun updateTip(order: DeliveryOrder, tipAmount: Double, onDone: () -> Unit = {}) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.updateTip(order, tipAmount)
                .onSuccess {
                    _messages.tryEmit("Customer tip updated.")
                    onDone()
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to update tip.")
                }
            _isMutating.value = false
        }
    }

    fun deleteOrder(order: DeliveryOrder, onDone: () -> Unit = {}) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.deleteDelivery(order.id)
                .onSuccess {
                    if (_selectedOrderId.value == order.id) {
                        _selectedOrderId.value = null
                    }
                    _messages.tryEmit("Order ${order.orderCode} removed.")
                    onDone()
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to remove order.")
                }
            _isMutating.value = false
        }
    }

    companion object {
        private const val TAG = "RiderVM"
        private const val STOP_TIMEOUT_MS = 5000L

        fun buildSevenDaySeries(deliveries: List<DeliveryOrder>): List<DayEarningPoint> {
            val delivered = deliveries.filter { it.parsedStatus == OrderStatus.DELIVERED }
            return RiderFormatters.lastSevenDays().map { (dayKey, dayLabel) ->
                val dayOrders = delivered.filter { it.completedDayKey == dayKey }
                DayEarningPoint(
                    dayKey = dayKey,
                    dayLabel = dayLabel,
                    amount = dayOrders.sumOf { it.totalPayout },
                    tripCount = dayOrders.size
                )
            }
        }
    }
}
