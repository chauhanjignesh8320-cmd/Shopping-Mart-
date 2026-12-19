package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONArray
import org.json.JSONObject

const val STORE_DOC_ID = "main"
const val ADMIN_OWNER_EMAIL = "chauhanjignesh8320@gmail.com"
const val REFERRAL_BONUS_POINTS = 50L

enum class ReferralStatus(val label: String) {
    PENDING("Pending Approval"),
    APPROVED("Approved • +50 pts"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): ReferralStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

fun generateReferralCode(uid: String): String {
    val clean = uid.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
    val suffix = clean.takeLast(6).padStart(6, 'X')
    return "MM$suffix"
}

enum class ProductCategory(val displayName: String) {
    FASHION("Fashion"),
    KITCHEN("Kitchen"),
    BEAUTY("Beauty"),
    ELECTRONICS("Electronics"),
    HOME("Home Decor"),
    ACCESSORIES("Accessories");

    companion object {
        fun fromRaw(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: FASHION
    }
}

enum class OrderStatus(val label: String) {
    NEW("New Order"),
    CONFIRMED("Confirmed"),
    SHIPPED("Shipped"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class PaymentMethod(val label: String) {
    COD("Cash on Delivery"),
    UPI_REF("UPI / Online");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: COD
    }
}

@Keep
@IgnoreExtraProperties
data class StoreProfile(
    @DocumentId val id: String = "",
    val storeName: String = "MarginMart",
    val ownerName: String = "MarginMart Owner",
    val ownerEmail: String = ADMIN_OWNER_EMAIL,
    val phone: String = "",
    val upiId: String = "",
    val defaultMarginPercent: Long = 25L,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "storeName" to storeName.trim().take(60).ifBlank { "MarginMart" },
        "ownerName" to ownerName.trim().take(60).ifBlank { "Store Owner" },
        "ownerEmail" to ADMIN_OWNER_EMAIL,
        "phone" to phone.trim().take(20),
        "upiId" to upiId.trim().take(80),
        "defaultMarginPercent" to defaultMarginPercent.coerceIn(0L, 500L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StoreProduct(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = ProductCategory.FASHION.name,
    val sellingPrice: Double = 0.0,
    val stockQty: Long = 10L,
    val imageUri: String? = null,
    val active: Boolean = true,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "ownerUid" to ownerUid,
            "name" to name.trim().take(100),
            "description" to description.trim().take(500),
            "category" to ProductCategory.fromRaw(category).name,
            "sellingPrice" to sellingPrice.coerceIn(1.0, 1_000_000.0),
            "stockQty" to stockQty.coerceIn(0L, 100_000L),
            "imageUri" to imageUri?.trim()?.take(240_000)?.takeIf { it.isNotBlank() },
            "active" to active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class ProductCost(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val supplierSource: String = "",
    val supplierPrice: Double = 0.0,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "supplierSource" to supplierSource.trim().take(80),
        "supplierPrice" to supplierPrice.coerceIn(0.0, 1_000_000.0),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class AdminProductItem(
    val product: StoreProduct,
    val supplierSource: String = "",
    val supplierPrice: Double = 0.0
) {
    val profitPerUnit: Double
        get() = product.sellingPrice - supplierPrice
}

@Keep
@IgnoreExtraProperties
data class StoreOrder(
    @DocumentId val id: String = "",
    val customerUid: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val paymentMethod: String = PaymentMethod.COD.name,
    val itemSummary: String = "",
    val lineItemsJson: String = "[]",
    val totalItemsCount: Long = 1L,
    val sellingTotal: Double = 0.0,
    val status: String = OrderStatus.NEW.name,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartItem(
    val product: StoreProduct,
    val quantity: Int = 1
)

fun encodeLineItemsJson(cartItems: List<CartItem>): String {
    val arr = JSONArray()
    cartItems.forEach { item ->
        val obj = JSONObject()
        obj.put("productId", item.product.id)
        obj.put("qty", item.quantity)
        arr.put(obj)
    }
    return arr.toString().take(2000)
}

fun calculateOrderProfit(order: StoreOrder, costsByProductId: Map<String, ProductCost>): Double {
    return try {
        val arr = JSONArray(order.lineItemsJson)
        var supplierTotal = 0.0
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val pid = obj.optString("productId", "")
            val qty = obj.optInt("qty", 0).coerceAtLeast(0)
            val cost = costsByProductId[pid]?.supplierPrice ?: 0.0
            supplierTotal += cost * qty
        }
        order.sellingTotal - supplierTotal
    } catch (_: Exception) {
        0.0
    }
}

@Keep
@IgnoreExtraProperties
data class UserWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Shopper",
    val referralCode: String = "",
    val rewardPoints: Long = 0L,
    val totalReferrals: Long = 0L,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.trim().take(60).ifBlank { "Shopper" },
        "referralCode" to referralCode,
        "rewardPoints" to 0L,
        "totalReferrals" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ReferralCodeDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "Shopper",
    val code: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "ownerName" to ownerName.trim().take(60).ifBlank { "Shopper" },
        "code" to code,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ReferralClaim(
    @DocumentId val id: String = "",
    val referredUid: String = "",
    val referredName: String = "Shopper",
    val referrerUid: String = "",
    val referrerName: String = "Friend",
    val referralCode: String = "",
    val bonusPoints: Long = REFERRAL_BONUS_POINTS,
    val status: String = ReferralStatus.PENDING.name,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
)

