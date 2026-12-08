package com.kelomart.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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
import com.kelomart.app.ui.common.ProfileScreen
import com.kelomart.app.ui.common.appViewModel
import com.kelomart.app.ui.customer.CartScreen
import com.kelomart.app.ui.customer.CartViewModel
import com.kelomart.app.ui.customer.CatalogScreen
import com.kelomart.app.ui.customer.CatalogViewModel
import com.kelomart.app.ui.customer.OrderDetailScreen
import com.kelomart.app.ui.customer.OrderHistoryScreen
import com.kelomart.app.ui.customer.OrdersViewModel
import com.kelomart.app.ui.customer.ProductDetailScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private fun NavController.goTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun TabBar(nav: NavController, tabs: List<Tab>) {
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    // Bar hanya tampil di layar tingkat atas.
    if (tabs.none { it.route == current }) return
    NavigationBar {
        tabs.forEach { t ->
            NavigationBarItem(
                selected = current == t.route,
                onClick = { nav.goTab(t.route) },
                icon = { Icon(t.icon, t.label) },
                label = { Text(t.label) }
            )
        }
    }
}

// ---------------- Customer ----------------

@Composable
fun CustomerShell(user: User) {
    val nav = rememberNavController()
    val catalogVm = appViewModel("catalog-${user.id}") { CatalogViewModel(it.repo) }
    val cartVm = appViewModel("cart-${user.id}") { CartViewModel(it.repo) }
    val ordersVm = appViewModel("orders-${user.id}") { OrdersViewModel(it.repo) }
    val authVm = appViewModel("auth-${user.id}") { AuthViewModel(it.repo) }
    val lines by cartVm.lines.collectAsStateWithLifecycle()
    val cartCount = lines.sumOf { it.quantity }

    val tabs = listOf(
        Tab("catalog", "Belanja", Icons.Filled.Storefront),
        Tab("orders", "Pesanan", Icons.Filled.ReceiptLong),
        Tab("profile", "Akun", Icons.Filled.AccountCircle)
    )

    Scaffold(bottomBar = { TabBar(nav, tabs) }) { pad ->
        NavHost(nav, startDestination = "catalog", modifier = Modifier.padding(bottom = pad.calculateBottomPadding())) {
            composable("catalog") {
                CatalogScreen(
                    catalogVm, cartCount, cartTotal = lines.sumOf { it.subtotal },
                    onProduct = { nav.navigate("product/$it") }, onCart = { nav.navigate("cart") },
                    onQuickAdd = { p -> cartVm.add(p, 1, emptyList(), "") }
                )
            }
            composable("product/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                val id = it.arguments?.getInt("id") ?: 0
                ProductDetailScreen(id, catalogVm, cartVm, onBack = { nav.popBackStack() }, onCart = { nav.navigate("cart") })
            }
            composable("cart") {
                CartScreen(cartVm, onBack = { nav.popBackStack() }, onOrderPlaced = { id ->
                    nav.navigate("order/$id") { popUpTo("cart") { inclusive = true } }
                })
            }
            composable("orders") { OrderHistoryScreen(ordersVm, onOrder = { nav.navigate("order/$it") }) }
            composable("order/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                OrderDetailScreen(it.arguments?.getInt("id") ?: 0, isAdmin = false, vm = ordersVm, onBack = { nav.popBackStack() })
            }
            composable("profile") {
                ProfileScreen(user, onLogout = { cartVm.clear(); authVm.logout() })
            }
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
    val authVm = appViewModel("auth-${user.id}") { AuthViewModel(it.repo) }

    val tabs = listOf(
        Tab("dashboard", "Dashboard", Icons.Filled.Dashboard),
        Tab("orders", "Pesanan", Icons.Filled.ReceiptLong),
        Tab("products", "Produk", Icons.Filled.Inventory2),
        Tab("reports", "Laporan", Icons.Filled.Assessment),
        Tab("profile", "Akun", Icons.Filled.AccountCircle)
    )

    Scaffold(bottomBar = { TabBar(nav, tabs) }) { pad ->
        NavHost(nav, startDestination = "dashboard", modifier = Modifier.padding(bottom = pad.calculateBottomPadding())) {
            composable("dashboard") {
                DashboardScreen(dashboardVm, onOrders = { nav.goTab("orders") }, onProducts = { nav.goTab("products") })
            }
            composable("orders") { AdminOrdersScreen(ordersVm, onOrder = { nav.navigate("order/$it") }) }
            composable("order/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                OrderDetailScreen(it.arguments?.getInt("id") ?: 0, isAdmin = true, vm = ordersVm, onBack = { nav.popBackStack() })
            }
            composable("products") {
                AdminProductsScreen(
                    productsVm,
                    onAdd = { nav.navigate("product_form/0") },
                    onEdit = { nav.navigate("product_form/$it") },
                    onCategories = { nav.navigate("categories") }
                )
            }
            composable("product_form/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                val id = it.arguments?.getInt("id") ?: 0
                ProductFormScreen(
                    productId = id.takeIf { v -> v > 0 },
                    onDone = { nav.popBackStack() },
                    onBack = { nav.popBackStack() }
                )
            }
            composable("categories") {
                val vm = appViewModel { CategoriesViewModel(it.repo) }
                CategoriesScreen(vm, onBack = { nav.popBackStack() })
            }
            composable("reports") { ReportsScreen(reportsVm) }
            composable("profile") { ProfileScreen(user, onLogout = { authVm.logout() }) }
        }
    }
}
