package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ADMIN_OWNER_EMAIL
import com.example.data.AdminProductItem
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.ProductCategory
import com.example.data.ReferralStatus
import com.example.data.StoreOrder
import com.example.data.StoreRepository
import com.example.data.calculateOrderProfit
import com.example.ui.StoreTab
import com.example.ui.StoreViewModel
import com.example.ui.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.notifications.OrderNotifier
import com.example.ui.screens.CartCheckoutSheet
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PricingStudioScreen
import com.example.ui.screens.ProductEditorSheet
import com.example.ui.screens.ReferEarnScreen
import com.example.ui.screens.ShopTabScreen
import com.example.ui.screens.StoreSettingsDialog
import com.example.ui.screens.formatRupees
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CardWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MagentaSoft
import com.example.ui.theme.MarginMartTheme
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumPrimary
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.SpaceGroteskMono
import com.example.ui.theme.WarmIvoryBg
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private var openOrdersRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OrderNotifier.ensureChannel(this)
        openOrdersRequested = intent?.getBooleanExtra(OrderNotifier.EXTRA_OPEN_ORDERS, false) == true
        enableEdgeToEdge()
        setContent {
            MarginMartTheme {
                AppContent(
                    openOrdersFromNotification = openOrdersRequested,
                    onHandledNotificationNav = { openOrdersRequested = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(OrderNotifier.EXTRA_OPEN_ORDERS, false)) {
            openOrdersRequested = true
        }
    }
}

@Composable
fun AppContent(
    openOrdersFromNotification: Boolean = false,
    onHandledNotificationNav: () -> Unit = {}
) {
    val context = LocalContext.current
    val firebaseAuth = remember(context) {
        try {
            val initialized = FirebaseApp.getApps(context).isNotEmpty() ||
                FirebaseApp.initializeApp(context) != null
            if (initialized) Firebase.auth else null
        } catch (_: Exception) {
            null
        }
    }

    if (firebaseAuth == null) {
        FirebaseConfigMissingScreen()
        return
    }

    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth.currentUser) }

    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = firebaseAuth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedStoreApp(
                firebaseUser = user,
                openOrdersFromNotification = openOrdersFromNotification,
                onHandledNotificationNav = onHandledNotificationNav
            )
        }
    }
}

@Composable
private fun FirebaseConfigMissingScreen() {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        color = WarmIvoryBg
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CardWhite,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        tint = PlumPrimary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Firebase config missing",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DangerRed
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This APK was built without app/google-services.json, so Sign-In and cloud orders are unavailable. Add GOOGLE_SERVICES_JSON to GitHub Secrets and rebuild.",
                        fontSize = 13.sp,
                        color = InkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedStoreApp(
    firebaseUser: FirebaseUser,
    openOrdersFromNotification: Boolean = false,
    onHandledNotificationNav: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val isAdmin = remember(firebaseUser.email) {
        firebaseUser.email?.equals(ADMIN_OWNER_EMAIL, ignoreCase = true) == true
    }

    val viewModel: StoreViewModel = viewModel(
        key = "${firebaseUser.uid}_$isAdmin",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(
                    repository = StoreRepository(db),
                    currentUserId = firebaseUser.uid,
                    isAdmin = isAdmin
                )
            }
        }
    )

    LaunchedEffect(firebaseUser.uid, isAdmin) {
        viewModel.initializeStoreIfNeeded(context, firebaseUser)
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val adminProducts by viewModel.adminProductsState.collectAsStateWithLifecycle()
    val productCosts by viewModel.productCostsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val wallet by viewModel.walletState.collectAsStateWithLifecycle()
    val myReferralClaim by viewModel.myReferralState.collectAsStateWithLifecycle()
    val allReferrals by viewModel.allReferralsState.collectAsStateWithLifecycle()
    val latestNewOrderAlert by viewModel.latestNewOrderAlert.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedOrderFilter by viewModel.selectedOrderFilter.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Gracefully continue with in-app popup alert if denied */ }

    LaunchedEffect(isAdmin) {
        if (isAdmin && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(openOrdersFromNotification) {
        if (openOrdersFromNotification) {
            viewModel.selectTab(StoreTab.ORDERS)
            onHandledNotificationNav()
        }
    }

    LaunchedEffect(latestNewOrderAlert?.id, isAdmin) {
        val alertOrder = latestNewOrderAlert
        if (isAdmin && alertOrder != null) {
            val profit = calculateOrderProfit(alertOrder, productCosts)
            OrderNotifier.showNewOrderNotification(context, alertOrder, profit)
        }
    }

    var showCartSheet by remember { mutableStateOf(false) }
    var showProductEditor by remember { mutableStateOf(false) }
    var editingAdminItem by remember { mutableStateOf<AdminProductItem?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = WarmIvoryBg) {
        when (val pState = profileState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = PlumPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Loading MarginMart...", color = InkSecondary)
                    }
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Surface(shape = RoundedCornerShape(18.dp), color = CardWhite, modifier = Modifier.widthIn(max = 420.dp)) {
                        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Connection Issue", color = DangerRed, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(pState.message, color = InkSecondary, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { signOutUser(credentialManager, scope) },
                                colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary)
                            ) {
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }

            is UiState.Success -> {
                val profile = pState.data
                val products = (productsState as? UiState.Success)?.data ?: emptyList()
                val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
                val newOrdersCount = if (isAdmin) orders.count { it.status == OrderStatus.NEW.name } else 0
                val pendingReferralsCount = if (isAdmin) allReferrals.count { it.status == ReferralStatus.PENDING.name } else 0

                Scaffold(
                    containerColor = WarmIvoryBg,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = CardWhite),
                            title = {
                                Column {
                                    Text(
                                        text = profile.storeName,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = when {
                                            activeTab == StoreTab.SHOP && isAdmin -> "Owner Storefront"
                                            activeTab == StoreTab.SHOP -> "Live Catalog"
                                            activeTab == StoreTab.CATEGORIES -> "Browse Categories"
                                            activeTab == StoreTab.PRICING -> "Owner Pricing Studio"
                                            activeTab == StoreTab.REFER -> "Refer & Earn Rewards"
                                            isAdmin -> "All Customer Orders & Profit"
                                            else -> "My Orders"
                                        },
                                        fontSize = 11.sp,
                                        color = InkSecondary
                                    )
                                }
                            },
                            actions = {
                                if (cart.isNotEmpty()) {
                                    IconButton(
                                        onClick = { showCartSheet = true },
                                        modifier = Modifier.testTag("top_cart_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = PlumPrimary, contentColor = Color.White) {
                                                    Text(cart.sumOf { it.quantity }.toString())
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ShoppingCart, contentDescription = "Open Cart", tint = PlumDeep)
                                        }
                                    }
                                }
                                if (isAdmin) {
                                    IconButton(
                                        onClick = { showSettingsDialog = true },
                                        modifier = Modifier.testTag("store_settings_button")
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = "Store Settings", tint = InkPrimary)
                                    }
                                } else {
                                    IconButton(
                                        onClick = { signOutUser(credentialManager, scope) },
                                        modifier = Modifier.testTag("customer_sign_out_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign Out", tint = InkPrimary)
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        NavigationBar(containerColor = CardWhite) {
                            NavigationBarItem(
                                selected = activeTab == StoreTab.SHOP,
                                onClick = { viewModel.selectTab(StoreTab.SHOP) },
                                icon = {
                                    Icon(
                                        imageVector = if (activeTab == StoreTab.SHOP) Icons.Rounded.Home else Icons.Outlined.Home,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_shop), fontSize = 10.sp, maxLines = 1, softWrap = false) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PlumPrimary,
                                    selectedTextColor = PlumPrimary,
                                    indicatorColor = MagentaSoft
                                ),
                                modifier = Modifier.testTag("nav_shop")
                            )
                            NavigationBarItem(
                                selected = activeTab == StoreTab.CATEGORIES,
                                onClick = { viewModel.selectTab(StoreTab.CATEGORIES) },
                                icon = {
                                    Icon(
                                        imageVector = if (activeTab == StoreTab.CATEGORIES) Icons.Rounded.GridView else Icons.Outlined.GridView,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_categories), fontSize = 10.sp, maxLines = 1, softWrap = false) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PlumPrimary,
                                    selectedTextColor = PlumPrimary,
                                    indicatorColor = MagentaSoft
                                ),
                                modifier = Modifier.testTag("nav_categories")
                            )
                            if (isAdmin) {
                                NavigationBarItem(
                                    selected = activeTab == StoreTab.PRICING,
                                    onClick = { viewModel.selectTab(StoreTab.PRICING) },
                                    icon = { Icon(Icons.Rounded.LocalOffer, contentDescription = null) },
                                    label = { Text(stringResource(R.string.tab_pricing), fontSize = 10.sp, maxLines = 1, softWrap = false) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PlumPrimary,
                                        selectedTextColor = PlumPrimary,
                                        indicatorColor = MagentaSoft
                                    ),
                                    modifier = Modifier.testTag("nav_pricing")
                                )
                            }
                            NavigationBarItem(
                                selected = activeTab == StoreTab.REFER,
                                onClick = { viewModel.selectTab(StoreTab.REFER) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (pendingReferralsCount > 0) {
                                                Badge(containerColor = DangerRed, contentColor = Color.White) {
                                                    Text(pendingReferralsCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null)
                                    }
                                },
                                label = { Text(stringResource(R.string.tab_refer), fontSize = 10.sp, maxLines = 1, softWrap = false) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PlumPrimary,
                                    selectedTextColor = PlumPrimary,
                                    indicatorColor = MagentaSoft
                                ),
                                modifier = Modifier.testTag("nav_refer")
                            )
                            NavigationBarItem(
                                selected = activeTab == StoreTab.ORDERS,
                                onClick = { viewModel.selectTab(StoreTab.ORDERS) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (newOrdersCount > 0) {
                                                Badge(containerColor = DangerRed, contentColor = Color.White) {
                                                    Text(newOrdersCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (activeTab == StoreTab.ORDERS) Icons.Rounded.Inventory2 else Icons.Outlined.Inventory2,
                                            contentDescription = null
                                        )
                                    }
                                },
                                label = { Text(if (isAdmin) stringResource(R.string.tab_orders) else "My Orders", fontSize = 10.sp, maxLines = 1, softWrap = false) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PlumPrimary,
                                    selectedTextColor = PlumPrimary,
                                    indicatorColor = MagentaSoft
                                ),
                                modifier = Modifier.testTag("nav_orders")
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (activeTab) {
                            StoreTab.SHOP -> ShopTabScreen(
                                isAdmin = isAdmin,
                                profile = profile,
                                products = products,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                cart = cart,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onAddToCart = { product ->
                                    viewModel.addToCart(product)
                                    showCartSheet = true
                                },
                                onOpenCart = { showCartSheet = true },
                                onGoToAddProduct = {
                                    if (isAdmin) {
                                        viewModel.selectTab(StoreTab.PRICING)
                                        editingAdminItem = null
                                        showProductEditor = true
                                    }
                                }
                            )

                            StoreTab.CATEGORIES -> CategoriesScreen(
                                products = products,
                                onBrowseCategory = viewModel::browseCategory,
                                onAddToCart = { product ->
                                    viewModel.addToCart(product)
                                    showCartSheet = true
                                },
                                onBackToShop = { viewModel.selectTab(StoreTab.SHOP) }
                            )

                            StoreTab.PRICING -> if (isAdmin) {
                                PricingStudioScreen(
                                    profile = profile,
                                    items = adminProducts,
                                    onAddNewClick = {
                                        editingAdminItem = null
                                        showProductEditor = true
                                    },
                                    onEditProduct = { item ->
                                        editingAdminItem = item
                                        showProductEditor = true
                                    },
                                    onDeleteProduct = viewModel::deleteProduct,
                                    onToggleActive = { item ->
                                        val prod = item.product
                                        viewModel.saveProduct(
                                            existingId = prod.id,
                                            name = prod.name,
                                            description = prod.description,
                                            category = ProductCategory.fromRaw(prod.category),
                                            supplierSource = item.supplierSource,
                                            supplierPrice = item.supplierPrice,
                                            sellingPrice = prod.sellingPrice,
                                            stockQty = prod.stockQty,
                                            imageUri = prod.imageUri,
                                            active = !prod.active,
                                            onComplete = {}
                                        )
                                    },
                                    onBackToShop = { viewModel.selectTab(StoreTab.SHOP) }
                                )
                            }

                            StoreTab.ORDERS -> OrdersScreen(
                                isAdmin = isAdmin,
                                orders = orders,
                                productCosts = productCosts,
                                selectedFilter = selectedOrderFilter,
                                onSelectFilter = viewModel::selectOrderFilter,
                                onUpdateStatus = viewModel::updateOrderStatus,
                                onBackToShop = { viewModel.selectTab(StoreTab.SHOP) }
                            )

                            StoreTab.REFER -> ReferEarnScreen(
                                storeName = profile.storeName,
                                isAdmin = isAdmin,
                                wallet = wallet,
                                myReferralClaim = myReferralClaim,
                                allReferrals = allReferrals,
                                onCodeCopied = { viewModel.notifyMessage("Referral code copied!") },
                                onSubmitReferralCode = { code, onDone ->
                                    viewModel.submitReferralCode(
                                        displayName = firebaseUser.displayName?.trim().orEmpty().ifBlank { "Shopper" },
                                        rawCode = code,
                                        onDone = onDone
                                    )
                                },
                                onApproveReferral = viewModel::approveReferral,
                                onRejectReferral = viewModel::rejectReferral,
                                onBackToShop = { viewModel.selectTab(StoreTab.SHOP) }
                            )
                        }
                    }
                }

                if (showCartSheet) {
                    CartCheckoutSheet(
                        cart = cart,
                        storeName = profile.storeName,
                        storeUpiId = profile.upiId,
                        defaultCustomerName = firebaseUser.displayName?.trim().orEmpty(),
                        rewardPoints = wallet?.rewardPoints ?: 0L,
                        onUpdateQty = viewModel::updateCartQuantity,
                        onPlaceOrder = viewModel::placeOrder,
                        onDismiss = { showCartSheet = false }
                    )
                }

                if (showProductEditor && isAdmin) {
                    ProductEditorSheet(
                        existingItem = editingAdminItem,
                        defaultMarginPercent = profile.defaultMarginPercent,
                        onImportPickerImage = viewModel::importPickerImage,
                        onSave = { id, name, desc, cat, source, sPrice, sellPrice, stock, img, isAct ->
                            viewModel.saveProduct(
                                existingId = id,
                                name = name,
                                description = desc,
                                category = cat,
                                supplierSource = source,
                                supplierPrice = sPrice,
                                sellingPrice = sellPrice,
                                stockQty = stock,
                                imageUri = img,
                                active = isAct,
                                onComplete = { showProductEditor = false }
                            )
                        },
                        onDismiss = { showProductEditor = false }
                    )
                }

                if (showSettingsDialog && isAdmin) {
                    StoreSettingsDialog(
                        profile = profile,
                        onSave = { sName, oName, ph, upi, margin ->
                            viewModel.updateStoreSettings(sName, oName, ph, upi, margin) {
                                showSettingsDialog = false
                            }
                        },
                        onSignOut = {
                            showSettingsDialog = false
                            signOutUser(credentialManager, scope)
                        },
                        onDismiss = { showSettingsDialog = false }
                    )
                }
                val newOrderAlert = latestNewOrderAlert
                if (isAdmin && newOrderAlert != null) {
                    val alertProfit = remember(newOrderAlert, productCosts) {
                        calculateOrderProfit(newOrderAlert, productCosts)
                    }
                    NewOrderAlertDialog(
                        order = newOrderAlert,
                        orderProfit = alertProfit,
                        onCallCustomer = {
                            val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                                data = Uri.parse("tel:${newOrderAlert.customerPhone}")
                            }
                            context.startActivity(dialIntent)
                        },
                        onConfirmOrder = {
                            viewModel.updateOrderStatus(newOrderAlert.id, OrderStatus.CONFIRMED)
                            viewModel.dismissNewOrderAlert()
                            viewModel.selectTab(StoreTab.ORDERS)
                        },
                        onViewOrders = {
                            viewModel.dismissNewOrderAlert()
                            viewModel.selectTab(StoreTab.ORDERS)
                        },
                        onDismiss = viewModel::dismissNewOrderAlert
                    )
                }
            }
        }
    }
}

@Composable
private fun NewOrderAlertDialog(
    order: StoreOrder,
    orderProfit: Double,
    onCallCustomer: () -> Unit,
    onConfirmOrder: () -> Unit,
    onViewOrders: () -> Unit,
    onDismiss: () -> Unit
) {
    val paymentLabel = PaymentMethod.fromRaw(order.paymentMethod).label
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Surface(
                color = ProfitEmeraldBg,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = "New order received",
                    tint = ProfitEmerald,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(28.dp)
                )
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "New Order Received!",
                    fontWeight = FontWeight.Black,
                    fontSize = 19.sp,
                    color = PlumDeep
                )
                Text(
                    text = "#${order.orderNumber} • $paymentLabel",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = SpaceGroteskMono,
                    color = InkSecondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = SoftSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(order.itemSummary, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = InkPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Total: ${formatRupees(order.sellingTotal)}",
                                fontFamily = SpaceGroteskMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = PlumDeep
                            )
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
                Surface(
                    color = SoftSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(order.customerName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = InkPrimary)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable(onClick = onCallCustomer)
                                .padding(vertical = 2.dp)
                        ) {
                            Icon(Icons.Rounded.Phone, contentDescription = "Call customer", tint = ProfitEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${order.customerPhone} (Tap to Call)",
                                color = ProfitEmerald,
                                fontWeight = FontWeight.Bold,
                                fontFamily = SpaceGroteskMono,
                                fontSize = 13.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = PlumPrimary, modifier = Modifier.padding(top = 1.dp).size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(order.deliveryAddress, color = InkSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmOrder,
                colors = ButtonDefaults.buttonColors(containerColor = ProfitEmerald),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("alert_confirm_order_button")
            ) {
                Text("Confirm Order", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onViewOrders,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("alert_view_orders_button")
            ) {
                Text("View Orders")
            }
        }
    )
}
