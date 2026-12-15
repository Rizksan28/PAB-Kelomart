package com.kelomart.app.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.R
import com.kelomart.app.data.DeliveryMethod
import com.kelomart.app.data.Order
import com.kelomart.app.data.OrderStatus
import com.kelomart.app.data.PaymentMethod
import com.kelomart.app.data.PaymentStatus
import com.kelomart.app.ui.common.FormError
import com.kelomart.app.ui.common.StateContent
import com.kelomart.app.ui.common.prettyDate
import com.kelomart.app.ui.common.rupiah
import com.kelomart.app.ui.components.EmptyState
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloButtonVariant
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.components.PinVerificationSheet
import com.kelomart.app.ui.components.RefreshBox
import com.kelomart.app.ui.components.StatusChip
import com.kelomart.app.ui.components.StatusTimeline
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloPriceStyle
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace

private enum class CustomerOrderTab(val label: String) {
    AKTIF("Aktif"),
    SELESAI("Selesai"),
    BATAL("Dibatalkan")
}

@Composable
fun OrderHistoryScreen(
    vm: OrdersViewModel,
    onOrder: (Int) -> Unit,
    onBackHome: (() -> Unit)? = null,
    onReorder: ((Int) -> Unit)? = null
) {
    val orders by vm.orders.collectAsStateWithLifecycle()
    val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(CustomerOrderTab.AKTIF) }

    LaunchedEffect(Unit) { vm.load(null) }

    Column(Modifier.fillMaxSize().background(KeloColors.Paper)) {
        KeloTopBar(title = "Pesanan Saya")

        // Segmented filter tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KeloSpace.Screen, vertical = 8.dp)
                .clip(RoundedCornerShape(KeloRadius.Pill))
                .background(KeloColors.Lavender50)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CustomerOrderTab.entries.forEach { t ->
                val selected = tab == t
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(KeloRadius.Pill))
                        .background(if (selected) KeloColors.Paper else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { tab = t }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) KeloColors.Ink else KeloColors.Ink50,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        RefreshBox(
            isRefreshing = refreshing,
            onRefresh = { vm.load(null, refresh = true) },
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            StateContent(orders, onRetry = { vm.load(null) }) { list ->
                val filtered = list.filter { o ->
                    when (tab) {
                        CustomerOrderTab.AKTIF -> o.status in setOf(OrderStatus.MENUNGGU, OrderStatus.DIPROSES, OrderStatus.SIAP)
                        CustomerOrderTab.SELESAI -> o.status == OrderStatus.SELESAI
                        CustomerOrderTab.BATAL -> o.status == OrderStatus.BATAL
                    }
                }
                if (filtered.isEmpty()) {
                    EmptyState(
                        title = "Belum ada pesanan ${tab.label.lowercase()}",
                        subtitle = if (tab == CustomerOrderTab.AKTIF) "Pesanan yang Anda buat akan muncul di sini." else "Riwayat pesanan akan tercatat otomatis.",
                        illustrationRes = R.drawable.illu_empty_orders,
                        actionLabel = if (onBackHome != null && tab == CustomerOrderTab.AKTIF) "Belanja Sekarang" else null,
                        onAction = onBackHome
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
                        items(filtered, key = { it.id }) { o ->
                            val canReorder = onReorder != null && (o.status == OrderStatus.SELESAI || o.status == OrderStatus.BATAL)
                            OrderCard(
                                o = o,
                                showCustomer = false,
                                onReorder = if (canReorder) ({ onReorder?.invoke(o.id) }) else null,
                                onClick = { onOrder(o.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderCard(
    o: Order,
    showCustomer: Boolean,
    onReorder: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(KeloRadius.Card), ambientColor = KeloColors.Ink.copy(alpha = 0.05f)),
        shape = RoundedCornerShape(KeloRadius.Card),
        color = KeloColors.Paper
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = o.orderCode,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KeloColors.Ink,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(o.status, o.deliveryMethod)
            }
            if (showCustomer) {
                Spacer(Modifier.height(4.dp))
                Text(o.customerName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = KeloColors.Ink70)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${prettyDate(o.createdAt)}  •  ${o.itemCount} item  •  ${DeliveryMethod.label(o.deliveryMethod)}",
                style = MaterialTheme.typography.bodySmall,
                color = KeloColors.Ink50
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = rupiah(o.totalPrice),
                        style = MaterialTheme.typography.titleMedium,
                        color = KeloColors.Red600,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = PaymentStatus.label(o.paymentStatus, o.paymentMethod),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (o.paymentStatus == PaymentStatus.LUNAS) KeloColors.Ink else KeloColors.Ink50,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!showCustomer && onReorder != null && (o.status == OrderStatus.SELESAI || o.status == OrderStatus.BATAL)) {
                    Surface(
                        onClick = onReorder,
                        shape = RoundedCornerShape(KeloRadius.Pill),
                        color = KeloColors.Red50,
                        border = BorderStroke(1.dp, KeloColors.Red500.copy(alpha = 0.25f)),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = KeloColors.Red600,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Pesan Lagi",
                                style = MaterialTheme.typography.labelLarge,
                                color = KeloColors.Red600,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderDetailScreen(
    orderId: Int,
    isAdmin: Boolean,
    vm: OrdersViewModel,
    onBack: () -> Unit,
    onForgotPin: () -> Unit = {},
    onPayOnline: (Int) -> Unit = {},
    onReorder: ((Int) -> Unit)? = null
) {
    val state by vm.detail.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val actionError by vm.actionError.collectAsStateWithLifecycle()
    val pinError by vm.pinError.collectAsStateWithLifecycle()

    var confirmCustomerCancel by remember { mutableStateOf(false) }
    var showAdminCancelPin by remember { mutableStateOf(false) }

    LaunchedEffect(orderId) { vm.loadDetail(orderId) }

    Scaffold(
        containerColor = KeloColors.Paper,
        topBar = { KeloTopBar("Detail Pesanan", onBack = onBack) }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            StateContent(state, onRetry = { vm.loadDetail(orderId) }) { o ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = KeloSpace.Screen, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(o.orderCode, style = MaterialTheme.typography.headlineSmall, color = KeloColors.Ink)
                            Text(
                                text = "${o.customerName}  •  ${prettyDate(o.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KeloColors.Ink50
                            )
                        }
                        StatusChip(o.status, o.deliveryMethod)
                    }

                    StatusTimeline(o.status, o.deliveryMethod)

                    DeliveryInfoCard(o)

                    if (!o.note.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(KeloRadius.Field),
                            color = KeloColors.Lavender50,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Catatan: ${o.note}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KeloColors.Ink70,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    // Items card
                    Surface(
                        shape = RoundedCornerShape(KeloRadius.Card),
                        color = KeloColors.Paper,
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(6.dp, RoundedCornerShape(KeloRadius.Card), ambientColor = KeloColors.Ink.copy(alpha = 0.05f))
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Daftar Barang", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                            Spacer(Modifier.height(10.dp))
                            (o.items ?: emptyList()).forEachIndexed { idx, it ->
                                if (idx > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = KeloColors.Lavender)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${it.quantity}× ${it.productName}", fontWeight = FontWeight.SemiBold, color = KeloColors.Ink)
                                        if (!it.optionsText.isNullOrBlank()) {
                                            Text(it.optionsText, style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                                        }
                                        if (!it.note.isNullOrBlank()) {
                                            Text("Catatan: ${it.note}", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(rupiah(it.subtotal), fontWeight = FontWeight.SemiBold, color = KeloColors.Ink)
                                }
                            }
                            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = KeloColors.Lavender)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Total Belanja", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink50, modifier = Modifier.weight(1f))
                                Text(rupiah(o.totalPrice), style = KeloPriceStyle, color = KeloColors.Red500)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(PaymentMethod.label(o.paymentMethod), style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50, modifier = Modifier.weight(1f))
                                Text(
                                    text = PaymentStatus.label(o.paymentStatus, o.paymentMethod),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (o.paymentStatus == PaymentStatus.LUNAS) KeloColors.Ink else KeloColors.Red600,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (!isAdmin && (o.paymentMethod == PaymentMethod.XENDIT || o.paymentMethod == "midtrans") && o.paymentStatus != PaymentStatus.LUNAS && o.status != OrderStatus.BATAL) {
                        KeloButton(
                            text = "Bayar Sekarang (Xendit)",
                            onClick = { onPayOnline(o.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        KeloButton(
                            text = "Cek Status Pembayaran",
                            onClick = { vm.syncPayment(o.id) },
                            variant = KeloButtonVariant.Secondary,
                            loading = busy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (o.status == OrderStatus.SIAP && !isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(KeloRadius.Field),
                            color = KeloColors.Red50,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (o.isCourier) "Pesanan Anda siap dan akan segera dikirim via kurir."
                                else "Pesanan Anda sudah siap. Silakan ambil di toko.",
                                color = KeloColors.Red600,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    FormError(actionError)

                    if (isAdmin) {
                        OrderStatus.next(o.status)?.let { next ->
                            KeloButton(
                                text = OrderStatus.nextLabel(o.status, o.deliveryMethod),
                                onClick = { vm.changeStatus(o.id, next) },
                                loading = busy,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (OrderStatus.canCancel(o.status)) {
                            KeloButton(
                                text = "Batalkan Pesanan",
                                onClick = {
                                    vm.clearPinError()
                                    showAdminCancelPin = true
                                },
                                variant = KeloButtonVariant.DangerOutline,
                                leadingIcon = Icons.Filled.Close,
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else if (o.status == OrderStatus.MENUNGGU) {
                        KeloButton(
                            text = "Batalkan Pesanan",
                            onClick = { confirmCustomerCancel = true },
                            variant = KeloButtonVariant.DangerOutline,
                            leadingIcon = Icons.Filled.Close,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (onReorder != null && (o.status == OrderStatus.SELESAI || o.status == OrderStatus.BATAL)) {
                        KeloButton(
                            text = "Pesan Lagi",
                            onClick = { onReorder(o.id) },
                            leadingIcon = Icons.Filled.Refresh,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                }

                if (confirmCustomerCancel) {
                    AlertDialog(
                        onDismissRequest = { confirmCustomerCancel = false },
                        title = { Text("Batalkan pesanan?") },
                        text = { Text("Stok barang akan dikembalikan otomatis dan pesanan tidak dapat dilanjutkan.") },
                        confirmButton = {
                            TextButton(onClick = {
                                confirmCustomerCancel = false
                                vm.changeStatus(o.id, OrderStatus.BATAL)
                            }) { Text("Ya, batalkan", color = KeloColors.Danger, fontWeight = FontWeight.Bold) }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmCustomerCancel = false }) { Text("Tidak") }
                        }
                    )
                }

                if (showAdminCancelPin) {
                    PinVerificationSheet(
                        title = "Konfirmasi Pembatalan",
                        subtitle = "Masukkan 6 digit PIN Admin untuk membatalkan ${o.orderCode} dan mengembalikan stok.",
                        loading = busy,
                        error = pinError,
                        onVerify = { pin ->
                            vm.changeStatus(o.id, OrderStatus.BATAL, pin) {
                                showAdminCancelPin = false
                            }
                        },
                        onForgotPin = {
                            showAdminCancelPin = false
                            vm.clearPinError()
                            onForgotPin()
                        },
                        onDismiss = {
                            showAdminCancelPin = false
                            vm.clearPinError()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DeliveryInfoCard(o: Order) {
    Surface(
        shape = RoundedCornerShape(KeloRadius.Card),
        color = KeloColors.Lavender50,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = if (o.isCourier) Icons.Filled.LocalShipping else Icons.Filled.Storefront,
                contentDescription = null,
                tint = KeloColors.Red500,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = if (o.isCourier) "Dikirim via Kurir" else "Ambil di Toko",
                    style = MaterialTheme.typography.titleSmall,
                    color = KeloColors.Ink
                )
                Spacer(Modifier.height(2.dp))
                if (o.isCourier) {
                    Text(o.deliveryAddress ?: "-", style = MaterialTheme.typography.bodyMedium, color = KeloColors.Ink70)
                    Text("HP penerima: ${o.deliveryPhone ?: "-"}", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
                    Text("Ongkir kurir dibayar terpisah saat barang tiba", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                } else {
                    Text("Ambil langsung di toko saat pesanan siap.", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
                }
            }
        }
    }
}
