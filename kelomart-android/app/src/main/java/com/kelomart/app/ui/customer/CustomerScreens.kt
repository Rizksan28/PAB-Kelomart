package com.kelomart.app.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import com.kelomart.app.data.DeliveryMethod
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.data.Order
import com.kelomart.app.data.OrderStatus
import com.kelomart.app.data.Product
import com.kelomart.app.data.ProductOption
import com.kelomart.app.ui.common.EmptyBox
import com.kelomart.app.ui.common.ErrorBox
import com.kelomart.app.ui.common.FormError
import com.kelomart.app.ui.common.KeloTopBar
import com.kelomart.app.ui.common.LoadingBox
import com.kelomart.app.ui.common.ProductImage
import com.kelomart.app.ui.common.QtyStepper
import com.kelomart.app.ui.common.StateContent
import com.kelomart.app.ui.common.StatusChip
import com.kelomart.app.ui.common.UiState
import com.kelomart.app.ui.common.prettyDate
import com.kelomart.app.ui.common.rupiah
import kotlinx.coroutines.launch

// ---------------- Katalog ----------------

@Composable
fun CatalogScreen(
    vm: CatalogViewModel,
    cartCount: Int,
    cartTotal: Int,
    onProduct: (Int) -> Unit,
    onCart: () -> Unit,
    onQuickAdd: (Product) -> String?
) {
    val products by vm.products.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val selected by vm.categoryId.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            KeloTopBar("KeloMart", actions = {
                IconButton(onClick = onCart) {
                    BadgedBox(badge = { if (cartCount > 0) Badge { Text(cartCount.toString()) } }) {
                        Icon(Icons.Filled.ShoppingCart, "Keranjang")
                    }
                }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { if (cartCount > 0) CartBar(cartCount, cartTotal, onCart) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query, onValueChange = vm::onQueryChange, singleLine = true,
                placeholder = { Text("Cari produk") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = selected == null, onClick = { vm.onCategory(null) }, label = { Text("Semua") }) }
                items(categories, key = { it.id }) { c ->
                    FilterChip(selected = selected == c.id, onClick = { vm.onCategory(c.id) }, label = { Text(c.name) })
                }
            }
            Spacer(Modifier.height(4.dp))
            StateContent(products, onRetry = vm::refresh) { list ->
                if (list.isEmpty()) EmptyBox("Produk tidak ditemukan")
                else LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(list, key = { it.id }) { p ->
                        ProductCard(p, onClick = { onProduct(p.id) }, onQuickAdd = {
                            // Produk dengan pilihan rasa/ukuran harus dibuka dulu agar pelanggan memilih.
                            if (p.optionList.isNotEmpty()) onProduct(p.id)
                            else scope.launch {
                                snackbar.currentSnackbarData?.dismiss()
                                snackbar.showSnackbar(onQuickAdd(p) ?: "${p.name} masuk keranjang")
                            }
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun CartBar(count: Int, total: Int, onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.primary, shadowElevation = 8.dp) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.ShoppingCart, null, tint = Color.White)
            Text(
                "$count item", color = Color.White, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 10.dp).weight(1f)
            )
            Text(rupiah(total), color = Color.White, fontWeight = FontWeight.Bold)
            Text("  Lihat keranjang", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun ProductCard(p: Product, onClick: () -> Unit, onQuickAdd: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                ProductImage(p.imageUrl, Modifier.fillMaxSize())
                if (!p.canOrder) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                        Text("Stok habis", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    if (p.isLowStock) {
                        Box(
                            Modifier.align(Alignment.TopStart).padding(8.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary).padding(horizontal = 8.dp, vertical = 3.dp)
                        ) { Text("Sisa ${p.stock}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary) }
                    }
                    FilledIconButton(
                        onClick = onQuickAdd,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(36.dp)
                    ) { Icon(Icons.Filled.Add, "Tambah ${p.name}") }
                }
            }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                Text(p.categoryName ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                val from = if (p.optionList.isNotEmpty()) "Mulai " else ""
                Text(from + rupiah(p.price), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------------- Detail Produk ----------------

@Composable
fun ProductDetailScreen(productId: Int, catalogVm: CatalogViewModel, cartVm: CartViewModel, onBack: () -> Unit, onCart: () -> Unit) {
    val state by catalogVm.products.collectAsStateWithLifecycle()
    val product = catalogVm.find(productId)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            KeloTopBar("Detail Produk", navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            if (product == null) {
                if (state is UiState.Loading) LoadingBox() else ErrorBox("Produk tidak ditemukan", onBack)
            } else {
                ProductDetailContent(product, cartVm.quantityInCart(product.id), onAdd = { qty, opts, note ->
                    val err = cartVm.add(product, qty, opts, note)
                    scope.launch {
                        if (err != null) snackbar.showSnackbar(err)
                        else {
                            val r = snackbar.showSnackbar("Ditambahkan ke keranjang", actionLabel = "Lihat")
                            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) onCart()
                        }
                    }
                })
            }
        }
    }
}

@Composable
private fun ProductDetailContent(p: Product, inCart: Int, onAdd: (Int, List<ProductOption>, String) -> Unit) {
    val groups = remember(p.id) { p.optionList.groupBy { it.type } }
    // Pilihan awal: opsi pertama pada setiap grup (rasa, ukuran).
    var selected by remember(p.id) { mutableStateOf(groups.mapValues { it.value.first().id }) }
    var qty by rememberSaveable(p.id) { mutableStateOf(1) }
    var note by rememberSaveable(p.id) { mutableStateOf("") }

    val chosen = groups.values.mapNotNull { g -> g.firstOrNull { it.id == selected[g.first().type] } }
    val unit = p.price + chosen.sumOf { it.extraPrice }
    val maxQty = (p.stock - inCart).coerceAtLeast(0)

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            ProductImage(p.imageUrl, Modifier.fillMaxWidth().aspectRatio(1.3f))
            Spacer(Modifier.height(12.dp))
            Text(p.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(p.categoryName ?: "", color = MaterialTheme.colorScheme.outline)
            Text(rupiah(unit), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(
                if (!p.canOrder) "Stok habis" else "Stok tersedia: ${p.stock}",
                color = if (p.canOrder) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
            if (!p.description.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(p.description)
            }

            groups.forEach { (type, opts) ->
                Spacer(Modifier.height(16.dp))
                Text(if (type == "rasa") "Pilih rasa" else "Pilih ukuran gelas", fontWeight = FontWeight.SemiBold)
                opts.forEach { o ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = selected[type] == o.id, onClick = { selected = selected + (type to o.id) }),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected[type] == o.id, onClick = { selected = selected + (type to o.id) })
                        Text(o.name, Modifier.weight(1f))
                        if (o.extraPrice > 0) Text("+" + rupiah(o.extraPrice), color = MaterialTheme.colorScheme.outline)
                    }
                }
            }

            if (p.canOrder) {
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = note, onValueChange = { if (it.length <= 120) note = it },
                    label = { Text("Catatan khusus (opsional)") }, modifier = Modifier.fillMaxWidth()
                )
            }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (p.canOrder && maxQty > 0) {
                QtyStepper(value = qty.coerceAtMost(maxQty), onChange = { qty = it }, max = maxQty)
                Spacer(Modifier.weight(1f))
                Button(onClick = { onAdd(qty.coerceAtMost(maxQty), chosen, note) }) { Text("Tambah  " + rupiah(unit * qty.coerceAtMost(maxQty))) }
            } else {
                Text(
                    if (p.canOrder) "Semua stok sudah ada di keranjang" else "Produk tidak dapat dipesan",
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

// ---------------- Keranjang dan Checkout ----------------

@Composable
fun CartScreen(cartVm: CartViewModel, onBack: () -> Unit, onOrderPlaced: (Int) -> Unit) {
    val lines by cartVm.lines.collectAsStateWithLifecycle()
    val checkout by cartVm.checkout.collectAsStateWithLifecycle()
    var note by rememberSaveable { mutableStateOf("") }
    var method by rememberSaveable { mutableStateOf(DeliveryMethod.TOKO) }
    var address by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var addressError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { cartVm.resetCheckout() }

    (checkout as? CheckoutState.Success)?.let { done ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Pesanan berhasil dibuat") },
            text = {
                Text(
                    if (done.order.isGoSend)
                        "Kode pesanan ${done.order.orderCode}. Toko akan memproses pesanan lalu memesan GoSend ke alamat Anda. Ongkos kirim dibayar sesuai tarif di aplikasi GoSend."
                    else
                        "Kode pesanan ${done.order.orderCode}. Tunggu konfirmasi toko, lalu ambil pesanan di toko saat statusnya Siap Diambil."
                )
            },
            confirmButton = {
                TextButton(onClick = { cartVm.resetCheckout(); onOrderPlaced(done.order.id) }) { Text("Lihat pesanan") }
            }
        )
    }

    val total = lines.sumOf { it.subtotal }

    fun submit() {
        addressError = null
        phoneError = null
        if (method == DeliveryMethod.GOSEND) {
            if (address.trim().length < 10) addressError = "Isi alamat lengkap (minimal 10 karakter)"
            if (!Regex("""^(\+62|62|0)8[0-9]{7,12}$""").matches(phone.replace(" ", "").replace("-", ""))) {
                phoneError = "Nomor HP tidak valid, contoh 081234567890"
            }
            if (addressError != null || phoneError != null) return
        }
        cartVm.placeOrder(note, method, address, phone)
    }

    Scaffold(
        topBar = {
            KeloTopBar("Keranjang", navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
            })
        },
        bottomBar = {
            if (lines.isNotEmpty()) {
                Surface(shadowElevation = 12.dp) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Total belanja", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Text(rupiah(total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        if (method == DeliveryMethod.GOSEND) {
                            Text("Belum termasuk ongkir GoSend", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        }
                        (checkout as? CheckoutState.Error)?.let { FormError(it.message) }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { submit() },
                            enabled = checkout !is CheckoutState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            if (checkout is CheckoutState.Loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            else Text("Buat pesanan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { pad ->
        if (lines.isEmpty()) {
            Box(Modifier.padding(pad)) { EmptyBox("Keranjang masih kosong") }
        } else {
            LazyColumn(
                Modifier.padding(pad).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(lines, key = { it.key }) { line ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            ProductImage(line.product.imageUrl, Modifier.size(64.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(line.product.name, fontWeight = FontWeight.SemiBold)
                                if (line.options.isNotEmpty()) Text(line.options.joinToString(", ") { it.name }, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                if (line.note.isNotEmpty()) Text("Catatan: ${line.note}", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                Text(rupiah(line.subtotal), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                QtyStepper(
                                    value = line.quantity,
                                    onChange = { cartVm.setQuantity(line.key, it) },
                                    max = (line.product.stock - cartVm.quantityInCart(line.product.id) + line.quantity).coerceAtLeast(1)
                                )
                                IconButton(onClick = { cartVm.remove(line.key) }) { Icon(Icons.Filled.Delete, "Hapus", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Cara menerima pesanan", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                }
                item {
                    MethodOption(
                        icon = Icons.Filled.Storefront, title = "Ambil di toko",
                        subtitle = "Gratis. Ambil sendiri saat pesanan siap, bayar di toko.",
                        selected = method == DeliveryMethod.TOKO
                    ) { method = DeliveryMethod.TOKO }
                }
                item {
                    MethodOption(
                        icon = Icons.Filled.LocalShipping, title = "GoSend",
                        subtitle = "Dikirim kurir GoSend ke alamat Anda. Ongkir sesuai tarif aplikasi GoSend.",
                        selected = method == DeliveryMethod.GOSEND
                    ) { method = DeliveryMethod.GOSEND }
                }
                if (method == DeliveryMethod.GOSEND) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = address, onValueChange = { if (it.length <= 255) address = it },
                                label = { Text("Alamat lengkap penerima") },
                                placeholder = { Text("Jalan, nomor, RT/RW, kelurahan, patokan") },
                                isError = addressError != null, minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FormError(addressError)
                            OutlinedTextField(
                                value = phone, onValueChange = { if (it.length <= 16) phone = it },
                                label = { Text("Nomor HP penerima") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                isError = phoneError != null, modifier = Modifier.fillMaxWidth()
                            )
                            FormError(phoneError)
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = note, onValueChange = { if (it.length <= 120) note = it },
                        label = { Text("Catatan untuk toko (opsional)") }, modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MethodOption(icon: ImageVector, title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}

// ---------------- Riwayat Pesanan (customer) ----------------

@Composable
fun OrderHistoryScreen(vm: OrdersViewModel, onOrder: (Int) -> Unit) {
    val orders by vm.orders.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load(null) }

    Scaffold(topBar = { KeloTopBar("Pesanan Saya") }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            StateContent(orders, onRetry = { vm.load(null) }) { list ->
                if (list.isEmpty()) EmptyBox("Belum ada pesanan")
                else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(list, key = { it.id }) { o -> OrderCard(o, showCustomer = false) { onOrder(o.id) } }
                }
            }
        }
    }
}

@Composable
fun OrderCard(o: Order, showCustomer: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(14.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(o.orderCode, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusChip(o.status, o.deliveryMethod)
            }
            if (showCustomer) Text(o.customerName, fontSize = 13.sp)
            Text("${prettyDate(o.createdAt)}  |  ${o.itemCount} item  |  ${DeliveryMethod.label(o.deliveryMethod)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            Text(rupiah(o.totalPrice), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

// ---------------- Detail Pesanan (customer dan admin) ----------------

@Composable
fun OrderDetailScreen(orderId: Int, isAdmin: Boolean, vm: OrdersViewModel, onBack: () -> Unit) {
    val state by vm.detail.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val actionError by vm.actionError.collectAsStateWithLifecycle()
    var confirmCancel by remember { mutableStateOf(false) }

    LaunchedEffect(orderId) { vm.loadDetail(orderId) }

    Scaffold(topBar = {
        KeloTopBar("Detail Pesanan", navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
        })
    }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            StateContent(state, onRetry = { vm.loadDetail(orderId) }) { o ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(o.orderCode, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusChip(o.status, o.deliveryMethod)
                    }
                    Text("${o.customerName}  |  ${prettyDate(o.createdAt)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    DeliveryInfo(o)
                    if (!o.note.isNullOrBlank()) Text("Catatan: ${o.note}", fontSize = 13.sp)

                    Spacer(Modifier.height(12.dp))
                    StatusProgress(o.status, o.deliveryMethod)
                    Spacer(Modifier.height(12.dp))

                    (o.items ?: emptyList()).forEach { it ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("${it.quantity} x ${it.productName}", fontWeight = FontWeight.SemiBold)
                                if (!it.optionsText.isNullOrBlank()) Text(it.optionsText, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                if (!it.note.isNullOrBlank()) Text("Catatan: ${it.note}", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                            }
                            Text(rupiah(it.subtotal))
                        }
                        HorizontalDivider()
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Text("Total", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text(rupiah(o.totalPrice), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    FormError(actionError)
                    Spacer(Modifier.height(16.dp))

                    if (isAdmin) {
                        OrderStatus.next(o.status)?.let { next ->
                            Button(onClick = { vm.changeStatus(o.id, next) }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text(OrderStatus.nextLabel(o.status, o.deliveryMethod))
                            }
                        }
                        if (OrderStatus.canCancel(o.status)) {
                            OutlinedButton(onClick = { confirmCancel = true }, enabled = !busy, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Batalkan pesanan") }
                        }
                    } else if (o.status == OrderStatus.MENUNGGU) {
                        OutlinedButton(onClick = { confirmCancel = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Batalkan pesanan") }
                    }
                    if (o.status == OrderStatus.SIAP && !isAdmin) {
                        Text(if (o.isGoSend) "Pesanan Anda sudah siap dan sedang dikirim lewat GoSend." else "Pesanan Anda sudah siap. Silakan ambil di toko.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (confirmCancel) {
                    AlertDialog(
                        onDismissRequest = { confirmCancel = false },
                        title = { Text("Batalkan pesanan?") },
                        text = { Text("Stok barang akan dikembalikan dan pesanan tidak dapat dilanjutkan.") },
                        confirmButton = { TextButton(onClick = { confirmCancel = false; vm.changeStatus(o.id, OrderStatus.BATAL) }) { Text("Ya, batalkan") } },
                        dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Tidak") } }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusProgress(status: String, method: String?) {
    if (status == OrderStatus.BATAL) return
    val steps = listOf(OrderStatus.MENUNGGU, OrderStatus.DIPROSES, OrderStatus.SIAP, OrderStatus.SELESAI)
    val current = steps.indexOf(status)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        steps.forEachIndexed { i, s ->
            val done = i <= current
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(14.dp).androidxBackground(if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                )
                Text(OrderStatus.label(s, method), fontSize = 10.sp, color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            }
        }
    }
}

private fun Modifier.androidxBackground(color: androidx.compose.ui.graphics.Color): Modifier =
    this.then(Modifier.clip(androidx.compose.foundation.shape.CircleShape).background(color))

@Composable
private fun DeliveryInfo(o: Order) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
            Icon(
                if (o.isGoSend) Icons.Filled.LocalShipping else Icons.Filled.Storefront, null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(Modifier.padding(start = 10.dp)) {
                Text(if (o.isGoSend) "Dikirim via GoSend" else "Ambil di toko", fontWeight = FontWeight.SemiBold)
                if (o.isGoSend) {
                    Text(o.deliveryAddress ?: "-", fontSize = 13.sp)
                    Text("HP penerima: ${o.deliveryPhone ?: "-"}", fontSize = 13.sp)
                    Text("Ongkir dibayar sesuai tarif aplikasi GoSend", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                } else {
                    Text("Bayar dan ambil langsung di toko saat pesanan siap", fontSize = 13.sp)
                }
            }
        }
    }
}
