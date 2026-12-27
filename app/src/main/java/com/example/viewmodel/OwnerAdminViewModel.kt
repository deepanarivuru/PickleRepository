package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CustomerOrder
import com.example.data.model.OrderStatus
import com.example.data.model.PickleCategory
import com.example.data.model.PickleProduct
import com.example.data.model.UiState
import com.example.data.repository.OrderRepository
import com.example.data.repository.PickleRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OwnerMetrics(
    val totalRevenueInr: Long = 0L,
    val activeOrdersCount: Int = 0,
    val deliveredOrdersCount: Int = 0,
    val totalJarsSold: Int = 0,
    val lowStockCount: Int = 0,
    val vegRevenueInr: Long = 0L,
    val nonVegRevenueInr: Long = 0L
)

class OwnerAdminViewModel(
    private val pickleRepository: PickleRepository,
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val inventoryState: StateFlow<UiState<List<PickleProduct>>> = pickleRepository.observePickles()
        .map<List<PickleProduct>, UiState<List<PickleProduct>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load inventory."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allOrdersState: StateFlow<UiState<List<CustomerOrder>>> = orderRepository.observeAllOrders()
        .map<List<CustomerOrder>, UiState<List<CustomerOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load orders."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val metrics: StateFlow<OwnerMetrics> = combine(inventoryState, allOrdersState) { invState, ordState ->
        val products = (invState as? UiState.Success)?.data.orEmpty()
        val orders = (ordState as? UiState.Success)?.data.orEmpty()
        val liveOrders = orders.filter { it.statusEnum != OrderStatus.CANCELLED }

        var vegRev = 0L
        var nonVegRev = 0L
        var jarsSold = 0
        liveOrders.forEach { order ->
            order.items.forEach { item ->
                jarsSold += item.quantity.toInt()
                val lineTotal = item.unitPriceInr * item.quantity
                if (item.category == PickleCategory.VEG.wireValue) {
                    vegRev += lineTotal
                } else {
                    nonVegRev += lineTotal
                }
            }
        }

        OwnerMetrics(
            totalRevenueInr = liveOrders.sumOf { it.totalInr },
            activeOrdersCount = orders.count {
                it.statusEnum == OrderStatus.PLACED ||
                    it.statusEnum == OrderStatus.PACKING ||
                    it.statusEnum == OrderStatus.OUT_FOR_DELIVERY
            },
            deliveredOrdersCount = orders.count { it.statusEnum == OrderStatus.DELIVERED },
            totalJarsSold = jarsSold,
            lowStockCount = products.count { it.stockQty <= 8L },
            vegRevenueInr = vegRev,
            nonVegRevenueInr = nonVegRev
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), OwnerMetrics())

    fun clearMessage() {
        _message.value = null
    }

    fun seedStarterCatalog() {
        _busy.value = true
        viewModelScope.launch {
            pickleRepository.seedStarterCatalog()
                .onSuccess { count -> _message.value = "Added $count starter pickle varieties to your store." }
                .onFailure { _message.value = it.localizedMessage ?: "Failed to seed catalog." }
            _busy.value = false
        }
    }

    fun saveProduct(product: PickleProduct, isNew: Boolean, onDone: () -> Unit) {
        _busy.value = true
        viewModelScope.launch {
            val result = if (isNew) {
                pickleRepository.addPickle(product).map { Unit }
            } else {
                pickleRepository.updatePickle(product)
            }
            result.onSuccess {
                _message.value = if (isNew) "Added ${product.name}." else "Updated ${product.name}."
                onDone()
            }.onFailure {
                _message.value = it.localizedMessage ?: "Could not save product."
            }
            _busy.value = false
        }
    }

    fun adjustStock(pickleId: String, newQty: Long) {
        viewModelScope.launch {
            pickleRepository.adjustStock(pickleId, newQty)
                .onFailure { _message.value = it.localizedMessage ?: "Failed to update stock." }
        }
    }

    fun toggleAvailability(pickleId: String, available: Boolean) {
        viewModelScope.launch {
            pickleRepository.toggleAvailability(pickleId, available)
                .onFailure { _message.value = it.localizedMessage ?: "Failed to update availability." }
        }
    }

    fun deleteProduct(pickle: PickleProduct) {
        viewModelScope.launch {
            pickleRepository.deletePickle(pickle.id)
                .onSuccess { _message.value = "Removed ${pickle.name}." }
                .onFailure { _message.value = it.localizedMessage ?: "Failed to delete product." }
        }
    }

    fun updateOrderStatus(order: CustomerOrder, newStatus: OrderStatus) {
        val catalog = (inventoryState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            orderRepository.updateOrderStatus(order, newStatus, catalog)
                .onSuccess {
                    val stockNote = if (!order.stockDeducted &&
                        (newStatus == OrderStatus.PACKING || newStatus == OrderStatus.OUT_FOR_DELIVERY || newStatus == OrderStatus.DELIVERED)
                    ) " & stock deducted" else ""
                    _message.value = "Order marked ${newStatus.label}$stockNote."
                }
                .onFailure { _message.value = it.localizedMessage ?: "Failed to update order status." }
        }
    }
}
