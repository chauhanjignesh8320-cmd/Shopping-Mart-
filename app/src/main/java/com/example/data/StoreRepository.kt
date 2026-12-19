package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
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
import java.io.ByteArrayOutputStream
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

    suspend fun ensureSharedStoreExists(firebaseUser: FirebaseUser, isAdmin: Boolean): Result<Unit> {
        if (!isAdmin) return Result.success(Unit)
        val docPath = "stores/$STORE_DOC_ID"
        return try {
            requireUserId()
            val docRef = db.collection("stores").document(STORE_DOC_ID)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val owner = firebaseUser.displayName?.trim()?.take(60)?.ifBlank { "MarginMart Owner" }
                    ?: "MarginMart Owner"
                val profile = StoreProfile(
                    storeName = "MarginMart",
                    ownerName = owner,
                    ownerEmail = ADMIN_OWNER_EMAIL,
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

    fun observeSharedStoreProfile(): Flow<StoreProfile?> = flow {
        val path = "stores/$STORE_DOC_ID"
        emitAll(
            db.collection("stores").document(STORE_DOC_ID)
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
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSharedProducts(): Flow<List<StoreProduct>> = flow {
        val path = "products"
        emitAll(
            db.collection("products")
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
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProductCosts(): Flow<Map<String, ProductCost>> = flow {
        val path = "productCosts"
        emitAll(
            db.collection("productCosts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProductCost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.id }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(currentUserId: String, isAdmin: Boolean): Flow<List<StoreOrder>> = flow {
        require(currentUserId.isNotBlank()) { "User ID must not be blank" }
        val path = "orders"
        val query = if (isAdmin) {
            db.collection("orders").orderBy("createdAt", Query.Direction.DESCENDING)
        } else {
            db.collection("orders")
                .whereEqualTo("customerUid", currentUserId)
        }
        emitAll(
            query
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateStoreProfile(
        storeName: String,
        ownerName: String,
        phone: String,
        defaultMarginPercent: Long
    ): Result<Unit> {
        val docPath = "stores/$STORE_DOC_ID"
        return try {
            requireUserId()
            val docRef = db.collection("stores").document(STORE_DOC_ID)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val profile = StoreProfile(
                    storeName = storeName.trim().take(60).ifBlank { "MarginMart" },
                    ownerName = ownerName.trim().take(60).ifBlank { "Store Owner" },
                    ownerEmail = ADMIN_OWNER_EMAIL,
                    phone = phone.trim().take(20),
                    defaultMarginPercent = defaultMarginPercent.coerceIn(0L, 500L)
                )
                docRef.set(profile.toCreateMap()).await()
            } else {
                docRef.update(
                    mapOf(
                        "storeName" to storeName.trim().take(60).ifBlank { "MarginMart" },
                        "ownerName" to ownerName.trim().take(60).ifBlank { "Store Owner" },
                        "phone" to phone.trim().take(20),
                        "defaultMarginPercent" to defaultMarginPercent.coerceIn(0L, 500L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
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
        val cleanImage = imageUri?.trim()?.take(240_000)?.takeIf { it.isNotBlank() }
        var docPath = "products"
        return try {
            val uid = requireUserId()
            val productsCol = db.collection("products")
            val costsCol = db.collection("productCosts")
            val targetId = if (existingId.isNullOrBlank()) productsCol.document().id else existingId
            val prodRef = productsCol.document(targetId)
            val costRef = costsCol.document(targetId)
            docPath = prodRef.path

            val costMap = ProductCost(
                ownerUid = uid,
                supplierSource = supplierSource,
                supplierPrice = supplierPrice
            ).toWriteMap()

            if (existingId.isNullOrBlank()) {
                val product = StoreProduct(
                    ownerUid = uid,
                    name = cleanName,
                    description = description.trim().take(500),
                    category = category.name,
                    sellingPrice = sellingPrice.coerceIn(1.0, 1_000_000.0),
                    stockQty = stockQty.coerceIn(0L, 100_000L),
                    imageUri = cleanImage,
                    active = active
                )
                val batch = db.batch()
                batch.set(prodRef, product.toCreateMap())
                batch.set(costRef, costMap)
                batch.commit().await()
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "description" to description.trim().take(500),
                    "category" to category.name,
                    "sellingPrice" to sellingPrice.coerceIn(1.0, 1_000_000.0),
                    "stockQty" to stockQty.coerceIn(0L, 100_000L),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanImage != null) {
                    updateMap["imageUri"] = cleanImage
                }
                val batch = db.batch()
                batch.update(prodRef, updateMap)
                batch.set(costRef, costMap)
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val docPath = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID required" }
            val batch = db.batch()
            batch.delete(db.collection("products").document(productId))
            batch.delete(db.collection("productCosts").document(productId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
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

        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val orderNum = "ORD-${Random.nextInt(1000, 9999)}"
            val summary = cartItems.joinToString(", ") { "${it.product.name} x${it.quantity}" }.take(300)
            val lineItemsJson = encodeLineItemsJson(cartItems)
            val totalQty = cartItems.sumOf { it.quantity.toLong() }.coerceIn(1L, 1000L)
            val sellingTotal = cartItems.sumOf { it.product.sellingPrice * it.quantity }.coerceIn(1.0, 10_000_000.0)

            val docRef = db.collection("orders").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "customerUid" to uid,
                    "orderNumber" to orderNum,
                    "customerName" to cleanName,
                    "customerPhone" to cleanPhone,
                    "deliveryAddress" to cleanAddress,
                    "paymentMethod" to paymentMethod.name,
                    "itemSummary" to summary,
                    "lineItemsJson" to lineItemsJson,
                    "totalItemsCount" to totalQty,
                    "sellingTotal" to sellingTotal,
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

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID required" }
            db.collection("orders").document(orderId)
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

    suspend fun compressPickerImageToDataUri(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                // Step 1: Read bounds only to avoid OOM on large camera images
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sampleSize = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sampleSize > 960) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val targetMax = 480f
                val scale = minOf(1f, targetMax / maxOf(decoded.width, decoded.height))
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).toInt().coerceAtLeast(1),
                        (decoded.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    decoded
                }

                var result: String? = null
                for (quality in listOf(72, 58, 45, 32)) {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    val dataUri = "data:image/jpeg;base64,$encoded"
                    if (dataUri.length <= 220_000) {
                        result = dataUri
                        break
                    }
                }
                if (scaled !== decoded) scaled.recycle()
                decoded.recycle()
                result
            } catch (_: Exception) {
                null
            }
        }
}
