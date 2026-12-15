package com.kelomart.app.ui.customer

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.R
import com.kelomart.app.data.DeliveryMethod
import com.kelomart.app.data.Order
import com.kelomart.app.data.PaymentMethod
import com.kelomart.app.data.User
import com.kelomart.app.ui.components.AnimatedPrice
import com.kelomart.app.ui.components.EmptyState
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloButtonVariant
import com.kelomart.app.ui.components.KeloTextField
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.components.PinVerificationSheet
import com.kelomart.app.ui.components.ProductImage
import com.kelomart.app.ui.components.QtyStepper
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.KeloPriceStyle
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import com.kelomart.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    cartVm: CartViewModel,
    onBack: () -> Unit,
    onShop: () -> Unit,
    onProceedCheckout: () -> Unit
) {
    val lines by cartVm.lines.collectAsStateWithLifecycle()
    val total = lines.sumOf { it.subtotal }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    fun removeWithUndo(line: CartLine) {
        cartVm.remove(line.key) ?: return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val res = snackbar.showSnackbar(
                message = "${line.product.name} dihapus",
                actionLabel = "Urungkan",
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                cartVm.undoRemove()
            }
        }
    }

    Scaffold(
        containerColor = KeloColors.Paper,
        topBar = {
            KeloTopBar(
                title = "Keranjang",
                subtitle = if (lines.isNotEmpty()) "${lines.sumOf { it.quantity }} item" else null,
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (lines.isNotEmpty()) {
                Surface(
                    color = KeloColors.Paper,
                    shadowElevation = 14.dp
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = KeloSpace.Screen, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total Belanja", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink50, modifier = Modifier.weight(1f))
                            AnimatedPrice(amount = total, style = KeloPriceStyle, color = KeloColors.Red500)
                        }
                        Spacer(Modifier.height(12.dp))
                        KeloButton(
                            text = "Lanjut Checkout",
                            onClick = onProceedCheckout,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    ) { pad ->
        if (lines.isEmpty()) {
            Box(Modifier.padding(pad).fillMaxSize()) {
                EmptyState(
                    title = "Keranjang masih kosong",
                    subtitle = "Yuk pilih kebutuhan harian atau minuman racikan favoritmu dari katalog.",
                    illustrationRes = R.drawable.illu_empty_cart,
                    actionLabel = "Mulai Belanja",
                    onAction = onShop
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(pad).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = KeloSpace.Screen, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(lines, key = { it.key }) { line ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                removeWithUndo(line)
                                true
                            } else false
                        }
                    )
                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(KeloRadius.Card))
                                    .background(KeloColors.DangerSoft)
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = KeloColors.Danger)
                            }
                        }
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(6.dp, RoundedCornerShape(KeloRadius.Card), ambientColor = KeloColors.Ink.copy(alpha = 0.05f)),
                            shape = RoundedCornerShape(KeloRadius.Card),
                            color = KeloColors.Paper
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProductImage(line.product.imageUrl, Modifier.size(68.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = line.product.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = KeloColors.Ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (line.options.isNotEmpty()) {
                                        Text(
                                            text = line.options.joinToString(", ") { it.name },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KeloColors.Ink50
                                        )
                                    }
                                    if (line.note.isNotEmpty()) {
                                        Text(
                                            text = "Catatan: ${line.note}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KeloColors.Ink50,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    AnimatedPrice(
                                        amount = line.subtotal,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = KeloColors.Red600
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    IconButton(
                                        onClick = { removeWithUndo(line) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus ${line.product.name}", tint = KeloColors.Danger)
                                    }
                                    QtyStepper(
                                        value = line.quantity,
                                        onChange = { cartVm.setQuantity(line.key, it) },
                                        max = (line.product.stock - cartVm.quantityInCart(line.product.id) + line.quantity).coerceAtLeast(1)
                                    )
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
fun CheckoutScreen(
    user: User,
    cartVm: CartViewModel,
    onBack: () -> Unit,
    onForgotPin: () -> Unit,
    onSetupPin: () -> Unit,
    onOrderSuccess: (Order) -> Unit
) {
    val lines by cartVm.lines.collectAsStateWithLifecycle()
    val checkout by cartVm.checkout.collectAsStateWithLifecycle()

    var method by rememberSaveable { mutableStateOf(DeliveryMethod.TOKO) }
    var paymentMethod by rememberSaveable { mutableStateOf(PaymentMethod.TUNAI) }
    var address by rememberSaveable(user.id) { mutableStateOf(user.address ?: "") }
    var phone by rememberSaveable(user.id) { mutableStateOf(user.phone ?: "") }
    var note by rememberSaveable { mutableStateOf("") }

    var addressError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var showPinSheet by remember { mutableStateOf(false) }

    val total = lines.sumOf { it.subtotal }

    LaunchedEffect(Unit) { cartVm.resetCheckout() }
    LaunchedEffect(checkout) {
        val done = checkout as? CheckoutState.Success
        if (done != null) {
            showPinSheet = false
            cartVm.resetCheckout()
            onOrderSuccess(done.order)
        }
    }

    fun validateDelivery(): Boolean {
        addressError = null
        phoneError = null
        if (method == DeliveryMethod.KURIR) {
            if (address.trim().length < 10) addressError = "Alamat minimal 10 karakter"
            val norm = phone.replace(" ", "").replace("-", "").trim()
            if (!Regex("""^(\+62|62|0)8[0-9]{7,12}$""").matches(norm)) {
                phoneError = "Nomor HP tidak valid (contoh: 081234567890)"
            }
            return addressError == null && phoneError == null
        }
        return true
    }

    Scaffold(
        containerColor = KeloColors.Paper,
        topBar = { KeloTopBar("Checkout", onBack = onBack) },
        bottomBar = {
            if (lines.isNotEmpty()) {
                Surface(color = KeloColors.Paper, shadowElevation = 14.dp) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = KeloSpace.Screen, vertical = 14.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Total Pembayaran", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink50)
                                if (method == DeliveryMethod.KURIR) {
                                    Text("Ongkir kurir dibayar terpisah", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                                }
                            }
                            AnimatedPrice(amount = total, style = KeloPriceStyle, color = KeloColors.Red500)
                        }
                        if (checkout is CheckoutState.Error && !showPinSheet) {
                            val err = (checkout as CheckoutState.Error).message
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.ErrorOutline, null, tint = KeloColors.Danger, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(err, color = KeloColors.Danger, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (!user.hasPin) {
                            KeloButton(
                                text = "Buat PIN Transaksi Dulu",
                                onClick = onSetupPin,
                                variant = KeloButtonVariant.Secondary,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            KeloButton(
                                text = "Konfirmasi & Buat Pesanan",
                                onClick = {
                                    if (validateDelivery()) {
                                        cartVm.clearCheckoutError()
                                        showPinSheet = true
                                    }
                                },
                                loading = checkout is CheckoutState.Loading && !showPinSheet,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KeloSpace.Screen, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Cara Menerima Pesanan", style = MaterialTheme.typography.titleMedium, color = KeloColors.Ink)

            DeliveryOptionCard(
                icon = Icons.Filled.Storefront,
                title = "Ambil di Toko",
                subtitle = "Gratis ongkir. Ambil sendiri saat pesanan siap.",
                selected = method == DeliveryMethod.TOKO,
                onClick = { method = DeliveryMethod.TOKO }
            )
            DeliveryOptionCard(
                icon = Icons.Filled.LocalShipping,
                title = "Kirim via Kurir",
                subtitle = "Toko menyiapkan lalu mengirim pesanan via kurir ke alamat Anda.",
                selected = method == DeliveryMethod.KURIR,
                onClick = { method = DeliveryMethod.KURIR }
            )

            if (method == DeliveryMethod.KURIR) {
                Surface(
                    shape = RoundedCornerShape(KeloRadius.Card),
                    color = KeloColors.Paper,
                    border = BorderStroke(1.dp, KeloColors.Lavender)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        KeloTextField(
                            value = address,
                            onValueChange = { if (it.length <= 255) { address = it; addressError = null } },
                            label = "Alamat lengkap penerima",
                            placeholder = "Jalan, nomor, RT/RW, kelurahan, patokan",
                            leadingIcon = Icons.Filled.Home,
                            singleLine = false,
                            minLines = 2,
                            error = addressError,
                            onBlur = {
                                if (address.isNotBlank() && address.trim().length < 10) addressError = "Minimal 10 karakter"
                            }
                        )
                        KeloTextField(
                            value = phone,
                            onValueChange = { if (it.length <= 16) { phone = it; phoneError = null } },
                            label = "Nomor HP penerima",
                            placeholder = "081234567890",
                            leadingIcon = Icons.Filled.Phone,
                            error = phoneError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            onBlur = {
                                val norm = phone.replace(" ", "").replace("-", "").trim()
                                if (norm.isNotEmpty() && !Regex("""^(\+62|62|0)8[0-9]{7,12}$""").matches(norm)) {
                                    phoneError = "Nomor HP tidak valid"
                                }
                            }
                        )
                    }
                }
            }

            Text("Metode Pembayaran", style = MaterialTheme.typography.titleMedium, color = KeloColors.Ink)

            DeliveryOptionCard(
                icon = Icons.Filled.Payments,
                title = "Tunai / Bayar di Tempat",
                subtitle = "Bayar langsung di toko atau saat kurir tiba.",
                selected = paymentMethod == PaymentMethod.TUNAI,
                onClick = { paymentMethod = PaymentMethod.TUNAI }
            )
            DeliveryOptionCard(
                icon = Icons.Filled.CreditCard,
                title = "Pembayaran Online",
                subtitle = "DANA, OVO, GoPay, QRIS, Virtual Account, & Kartu",
                selected = paymentMethod == PaymentMethod.XENDIT,
                onClick = { paymentMethod = PaymentMethod.XENDIT }
            )

            KeloTextField(
                value = note,
                onValueChange = { if (it.length <= 120) note = it },
                label = "Catatan untuk toko (opsional)",
                placeholder = "Contoh: titip di pos satpam",
                supportingHint = "${note.length}/120 karakter"
            )

            // Ringkasan singkat
            Surface(
                shape = RoundedCornerShape(KeloRadius.Card),
                color = KeloColors.Lavender50
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ringkasan Pesanan (${lines.sumOf { it.quantity }} item)", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                    lines.forEach { line ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                text = "${line.quantity}× ${line.product.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KeloColors.Ink70,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = com.kelomart.app.ui.common.rupiah(line.subtotal),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = KeloColors.Ink
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showPinSheet) {
        PinVerificationSheet(
            title = "Konfirmasi dengan PIN",
            subtitle = "Masukkan 6 digit PIN transaksi untuk membuat pesanan senilai ${com.kelomart.app.ui.common.rupiah(total)}.",
            loading = checkout is CheckoutState.Loading,
            error = (checkout as? CheckoutState.Error)?.message,
            onVerify = { pin -> cartVm.placeOrder(note, method, paymentMethod, address, phone, pin) },
            onForgotPin = {
                showPinSheet = false
                cartVm.clearCheckoutError()
                onForgotPin()
            },
            onDismiss = {
                showPinSheet = false
                cartVm.clearCheckoutError()
            }
        )
    }
}

@Composable
private fun DeliveryOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(KeloRadius.Card),
        color = if (selected) KeloColors.Red50 else KeloColors.Lavender50,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) KeloColors.Red500 else Color.Transparent
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (selected) KeloColors.Red500 else KeloColors.Paper),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) KeloColors.Paper else KeloColors.Ink
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
            }
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = KeloColors.Red500)
            )
        }
    }
}

@Composable
fun OrderSuccessScreen(
    orderCode: String,
    isCourier: Boolean,
    onViewOrder: () -> Unit,
    onBackHome: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val badgeScale = remember { Animatable(if (reducedMotion) 1f else 0.4f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            badgeScale.animateTo(1f, KeloMotion.bouncySpring())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KeloColors.Paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = KeloSpace.Lg, vertical = KeloSpace.Lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.weight(1f))
        Image(
            painter = painterResource(R.drawable.illu_order_success),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(210.dp)
        )
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = badgeScale.value
                    scaleY = badgeScale.value
                }
                .clip(CircleShape)
                .background(KeloColors.Ink),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = KeloColors.Paper)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Pesanan Berhasil!",
            style = MaterialTheme.typography.displaySmall,
            color = KeloColors.Ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(KeloRadius.Pill),
            color = KeloColors.Red50
        ) {
            Text(
                text = "Kode: $orderCode",
                style = MaterialTheme.typography.labelLarge,
                color = KeloColors.Red600,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (isCourier) {
                "Toko akan memproses pesanan lalu mengirimkannya via kurir ke alamat Anda. Ongkos kirim dibayar terpisah saat kurir tiba."
            } else {
                "Tunggu konfirmasi toko, lalu ambil pesanan di toko saat statusnya Siap Diambil."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = KeloColors.Ink50,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))
        KeloButton(
            text = "Lihat Detail Pesanan",
            onClick = onViewOrder,
            variant = KeloButtonVariant.Primary,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        KeloButton(
            text = "Belanja Lagi",
            onClick = onBackHome,
            variant = KeloButtonVariant.Ghost,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
