package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartItem
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.ProductCategory
import com.example.data.StoreOrder
import com.example.data.StoreProduct
import com.example.data.StoreProfile
import com.example.data.StoreRepository
import com.google.firebase.auth.FirebaseUser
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class StoreTab {
    SHOP, PRICING, ORDERS
}

class StoreViewModel(
    private val repository: StoreRepository,
    private val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<StoreProfile>> = repository.observeStoreProfile(currentUserId)
        .map { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing store profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load store profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val productsState: StateFlow<UiState<List<StoreProduct>>> = repository.observeProducts(currentUserId)
        .map<List<StoreProduct>, UiState<List<StoreProduct>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing products", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load products"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val ordersState: StateFlow<UiState<List<StoreOrder>>> = repository.observeOrders(currentUserId)
        .map<List<StoreOrder>, UiState<List<StoreOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing orders", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _activeTab = MutableStateFlow(StoreTab.SHOP)
    val activeTab: StateFlow<StoreTab> = _activeTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ProductCategory?>(null)
    val selectedCategory: StateFlow<ProductCategory?> = _selectedCategory.asStateFlow()

    private val _selectedOrderFilter = MutableStateFlow<OrderStatus?>(null)
    val selectedOrderFilter: StateFlow<OrderStatus?> = _selectedOrderFilter.asStateFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun initializeProfileIfNeeded(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureStoreProfileExists(user)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to initialize store" }
        }
    }

    fun selectTab(tab: StoreTab) {
        _activeTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ProductCategory?) {
        _selectedCategory.value = category
    }

    fun selectOrderFilter(status: OrderStatus?) {
        _selectedOrderFilter.value = status
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun addToCart(product: StoreProduct) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val item = current[idx]
            current[idx] = item.copy(quantity = (item.quantity + 1).coerceAtMost(99))
        } else {
            current.add(CartItem(product, 1))
        }
        _cart.value = current
        _toastMessage.value = "${product.name} added to cart"
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx >= 0) {
            val updatedQty = current[idx].quantity + delta
            if (updatedQty <= 0) {
                current.removeAt(idx)
            } else {
                current[idx] = current[idx].copy(quantity = updatedQty.coerceAtMost(99))
            }
            _cart.value = current
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    suspend fun importPickerImage(context: Context, uri: Uri): String? {
        return repository.copyPickerImageToInternalStorage(context, uri)
    }

    fun saveProduct(
        existingId: String?,
        name: String,
        description: String,
        category: ProductCategory,
        supplierSource: String,
        supplierPrice: Double,
        sellingPrice: Double,
        stockQty: Long,
        imageUri: String?,
        active: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            repository.saveProduct(
                userId = currentUserId,
                existingId = existingId,
                name = name,
                description = description,
                category = category,
                supplierSource = supplierSource,
                supplierPrice = supplierPrice,
                sellingPrice = sellingPrice,
                stockQty = stockQty,
                imageUri = imageUri,
                active = active
            ).onSuccess {
                _toastMessage.value = if (existingId == null) {
                    "Product listed at ₹${sellingPrice.toInt()}!"
                } else {
                    "Price & product updated!"
                }
                onComplete()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save product"
            }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(currentUserId, productId)
                .onSuccess { _toastMessage.value = "Product removed" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        paymentMethod: PaymentMethod,
        onSuccess: (String) -> Unit
    ) {
        val currentCart = _cart.value
        if (currentCart.isEmpty()) return
        viewModelScope.launch {
            repository.placeOrder(
                userId = currentUserId,
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                paymentMethod = paymentMethod,
                cartItems = currentCart
            ).onSuccess { orderNumber ->
                _cart.value = emptyList()
                _toastMessage.value = "Order $orderNumber placed! Check Orders tab."
                onSuccess(orderNumber)
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to place order"
            }
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(currentUserId, orderId, newStatus)
                .onSuccess { _toastMessage.value = "Order marked ${newStatus.label}" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update order" }
        }
    }

    fun updateStoreSettings(
        storeName: String,
        ownerName: String,
        phone: String,
        defaultMarginPercent: Long,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateStoreProfile(
                userId = currentUserId,
                storeName = storeName,
                ownerName = ownerName,
                phone = phone,
                defaultMarginPercent = defaultMarginPercent
            ).onSuccess {
                _toastMessage.value = "Store settings saved"
                onSuccess()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save store settings"
            }
        }
    }

    companion object {
        private const val TAG = "StoreVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
