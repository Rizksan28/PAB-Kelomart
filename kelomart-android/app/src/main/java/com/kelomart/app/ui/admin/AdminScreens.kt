package com.kelomart.app.ui.admin

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.R
import com.kelomart.app.data.Category
import com.kelomart.app.data.OrderStatus
import com.kelomart.app.data.Product
import com.kelomart.app.ui.common.StateContent
import com.kelomart.app.ui.common.rupiah
import com.kelomart.app.ui.components.AnimatedBarChart
import com.kelomart.app.ui.components.BarDatum
import com.kelomart.app.ui.components.EmptyState
import com.kelomart.app.ui.components.KeloTextField
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.components.ProductImage
import com.kelomart.app.ui.components.RefreshBox
import com.kelomart.app.ui.customer.OrderCard
import com.kelomart.app.ui.customer.OrdersViewModel
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.KeloPriceStyle
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import com.kelomart.app.ui.theme.LocalReducedMotion

// ---------------- Dashboard ----------------

@Composable
fun DashboardScreen(
    vm: DashboardViewModel,
    unreadNotifs: Int,
    onOrders: () -> Unit,
    onProducts: () -> Unit,
    onNotifications: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current

    LaunchedEffect(Unit) { vm.load(refresh = true) }

    Column(Modifier.fillMaxSize().background(KeloColors.Paper)) {
        KeloTopBar(
            title = "Dashboard Toko",
            actions = {
                IconButton(onClick = onNotifications, modifier = Modifier.size(48.dp)) {
                    Box {
                        Icon(Icons.Filled.Notifications, contentDescription = "Notifikasi", tint = KeloColors.Ink)
                        if (unreadNotifs > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-2).dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(KeloColors.Red500)
                            )
                        }
                    }
                }
            }
        )

        RefreshBox(
            isRefreshing = refreshing,
            onRefresh = { vm.load(refresh = true) },
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            StateContent(state, onRetry = { vm.load() }) { d ->
                // Count-up revenue animation
                val revAnim = remember(d.summary.todayRevenue) {
                    Animatable(if (reducedMotion) d.summary.todayRevenue.toFloat() else 0f)
                }
                LaunchedEffect(d.summary.todayRevenue, reducedMotion) {
                    if (reducedMotion) revAnim.snapTo(d.summary.todayRevenue.toFloat())
                    else revAnim.animateTo(d.summary.todayRevenue.toFloat(), KeloMotion.screenTween(KeloMotion.Dur.Hero))
                }

                LazyColumn(
                    contentPadding = PaddingValues(
                        start = KeloSpace.Screen,
                        end = KeloSpace.Screen,
                        top = 8.dp,
                        bottom = 104.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero Revenue Card
                    item(key = "hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(KeloRadius.Card))
                                .background(Brush.linearGradient(listOf(KeloColors.Ink, KeloColors.Ink70)))
                                .padding(20.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Omzet Hari Ini",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KeloColors.Paper.copy(alpha = 0.72f)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = rupiah(revAnim.value.toInt()),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = KeloColors.Paper
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "${d.summary.todayTransactions} transaksi selesai • ${d.summary.totalProducts} total produk",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KeloColors.Paper.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    // 2 KPI cards
                    item(key = "kpis") {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiCard(
                                label = "Pesanan Menunggu",
                                value = d.summary.pendingOrders.toString(),
                                highlight = d.summary.pendingOrders > 0,
                                onClick = onOrders,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                label = "Stok Menipis",
                                value = d.summary.lowStockCount.toString(),
                                highlight = d.summary.lowStockCount > 0,
                                onClick = onProducts,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 7-day sales chart
                    if (d.weeklyDays.isNotEmpty()) {
                        item(key = "chart") {
                            Surface(
                                shape = RoundedCornerShape(KeloRadius.Card),
                                color = KeloColors.Lavender50,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Omzet 7 Hari Terakhir", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                                    Text("Ketuk batang grafik untuk detail harian", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                                    Spacer(Modifier.height(14.dp))
                                    AnimatedBarChart(
                                        data = d.weeklyDays.map { day ->
                                            BarDatum(
                                                label = day.date.takeLast(5),
                                                value = day.revenue,
                                                detail = "${rupiah(day.revenue)} (${day.transactions} trx)"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Best sellers
                    item(key = "best-hdr") {
                        Text("Produk Terlaris", style = MaterialTheme.typography.titleMedium, color = KeloColors.Ink)
                    }
                    if (d.summary.bestSelling.isEmpty()) {
                        item(key = "best-empty") {
                            Text("Belum ada penjualan selesai.", style = MaterialTheme.typography.bodyMedium, color = KeloColors.Ink50)
                        }
                    } else {
                        items(d.summary.bestSelling, key = { "b" + it.productId }) { b ->
                            Surface(
                                shape = RoundedCornerShape(KeloRadius.Field),
                                color = KeloColors.Paper,
                                border = BorderStroke(1.dp, KeloColors.Lavender)
                            ) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(b.productName, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = KeloColors.Ink)
                                    Text("${b.sold} terjual", style = MaterialTheme.typography.labelLarge, color = KeloColors.Red600)
                                }
                            }
                        }
                    }

                    // Restock alert
                    item(key = "low-hdr") {
                        Text("Perlu Restock", style = MaterialTheme.typography.titleMedium, color = KeloColors.Ink)
                    }
                    if (d.lowStock.isEmpty()) {
                        item(key = "low-empty") {
                            Text("Semua stok produk aman.", style = MaterialTheme.typography.bodyMedium, color = KeloColors.Ink50)
                        }
                    } else {
                        items(d.lowStock, key = { "l" + it.id }) { p ->
                            Surface(
                                shape = RoundedCornerShape(KeloRadius.Field),
                                color = KeloColors.DangerSoft.copy(alpha = 0.55f),
                                modifier = Modifier.clickable(onClick = onProducts)
                            ) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = KeloColors.Danger, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(p.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = KeloColors.Ink)
                                    Text("Sisa ${p.stock} (min ${p.stockMin})", style = MaterialTheme.typography.labelMedium, color = KeloColors.Danger)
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
private fun KpiCard(
    label: String,
    value: String,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(KeloRadius.Card),
        color = if (highlight) KeloColors.Red50 else KeloColors.Lavender50,
        border = if (highlight) BorderStroke(1.dp, KeloColors.Red500.copy(alpha = 0.35f)) else null
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = if (highlight) KeloColors.Red600 else KeloColors.Ink
            )
        }
    }
}

// ---------------- Pesanan masuk (admin) ----------------

@Composable
fun AdminOrdersScreen(
    vm: OrdersViewModel,
    unreadNotifs: Int,
    onOrder: (Int) -> Unit,
    onNotifications: () -> Unit
) {
    val orders by vm.orders.collectAsStateWithLifecycle()
    val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(filter) { vm.load(filter) }

    Column(Modifier.fillMaxSize().background(KeloColors.Paper)) {
        KeloTopBar(
            title = "Pesanan Masuk",
            actions = {
                IconButton(onClick = onNotifications, modifier = Modifier.size(48.dp)) {
                    Box {
                        Icon(Icons.Filled.Notifications, contentDescription = "Notifikasi", tint = KeloColors.Ink)
                        if (unreadNotifs > 0) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-2).dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(KeloColors.Red500)
                            )
                        }
                    }
                }
            }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = KeloSpace.Screen, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filter == null,
                    onClick = { filter = null },
                    label = { Text("Semua") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KeloColors.Red50,
                        selectedLabelColor = KeloColors.Red600
                    )
                )
            }
            items(OrderStatus.all) { s ->
                FilterChip(
                    selected = filter == s,
                    onClick = { filter = s },
                    label = { Text(OrderStatus.label(s)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KeloColors.Red50,
                        selectedLabelColor = KeloColors.Red600
                    )
                )
            }
        }

        RefreshBox(
            isRefreshing = refreshing,
            onRefresh = { vm.load(filter, refresh = true) },
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            StateContent(orders, onRetry = { vm.load(filter) }) { list ->
                if (list.isEmpty()) {
                    EmptyState(
                        title = "Tidak ada pesanan",
                        subtitle = "Pesanan pelanggan pada status ini akan muncul di sini.",
                        illustrationRes = R.drawable.illu_empty_orders
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = KeloSpace.Screen,
                            end = KeloSpace.Screen,
                            top = 8.dp,
                            bottom = 104.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(list, key = { it.id }) { o -> OrderCard(o, showCustomer = true) { onOrder(o.id) } }
                    }
                }
            }
        }
    }
}

// ---------------- Kelola Produk ----------------

@Composable
fun AdminProductsScreen(
    vm: AdminProductsViewModel,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    onCategories: () -> Unit
) {
    val products by vm.products.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var toDelete by remember { mutableStateOf<Product?>(null) }

    LaunchedEffect(Unit) { vm.load(showLoading = false) }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.consumeMessage() }
    }

    Scaffold(
        containerColor = KeloColors.Paper,
        topBar = {
            KeloTopBar(
                title = "Kelola Produk",
                actions = {
                    IconButton(onClick = onCategories, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Category, contentDescription = "Kelola Kategori", tint = KeloColors.Ink)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar, modifier = Modifier.padding(bottom = 86.dp)) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = KeloColors.Red500,
                contentColor = KeloColors.Paper,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 82.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah produk")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = vm::onQueryChange,
                singleLine = true,
                placeholder = { Text("Cari produk...", color = KeloColors.Ink50) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = KeloColors.Ink50) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { vm.onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Bersihkan", tint = KeloColors.Ink50)
                        }
                    }
                },
                shape = RoundedCornerShape(KeloRadius.Pill),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = KeloColors.Lavender50,
                    unfocusedContainerColor = KeloColors.Lavender50,
                    focusedBorderColor = KeloColors.Ink,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = KeloSpace.Screen, vertical = 8.dp)
            )

            RefreshBox(
                isRefreshing = refreshing,
                onRefresh = { vm.load(showLoading = false, refresh = true) },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                StateContent(products, onRetry = { vm.load() }) { list ->
                    if (list.isEmpty()) {
                        EmptyState(
                            title = "Belum ada produk",
                            subtitle = "Ketuk tombol + untuk menambah produk pertama toko Anda.",
                            illustrationRes = R.drawable.illu_empty_cart,
                            actionLabel = "Tambah Produk",
                            onAction = onAdd
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = KeloSpace.Screen,
                                end = KeloSpace.Screen,
                                top = 8.dp,
                                bottom = 156.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list, key = { it.id }) { p ->
                                Surface(
                                    shape = RoundedCornerShape(KeloRadius.Card),
                                    color = KeloColors.Paper,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shadow(4.dp, RoundedCornerShape(KeloRadius.Card), ambientColor = KeloColors.Ink.copy(alpha = 0.05f))
                                ) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        ProductImage(p.imageUrl, Modifier.size(60.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(p.name, style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(rupiah(p.price), color = KeloColors.Red600, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Stok ${p.stock}" + if (p.isLowStock) " (menipis)" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (p.isLowStock) KeloColors.Danger else KeloColors.Ink50
                                            )
                                        }
                                        Switch(
                                            checked = p.isAvailable,
                                            onCheckedChange = { vm.toggleAvailability(p) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = KeloColors.Paper,
                                                checkedTrackColor = KeloColors.Red500
                                            )
                                        )
                                        IconButton(onClick = { onEdit(p.id) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Ubah ${p.name}", tint = KeloColors.Ink)
                                        }
                                        IconButton(onClick = { toDelete = p }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus ${p.name}", tint = KeloColors.Danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus produk?") },
            text = { Text("${p.name} akan dihapus. Jika sudah pernah dipesan, produk hanya ditandai tidak tersedia.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(p); toDelete = null }) {
                    Text("Hapus", color = KeloColors.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Batal") } }
        )
    }
}

// ---------------- Kategori ----------------

@Composable
fun CategoriesScreen(vm: CategoriesViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var toDelete by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.consumeMessage() } }

    Scaffold(
        containerColor = KeloColors.Paper,
        topBar = { KeloTopBar("Kategori Produk", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = 0 to "" },
                containerColor = KeloColors.Red500,
                contentColor = KeloColors.Paper,
                shape = CircleShape,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah kategori")
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            StateContent(state, onRetry = vm::load) { list ->
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = KeloSpace.Screen, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list, key = { it.id }) { c ->
                        Surface(
                            shape = RoundedCornerShape(KeloRadius.Card),
                            color = KeloColors.Paper,
                            border = BorderStroke(1.dp, KeloColors.Lavender)
                        ) {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                                    Text("${c.productCount} produk", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                                }
                                IconButton(onClick = { editing = c.id to c.name }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Ubah", tint = KeloColors.Ink)
                                }
                                IconButton(onClick = { toDelete = c }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = KeloColors.Danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { (id, initial) ->
        var name by remember { mutableStateOf(initial) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (id == 0) "Tambah Kategori" else "Ubah Kategori") },
            text = { KeloTextField(value = name, onValueChange = { name = it }, label = "Nama kategori") },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    if (id == 0) vm.add(name) else vm.rename(id, name)
                    editing = null
                }) { Text("Simpan", color = KeloColors.Red600, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Batal") } }
        )
    }

    toDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus kategori?") },
            text = { Text("Kategori ${c.name} hanya bisa dihapus jika tidak ada produk di dalamnya.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(c.id); toDelete = null }) {
                    Text("Hapus", color = KeloColors.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Batal") } }
        )
    }
}

// ---------------- Laporan ----------------

@Composable
fun ReportsScreen(vm: ReportsViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val range by vm.range.collectAsStateWithLifecycle()
    val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(KeloColors.Paper)) {
        KeloTopBar("Laporan Penjualan")

        // Segmented range picker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KeloSpace.Screen, vertical = 8.dp)
                .clip(RoundedCornerShape(KeloRadius.Pill))
                .background(KeloColors.Lavender50)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ReportRange.entries.forEach { r ->
                val selected = range == r
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(KeloRadius.Pill))
                        .background(if (selected) KeloColors.Paper else Color.Transparent)
                        .clickable { vm.load(r) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = r.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) KeloColors.Ink else KeloColors.Ink50,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        RefreshBox(
            isRefreshing = refreshing,
            onRefresh = { vm.load(refresh = true) },
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            StateContent(state, onRetry = { vm.load() }) { rep ->
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = KeloSpace.Screen,
                        end = KeloSpace.Screen,
                        top = 8.dp,
                        bottom = 104.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "rep-kpis") {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(KeloRadius.Card),
                                color = KeloColors.Red50,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Total Omzet", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
                                    Spacer(Modifier.height(4.dp))
                                    Text(rupiah(rep.totalRevenue), style = KeloPriceStyle, color = KeloColors.Red600)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(KeloRadius.Card),
                                color = KeloColors.Lavender50,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Transaksi", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
                                    Spacer(Modifier.height(4.dp))
                                    Text(rep.totalTransactions.toString(), style = MaterialTheme.typography.headlineMedium, color = KeloColors.Ink)
                                }
                            }
                        }
                    }

                    if (rep.days.isNotEmpty()) {
                        item(key = "rep-chart") {
                            Surface(
                                shape = RoundedCornerShape(KeloRadius.Card),
                                color = KeloColors.Lavender50
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Grafik Harian", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                                    Spacer(Modifier.height(12.dp))
                                    AnimatedBarChart(
                                        data = rep.days.takeLast(7).map { d ->
                                            BarDatum(
                                                label = d.date.takeLast(5),
                                                value = d.revenue,
                                                detail = "${rupiah(d.revenue)} (${d.transactions} trx)"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "rep-day-hdr") {
                        Text("Rincian Per Hari", style = MaterialTheme.typography.titleMedium, color = KeloColors.Ink)
                    }
                    if (rep.days.isEmpty()) {
                        item(key = "rep-day-empty") {
                            Text("Belum ada transaksi selesai pada periode ini.", style = MaterialTheme.typography.bodyMedium, color = KeloColors.Ink50)
                        }
                    } else {
                        items(rep.days, key = { it.date }) { d ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(d.date, Modifier.weight(1f), color = KeloColors.Ink)
                                Text("${d.transactions} trx", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50, modifier = Modifier.padding(end = 12.dp))
                                Text(rupiah(d.revenue), fontWeight = FontWeight.Bold, color = KeloColors.Ink)
                            }
                            HorizontalDivider(color = KeloColors.Lavender)
                        }
                    }

                    item(key = "rep-best-hdr") {
                        Spacer(Modifier.height(4.dp))
                        Text("Produk Terlaris", style = MaterialTheme.typography.titleMedium, color = KeloColors.Ink)
                    }
                    items(rep.bestSelling, key = { "b" + it.productId }) { b ->
                        Surface(
                            shape = RoundedCornerShape(KeloRadius.Field),
                            color = KeloColors.Paper,
                            border = BorderStroke(1.dp, KeloColors.Lavender)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Inventory2, contentDescription = null, tint = KeloColors.Red500, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(b.productName, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = KeloColors.Ink)
                                Text("${b.sold}× • ${rupiah(b.revenue)}", style = MaterialTheme.typography.labelLarge, color = KeloColors.Ink70)
                            }
                        }
                    }
                }
            }
        }
    }
}
