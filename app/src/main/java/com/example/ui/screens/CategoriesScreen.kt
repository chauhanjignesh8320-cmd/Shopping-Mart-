package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Blender
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.Man
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Woman
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ProductCategory
import com.example.data.StoreProduct
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CardWhite
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MagentaSoft
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumPrimary
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.SpaceGroteskMono

private enum class SidebarGroup(
    val title: String,
    val shortLabel: String,
    val mappedCategory: ProductCategory?,
    val icon: ImageVector,
    val tintBg: List<Color>,
    val iconTint: Color
) {
    POPULAR(
        title = "All Popular",
        shortLabel = "Popular",
        mappedCategory = null,
        icon = Icons.Rounded.Star,
        tintBg = listOf(Color(0xFFFCE4EC), Color(0xFFF3E5F5)),
        iconTint = PlumPrimary
    ),
    WOMEN_FASHION(
        title = "Women Fashion",
        shortLabel = "Women",
        mappedCategory = ProductCategory.FASHION,
        icon = Icons.Rounded.Woman,
        tintBg = listOf(Color(0xFFFCE4EC), Color(0xFFF8BBD0)),
        iconTint = Color(0xFFC2185B)
    ),
    MEN_FASHION(
        title = "Men Fashion",
        shortLabel = "Men",
        mappedCategory = ProductCategory.FASHION,
        icon = Icons.Rounded.Man,
        tintBg = listOf(Color(0xFFFFEBEE), Color(0xFFFFCDD2)),
        iconTint = Color(0xFFC62828)
    ),
    HOME_KITCHEN(
        title = "Home & Kitchen",
        shortLabel = "Home &\nKitchen",
        mappedCategory = ProductCategory.KITCHEN,
        icon = Icons.Rounded.Kitchen,
        tintBg = listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2)),
        iconTint = Color(0xFFEF6C00)
    ),
    BEAUTY(
        title = "Beauty & Care",
        shortLabel = "Beauty",
        mappedCategory = ProductCategory.BEAUTY,
        icon = Icons.Rounded.Spa,
        tintBg = listOf(Color(0xFFF3E5F5), Color(0xFFE1BEE7)),
        iconTint = Color(0xFF7B1FA2)
    ),
    ELECTRONICS(
        title = "Electronics",
        shortLabel = "Electronics",
        mappedCategory = ProductCategory.ELECTRONICS,
        icon = Icons.Rounded.Headphones,
        tintBg = listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB)),
        iconTint = Color(0xFF1565C0)
    ),
    HOME_DECOR(
        title = "Home Decor",
        shortLabel = "Decor",
        mappedCategory = ProductCategory.HOME,
        icon = Icons.Rounded.Chair,
        tintBg = listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9)),
        iconTint = Color(0xFF2E7D32)
    ),
    ACCESSORIES(
        title = "Accessories",
        shortLabel = "Accessories",
        mappedCategory = ProductCategory.ACCESSORIES,
        icon = Icons.Rounded.Watch,
        tintBg = listOf(Color(0xFFEDE7F6), Color(0xFFD1C4E9)),
        iconTint = Color(0xFF4527A0)
    )
}

private data class SubCategoryTile(
    val id: String,
    val label: String,
    val category: ProductCategory,
    val keyword: String = "",
    val icon: ImageVector,
    val bgColors: List<Color>,
    val iconTint: Color,
    val previewDrawableRes: Int? = null
)

private val popularTiles = listOf(
    SubCategoryTile("pop_polo", "Polo T-Shirts", ProductCategory.FASHION, "Polo", Icons.Rounded.Checkroom, listOf(Color(0xFFFFEBEE), Color(0xFFFFCDD2)), Color(0xFFC62828), R.drawable.prod_premium_polo_tshirt),
    SubCategoryTile("pop_kurtis", "Kurtis & Dresses", ProductCategory.FASHION, "", Icons.Rounded.Woman, listOf(Color(0xFFFCE4EC), Color(0xFFF8BBD0)), Color(0xFFC2185B)),
    SubCategoryTile("pop_sarees", "Sarees", ProductCategory.FASHION, "", Icons.Rounded.AutoAwesome, listOf(Color(0xFFF3E5F5), Color(0xFFE1BEE7)), Color(0xFF7B1FA2)),
    SubCategoryTile("pop_jewellery", "Jewellery", ProductCategory.ACCESSORIES, "", Icons.Rounded.Diamond, listOf(Color(0xFFFFF8E1), Color(0xFFFFECB3)), Color(0xFFB45309)),
    SubCategoryTile("pop_men", "Men Fashion", ProductCategory.FASHION, "", Icons.Rounded.Man, listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB)), Color(0xFF1565C0)),
    SubCategoryTile("pop_beauty", "Beauty & Care", ProductCategory.BEAUTY, "", Icons.Rounded.Face, listOf(Color(0xFFFCE4EC), Color(0xFFF3E5F5)), Color(0xFFAD1457)),
    SubCategoryTile("pop_kitchen", "Kitchen Tools", ProductCategory.KITCHEN, "", Icons.Rounded.Blender, listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2)), Color(0xFFEF6C00)),
    SubCategoryTile("pop_electronics", "Electronics", ProductCategory.ELECTRONICS, "", Icons.Rounded.Headphones, listOf(Color(0xFFE3F2FD), Color(0xFFC5CAE9)), Color(0xFF283593)),
    SubCategoryTile("pop_decor", "Home Decor", ProductCategory.HOME, "", Icons.Rounded.Chair, listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9)), Color(0xFF2E7D32)),
    SubCategoryTile("pop_bags", "Bags & Watches", ProductCategory.ACCESSORIES, "", Icons.Rounded.LocalMall, listOf(Color(0xFFEDE7F6), Color(0xFFD1C4E9)), Color(0xFF4527A0)),
    SubCategoryTile("pop_gadgets", "Mobile Gear", ProductCategory.ELECTRONICS, "", Icons.Rounded.Smartphone, listOf(Color(0xFFE0F7FA), Color(0xFFB2EBF2)), Color(0xFF00695C)),
    SubCategoryTile("pop_all_shop", "All Fashion", ProductCategory.FASHION, "", Icons.Rounded.ShoppingBag, listOf(Color(0xFFF3E5F5), Color(0xFFFCE4EC)), PlumPrimary)
)

private fun tilesForGroup(group: SidebarGroup): List<SubCategoryTile> = when (group) {
    SidebarGroup.POPULAR -> popularTiles
    SidebarGroup.WOMEN_FASHION -> listOf(
        SubCategoryTile("w_kurtis", "Kurtis & Sets", ProductCategory.FASHION, "", Icons.Rounded.Woman, listOf(Color(0xFFFCE4EC), Color(0xFFF8BBD0)), Color(0xFFC2185B)),
        SubCategoryTile("w_sarees", "Sarees", ProductCategory.FASHION, "", Icons.Rounded.AutoAwesome, listOf(Color(0xFFF3E5F5), Color(0xFFE1BEE7)), Color(0xFF7B1FA2)),
        SubCategoryTile("w_western", "Western Wear", ProductCategory.FASHION, "", Icons.Rounded.Checkroom, listOf(Color(0xFFFFEBEE), Color(0xFFFCE4EC)), Color(0xFFD81B60))
    )
    SidebarGroup.MEN_FASHION -> listOf(
        SubCategoryTile("m_polo", "Polo T-Shirts", ProductCategory.FASHION, "Polo", Icons.Rounded.Checkroom, listOf(Color(0xFFFFEBEE), Color(0xFFFFCDD2)), Color(0xFFC62828), R.drawable.prod_premium_polo_tshirt),
        SubCategoryTile("m_tshirts", "Casual Shirts", ProductCategory.FASHION, "Shirt", Icons.Rounded.Man, listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB)), Color(0xFF1565C0)),
        SubCategoryTile("m_all", "All Men Wear", ProductCategory.FASHION, "", Icons.Rounded.ShoppingBag, listOf(Color(0xFFEDE7F6), Color(0xFFD1C4E9)), PlumPrimary)
    )
    SidebarGroup.HOME_KITCHEN -> listOf(
        SubCategoryTile("k_cook", "Cookware", ProductCategory.KITCHEN, "", Icons.Rounded.Kitchen, listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2)), Color(0xFFEF6C00)),
        SubCategoryTile("k_appliances", "Kitchen Tools", ProductCategory.KITCHEN, "", Icons.Rounded.Blender, listOf(Color(0xFFFFF8E1), Color(0xFFFFECB3)), Color(0xFFB45309)),
        SubCategoryTile("k_decor", "Home Decor", ProductCategory.HOME, "", Icons.Rounded.Chair, listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9)), Color(0xFF2E7D32))
    )
    SidebarGroup.BEAUTY -> listOf(
        SubCategoryTile("b_skin", "Skincare", ProductCategory.BEAUTY, "", Icons.Rounded.Spa, listOf(Color(0xFFFCE4EC), Color(0xFFF8BBD0)), Color(0xFFAD1457)),
        SubCategoryTile("b_makeup", "Makeup & Care", ProductCategory.BEAUTY, "", Icons.Rounded.Face, listOf(Color(0xFFF3E5F5), Color(0xFFE1BEE7)), Color(0xFF7B1FA2)),
        SubCategoryTile("b_all", "All Beauty", ProductCategory.BEAUTY, "", Icons.Rounded.AutoAwesome, listOf(Color(0xFFFFF3E0), Color(0xFFFCE4EC)), PlumPrimary)
    )
    SidebarGroup.ELECTRONICS -> listOf(
        SubCategoryTile("e_audio", "Audio & Pods", ProductCategory.ELECTRONICS, "", Icons.Rounded.Headphones, listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB)), Color(0xFF1565C0)),
        SubCategoryTile("e_mobile", "Mobile Gear", ProductCategory.ELECTRONICS, "", Icons.Rounded.Smartphone, listOf(Color(0xFFE0F7FA), Color(0xFFB2EBF2)), Color(0xFF00695C)),
        SubCategoryTile("e_watch", "Smart Watches", ProductCategory.ACCESSORIES, "", Icons.Rounded.Watch, listOf(Color(0xFFEDE7F6), Color(0xFFD1C4E9)), Color(0xFF4527A0))
    )
    SidebarGroup.HOME_DECOR -> listOf(
        SubCategoryTile("h_decor", "Living Decor", ProductCategory.HOME, "", Icons.Rounded.Chair, listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9)), Color(0xFF2E7D32)),
        SubCategoryTile("h_kitchen", "Kitchen Essentials", ProductCategory.KITCHEN, "", Icons.Rounded.Kitchen, listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2)), Color(0xFFEF6C00))
    )
    SidebarGroup.ACCESSORIES -> listOf(
        SubCategoryTile("a_jewel", "Jewellery", ProductCategory.ACCESSORIES, "", Icons.Rounded.Diamond, listOf(Color(0xFFFFF8E1), Color(0xFFFFECB3)), Color(0xFFB45309)),
        SubCategoryTile("a_watch", "Watches", ProductCategory.ACCESSORIES, "", Icons.Rounded.Watch, listOf(Color(0xFFEDE7F6), Color(0xFFD1C4E9)), Color(0xFF4527A0)),
        SubCategoryTile("a_bags", "Bags & Belts", ProductCategory.ACCESSORIES, "", Icons.Rounded.LocalMall, listOf(Color(0xFFFCE4EC), Color(0xFFF8BBD0)), Color(0xFFC2185B))
    )
}

@Composable
fun CategoriesScreen(
    products: List<StoreProduct>,
    onBrowseCategory: (category: ProductCategory?, keyword: String) -> Unit,
    onAddToCart: (StoreProduct) -> Unit,
    onBackToShop: () -> Unit
) {
    BackHandler(onBack = onBackToShop)
    var selectedGroup by remember { mutableStateOf(SidebarGroup.POPULAR) }
    val activeProducts = remember(products) { products.filter { it.active } }
    val tiles = remember(selectedGroup) { tilesForGroup(selectedGroup) }
    val matchingProducts = remember(activeProducts, selectedGroup) {
        val mapped = selectedGroup.mappedCategory
        if (mapped == null) activeProducts
        else activeProducts.filter { it.category == mapped.name }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(CardWhite)
    ) {
        // Left vertical category rail (Meesho-style 2-pane browser)
        LazyColumn(
            modifier = Modifier
                .width(92.dp)
                .fillMaxHeight()
                .background(SoftSurface),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(SidebarGroup.entries) { group ->
                val isSelected = group == selectedGroup
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) CardWhite else SoftSurface)
                        .clickable { selectedGroup = group }
                        .testTag("category_rail_${group.name.lowercase()}")
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(4.dp)
                                .height(64.dp)
                                .background(
                                    PlumPrimary,
                                    RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)
                                )
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(group.tintBg))
                                .then(
                                    if (isSelected) Modifier.border(1.5.dp, PlumPrimary, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = group.icon,
                                contentDescription = group.title,
                                tint = group.iconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = group.shortLabel,
                            color = if (isSelected) PlumDeep else InkSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HorizontalDivider(color = BorderWarm.copy(alpha = 0.6f), thickness = 0.5.dp)
            }
        }

        VerticalDivider(color = BorderWarm, thickness = 1.dp)

        // Right 3-column subcategory grid + live matching products
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(CardWhite),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedGroup.title,
                        color = InkPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Surface(
                        color = MagentaSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clickable { onBrowseCategory(selectedGroup.mappedCategory, "") }
                            .testTag("view_all_category_button")
                    ) {
                        Text(
                            text = "View All (${matchingProducts.size})",
                            color = PlumDeep,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            val rows = tiles.chunked(3)
            items(rows.size) { rowIdx ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rows[rowIdx].forEach { tile ->
                        SubCategoryGridItem(
                            tile = tile,
                            onClick = { onBrowseCategory(tile.category, tile.keyword) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rows[rowIdx].size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            if (matchingProducts.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "LIVE IN STORE (${matchingProducts.size})",
                        color = InkSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(matchingProducts, key = { it.id }) { product ->
                    Card(
                        onClick = { onBrowseCategory(ProductCategory.fromRaw(product.category), product.name) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SoftSurface),
                        border = BorderStroke(1.dp, BorderWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductThumbnail(
                                imageUri = product.imageUri,
                                category = ProductCategory.fromRaw(product.category),
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatRupees(product.sellingPrice),
                                    fontFamily = SpaceGroteskMono,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp,
                                    color = PlumDeep
                                )
                            }
                            Surface(
                                color = ProfitEmerald,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable(enabled = product.stockQty > 0) {
                                    onAddToCart(product)
                                }
                            ) {
                                Text(
                                    text = if (product.stockQty > 0) "+ Add" else "Sold",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubCategoryGridItem(
    tile: SubCategoryTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("subcategory_tile_${tile.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(tile.bgColors))
                .border(1.dp, BorderWarm, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (tile.previewDrawableRes != null) {
                Image(
                    painter = painterResource(id = tile.previewDrawableRes),
                    contentDescription = tile.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.label,
                    tint = tile.iconTint,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tile.label,
            color = InkPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
