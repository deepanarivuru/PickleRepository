package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CartItem
import com.example.data.model.FREE_DELIVERY_THRESHOLD_INR
import com.example.data.model.PickleCategory
import com.example.data.model.PickleProduct
import com.example.data.model.STANDARD_DELIVERY_FEE_INR
import com.example.data.model.SpiceLevel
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CatalogFilter(val label: String) {
    ALL("All"),
    VEG("Veg"),
    NON_VEG("Non-Veg"),
    BESTSELLERS("Bestsellers")
}

data class CheckoutFormState(
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val lastPlacedOrderId: String? = null
)

class ShopViewModel(
    private val pickleRepository: PickleRepository,
    private val orderRepository: OrderRepository,
    private val defaultDisplayName: String
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(CatalogFilter.ALL)
    val selectedFilter: StateFlow<CatalogFilter> = _selectedFilter.asStateFlow()

    private val _selectedSpice = MutableStateFlow<SpiceLevel?>(null)
    val selectedSpice: StateFlow<SpiceLevel?> = _selectedSpice.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _checkoutState = MutableStateFlow(CheckoutFormState(customerName = defaultDisplayName))
    val checkoutState: StateFlow<CheckoutFormState> = _checkoutState.asStateFlow()

    val catalogState: StateFlow<UiState<List<PickleProduct>>> = pickleRepository.observePickles()
        .map<List<PickleProduct>, UiState<List<PickleProduct>>> { products ->
            UiState.Success(products)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Unable to load pickles right now."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val filteredProducts: StateFlow<UiState<List<PickleProduct>>> = combine(
        catalogState,
        _selectedFilter,
        _selectedSpice,
        _searchQuery
    ) { state, filter, spice, query ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = state.data.filter { product ->
                    product.available &&
                        when (filter) {
                            CatalogFilter.ALL -> true
                            CatalogFilter.VEG -> product.categoryEnum == PickleCategory.VEG
                            CatalogFilter.NON_VEG -> product.categoryEnum == PickleCategory.NON_VEG
                            CatalogFilter.BESTSELLERS -> product.featured
                        } &&
                        (spice == null || product.spiceEnum == spice) &&
                        (q.isEmpty() ||
                            product.name.lowercase().contains(q) ||
                            product.description.lowercase().contains(q))
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    val cartSubtotalInr: StateFlow<Int> = _cartItems
        .map { items -> items.sumOf { it.lineTotalInr } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val cartDeliveryFeeInr: StateFlow<Int> = cartSubtotalInr
        .map { subtotal ->
            if (subtotal == 0 || subtotal >= FREE_DELIVERY_THRESHOLD_INR) 0 else STANDARD_DELIVERY_FEE_INR
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val cartCount: StateFlow<Int> = _cartItems
        .map { items -> items.sumOf { it.quantity } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    init {
        viewModelScope.launch {
            val saved = orderRepository.getSavedUserProfile()
            if (saved != null) {
                _checkoutState.update { current ->
                    current.copy(
                        customerName = current.customerName.ifBlank { saved.displayName },
                        phone = current.phone.ifBlank { saved.phone.orEmpty() },
                        address = current.address.ifBlank { saved.defaultAddress.orEmpty() }
                    )
                }
            }
        }
    }

    fun selectFilter(filter: CatalogFilter) {
        _selectedFilter.value = filter
    }

    fun toggleSpiceFilter(spice: SpiceLevel) {
        _selectedSpice.update { current -> if (current == spice) null else spice }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addToCart(pickle: PickleProduct, weightGrams: Int, quantity: Int) {
        if (quantity <= 0 || pickle.stockQty <= 0) return
        _cartItems.update { current ->
            val key = "${pickle.id}_$weightGrams"
            val existing = current.firstOrNull { it.key == key }
            val maxAllowed = pickle.stockQty.toInt().coerceAtLeast(1)
            if (existing != null) {
                current.map {
                    if (it.key == key) it.copy(quantity = (it.quantity + quantity).coerceAtMost(maxAllowed))
                    else it
                }
            } else {
                current + CartItem(pickle, weightGrams, quantity.coerceAtMost(maxAllowed))
            }
        }
    }

    fun updateCartItemQuantity(key: String, newQty: Int) {
        _cartItems.update { current ->
            if (newQty <= 0) {
                current.filterNot { it.key == key }
            } else {
                current.map { item ->
                    if (item.key == key) {
                        val maxAllowed = item.pickle.stockQty.toInt().coerceAtLeast(1)
                        item.copy(quantity = newQty.coerceAtMost(maxAllowed))
                    } else item
                }
            }
        }
    }

    fun removeCartItem(key: String) {
        _cartItems.update { current -> current.filterNot { it.key == key } }
    }

    fun updateCustomerName(value: String) {
        _checkoutState.update { it.copy(customerName = value, errorMessage = null) }
    }

    fun updatePhone(value: String) {
        _checkoutState.update { it.copy(phone = value.filter { ch -> ch.isDigit() }.take(10), errorMessage = null) }
    }

    fun updateAddress(value: String) {
        _checkoutState.update { it.copy(address = value, errorMessage = null) }
    }

    fun updateNotes(value: String) {
        _checkoutState.update { it.copy(notes = value.take(200), errorMessage = null) }
    }

    fun clearOrderSuccess() {
        _checkoutState.update { it.copy(lastPlacedOrderId = null) }
    }

    fun placeOrder(onSuccess: () -> Unit) {
        val items = _cartItems.value
        val form = _checkoutState.value
        if (items.isEmpty()) {
            _checkoutState.update { it.copy(errorMessage = "Add at least one pickle jar to your cart.") }
            return
        }
        if (form.customerName.trim().length < 2) {
            _checkoutState.update { it.copy(errorMessage = "Please enter your full name.") }
            return
        }
        if (form.phone.length < 10) {
            _checkoutState.update { it.copy(errorMessage = "Please enter a valid 10-digit mobile number.") }
            return
        }
        if (form.address.trim().length < 8) {
            _checkoutState.update { it.copy(errorMessage = "Please enter your complete delivery address.") }
            return
        }

        _checkoutState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = orderRepository.placeOrder(
                customerName = form.customerName,
                phone = form.phone,
                deliveryAddress = form.address,
                notes = form.notes,
                cartItems = items
            )
            result.onSuccess { orderId ->
                _cartItems.value = emptyList()
                _checkoutState.update {
                    it.copy(
                        isSubmitting = false,
                        notes = "",
                        errorMessage = null,
                        lastPlacedOrderId = orderId
                    )
                }
                onSuccess()
            }.onFailure { error ->
                _checkoutState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = error.localizedMessage ?: "Could not place order. Please try again."
                    )
                }
            }
        }
    }
}
