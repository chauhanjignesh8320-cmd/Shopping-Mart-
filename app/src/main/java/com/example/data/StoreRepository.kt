package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.random.Random

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureStoreProfileExists(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = firebaseUser.uid
        val docPath = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val owner = firebaseUser.displayName?.trim()?.take(60)?.ifBlank { "Store Owner" } ?: "Store Owner"
                val firstName = owner.split(" ").firstOrNull()?.take(20) ?: "My"
                val profile = StoreProfile(
                    userId = uid,
                    storeName = "$firstName's Mart",
                    ownerName = owner,
                    phone = "",
                    defaultMarginPercent = 25L
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeStoreProfile(userId: String): Flow<StoreProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(StoreProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProducts(userId: String): Flow<List<StoreProduct>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/products"
        emitAll(
            db.collection("users").document(userId).collection("products")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<StoreOrder>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/orders"
        emitAll(
            db.collection("users").document(userId).collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateStoreProfile(
        userId: String,
        storeName: String,
        ownerName: String,
        phone: String,
        defaultMarginPercent: Long
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).update(
                mapOf(
                    "storeName" to storeName.trim().take(60).ifBlank { "My Reseller Store" },
                    "ownerName" to ownerName.trim().take(60).ifBlank { "Store Owner" },
                    "phone" to phone.trim().take(20),
                    "defaultMarginPercent" to defaultMarginPercent.coerceIn(0L, 500L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
        userId: String,
        existingId: String?,
        name: String,
        description: String,
        category: ProductCategory,
        supplierSource: String,
        supplierPrice: Double,
        sellingPrice: Double,
        stockQty: Long,
        imageUri: String?,
        active: Boolean
    ): Result<Unit> {
        val cleanName = name.trim().take(100)
        require(cleanName.isNotEmpty()) { "Product name is required" }
        require(sellingPrice >= 1.0) { "Selling price must be at least ₹1" }
        var docPath = "users/$userId/products"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val productsCol = db.collection("users").document(uid).collection("products")
            if (existingId.isNullOrBlank()) {
                val docRef = productsCol.document()
                docPath = docRef.path
                val product = StoreProduct(
                    userId = uid,
                    name = cleanName,
                    description = description.trim().take(500),
                    category = category.name,
                    supplierSource = supplierSource.trim().take(80),
                    supplierPrice = supplierPrice.coerceIn(0.0, 1_000_000.0),
                    sellingPrice = sellingPrice.coerceIn(1.0, 1_000_000.0),
                    stockQty = stockQty.coerceIn(0L, 100_000L),
                    imageUri = imageUri?.trim()?.take(1000)?.takeIf { it.isNotBlank() },
                    active = active
                )
                docRef.set(product.toCreateMap()).await()
            } else {
                val docRef = productsCol.document(existingId)
                docPath = docRef.path
                val updateMap = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "description" to description.trim().take(500),
                    "category" to category.name,
                    "supplierSource" to supplierSource.trim().take(80),
                    "supplierPrice" to supplierPrice.coerceIn(0.0, 1_000_000.0),
                    "sellingPrice" to sellingPrice.coerceIn(1.0, 1_000_000.0),
                    "stockQty" to stockQty.coerceIn(0L, 100_000L),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val cleanImage = imageUri?.trim()?.take(1000)?.takeIf { it.isNotBlank() }
                if (cleanImage != null) {
                    updateMap["imageUri"] = cleanImage
                }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        val docPath = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(productId.isNotBlank()) { "Product ID required" }
            db.collection("users").document(uid).collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        userId: String,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        paymentMethod: PaymentMethod,
        cartItems: List<CartItem>
    ): Result<String> {
        val cleanName = customerName.trim().take(60)
        val cleanPhone = customerPhone.trim().take(20)
        val cleanAddress = deliveryAddress.trim().take(250)
        require(cleanName.isNotEmpty()) { "Customer name is required" }
        require(cleanPhone.length >= 6) { "Enter a valid phone number" }
        require(cleanAddress.length >= 4) { "Enter complete delivery address" }
        require(cartItems.isNotEmpty()) { "Cart is empty" }

        var docPath = "users/$userId/orders"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val orderNum = "ORD-${Random.nextInt(1000, 9999)}"
            val summary = cartItems.joinToString(", ") { "${it.product.name} x${it.quantity}" }.take(300)
            val totalQty = cartItems.sumOf { it.quantity.toLong() }.coerceIn(1L, 1000L)
            val supplierTotal = cartItems.sumOf { it.product.supplierPrice * it.quantity }.coerceIn(0.0, 10_000_000.0)
            val sellingTotal = cartItems.sumOf { it.product.sellingPrice * it.quantity }.coerceIn(1.0, 10_000_000.0)
            val profitTotal = (sellingTotal - supplierTotal).coerceIn(-1_000_000.0, 10_000_000.0)

            val docRef = db.collection("users").document(uid).collection("orders").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "orderNumber" to orderNum,
                    "customerName" to cleanName,
                    "customerPhone" to cleanPhone,
                    "deliveryAddress" to cleanAddress,
                    "paymentMethod" to paymentMethod.name,
                    "itemSummary" to summary,
                    "totalItemsCount" to totalQty,
                    "supplierTotal" to supplierTotal,
                    "sellingTotal" to sellingTotal,
                    "profitTotal" to profitTotal,
                    "status" to OrderStatus.NEW.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(orderNum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(userId: String, orderId: String, newStatus: OrderStatus): Result<Unit> {
        val docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(orderId.isNotBlank()) { "Order ID required" }
            db.collection("users").document(uid).collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun copyPickerImageToInternalStorage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val imagesDir = File(context.filesDir, "product_images").apply { mkdirs() }
                val destFile = File(imagesDir, "prod_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
            } catch (_: Exception) {
                null
            }
        }
}
