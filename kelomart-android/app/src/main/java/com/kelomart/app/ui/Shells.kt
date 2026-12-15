package com.kelomart.app.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kelomart.app.data.DeliveryMethod
import com.kelomart.app.data.OrderStatus
import com.kelomart.app.data.PaymentMethod
import com.kelomart.app.data.PaymentStatus
import com.kelomart.app.data.User
import com.kelomart.app.ui.admin.AdminOrdersScreen
import com.kelomart.app.ui.admin.AdminProductsScreen
import com.kelomart.app.ui.admin.AdminProductsViewModel
import com.kelomart.app.ui.admin.CategoriesScreen
import com.kelomart.app.ui.admin.CategoriesViewModel
import com.kelomart.app.ui.admin.DashboardScreen
import com.kelomart.app.ui.admin.DashboardViewModel
import com.kelomart.app.ui.admin.ProductFormScreen
import com.kelomart.app.ui.admin.ReportsScreen
import com.kelomart.app.ui.admin.ReportsViewModel
import com.kelomart.app.ui.auth.AuthViewModel
import com.kelomart.app.ui.auth.FillProfileScreen
import com.kelomart.app.ui.auth.ForgotPinScreen
import com.kelomart.app.ui.auth.PinSetupScreen
import com.kelomart.app.ui.common.ProfileScreen
import com.kelomart.app.ui.common.UiState
import com.kelomart.app.ui.common.appViewModel
import com.kelomart.app.ui.common.rupiah
import com.kelomart.app.ui.components.BottomBarBanner
import com.kelomart.app.ui.components.FloatingBottomBar
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloTab
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.customer.CartScreen
import com.kelomart.app.ui.customer.CartViewModel
import com.kelomart.app.ui.customer.CatalogViewModel
import com.kelomart.app.ui.customer.CheckoutScreen
import com.kelomart.app.ui.customer.ExploreScreen
import com.kelomart.app.ui.customer.ExploreViewModel
import com.kelomart.app.ui.customer.HomeScreen
import com.kelomart.app.ui.customer.OrderDetailScreen
import com.kelomart.app.ui.customer.OrderHistoryScreen
import com.kelomart.app.ui.customer.OrderSuccessScreen
import com.kelomart.app.ui.customer.OrdersViewModel
import com.kelomart.app.ui.customer.ProductDetailScreen
import com.kelomart.app.ui.customer.XenditPaymentScreen
import com.kelomart.app.ui.notifications.NotificationScreen
import com.kelomart.app.ui.notifications.NotificationViewModel
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.LocalReducedMotion
import java.net.URLDecoder
import java.net.URLEncoder

private fun NavController.goTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun ResumeNotificationRefresh(
    notifVm: NotificationViewModel,
    onExtraResume: (() -> Unit)? = null
) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifVm.load(refresh = true)
                onExtraResume?.invoke()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}

// ---------------- Guest Landing & Order Preview ----------------

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun GuestShell(onGoAuth: () -> Unit) {
    val nav = rememberNavController()
    val catalogVm = appViewModel("catalog-guest") { CatalogViewModel(it.repo) }
    val exploreVm = appViewModel("explore-guest") { ExploreViewModel(it.repo, it.session) }
    val reducedMotion = LocalReducedMotion.current

    var showLoginDialog by remember { mutableStateOf(false) }
    var loginPromptProduct by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize()) {
        SharedTransitionLayout {
            NavHost(
                navController = nav,
                startDestination = "landing",
                enterTransition = {
                    if (reducedMotion) fadeIn(tween(1))
                    else slideInHorizontally(KeloMotion.screenTween(300)) { it / 10 } + fadeIn(KeloMotion.screenTween(260))
                },
                exitTransition = {
                    if (reducedMotion) fadeOut(tween(1))
                    else slideOutHorizontally(KeloMotion.screenTween(260)) { -it / 16 } + fadeOut(KeloMotion.screenTween(200))
                },
                popEnterTransition = {
                    if (reducedMotion) fadeIn(tween(1))
                    else slideInHorizontally(KeloMotion.screenTween(300)) { -it / 10 } + fadeIn(KeloMotion.screenTween(260))
                },
                popExitTransition = {
                    if (reducedMotion) fadeOut(tween(1))
                    else slideOutHorizontally(KeloMotion.screenTween(260)) { it / 10 } + fadeOut(KeloMotion.screenTween(200))
                }
            ) {
                composable("landing") {
                    HomeScreen(
                        user = null,
                        vm = catalogVm,
                        cartCount = 0,
                        unreadNotifs = 0,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this,
                        onProduct = { nav.navigate("product/$it") },
                        onCart = {
                            loginPromptProduct = null
                            showLoginDialog = true
                        },
                        onNotifications = {},
                        onQuickAdd = { null },
                        onLoginClick = onGoAuth,
                        onGuestAddAttempt = { p ->
                            loginPromptProduct = p.name
                            showLoginDialog = true
                        },
                        onOpenExplore = {
                            exploreVm.resetFilters()
                            nav.navigate("explore") { launchSingleTop = true }
                        }
                    )
                }
                composable("explore") {
                    ExploreScreen(
                        vm = exploreVm,
                        cartVm = null,
                        cartCount = 0,
                        onBack = { nav.popBackStack() },
                        onProduct = { nav.navigate("product/$it") },
                        onCart = {
                            loginPromptProduct = null
                            showLoginDialog = true
                        },
                        onGuestAddAttempt = { p ->
                            loginPromptProduct = p.name
                            showLoginDialog = true
                        }
                    )
                }
                composable(
                    "product/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) {
                    val id = it.arguments?.getInt("id") ?: 0
                    ProductDetailScreen(
                        productId = id,
                        catalogVm = catalogVm,
                        cartVm = null,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this,
                        onBack = { nav.popBackStack() },
                        onCart = {
                            loginPromptProduct = null
                            showLoginDialog = true
                        },
                        onRequireLogin = { productName ->
                            loginPromptProduct = productName
                            showLoginDialog = true
                        }
                    )
                }
            }
        }

        if (showLoginDialog) {
            val itemName = loginPromptProduct
            AlertDialog(
                onDismissRequest = { showLoginDialog = false },
                containerColor = KeloColors.Paper,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.ShoppingBasket,
                        contentDescription = null,
                        tint = KeloColors.Red500
                    )
                },
                title = {
                    Text(
                        text = "Masuk untuk Menambahkan Item",
                        style = MaterialTheme.typography.titleLarge,
                        color = KeloColors.Ink
                    )
                },
                text = {
                    Text(
                        text = if (itemName != null) {
                            "Untuk menambahkan \"$itemName\" ke keranjang dan membuat pesanan, silakan masuk atau daftar terlebih dahulu."
                        } else {
                            "Untuk mengakses keranjang dan melanjutkan pesanan, silakan masuk atau daftar terlebih dahulu."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = KeloColors.Ink70
                    )
                },
                confirmButton = {
                    KeloButton(
                        text = "Masuk / Daftar",
                        onClick = {
                            showLoginDialog = false
                            onGoAuth()
                        }
                    )
                },
                dismissButton = {
                    TextButton(onClick = { showLoginDialog = false }) {
                        Text(
                            text = "Nanti Saja",
                            color = KeloColors.Ink50,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        }
    }
}

// ---------------- Customer ----------------

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CustomerShell(user: User) {
    val nav = rememberNavController()
    val catalogVm = appViewModel("catalog-${user.id}") { CatalogViewModel(it.repo) }
    val exploreVm = appViewModel("explore-${user.id}") { ExploreViewModel(it.repo, it.session) }
    val cartVm = appViewModel("cart-${user.id}") { CartViewModel(it.repo) }
    val ordersVm = appViewModel("orders-${user.id}") { OrdersViewModel(it.repo) }
    val notifVm = appViewModel("notif-${user.id}") { NotificationViewModel(it.repo) }
    val authVm = appViewModel("auth-${user.id}") { AuthViewModel(it.repo) }

    LaunchedEffect(user.id) {
        ordersVm.load(null, refresh = true)
    }

    ResumeNotificationRefresh(notifVm) {
        ordersVm.load(null, refresh = true)
    }

    val lines by cartVm.lines.collectAsStateWithLifecycle()
    val ordersState by ordersVm.orders.collectAsStateWithLifecycle()
    val notifState by notifVm.state.collectAsStateWithLifecycle()
    val unreadNotifs by notifVm.unreadCount.collectAsStateWithLifecycle()
    val cartCount = lines.sumOf { it.quantity }
    val entry by nav.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    val reducedMotion = LocalReducedMotion.current

    val activeOrders = remember(ordersState) {
        (ordersState as? UiState.Success)?.data
            ?.filter { it.status in setOf(OrderStatus.MENUNGGU, OrderStatus.DIPROSES, OrderStatus.SIAP) }
            .orEmpty()
    }
    val priorityActiveOrder = remember(activeOrders) {
        activeOrders.firstOrNull {
            (it.paymentMethod == PaymentMethod.XENDIT || it.paymentMethod == "midtrans") &&
                it.paymentStatus != PaymentStatus.LUNAS
        } ?: activeOrders.firstOrNull()
    }
    val latestUnreadNotif = remember(notifState) {
        (notifState as? UiState.Success)?.data?.firstOrNull { !it.isRead }
    }
    val homeDockBanner: BottomBarBanner? = remember(priorityActiveOrder, activeOrders.size, unreadNotifs, latestUnreadNotif) {
        when {
            priorityActiveOrder != null -> {
                val ord = priorityActiveOrder
                val awaitingOnlinePay =
                    (ord.paymentMethod == PaymentMethod.XENDIT || ord.paymentMethod == "midtrans") &&
                        ord.paymentStatus != PaymentStatus.LUNAS
                if (awaitingOnlinePay) {
                    BottomBarBanner(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = "Bayar pesanan",
                        subtitle = "${ord.orderCode} · ${rupiah(ord.totalPrice)}",
                        urgent = true,
                        onClick = { nav.navigate("payment/${ord.id}") }
                    )
                } else {
                    val statusTitle = when (ord.status) {
                        OrderStatus.SIAP -> if (ord.isCourier) "Siap dikirim" else "Siap diambil"
                        OrderStatus.DIPROSES -> "Pesanan diproses"
                        OrderStatus.MENUNGGU -> "Menunggu konfirmasi"
                        else -> "Pesanan aktif"
                    }
                    val sub = if (activeOrders.size > 1) {
                        "${ord.orderCode} · +${activeOrders.size - 1} pesanan"
                    } else {
                        "${ord.orderCode} · ${DeliveryMethod.label(ord.deliveryMethod)}"
                    }
                    BottomBarBanner(
                        icon = if (ord.isCourier) Icons.Filled.LocalShipping else Icons.AutoMirrored.Filled.ReceiptLong,
                        title = statusTitle,
                        subtitle = sub,
                        urgent = ord.status == OrderStatus.SIAP,
                        onClick = { nav.navigate("order/${ord.id}") }
                    )
                }
            }
            unreadNotifs > 0 -> {
                val notif = latestUnreadNotif
                val icon = when (notif?.type) {
                    "order_cancelled" -> Icons.Filled.Close
                    "order_status" -> Icons.Filled.LocalShipping
                    "order_created", "order_new" -> Icons.AutoMirrored.Filled.ReceiptLong
                    else -> Icons.Filled.Notifications
                }
                val title = if (unreadNotifs == 1 && notif != null) notif.title else "$unreadNotifs notifikasi baru"
                val subtitle = when {
                    unreadNotifs == 1 && notif != null -> notif.body
                    notif != null -> notif.title
                    else -> "Pembaruan pesanan"
                }
                BottomBarBanner(
                    icon = icon,
                    title = title,
                    subtitle = subtitle,
                    urgent = false,
                    onClick = { nav.navigate("notifications") }
                )
            }
            else -> null
        }
    }
    val inCartMap = remember(lines) {
        lines.groupBy { it.product.id }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }

    val handleReorder: (Int) -> Unit = { oid ->
        cartVm.reorder(oid) { added, _ ->
            if (added > 0) nav.navigate("cart")
        }
    }

    val tabs = listOf(
        KeloTab("home", "Beranda", Icons.Filled.Home, Icons.Outlined.Home),
        KeloTab("explore", "Cari", Icons.Filled.Search, Icons.Outlined.Search),
        KeloTab("orders", "Pesanan", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, badgeCount = activeOrders.size),
        KeloTab("profile", "Akun", Icons.Filled.Person, Icons.Outlined.Person)
    )

    Box(Modifier.fillMaxSize()) {
        SharedTransitionLayout {
            NavHost(
                navController = nav,
                startDestination = "home",
                enterTransition = {
                    if (reducedMotion) fadeIn(tween(1))
                    else slideInHorizontally(KeloMotion.screenTween(300)) { it / 10 } + fadeIn(KeloMotion.screenTween(260))
                },
                exitTransition = {
                    if (reducedMotion) fadeOut(tween(1))
                    else slideOutHorizontally(KeloMotion.screenTween(260)) { -it / 16 } + fadeOut(KeloMotion.screenTween(200))
                },
                popEnterTransition = {
                    if (reducedMotion) fadeIn(tween(1))
                    else slideInHorizontally(KeloMotion.screenTween(300)) { -it / 10 } + fadeIn(KeloMotion.screenTween(260))
                },
                popExitTransition = {
                    if (reducedMotion) fadeOut(tween(1))
                    else slideOutHorizontally(KeloMotion.screenTween(260)) { it / 10 } + fadeOut(KeloMotion.screenTween(200))
                }
            ) {
                composable("home") {
                    HomeScreen(
                        user = user,
                        vm = catalogVm,
                        cartCount = cartCount,
                        unreadNotifs = unreadNotifs,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this,
                        onProduct = { nav.navigate("product/$it") },
                        onCart = { nav.navigate("cart") },
                        onNotifications = { nav.navigate("notifications") },
                        onQuickAdd = { p -> cartVm.add(p, 1, emptyList(), "") },
                        onQuickRemove = { p -> cartVm.decrementProduct(p.id) },
                        hasBottomDockBanner = homeDockBanner != null,
                        inCartByProduct = inCartMap,
                        onOpenExplore = {
                            exploreVm.resetFilters()
                            nav.navigate("explore") { launchSingleTop = true }
                        }
                    )
                }
                composable("explore") {
                    ExploreScreen(
                        vm = exploreVm,
                        cartVm = cartVm,
                        cartCount = cartCount,
                        onBack = { nav.popBackStack() },
                        onProduct = { nav.navigate("product/$it") },
                        onCart = { nav.navigate("cart") }
                    )
                }
                composable(
                    "product/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) {
                    val id = it.arguments?.getInt("id") ?: 0
                    ProductDetailScreen(
                        productId = id,
                        catalogVm = catalogVm,
                        cartVm = cartVm,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this,
                        onBack = { nav.popBackStack() },
                        onCart = { nav.navigate("cart") }
                    )
                }
                composable("cart") {
                    CartScreen(
                        cartVm = cartVm,
                        onBack = { nav.popBackStack() },
                        onShop = { nav.goTab("home") },
                        onProceedCheckout = { nav.navigate("checkout") }
                    )
                }
                composable("checkout") {
                    CheckoutScreen(
                        user = user,
                        cartVm = cartVm,
                        onBack = { nav.popBackStack() },
                        onForgotPin = { nav.navigate("forgot_pin") },
                        onSetupPin = { nav.navigate("change_pin") },
                        onOrderSuccess = { order ->
                            notifVm.load(refresh = true)
                            ordersVm.load(null, refresh = true)
                            catalogVm.refresh(initial = false)
                            exploreVm.refresh(initial = false)
                            if (order.paymentMethod == PaymentMethod.XENDIT && !order.paymentUrl.isNullOrBlank()) {
                                nav.navigate("payment/${order.id}") {
                                    popUpTo("cart") { inclusive = true }
                                }
                            } else {
                                val encoded = URLEncoder.encode(order.orderCode, "UTF-8")
                                nav.navigate("order_success/${order.id}/$encoded/${order.isCourier}") {
                                    popUpTo("cart") { inclusive = true }
                                }
                            }
                        }
                    )
                }
                composable(
                    "payment/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) {
                    val id = it.arguments?.getInt("id") ?: 0
                    XenditPaymentScreen(
                        orderId = id,
                        user = user,
                        vm = ordersVm,
                        onBack = {
                            nav.navigate("order/$id") {
                                popUpTo("home") { inclusive = false }
                            }
                        },
                        onPaymentSuccess = { order ->
                            notifVm.load(refresh = true)
                            ordersVm.load(null, refresh = true)
                            val encoded = URLEncoder.encode(order.orderCode, "UTF-8")
                            nav.navigate("order_success/${order.id}/$encoded/${order.isCourier}") {
                                popUpTo("home") { inclusive = false }
                            }
                        }
                    )
                }
                composable(
                    "order_success/{id}/{code}/{courier}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.IntType },
                        navArgument("code") { type = NavType.StringType },
                        navArgument("courier") { type = NavType.BoolType }
                    )
                ) {
                    val id = it.arguments?.getInt("id") ?: 0
                    val code = URLDecoder.decode(it.arguments?.getString("code") ?: "", "UTF-8")
                    val courier = it.arguments?.getBoolean("courier") ?: false
                    OrderSuccessScreen(
                        orderCode = code,
                        isCourier = courier,
                        onViewOrder = {
                            nav.navigate("order/$id") {
                                popUpTo("home") { inclusive = false }
                            }
                        },
                        onBackHome = { nav.goTab("home") }
                    )
                }
                composable("orders") {
                    OrderHistoryScreen(
                        vm = ordersVm,
                        onOrder = { nav.navigate("order/$it") },
                        onBackHome = { nav.goTab("home") },
                        onReorder = handleReorder
                    )
                }
                composable(
                    "order/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) {
                    OrderDetailScreen(
                        orderId = it.arguments?.getInt("id") ?: 0,
                        isAdmin = false,
                        vm = ordersVm,
                        onBack = { nav.popBackStack() },
                        onPayOnline = { oid -> nav.navigate("payment/$oid") },
                        onReorder = handleReorder
                    )
                }
                composable("notifications") {
                    NotificationScreen(
                        vm = notifVm,
                        onBack = { nav.popBackStack() },
                        onOpenOrder = { nav.navigate("order/$it") }
                    )
                }
                composable("profile") {
                    ProfileScreen(
                        user = user,
                        onEditProfile = { nav.navigate("edit_profile") },
                        onChangePin = { nav.navigate("change_pin") },
                        onForgotPin = { nav.navigate("forgot_pin") },
                        onLogout = { cartVm.clear(); authVm.logout() },
                        unreadNotifs = unreadNotifs,
                        onNotifications = { nav.navigate("notifications") }
                    )
                }
                composable("edit_profile") {
                    FillProfileScreen(
                        user = user,
                        isEditMode = true,
                        onBack = { nav.popBackStack() },
                        onSaved = { nav.popBackStack() }
                    )
                }
                composable("change_pin") {
                    PinSetupScreen(
                        user = user,
                        isChangeMode = true,
                        onBack = { nav.popBackStack() },
                        onForgotPin = { nav.navigate("forgot_pin") },
                        onDone = { nav.popBackStack() }
                    )
                }
                composable("forgot_pin") {
                    ForgotPinScreen(
                        user = user,
                        onBack = { nav.popBackStack() },
                        onResetSuccess = { nav.popBackStack() }
                    )
                }
            }
        }

        if (currentRoute != "explore" && tabs.any { it.route == currentRoute }) {
            FloatingBottomBar(
                tabs = tabs,
                currentRoute = currentRoute,
                onSelect = { route ->
                    if (route == "explore") {
                        exploreVm.resetFilters()
                        nav.navigate("explore") { launchSingleTop = true }
                    } else {
                        nav.goTab(route)
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
                banner = if (currentRoute == "home") homeDockBanner else null
            )
        }
    }
}

// ---------------- Admin ----------------

@Composable
fun AdminShell(user: User) {
    val nav = rememberNavController()
    val dashboardVm = appViewModel("dashboard-${user.id}") { DashboardViewModel(it.repo) }
    val ordersVm = appViewModel("orders-${user.id}") { OrdersViewModel(it.repo) }
    val productsVm = appViewModel("products-${user.id}") { AdminProductsViewModel(it.repo) }
    val reportsVm = appViewModel("reports-${user.id}") { ReportsViewModel(it.repo) }
    val notifVm = appViewModel("notif-${user.id}") { NotificationViewModel(it.repo) }
    val authVm = appViewModel("auth-${user.id}") { AuthViewModel(it.repo) }

    ResumeNotificationRefresh(notifVm)

    val unreadNotifs by notifVm.unreadCount.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    val reducedMotion = LocalReducedMotion.current

    val tabs = listOf(
        KeloTab("dashboard", "Beranda", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        KeloTab("orders", "Pesanan", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
        KeloTab("products", "Produk", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
        KeloTab("reports", "Laporan", Icons.Filled.Assessment, Icons.Outlined.Assessment),
        KeloTab("profile", "Akun", Icons.Filled.Person, Icons.Outlined.Person)
    )

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = nav,
            startDestination = "dashboard",
            enterTransition = {
                if (reducedMotion) fadeIn(tween(1))
                else slideInHorizontally(KeloMotion.screenTween(300)) { it / 10 } + fadeIn(KeloMotion.screenTween(260))
            },
            exitTransition = {
                if (reducedMotion) fadeOut(tween(1))
                else slideOutHorizontally(KeloMotion.screenTween(260)) { -it / 16 } + fadeOut(KeloMotion.screenTween(200))
            },
            popEnterTransition = {
                if (reducedMotion) fadeIn(tween(1))
                else slideInHorizontally(KeloMotion.screenTween(300)) { -it / 10 } + fadeIn(KeloMotion.screenTween(260))
            },
            popExitTransition = {
                if (reducedMotion) fadeOut(tween(1))
                else slideOutHorizontally(KeloMotion.screenTween(260)) { it / 10 } + fadeOut(KeloMotion.screenTween(200))
            }
        ) {
            composable("dashboard") {
                DashboardScreen(
                    vm = dashboardVm,
                    unreadNotifs = unreadNotifs,
                    onOrders = { nav.goTab("orders") },
                    onProducts = { nav.goTab("products") },
                    onNotifications = { nav.navigate("notifications") }
                )
            }
            composable("orders") {
                AdminOrdersScreen(
                    vm = ordersVm,
                    unreadNotifs = unreadNotifs,
                    onOrder = { nav.navigate("order/$it") },
                    onNotifications = { nav.navigate("notifications") }
                )
            }
            composable(
                "order/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) {
                OrderDetailScreen(
                    orderId = it.arguments?.getInt("id") ?: 0,
                    isAdmin = true,
                    vm = ordersVm,
                    onBack = { nav.popBackStack() },
                    onForgotPin = { nav.navigate("forgot_pin") }
                )
            }
            composable("products") {
                AdminProductsScreen(
                    vm = productsVm,
                    onAdd = { nav.navigate("product_form/0") },
                    onEdit = { nav.navigate("product_form/$it") },
                    onCategories = { nav.navigate("categories") }
                )
            }
            composable(
                "product_form/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) {
                val id = it.arguments?.getInt("id") ?: 0
                ProductFormScreen(
                    productId = id.takeIf { v -> v > 0 },
                    onDone = {
                        productsVm.load(showLoading = false)
                        nav.popBackStack()
                    },
                    onBack = { nav.popBackStack() }
                )
            }
            composable("categories") {
                val vm = appViewModel { CategoriesViewModel(it.repo) }
                CategoriesScreen(vm, onBack = { nav.popBackStack() })
            }
            composable("reports") { ReportsScreen(reportsVm) }
            composable("notifications") {
                NotificationScreen(
                    vm = notifVm,
                    onBack = { nav.popBackStack() },
                    onOpenOrder = { nav.navigate("order/$it") }
                )
            }
            composable("profile") {
                ProfileScreen(
                    user = user,
                    onEditProfile = { nav.navigate("edit_profile") },
                    onChangePin = { nav.navigate("change_pin") },
                    onForgotPin = { nav.navigate("forgot_pin") },
                    onLogout = { authVm.logout() },
                    unreadNotifs = unreadNotifs,
                    onNotifications = { nav.navigate("notifications") }
                )
            }
            composable("edit_profile") {
                FillProfileScreen(
                    user = user,
                    isEditMode = true,
                    onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack() }
                )
            }
            composable("change_pin") {
                PinSetupScreen(
                    user = user,
                    isChangeMode = true,
                    onBack = { nav.popBackStack() },
                    onForgotPin = { nav.navigate("forgot_pin") },
                    onDone = { nav.popBackStack() }
                )
            }
            composable("forgot_pin") {
                ForgotPinScreen(
                    user = user,
                    onBack = { nav.popBackStack() },
                    onResetSuccess = { nav.popBackStack() }
                )
            }
        }

        if (tabs.any { it.route == currentRoute }) {
            FloatingBottomBar(
                tabs = tabs,
                currentRoute = currentRoute,
                onSelect = { nav.goTab(it) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
