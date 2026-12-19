package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_OWNER_EMAIL
import com.example.data.AdminProductItem
import com.example.data.CartItem
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.ProductCategory
import com.example.data.ProductCost
import com.example.data.ReferralClaim
import com.example.data.StoreOrder
import com.example.data.StoreProduct
import com.example.data.StoreProfile
import com.example.data.StoreRepository
import com.example.data.UserWallet
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class StoreTab {
    SHOP, CATEGORIES, PRICING, ORDERS, REFER
}

class StoreViewModel(
    private val repository: StoreRepository,
    private val currentUserId: String,
    val isAdmin: Boolean
) : ViewModel() {

    val profileState: StateFlow<UiState<StoreProfile>> = repository.observeSharedStoreProfile()
        .map<StoreProfile?, UiState<StoreProfile>> { profile ->
            UiState.Success(
                profile ?: StoreProfile(
                    storeName = "MarginMart",
                    ownerName = "MarginMart Store",
                    ownerEmail = ADMIN_OWNER_EMAIL,
                    phone = "",
                    defaultMarginPercent = 25L
                )
            )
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

    val productsState: StateFlow<UiState<List<StoreProduct>>> = repository.observeSharedProducts()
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

    val productCostsState: StateFlow<Map<String, ProductCost>> = (
        if (isAdmin) repository.observeProductCosts()
        else flowOf(emptyMap())
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing product costs", firestoreError ?: error)
            emit(emptyMap())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap()
        )

    val adminProductsState: StateFlow<List<AdminProductItem>> = combine(
        productsState,
        productCostsState
    ) { pState, costs ->
        val list = (pState as? UiState.Success)?.data ?: emptyList()
        list.map { prod ->
            val cost = costs[prod.id]
            AdminProductItem(
                product = prod,
                supplierSource = cost?.supplierSource ?: "",
                supplierPrice = cost?.supplierPrice ?: 0.0
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    private var initialOrdersLoaded = false
    private val seenOrderIds = mutableSetOf<String>()
    private val _latestNewOrderAlert = MutableStateFlow<StoreOrder?>(null)
    val latestNewOrderAlert: StateFlow<StoreOrder?> = _latestNewOrderAlert.asStateFlow()

    val ordersState: StateFlow<UiState<List<StoreOrder>>> = repository.observeOrders(currentUserId, isAdmin)
        .map<List<StoreOrder>, UiState<List<StoreOrder>>> { orders ->
            if (isAdmin) {
                if (!initialOrdersLoaded) {
                    orders.forEach { if (it.id.isNotBlank()) seenOrderIds.add(it.id) }
                    initialOrdersLoaded = true
                } else {
                    val freshOrder = orders.firstOrNull {
                        it.id.isNotBlank() &&
                            !seenOrderIds.contains(it.id) &&
                            it.status == OrderStatus.NEW.name
                    }
                    orders.forEach { if (it.id.isNotBlank()) seenOrderIds.add(it.id) }
                    if (freshOrder != null) {
                        _latestNewOrderAlert.value = freshOrder
                    }
                }
            }
            UiState.Success(orders)
        }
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

    val walletState: StateFlow<UserWallet?> = repository.observeUserWallet(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user wallet", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val myReferralState: StateFlow<ReferralClaim?> = repository.observeMyReferralClaim(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing my referral claim", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val allReferralsState: StateFlow<List<ReferralClaim>> = (
        if (isAdmin) repository.observeAllReferralClaims()
        else flowOf(emptyList())
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing all referrals", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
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

    fun initializeStoreIfNeeded(context: Context, user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureUserWalletExists(user)
                .onFailure { Log.w(TAG, "Failed to initialize user wallet", it) }
            if (isAdmin) {
                repository.ensureSharedStoreExists(user, isAdmin = true)
                    .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to initialize store" }
                repository.ensureFeaturedPoloSeeded(context, isAdmin = true)
                    .onSuccess { seeded ->
                        if (seeded) {
                            _toastMessage.value = "Premium Polo T-Shirt (₹399) added to your store!"
                        }
                    }
                    .onFailure { Log.w(TAG, "Failed to seed featured polo shirt", it) }
            }
        }
    }

    fun selectTab(tab: StoreTab) {
        if (!isAdmin && tab == StoreTab.PRICING) return
        _activeTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ProductCategory?) {
        _selectedCategory.value = category
    }

    fun browseCategory(category: ProductCategory?, keyword: String = "") {
        _selectedCategory.value = category
        _searchQuery.value = keyword
        _activeTab.value = StoreTab.SHOP
    }

    fun selectOrderFilter(status: OrderStatus?) {
        _selectedOrderFilter.value = status
    }

    fun dismissNewOrderAlert() {
        _latestNewOrderAlert.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun notifyMessage(message: String) {
        _toastMessage.value = message
    }

    fun submitReferralCode(displayName: String, rawCode: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.submitReferralCode(displayName, rawCode)
                .onSuccess { referrerName ->
                    _toastMessage.value = "Referral code applied! Pending approval from store owner ($referrerName)."
                }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Could not apply referral code"
                }
            onDone()
        }
    }

    fun approveReferral(claim: ReferralClaim) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.approveReferral(claim)
                .onSuccess {
                    _toastMessage.value = "Approved! +${claim.bonusPoints} pts added to both users."
                }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Failed to approve referral"
                }
        }
    }

    fun rejectReferral(referredUid: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.rejectReferral(referredUid)
                .onSuccess { _toastMessage.value = "Referral marked rejected" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to reject referral" }
        }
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

    suspend fun importPickerImage(context: Context, uri: Uri): String? {
        val dataUri = repository.compressPickerImageToDataUri(context, uri)
        if (dataUri == null) {
            _toastMessage.value = "Could not compress image. Try a smaller photo or paste an Image URL."
        }
        return dataUri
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
        if (!isAdmin) return
        viewModelScope.launch {
            repository.saveProduct(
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
                    "Product live for all customers at ₹${sellingPrice.toInt()}!"
                } else {
                    "Price & product updated for everyone!"
                }
                onComplete()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save product"
            }
        }
    }

    fun deleteProduct(productId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.deleteProduct(productId)
                .onSuccess { _toastMessage.value = "Product removed from store" }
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
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                paymentMethod = paymentMethod,
                cartItems = currentCart
            ).onSuccess { orderNumber ->
                _cart.value = emptyList()
                _toastMessage.value = "Order $orderNumber sent to store! Check Orders tab."
                onSuccess(orderNumber)
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to place order"
            }
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus)
                .onSuccess { _toastMessage.value = "Order marked ${newStatus.label}" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update order" }
        }
    }

    fun updateStoreSettings(
        storeName: String,
        ownerName: String,
        phone: String,
        upiId: String,
        defaultMarginPercent: Long,
        onSuccess: () -> Unit
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.updateStoreProfile(
                storeName = storeName,
                ownerName = ownerName,
                phone = phone,
                upiId = upiId,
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
