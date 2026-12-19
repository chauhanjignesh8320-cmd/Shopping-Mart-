package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CartItem
import com.example.data.PaymentMethod
import com.example.data.ProductCategory
import com.example.data.StoreProduct
import com.example.data.StoreProfile
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CardWhite
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.MagentaSoft
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumPrimary
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.SpaceGroteskMono
import java.io.File
import java.text.NumberFormat
import java.util.Locale

fun formatRupees(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }
    return "₹${nf.format(value)}"
}

@Composable
fun ProductThumbnail(
    imageUri: String?,
    category: ProductCategory,
    modifier: Modifier = Modifier
) {
    val model = remember(imageUri) {
        when {
            imageUri.isNullOrBlank() -> null
            imageUri.startsWith("data:image/") -> {
                val base64Part = imageUri.substringAfter("base64,", "")
                if (base64Part.isNotEmpty()) {
                    try {
                        Base64.decode(base64Part, Base64.DEFAULT)
                    } catch (_: Exception) {
                        null
                    }
                } else null
            }
            imageUri.startsWith("/") -> File(imageUri)
            else -> imageUri
        }
    }
    if (model != null) {
        AsyncImage(
            model = model,
            contentDescription = "Product photo",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        val bgGradient = when (category) {
            ProductCategory.FASHION -> listOf(Color(0xFFF3E5F5), Color(0xFFFCE4EC))
            ProductCategory.KITCHEN -> listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2))
            ProductCategory.BEAUTY -> listOf(Color(0xFFFCE4EC), Color(0xFFF8BBD0))
            ProductCategory.ELECTRONICS -> listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB))
            ProductCategory.HOME -> listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9))
            ProductCategory.ACCESSORIES -> listOf(Color(0xFFEDE7F6), Color(0xFFD1C4E9))
        }
        Box(
            modifier = modifier.background(Brush.linearGradient(bgGradient)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    tint = PlumPrimary.copy(alpha = 0.75f),
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = category.displayName,
                    color = PlumDeep.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun ShopTabScreen(
    isAdmin: Boolean,
    profile: StoreProfile,
    products: List<StoreProduct>,
    searchQuery: String,
    selectedCategory: ProductCategory?,
    cart: List<CartItem>,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (ProductCategory?) -> Unit,
    onAddToCart: (StoreProduct) -> Unit,
    onOpenCart: () -> Unit,
    onGoToAddProduct: () -> Unit
) {
    val context = LocalContext.current
    var selectedProduct by remember { mutableStateOf<StoreProduct?>(null) }
    val activeProducts = remember(products, searchQuery, selectedCategory) {
        products
            .filter { it.active }
            .filter { selectedCategory == null || it.category == selectedCategory.name }
            .filter {
                val q = searchQuery.trim()
                q.isEmpty() || it.name.contains(q, ignoreCase = true) || it.description.contains(q, ignoreCase = true)
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = if (maxWidth >= 600.dp) 3 else 2

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 900.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(bottom = if (cart.isNotEmpty()) 96.dp else 24.dp)
            ) {
                item {
                    // Store Hero Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .height(142.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_store_hero_banner),
                            contentDescription = "Store Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(PlumDeep.copy(alpha = 0.92f), PlumPrimary.copy(alpha = 0.55f), Color.Transparent)
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .align(Alignment.CenterStart)
                            ) {
                                Text(
                                    text = profile.storeName,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 22.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Custom-priced boutique catalog • Ready for instant orders",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search products in ${profile.storeName}...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("shop_search_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PlumPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                        ProductCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                                label = { Text(cat.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PlumPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                if (activeProducts.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = CardWhite),
                            border = BorderStroke(1.dp, BorderWarm),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    color = MagentaSoft,
                                    shape = CircleShape,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalOffer,
                                            contentDescription = null,
                                            tint = PlumPrimary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = when {
                                        products.isEmpty() && isAdmin -> "Your Store Catalog is Empty"
                                        products.isEmpty() -> "Products Coming Soon"
                                        else -> "No Matching Products"
                                    },
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when {
                                        products.isEmpty() && isAdmin -> "Add products in My Pricing, set your own custom selling price, and every customer will see them here."
                                        products.isEmpty() -> "The store owner hasn't published products yet. Please check back soon!"
                                        else -> "Try clearing your search or category filter."
                                    },
                                    color = InkSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                if (products.isEmpty() && isAdmin) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = onGoToAddProduct,
                                        colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.testTag("empty_shop_add_product_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add First Product", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val rows = activeProducts.chunked(columns)
                    items(rows.size) { rowIdx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rows[rowIdx].forEach { product ->
                                StorefrontProductCard(
                                    product = product,
                                    onClick = { selectedProduct = product },
                                    onAddToCart = { onAddToCart(product) },
                                    onShare = {
                                        val shareText = "${product.name} - Only ${formatRupees(product.sellingPrice)} at ${profile.storeName}!\n${product.description}"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Product Offer"))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rows[rowIdx].size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Sticky Floating Cart Bar
        if (cart.isNotEmpty()) {
            val totalQty = cart.sumOf { it.quantity }
            val totalSelling = cart.sumOf { it.product.sellingPrice * it.quantity }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clickable(onClick = onOpenCart)
                    .testTag("floating_cart_bar"),
                shape = RoundedCornerShape(18.dp),
                color = PlumDeep,
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "$totalQty Item${if (totalQty > 1) "s" else ""} in Cart",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = formatRupees(totalSelling),
                                color = Color.White,
                                fontFamily = SpaceGroteskMono,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp
                            )
                        }
                    }
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Checkout →",
                            color = PlumDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }

    val detailProduct = selectedProduct
    if (detailProduct != null) {
        ProductDetailSheet(
            product = detailProduct,
            storeName = profile.storeName,
            onAddToCart = {
                onAddToCart(detailProduct)
                selectedProduct = null
            },
            onShare = {
                val shareText = "${detailProduct.name} - Only ${formatRupees(detailProduct.sellingPrice)} at ${profile.storeName}!\n${detailProduct.description}"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Share Product Offer"))
            },
            onDismiss = { selectedProduct = null }
        )
    }
}

@Composable
private fun StorefrontProductCard(
    product: StoreProduct,
    onClick: () -> Unit,
    onAddToCart: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = ProductCategory.fromRaw(product.category)
    Card(
        onClick = onClick,
        modifier = modifier.testTag("shop_product_card_${product.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderWarm),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
            ) {
                ProductThumbnail(
                    imageUri = product.imageUri,
                    category = category,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.88f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share product",
                        tint = PlumPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = product.name,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                if (product.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = product.description.replace('\n', ' '),
                        color = InkSecondary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatRupees(product.sellingPrice),
                    color = PlumDeep,
                    fontFamily = SpaceGroteskMono,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
                Text(
                    text = if (product.stockQty > 0) "In Stock (${product.stockQty})" else "Out of Stock",
                    color = if (product.stockQty > 0) ProfitEmerald else InkSecondary,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onAddToCart,
                    enabled = product.stockQty > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("add_to_cart_${product.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Order / Cart", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDetailSheet(
    product: StoreProduct,
    storeName: String,
    onAddToCart: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val category = ProductCategory.fromRaw(product.category)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.05f)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                ProductThumbnail(
                    imageUri = product.imageUri,
                    category = category,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = PlumDeep.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = category.displayName,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = product.name,
                color = InkPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatRupees(product.sellingPrice),
                    color = PlumDeep,
                    fontFamily = SpaceGroteskMono,
                    fontWeight = FontWeight.Black,
                    fontSize = 26.sp
                )
                Surface(
                    color = if (product.stockQty > 0) ProfitEmeraldBg else SoftSurface,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (product.stockQty > 0) "In Stock (${product.stockQty})" else "Out of Stock",
                        color = if (product.stockQty > 0) ProfitEmerald else InkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                color = SoftSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "PRODUCT DETAILS • $storeName",
                        color = InkSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = product.description.ifBlank { "Quality product available for instant delivery." },
                        color = InkPrimary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MagentaSoft)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share product",
                        tint = PlumPrimary
                    )
                }
                Button(
                    onClick = onAddToCart,
                    enabled = product.stockQty > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitEmerald),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_add_to_cart_${product.id}")
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Order Now (${formatRupees(product.sellingPrice)})", fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutSheet(
    cart: List<CartItem>,
    storeName: String = "MarginMart",
    storeUpiId: String = "",
    defaultCustomerName: String = "",
    rewardPoints: Long = 0L,
    onUpdateQty: (String, Int) -> Unit,
    onPlaceOrder: (customerName: String, phone: String, address: String, paymentMethod: PaymentMethod, onSuccess: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customerName by remember { mutableStateOf(defaultCustomerName.take(60)) }
    var customerPhone by remember { mutableStateOf("") }
    var streetAddress by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }
    var upiRef by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.COD) }
    var placedOrderNum by remember { mutableStateOf<String?>(null) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val sellingTotal = cart.sumOf { it.product.sellingPrice * it.quantity }
    val digitsPhone = customerPhone.filter { it.isDigit() }
    val isNameValid = customerName.trim().length >= 2
    val isPhoneValid = digitsPhone.length == 10
    val isStreetValid = streetAddress.trim().length >= 4
    val isCityValid = city.trim().length >= 2
    val isPincodeValid = pincode.length == 6
    val canSubmit = cart.isNotEmpty() && isNameValid && isPhoneValid && isStreetValid && isCityValid && isPincodeValid

    val fullDeliveryAddress = buildString {
        append(streetAddress.trim())
        if (landmark.isNotBlank()) {
            append(", Near ")
            append(landmark.trim())
        }
        append(", ")
        append(city.trim())
        append(" - ")
        append(pincode.trim())
        if (paymentMethod == PaymentMethod.UPI_REF && upiRef.trim().isNotEmpty()) {
            append(" | UTR: ")
            append(upiRef.trim().take(24))
        }
    }.take(250)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            if (placedOrderNum != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ProfitEmerald,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Order Confirmed!", fontWeight = FontWeight.Black, fontSize = 22.sp, color = InkPrimary)
                    Text("Order #$placedOrderNum has been sent to the store owner.", color = InkSecondary, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text("Checkout & Place Order", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = InkPrimary)
                Text("Your order goes directly to the store owner", color = InkSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(12.dp))

                cart.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SoftSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = InkPrimary)
                                Text(
                                    text = "${formatRupees(item.product.sellingPrice)} × ${item.quantity} = ${formatRupees(item.product.sellingPrice * item.quantity)}",
                                    color = PlumDeep,
                                    fontFamily = SpaceGroteskMono,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = { onUpdateQty(item.product.id, -1) }) {
                                Icon(if (item.quantity == 1) Icons.Rounded.DeleteOutline else Icons.Rounded.Remove, contentDescription = "Decrease")
                            }
                            Text(item.quantity.toString(), fontWeight = FontWeight.Bold)
                            IconButton(onClick = { onUpdateQty(item.product.id, 1) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "DELIVERY DETAILS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PlumDeep
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it.take(60) },
                    label = { Text("Full Name *") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    isError = attemptedSubmit && !isNameValid,
                    supportingText = if (attemptedSubmit && !isNameValid) {
                        { Text("Please enter your full name") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_name_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { raw -> customerPhone = raw.filter { it.isDigit() }.take(10) },
                    label = { Text("Mobile Number (10 digits) *") },
                    prefix = { Text("+91 ", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    isError = attemptedSubmit && !isPhoneValid,
                    supportingText = if (attemptedSubmit && !isPhoneValid) {
                        { Text("Enter a valid 10-digit mobile number") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_phone_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = streetAddress,
                    onValueChange = { streetAddress = it.take(120) },
                    label = { Text("House No., Building, Street / Area *") },
                    leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                    isError = attemptedSubmit && !isStreetValid,
                    supportingText = if (attemptedSubmit && !isStreetValid) {
                        { Text("Enter your full street address") }
                    } else null,
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_address_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it.take(60) },
                    label = { Text("Landmark (Optional)") },
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_landmark_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it.take(40) },
                        label = { Text("City / Village *") },
                        isError = attemptedSubmit && !isCityValid,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("checkout_city_input")
                    )
                    OutlinedTextField(
                        value = pincode,
                        onValueChange = { raw -> pincode = raw.filter { it.isDigit() }.take(6) },
                        label = { Text("Pincode *") },
                        isError = attemptedSubmit && !isPincodeValid,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("checkout_pincode_input")
                    )
                }
                if (attemptedSubmit && (!isCityValid || !isPincodeValid)) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enter City/Village and a valid 6-digit Pincode",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PlumPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                if (paymentMethod == PaymentMethod.UPI_REF) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val cleanUpi = storeUpiId.trim()
                    Surface(
                        color = if (cleanUpi.isNotEmpty()) MagentaSoft else SoftSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (cleanUpi.isNotEmpty()) PlumPrimary.copy(alpha = 0.45f) else BorderWarm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_payment_box")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (cleanUpi.isNotEmpty()) {
                                Text(
                                    text = "PAY DIRECTLY TO STORE UPI ID",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PlumDeep
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = cleanUpi,
                                        fontFamily = SpaceGroteskMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = InkPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Store UPI ID", cleanUpi))
                                            Toast.makeText(context, "UPI ID copied!", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy UPI ID",
                                            tint = PlumPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        val amountStr = String.format(Locale.US, "%.2f", sellingTotal)
                                        val upiUri = Uri.parse("upi://pay").buildUpon()
                                            .appendQueryParameter("pa", cleanUpi)
                                            .appendQueryParameter("pn", storeName.ifBlank { "MarginMart" })
                                            .appendQueryParameter("am", amountStr)
                                            .appendQueryParameter("cu", "INR")
                                            .appendQueryParameter("tn", "Order payment at $storeName")
                                            .build()
                                        val upiIntent = Intent(Intent.ACTION_VIEW, upiUri)
                                        try {
                                            context.startActivity(Intent.createChooser(upiIntent, "Pay with UPI App"))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "No UPI app found. Copy UPI ID and pay from GPay/PhonePe.", Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("pay_via_upi_button")
                                ) {
                                    Text("Pay ${formatRupees(sellingTotal)} via GPay / PhonePe", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                OutlinedTextField(
                                    value = upiRef,
                                    onValueChange = { raw -> upiRef = raw.filter { it.isLetterOrDigit() }.take(24) },
                                    label = { Text("UPI Ref / UTR No. (after payment, optional)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upi_utr_input")
                                )
                            } else {
                                Text(
                                    text = "Store owner hasn't added a UPI ID yet. Please select Cash on Delivery (COD) or contact the store.",
                                    color = InkSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                if (rewardPoints > 0L) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = ProfitEmeraldBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_reward_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stars,
                                contentDescription = null,
                                tint = ProfitEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Available Reward Points: $rewardPoints pts • Mention at delivery for ₹$rewardPoints discount",
                                color = ProfitEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Order Total", fontWeight = FontWeight.Bold, color = InkSecondary)
                    Text(
                        text = formatRupees(sellingTotal),
                        fontFamily = SpaceGroteskMono,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = PlumDeep
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        attemptedSubmit = true
                        if (canSubmit) {
                            onPlaceOrder(customerName.trim(), digitsPhone, fullDeliveryAddress, paymentMethod) { ordNum ->
                                placedOrderNum = ordNum
                            }
                        }
                    },
                    enabled = cart.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_place_order_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitEmerald)
                ) {
                    Text("Place Order (${formatRupees(sellingTotal)})", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }
}
