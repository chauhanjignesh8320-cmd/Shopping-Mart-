package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminProductItem
import com.example.data.ProductCategory
import com.example.data.StoreProfile
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CardWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumPrimary
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.SpaceGroteskMono
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PricingStudioScreen(
    profile: StoreProfile,
    items: List<AdminProductItem>,
    onAddNewClick: () -> Unit,
    onEditProduct: (AdminProductItem) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onToggleActive: (AdminProductItem) -> Unit,
    onBackToShop: () -> Unit
) {
    BackHandler(onBack = onBackToShop)

    val activeCount = items.count { it.product.active }
    val avgMargin = if (items.isEmpty()) 0.0 else items.map { it.profitPerUnit }.average()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PlumDeep)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("MY PRICING STUDIO", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${items.size} Products ($activeCount Live)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Text("Only you see wholesale costs", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                        }
                        Surface(
                            color = ProfitEmeraldBg,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = ProfitEmerald, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Avg +${formatRupees(avgMargin)}",
                                    color = ProfitEmerald,
                                    fontFamily = SpaceGroteskMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = PlumPrimary, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Add Products for All Customers", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Enter the wholesale cost (private), set your own selling price (public), and every customer using the app sees your product immediately.",
                                color = InkSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onAddNewClick,
                                colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary),
                                modifier = Modifier.testTag("empty_pricing_add_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Product", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(items, key = { it.product.id }) { adminItem ->
                    val product = adminItem.product
                    val profit = adminItem.profitPerUnit
                    val category = ProductCategory.fromRaw(product.category)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductThumbnail(
                                imageUri = product.imageUri,
                                category = category,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = InkPrimary)
                                if (adminItem.supplierSource.isNotBlank()) {
                                    Text("Source: ${adminItem.supplierSource}", color = InkSecondary, fontSize = 11.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Cost ${formatRupees(adminItem.supplierPrice)}",
                                        color = InkSecondary,
                                        fontFamily = SpaceGroteskMono,
                                        fontSize = 12.sp
                                    )
                                    Text("  →  ", color = InkSecondary, fontSize = 12.sp)
                                    Text(
                                        text = formatRupees(product.sellingPrice),
                                        color = PlumDeep,
                                        fontFamily = SpaceGroteskMono,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    color = if (profit >= 0) ProfitEmeraldBg else Color(0xFFFFEBEE),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (profit >= 0) "Your Profit: +${formatRupees(profit)}" else "Loss: ${formatRupees(profit)}",
                                        color = if (profit >= 0) ProfitEmerald else DangerRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Switch(
                                    checked = product.active,
                                    onCheckedChange = { onToggleActive(adminItem) }
                                )
                                Row {
                                    IconButton(
                                        onClick = { onEditProduct(adminItem) },
                                        modifier = Modifier.testTag("edit_product_${product.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit price", tint = PlumPrimary)
                                    }
                                    IconButton(
                                        onClick = { onDeleteProduct(product.id) },
                                        modifier = Modifier.testTag("delete_product_${product.id}")
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete product", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddNewClick,
            containerColor = PlumPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("fab_add_product")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Product")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorSheet(
    existingItem: AdminProductItem?,
    defaultMarginPercent: Long,
    onImportPickerImage: suspend (Context, Uri) -> String?,
    onSave: (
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
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existingProduct = existingItem?.product

    var name by remember { mutableStateOf(existingProduct?.name ?: "") }
    var description by remember { mutableStateOf(existingProduct?.description ?: "") }
    var supplierSource by remember { mutableStateOf(existingItem?.supplierSource ?: "") }
    var category by remember {
        mutableStateOf(ProductCategory.fromRaw(existingProduct?.category))
    }
    var supplierPriceText by remember {
        mutableStateOf(existingItem?.supplierPrice?.takeIf { it > 0.0 }?.toInt()?.toString() ?: "")
    }
    var sellingPriceText by remember {
        mutableStateOf(existingProduct?.sellingPrice?.toInt()?.toString() ?: "")
    }
    var stockQtyText by remember {
        mutableStateOf(existingProduct?.stockQty?.toString() ?: "10")
    }
    var imageUri by remember { mutableStateOf(existingProduct?.imageUri ?: "") }
    var imageUrlInput by remember {
        mutableStateOf(existingProduct?.imageUri?.takeIf { it.startsWith("http") } ?: "")
    }
    var active by remember { mutableStateOf(existingProduct?.active ?: true) }
    var isCompressing by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressing = true
            scope.launch {
                val compressed = onImportPickerImage(context, uri)
                if (compressed != null) {
                    imageUri = compressed
                    imageUrlInput = ""
                }
                isCompressing = false
            }
        }
    }

    val supplierNum = supplierPriceText.toDoubleOrNull() ?: 0.0
    val sellingNum = sellingPriceText.toDoubleOrNull() ?: 0.0
    val liveMargin = sellingNum - supplierNum

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (existingProduct == null) "Add Product & Set Your Price" else "Edit Price & Details",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = InkPrimary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProductThumbnail(
                    imageUri = imageUri.ifBlank { null },
                    category = category,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isCompressing,
                        modifier = Modifier.testTag("pick_product_photo_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isCompressing) "Compressing..." else "Pick Photo")
                    }
                    Text(
                        text = "Synced to all customers' phones automatically",
                        color = InkSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            OutlinedTextField(
                value = imageUrlInput,
                onValueChange = { url ->
                    imageUrlInput = url.take(1000)
                    val trimmed = url.trim()
                    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                        imageUri = trimmed
                    } else if (trimmed.isEmpty() && imageUri.startsWith("http")) {
                        imageUri = ""
                    }
                },
                label = { Text("Or Paste Product Image URL (https://...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(100) },
                label = { Text("Product Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            OutlinedTextField(
                value = supplierSource,
                onValueChange = { supplierSource = it.take(80) },
                label = { Text("Private Supplier Note (hidden from customers)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProductCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PlumPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = supplierPriceText,
                    onValueChange = { input ->
                        supplierPriceText = input.filter { it.isDigit() }.take(7)
                        val base = supplierPriceText.toDoubleOrNull()
                        if (base != null && existingProduct == null) {
                            val suggested = (base * (1.0 + defaultMarginPercent / 100.0)).roundToInt()
                            sellingPriceText = suggested.toString()
                        }
                    },
                    label = { Text("Private Cost (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("supplier_price_input")
                )

                OutlinedTextField(
                    value = sellingPriceText,
                    onValueChange = { sellingPriceText = it.filter { c -> c.isDigit() }.take(7) },
                    label = { Text("Customer Price (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("selling_price_input")
                )
            }

            if (supplierNum > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(50, 100, 200).forEach { addAmt ->
                        Surface(
                            color = SoftSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            OutlinedButton(
                                onClick = { sellingPriceText = (supplierNum.toInt() + addAmt).toString() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("+₹$addAmt", fontSize = 12.sp)
                            }
                        }
                    }
                    listOf(25, 50).forEach { pct ->
                        OutlinedButton(
                            onClick = {
                                val price = (supplierNum * (1.0 + pct / 100.0)).roundToInt()
                                sellingPriceText = price.toString()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("+$pct%", fontSize = 12.sp)
                        }
                    }
                }
            }

            Surface(
                color = if (liveMargin >= 0) ProfitEmeraldBg else Color(0xFFFFEBEE),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Your Private Profit per Order: ${formatRupees(liveMargin)}",
                    color = if (liveMargin >= 0) ProfitEmerald else DangerRed,
                    fontFamily = SpaceGroteskMono,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = stockQtyText,
                    onValueChange = { stockQtyText = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Stock Qty") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Visible in Shop", fontSize = 13.sp, color = InkPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(500) },
                label = { Text("Description / Sizes / Fabric") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(
                        existingProduct?.id,
                        name,
                        description,
                        category,
                        supplierSource,
                        supplierNum,
                        sellingNum,
                        stockQtyText.toLongOrNull() ?: 10L,
                        imageUri.ifBlank { null },
                        active
                    )
                },
                enabled = !isCompressing && name.trim().isNotEmpty() && sellingNum >= 1.0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary)
            ) {
                Text(
                    text = if (existingProduct == null) "Publish for Everyone at ${formatRupees(sellingNum)}" else "Save Updated Price",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}
