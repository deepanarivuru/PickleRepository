package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CustomerOrder
import com.example.data.model.UiState
import com.example.data.repository.OrderRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OrdersViewModel(
    private val orderRepository: OrderRepository,
    customerId: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val ordersState: StateFlow<UiState<List<CustomerOrder>>> = orderRepository
        .observeMyOrders(customerId)
        .map<List<CustomerOrder>, UiState<List<CustomerOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Unable to load your orders."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            orderRepository.cancelOrderByCustomer(orderId)
                .onSuccess { _feedbackMessage.value = "Order cancelled." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to cancel order." }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}
