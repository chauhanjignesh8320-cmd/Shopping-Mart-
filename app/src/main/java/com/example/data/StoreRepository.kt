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

    suspend fun ensureFeaturedPoloSeeded(context: Context, isAdmin: Boolean): Result<Boolean> {
        if (!isAdmin) return Result.success(false)
        val prefs = context.applicationContext.getSharedPreferences(SEED_PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_POLO_V1_SEEDED, false)) return Result.success(false)

        val prodRef = db.collection("products").document(FEATURED_POLO_ID)
        val costRef = db.collection("productCosts").document(FEATURED_POLO_ID)
        return try {
            val uid = requireUserId()
            val existing = prodRef.get().await()
            if (existing.exists()) {
                prefs.edit().putBoolean(KEY_POLO_V1_SEEDED, true).apply()
                return Result.success(false)
            }

            val dataUri = withContext(Dispatchers.IO) {
                context.resources.openRawResource(R.drawable.prod_premium_polo_tshirt).use { input ->
                    val bytes = input.readBytes()
                    "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                }
            }.take(240_000)

            val product = StoreProduct(
                ownerUid = uid,
                name = "Premium Polo T-Shirt (Red)",
                description = FEATURED_POLO_DESCRIPTION,
                category = ProductCategory.FASHION.name,
                sellingPrice = 399.0,
                stockQty = 25L,
                imageUri = dataUri,
                active = true
            )
            val cost = ProductCost(
                ownerUid = uid,
                supplierSource = "Set wholesale cost",
                supplierPrice = 0.0
            )
            val batch = db.batch()
            batch.set(prodRef, product.toCreateMap())
            batch.set(costRef, cost.toWriteMap())
            batch.commit().await()

            prefs.edit().putBoolean(KEY_POLO_V1_SEEDED, true).apply()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, prodRef.path)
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
        upiId: String,
        defaultMarginPercent: Long
    ): Result<Unit> {
        val docPath = "stores/$STORE_DOC_ID"
        return try {
            requireUserId()
            val docRef = db.collection("stores").document(STORE_DOC_ID)
            val snap = docRef.get().await()
            val cleanUpi = upiId.trim().take(80)
            if (!snap.exists()) {
                val profile = StoreProfile(
                    storeName = storeName.trim().take(60).ifBlank { "MarginMart" },
                    ownerName = ownerName.trim().take(60).ifBlank { "Store Owner" },
                    ownerEmail = ADMIN_OWNER_EMAIL,
                    phone = phone.trim().take(20),
                    upiId = cleanUpi,
                    defaultMarginPercent = defaultMarginPercent.coerceIn(0L, 500L)
                )
                docRef.set(profile.toCreateMap()).await()
            } else {
                docRef.update(
                    mapOf(
                        "storeName" to storeName.trim().take(60).ifBlank { "MarginMart" },
                        "ownerName" to ownerName.trim().take(60).ifBlank { "Store Owner" },
                        "phone" to phone.trim().take(20),
                        "upiId" to cleanUpi,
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

    suspend fun ensureUserWalletExists(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = firebaseUser.uid
        val docPath = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch" }
            val walletRef = db.collection("users").document(uid)
            val snap = walletRef.get().await()
            if (!snap.exists()) {
                val displayName = firebaseUser.displayName?.trim()?.take(60)?.ifBlank { "Shopper" } ?: "Shopper"
                val code = generateReferralCode(uid)
                val codeRef = db.collection("referralCodes").document(code)
                val codeSnap = codeRef.get().await()
                val wallet = UserWallet(
                    userId = uid,
                    displayName = displayName,
                    referralCode = code
                )
                val batch = db.batch()
                batch.set(walletRef, wallet.toCreateMap())
                if (!codeSnap.exists()) {
                    batch.set(
                        codeRef,
                        ReferralCodeDoc(
                            ownerUid = uid,
                            ownerName = displayName,
                            code = code
                        ).toCreateMap()
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserWallet(userId: String): Flow<UserWallet?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeMyReferralClaim(userId: String): Flow<ReferralClaim?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "referrals/$userId"
        emitAll(
            db.collection("referrals").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(ReferralClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeAllReferralClaims(): Flow<List<ReferralClaim>> = flow {
        val path = "referrals"
        emitAll(
            db.collection("referrals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReferralClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun submitReferralCode(
        userDisplayName: String,
        rawCode: String
    ): Result<String> {
        val code = rawCode.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(16)
        if (code.length < 6) {
            return Result.failure(IllegalArgumentException("Enter a valid referral code"))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val claimRef = db.collection("referrals").document(uid)
        return try {
            val existingClaim = claimRef.get().await()
            if (existingClaim.exists()) {
                return Result.failure(IllegalStateException("You have already used a referral code"))
            }
            val codeSnap = db.collection("referralCodes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Referral code not found"))
            }
            val referrerUid = codeSnap.getString("ownerUid") ?: ""
            val referrerName = codeSnap.getString("ownerName") ?: "Friend"
            if (referrerUid.isBlank() || referrerUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot use your own referral code"))
            }
            claimRef.set(
                mapOf(
                    "referredUid" to uid,
                    "referredName" to userDisplayName.trim().take(60).ifBlank { "Shopper" },
                    "referrerUid" to referrerUid,
                    "referrerName" to referrerName.trim().take(60).ifBlank { "Friend" },
                    "referralCode" to code,
                    "bonusPoints" to REFERRAL_BONUS_POINTS,
                    "status" to ReferralStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(referrerName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, claimRef.path)
            Result.failure(e)
        }
    }

    suspend fun approveReferral(claim: ReferralClaim): Result<Unit> {
        val docPath = "referrals/${claim.referredUid}"
        return try {
            requireUserId()
            db.runTransaction { tx ->
                val claimRef = db.collection("referrals").document(claim.referredUid)
                val claimSnap = tx.get(claimRef)
                if (!claimSnap.exists() || claimSnap.getString("status") != ReferralStatus.PENDING.name) {
                    throw IllegalStateException("Referral is no longer pending")
                }
                val bonus = claim.bonusPoints.coerceAtLeast(0L)
                val referrerRef = db.collection("users").document(claim.referrerUid)
                val referredRef = db.collection("users").document(claim.referredUid)

                val referrerSnap = tx.get(referrerRef)
                val referredSnap = tx.get(referredRef)

                tx.update(
                    claimRef,
                    mapOf(
                        "status" to ReferralStatus.APPROVED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (referrerSnap.exists()) {
                    val curPts = referrerSnap.getLong("rewardPoints") ?: 0L
                    val curRefs = referrerSnap.getLong("totalReferrals") ?: 0L
                    tx.update(
                        referrerRef,
                        mapOf(
                            "rewardPoints" to (curPts + bonus).coerceAtMost(1_000_000L),
                            "totalReferrals" to (curRefs + 1L).coerceAtMost(100_000L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (referredSnap.exists()) {
                    val curPts = referredSnap.getLong("rewardPoints") ?: 0L
                    tx.update(
                        referredRef,
                        mapOf(
                            "rewardPoints" to (curPts + bonus).coerceAtMost(1_000_000L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectReferral(referredUid: String): Result<Unit> {
        val docPath = "referrals/$referredUid"
        return try {
            requireUserId()
            db.collection("referrals").document(referredUid)
                .update(
                    mapOf(
                        "status" to ReferralStatus.REJECTED.name,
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

    companion object {
        private const val SEED_PREFS_NAME = "marginmart_seed_prefs"
        private const val KEY_POLO_V1_SEEDED = "polo_tshirt_v1_seeded"
        private const val FEATURED_POLO_ID = "prod_premium_polo_tshirt_red"
        private const val FEATURED_POLO_DESCRIPTION =
            "Stylish Red Premium Polo T-Shirt with contrast black tipped collar and sleeves.\n" +
                "• Premium quality fabric — soft & comfortable\n" +
                "• Breathable & lightweight for everyday wear\n" +
                "• Durable & long lasting stitching\n" +
                "• Comfort fit • Best quality • Fast delivery • Easy return"
    }
}
