package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.ProductCost
import com.example.data.StoreOrder
import com.example.data.StoreProfile
import com.example.data.calculateOrderProfit
import com.example.ui.theme.AmberGoldBg
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CardWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MagentaSoft
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumPrimary
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.SpaceGroteskMono
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun OrdersScreen(
    isAdmin: Boolean,
    orders: List<StoreOrder>,
    productCosts: Map<String, ProductCost>,
    selectedFilter: OrderStatus?,
    onSelectFilter: (OrderStatus?) -> Unit,
    onUpdateStatus: (orderId: String, newStatus: OrderStatus) -> Unit,
    onBackToShop: () -> Unit
) {
    BackHandler(onBack = onBackToShop)
    val context = LocalContext.current

    val validOrders = remember(orders) {
        orders.filter { OrderStatus.fromRaw(it.status) != OrderStatus.CANCELLED }
    }
    val totalSales = validOrders.sumOf { it.sellingTotal }
    val totalProfit = remember(validOrders, productCosts, isAdmin) {
        if (isAdmin) validOrders.sumOf { calculateOrderProfit(it, productCosts) } else 0.0
    }

    val filteredOrders = remember(orders, selectedFilter) {
        if (selectedFilter == null) orders else orders.filter { it.status == selectedFilter.name }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (isAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PlumDeep)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("TOTAL SALES", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(formatRupees(totalSales), color = Color.White, fontFamily = SpaceGroteskMono, fontWeight = FontWeight.Black, fontSize = 20.sp)
                            Text("${validOrders.size} Active Orders", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ProfitEmeraldBg),
                        border = BorderStroke(1.dp, ProfitEmerald.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("YOUR NET PROFIT", color = ProfitEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(formatRupees(totalProfit), color = ProfitEmerald, fontFamily = SpaceGroteskMono, fontWeight = FontWeight.Black, fontSize = 20.sp)
                            Text("Live from customer orders", color = InkSecondary, fontSize = 11.sp)
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PlumDeep)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("MY ORDERS", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${orders.size} Order${if (orders.size == 1) "" else "s"} Placed", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                        Text("Track live delivery status from the store owner.", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { onSelectFilter(null) },
                    label = { Text("All (${orders.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlumPrimary,
                        selectedLabelColor = Color.White
                    )
                )
                OrderStatus.entries.forEach { st ->
                    FilterChip(
                        selected = selectedFilter == st,
                        onClick = { onSelectFilter(if (selectedFilter == st) null else st) },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PlumPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderWarm)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = PlumPrimary, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No Orders Yet", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = InkPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isAdmin) {
                                "Orders placed by any customer from the Shop tab will arrive here live with your profit breakdown."
                            } else {
                                "Place an order from the Shop tab and track its live status here."
                            },
                            color = InkSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                val status = OrderStatus.fromRaw(order.status)
                val payment = PaymentMethod.fromRaw(order.paymentMethod)
                val orderProfit = remember(order, productCosts, isAdmin) {
                    if (isAdmin) calculateOrderProfit(order, productCosts) else 0.0
                }
                val (badgeBg, badgeFg) = when (status) {
                    OrderStatus.NEW -> AmberGoldBg to Color(0xFFB45309)
                    OrderStatus.CONFIRMED -> MagentaSoft to PlumDeep
                    OrderStatus.SHIPPED -> SoftSurface to PlumPrimary
                    OrderStatus.DELIVERED -> ProfitEmeraldBg to ProfitEmerald
                    OrderStatus.CANCELLED -> DangerRedBg to DangerRed
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderWarm),
                    modifier = Modifier.testTag("order_card_${order.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${order.orderNumber} • ${payment.label}",
                                fontFamily = SpaceGroteskMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = PlumDeep
                            )
                            Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = status.label,
                                    color = badgeFg,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val formattedTime = remember(order.createdAt) {
                            order.createdAt?.toDate()?.let { date ->
                                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("en", "IN")).format(date)
                            } ?: "Just now"
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Ordered: $formattedTime",
                            fontSize = 11.sp,
                            color = InkSecondary
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(order.itemSummary, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = InkPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = SoftSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, BorderWarm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = order.customerName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkPrimary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable {
                                                val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                                                    data = Uri.parse("tel:${order.customerPhone}")
                                                }
                                                context.startActivity(dialIntent)
                                            }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Phone,
                                            contentDescription = "Call customer",
                                            tint = ProfitEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = order.customerPhone,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = SpaceGroteskMono,
                                            color = ProfitEmerald
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = PlumPrimary,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = order.deliveryAddress,
                                        fontSize = 12.sp,
                                        color = InkSecondary,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(color = SoftSurface, shape = RoundedCornerShape(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Order Total: ${formatRupees(order.sellingTotal)}",
                                    fontFamily = SpaceGroteskMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = InkPrimary
                                )
                                if (isAdmin) {
                                    Text(
                                        text = "Profit: +${formatRupees(orderProfit)}",
                                        fontFamily = SpaceGroteskMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = ProfitEmerald
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val shareBody = buildString {
                                        appendLine("Order #${order.orderNumber} (${status.label})")
                                        appendLine("Items: ${order.itemSummary}")
                                        appendLine("Customer: ${order.customerName}")
                                        appendLine("Mobile: ${order.customerPhone}")
                                        appendLine("Address: ${order.deliveryAddress}")
                                        appendLine("Payment: ${payment.label}")
                                        append("Total: ${formatRupees(order.sellingTotal)}")
                                        if (isAdmin) {
                                            append("\nProfit: +${formatRupees(orderProfit)}")
                                        }
                                    }
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Order Details"))
                                },
                                border = BorderStroke(1.dp, BorderWarm),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("share_order_${order.id}")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share order details", modifier = Modifier.size(15.dp), tint = PlumPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", fontSize = 12.sp, color = PlumPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            if (isAdmin && status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
                                val nextAction = when (status) {
                                    OrderStatus.NEW -> OrderStatus.CONFIRMED to "Confirm"
                                    OrderStatus.CONFIRMED -> OrderStatus.SHIPPED to "Ship"
                                    OrderStatus.SHIPPED -> OrderStatus.DELIVERED to "Deliver"
                                    OrderStatus.DELIVERED, OrderStatus.CANCELLED -> null
                                }
                                if (nextAction != null) {
                                    Button(
                                        onClick = { onUpdateStatus(order.id, nextAction.first) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(nextAction.second, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onUpdateStatus(order.id, OrderStatus.CANCELLED) },
                                    border = BorderStroke(1.dp, DangerRed),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Cancel", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StoreSettingsDialog(
    profile: StoreProfile,
    onSave: (storeName: String, ownerName: String, phone: String, upiId: String, defaultMargin: Long) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    var storeName by remember { mutableStateOf(profile.storeName) }
    var ownerName by remember { mutableStateOf(profile.ownerName) }
    var phone by remember { mutableStateOf(profile.phone) }
    var upiId by remember { mutableStateOf(profile.upiId) }
    var defaultMargin by remember { mutableStateOf(profile.defaultMarginPercent.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = PlumPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Store Settings", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = InkPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it.take(60) },
                    label = { Text("Your Store Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it.take(60) },
                    label = { Text("Owner Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(15) },
                    label = { Text("Seller Contact Phone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it.trim().take(80) },
                    label = { Text("Your UPI ID (GPay / PhonePe / Paytm)") },
                    placeholder = { Text("e.g. 9876543210@ybl") },
                    supportingText = { Text("Customers' online UPI payments go directly to this UPI ID.") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("store_upi_id_input")
                )
                OutlinedTextField(
                    value = defaultMargin,
                    onValueChange = { defaultMargin = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Default Profit Markup (%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSave(
                            storeName,
                            ownerName,
                            phone,
                            upiId,
                            defaultMargin.toLongOrNull() ?: 25L
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_store_settings_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary)
                ) {
                    Text("Save Store Settings", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, DangerRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
