package com.kelomart.app.ui.admin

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.data.Product
import com.kelomart.app.ui.common.EmptyBox
import com.kelomart.app.ui.common.KeloTopBar
import com.kelomart.app.ui.common.ProductImage
import com.kelomart.app.ui.common.StateContent
import com.kelomart.app.ui.common.UiState
import com.kelomart.app.ui.common.rupiah
import com.kelomart.app.data.OrderStatus
import com.kelomart.app.ui.customer.OrderCard
import com.kelomart.app.ui.customer.OrdersViewModel

// ---------------- Dashboard ----------------

@Composable
fun DashboardScreen(vm: DashboardViewModel, onOrders: () -> Unit, onProducts: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load() }

    Scaffold(topBar = { KeloTopBar("Dashboard") }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            StateContent(state, onRetry = vm::load) { d ->
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard("Omzet hari ini", rupiah(d.summary.todayRevenue), Modifier.weight(1f))
                            StatCard("Transaksi selesai", d.summary.todayTransactions.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard("Pesanan menunggu", d.summary.pendingOrders.toString(), Modifier.weight(1f), onClick = onOrders, highlight = d.summary.pendingOrders > 0)
                            StatCard("Stok menipis", d.summary.lowStockCount.toString(), Modifier.weight(1f), onClick = onProducts, highlight = d.summary.lowStockCount > 0)
                        }
                    }
                    item { Text("Produk terlaris", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                    if (d.summary.bestSelling.isEmpty()) item { Text("Belum ada penjualan selesai", color = MaterialTheme.colorScheme.outline) }
                    items(d.summary.bestSelling, key = { "b" + it.productId }) { b ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(b.productName, Modifier.weight(1f))
                            Text("${b.sold} terjual", color = MaterialTheme.colorScheme.outline)
                        }
                    }
                    item { Text("Perlu restock", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                    if (d.lowStock.isEmpty()) item { Text("Semua stok aman", color = MaterialTheme.colorScheme.outline) }
                    items(d.lowStock, key = { "l" + it.id }) { p ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(p.name, Modifier.weight(1f))
                            Text("sisa ${p.stock} (min ${p.stockMin})", color = if (p.stock == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier, onClick: (() -> Unit)? = null, highlight: Boolean = false) {
    val colors = CardDefaults.cardColors(
        containerColor = if (highlight) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
    )
    val content: @Composable () -> Unit = {
        Column(Modifier.padding(14.dp)) {
            Text(label, fontSize = 12.sp)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
    if (onClick != null) Card(onClick = onClick, colors = colors, modifier = modifier) { content() }
    else Card(colors = colors, modifier = modifier) { content() }
}

// ---------------- Pesanan masuk (admin) ----------------

@Composable
fun AdminOrdersScreen(vm: OrdersViewModel, onOrder: (Int) -> Unit) {
    val orders by vm.orders.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(filter) { vm.load(filter) }

    Scaffold(topBar = { KeloTopBar("Pesanan Masuk") }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("Semua") }) }
                items(OrderStatus.all) { s ->
                    FilterChip(selected = filter == s, onClick = { filter = s }, label = { Text(OrderStatus.label(s)) })
                }
            }
            StateContent(orders, onRetry = { vm.load(filter) }) { list ->
                if (list.isEmpty()) EmptyBox("Tidak ada pesanan")
                else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(list, key = { it.id }) { o -> OrderCard(o, showCustomer = true) { onOrder(o.id) } }
                }
            }
        }
    }
}

// ---------------- Kelola Produk ----------------

@Composable
fun AdminProductsScreen(vm: AdminProductsViewModel, onAdd: () -> Unit, onEdit: (Int) -> Unit, onCategories: () -> Unit) {
    val products by vm.products.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var toDelete by remember { mutableStateOf<Product?>(null) }

    LaunchedEffect(Unit) { vm.load(showLoading = false) }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.consumeMessage() }
    }

    Scaffold(
        topBar = {
            KeloTopBar("Kelola Produk", actions = {
                IconButton(onClick = onCategories) { Icon(Icons.Filled.Category, "Kategori") }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Filled.Add, "Tambah produk", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query, onValueChange = vm::onQueryChange, singleLine = true,
                placeholder = { Text("Cari produk") }, leadingIcon = { Icon(Icons.Filled.Search, null) },
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            StateContent(products, onRetry = { vm.load() }) { list ->
                if (list.isEmpty()) EmptyBox("Belum ada produk")
                else LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(list, key = { it.id }) { p ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(1.dp)) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                ProductImage(p.imageUrl, Modifier.size(56.dp))
                                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                    Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(rupiah(p.price), color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        "Stok ${p.stock}" + if (p.isLowStock) " (menipis)" else "",
                                        fontSize = 12.sp,
                                        color = if (p.isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Switch(checked = p.isAvailable, onCheckedChange = { vm.toggleAvailability(p) })
                                    Text(if (p.isAvailable) "Tersedia" else "Habis", fontSize = 10.sp)
                                }
                                IconButton(onClick = { onEdit(p.id) }) { Icon(Icons.Filled.Edit, "Ubah") }
                                IconButton(onClick = { toDelete = p }) { Icon(Icons.Filled.Delete, "Hapus", tint = MaterialTheme.colorScheme.error) }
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
            confirmButton = { TextButton(onClick = { vm.delete(p); toDelete = null }) { Text("Hapus") } },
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
    // null = dialog tertutup; id 0 = tambah baru; id > 0 = ubah nama
    var editing by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var toDelete by remember { mutableStateOf<com.kelomart.app.data.Category?>(null) }

    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.consumeMessage() } }

    Scaffold(
        topBar = { KeloTopBar("Kategori", navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") } }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = 0 to "" }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Filled.Add, "Tambah kategori", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            StateContent(state, onRetry = vm::load) { list ->
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(list, key = { it.id }) { c ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.name, fontWeight = FontWeight.SemiBold)
                                    Text("${c.productCount} produk", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                }
                                IconButton(onClick = { editing = c.id to c.name }) { Icon(Icons.Filled.Edit, "Ubah") }
                                IconButton(onClick = { toDelete = c }) { Icon(Icons.Filled.Delete, "Hapus", tint = MaterialTheme.colorScheme.error) }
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
            title = { Text(if (id == 0) "Tambah kategori" else "Ubah kategori") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Nama kategori") }) },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    if (id == 0) vm.add(name) else vm.rename(id, name)
                    editing = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Batal") } }
        )
    }
    toDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus kategori?") },
            text = { Text("Kategori ${c.name} hanya bisa dihapus jika tidak ada produk di dalamnya.") },
            confirmButton = { TextButton(onClick = { vm.delete(c.id); toDelete = null }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Batal") } }
        )
    }
}

// ---------------- Laporan ----------------

@Composable
fun ReportsScreen(vm: ReportsViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val range by vm.range.collectAsStateWithLifecycle()

    Scaffold(topBar = { KeloTopBar("Laporan Penjualan") }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportRange.entries.forEach { r ->
                    FilterChip(selected = range == r, onClick = { vm.load(r) }, label = { Text(r.label) })
                }
            }
            StateContent(state, onRetry = { vm.load() }) { rep ->
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard("Total omzet", rupiah(rep.totalRevenue), Modifier.weight(1f))
                            StatCard("Jumlah transaksi", rep.totalTransactions.toString(), Modifier.weight(1f))
                        }
                    }
                    item { Text("Per hari", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                    if (rep.days.isEmpty()) item { Text("Belum ada transaksi selesai pada periode ini", color = MaterialTheme.colorScheme.outline) }
                    items(rep.days, key = { it.date }) { d ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(d.date, Modifier.weight(1f))
                            Text("${d.transactions} trx", color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(end = 12.dp))
                            Text(rupiah(d.revenue), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    item { Spacer(Modifier.height(8.dp)); Text("Produk terlaris", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                    items(rep.bestSelling, key = { "b" + it.productId }) { b ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(b.productName, Modifier.weight(1f))
                            Text("${b.sold} terjual", color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(end = 12.dp))
                            Text(rupiah(b.revenue))
                        }
                    }
                }
            }
        }
    }
}
