package com.kelomart.app.ui.customer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.data.Order
import com.kelomart.app.data.PaymentStatus
import com.kelomart.app.data.User
import com.kelomart.app.ui.common.UiState
import com.kelomart.app.ui.common.rupiah
import com.kelomart.app.ui.components.ErrorState
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloButtonVariant
import com.kelomart.app.ui.components.KeloTextField
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.components.ListSkeleton
import com.kelomart.app.ui.components.PinPad
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloPriceStyle
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PayChannel(val title: String, val subtitle: String, val icon: ImageVector) {
    EWALLET("E-Wallet", "DANA, OVO, GoPay, ShopeePay", Icons.Filled.AccountBalanceWallet),
    QRIS("QRIS", "Scan dari semua aplikasi pembayaran", Icons.Filled.QrCode2),
    VA("Virtual Account", "BCA, Mandiri, BRI, BNI", Icons.Filled.AccountBalance),
    CARD("Kartu Kredit / Debit", "Visa, Mastercard", Icons.Filled.CreditCard)
}

private enum class WalletBrand(val label: String, val accent: Color) {
    DANA("DANA", Color(0xFF118EEA)),
    OVO("OVO", Color(0xFF4C3494)),
    GOPAY("GoPay", Color(0xFF00AA13)),
    SHOPEEPAY("ShopeePay", Color(0xFFEE4D2D))
}

@Composable
fun XenditPaymentScreen(
    orderId: Int,
    user: User,
    vm: OrdersViewModel,
    onBack: () -> Unit,
    onPaymentSuccess: (Order) -> Unit
) {
    val state by vm.detail.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val actionError by vm.actionError.collectAsStateWithLifecycle()

    var channel by rememberSaveable(orderId) { mutableStateOf(PayChannel.EWALLET) }
    var selectedWallet by rememberSaveable(orderId) { mutableStateOf(WalletBrand.DANA) }
    var walletPhone by rememberSaveable(orderId) { mutableStateOf(user.phone ?: "") }
    var walletPhoneErr by remember { mutableStateOf<String?>(null) }

    var selectedBank by rememberSaveable(orderId) { mutableStateOf("BCA") }
    var showInstructions by rememberSaveable(orderId) { mutableStateOf(false) }

    var cardNumber by rememberSaveable(orderId) { mutableStateOf("4000000000001000") }
    var cardExp by rememberSaveable(orderId) { mutableStateOf("12/29") }
    var cardCvv by rememberSaveable(orderId) { mutableStateOf("123") }

    var secondsLeft by rememberSaveable(orderId) { mutableIntStateOf(15 * 60) }
    var showWalletCheckoutSheet by remember { mutableStateOf(false) }
    var processingLabel by remember { mutableStateOf<String?>(null) }
    var paymentHandled by rememberSaveable(orderId) { mutableStateOf(false) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(orderId) {
        vm.loadDetail(orderId)
    }

    LaunchedEffect(orderId) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    val loadedOrder = (state as? UiState.Success)?.data?.takeIf { it.id == orderId }

    LaunchedEffect(loadedOrder?.id, loadedOrder?.paymentStatus) {
        val o = loadedOrder ?: return@LaunchedEffect
        if (o.paymentStatus == PaymentStatus.LUNAS && !paymentHandled) {
            paymentHandled = true
            onPaymentSuccess(o)
        }
    }

    val activeChannelName = when (channel) {
        PayChannel.EWALLET -> selectedWallet.label
        PayChannel.QRIS -> "QRIS"
        PayChannel.VA -> "VA $selectedBank"
        PayChannel.CARD -> "Kartu"
    }

    fun executePayment(success: Boolean, channelName: String) {
        if (processingLabel != null || busy) return
        scope.launch {
            processingLabel = if (success) "Memproses pembayaran $channelName..." else "Memeriksa status..."
            delay(650)
            processingLabel = null
            vm.simulatePayment(orderId, success = success, channel = channelName) { updated ->
                if (updated.id == orderId && updated.paymentStatus == PaymentStatus.LUNAS && !paymentHandled) {
                    paymentHandled = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPaymentSuccess(updated)
                }
            }
        }
    }

    Scaffold(
        containerColor = KeloColors.Paper,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            KeloTopBar(
                title = "Pembayaran",
                onBack = onBack,
                actions = {
                    val mins = secondsLeft / 60
                    val secs = secondsLeft % 60
                    Surface(
                        shape = RoundedCornerShape(KeloRadius.Pill),
                        color = KeloColors.Red50,
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Schedule, null, tint = KeloColors.Red600, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "%02d:%02d".format(mins, secs),
                                style = MaterialTheme.typography.labelMedium,
                                color = KeloColors.Red600,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (loadedOrder != null && loadedOrder.paymentStatus != PaymentStatus.LUNAS) {
                Surface(color = KeloColors.Paper, shadowElevation = 14.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = KeloSpace.Screen, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val ctaText = when (channel) {
                            PayChannel.EWALLET -> "Bayar dengan ${selectedWallet.label}"
                            PayChannel.QRIS -> "Konfirmasi Pembayaran QRIS"
                            PayChannel.VA -> "Saya Sudah Transfer"
                            PayChannel.CARD -> "Bayar ${rupiah(loadedOrder.totalPrice)}"
                        }
                        KeloButton(
                            text = ctaText,
                            leadingIcon = Icons.Filled.Lock,
                            loading = busy || processingLabel != null,
                            onClick = {
                                if (channel == PayChannel.EWALLET) {
                                    val norm = walletPhone.replace(" ", "").replace("-", "").trim()
                                    if (!Regex("""^(\+62|62|0)8[0-9]{7,12}$""").matches(norm)) {
                                        walletPhoneErr = "Masukkan nomor HP akun ${selectedWallet.label} yang valid"
                                        return@KeloButton
                                    }
                                    walletPhoneErr = null
                                    showWalletCheckoutSheet = true
                                } else {
                                    executePayment(success = true, channelName = activeChannelName)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(
                            onClick = onBack,
                            enabled = !busy && processingLabel == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Bayar Nanti", color = KeloColors.Ink50)
                        }
                    }
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = state) {
                is UiState.Error -> ErrorState(s.message, onRetry = { vm.loadDetail(orderId) })
                is UiState.Loading -> ListSkeleton(count = 4, itemHeight = 96.dp)
                is UiState.Success -> {
                    if (loadedOrder == null) {
                        ListSkeleton(count = 4, itemHeight = 96.dp)
                    } else {
                        val order = loadedOrder
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = KeloSpace.Screen, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Summary Card
                            Surface(
                                shape = RoundedCornerShape(KeloRadius.Card),
                                color = KeloColors.Ink,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Total Tagihan", style = MaterialTheme.typography.bodySmall, color = KeloColors.Paper.copy(alpha = 0.72f))
                                        Text("Xendit", style = MaterialTheme.typography.labelMedium, color = KeloColors.Paper.copy(alpha = 0.72f))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = rupiah(order.totalPrice),
                                        style = KeloPriceStyle.copy(fontSize = 28.sp, lineHeight = 34.sp),
                                        color = KeloColors.Paper
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Pesanan ${order.orderCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KeloColors.Paper.copy(alpha = 0.72f)
                                    )
                                }
                            }

                            if (order.paymentStatus == PaymentStatus.GAGAL || actionError != null) {
                                Surface(
                                    shape = RoundedCornerShape(KeloRadius.Field),
                                    color = KeloColors.DangerSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.ErrorOutline, null, tint = KeloColors.Danger, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = actionError ?: "Pembayaran dibatalkan atau gagal. Silakan coba lagi.",
                                            color = KeloColors.Danger,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Text("Pilih Metode Pembayaran", style = MaterialTheme.typography.titleMedium, color = KeloColors.Ink)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PayChannel.entries.forEach { ch ->
                                    val selected = channel == ch
                                    Surface(
                                        onClick = { channel = ch },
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
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) KeloColors.Red500 else KeloColors.Paper),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(ch.icon, null, tint = if (selected) KeloColors.Paper else KeloColors.Ink, modifier = Modifier.size(20.dp))
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(ch.title, style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                                                Text(ch.subtitle, style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                                            }
                                        }
                                    }
                                }
                            }

                            // Interactive Detail Card per Channel
                            Surface(
                                shape = RoundedCornerShape(KeloRadius.Card),
                                color = KeloColors.Paper,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(8.dp, RoundedCornerShape(KeloRadius.Card), ambientColor = KeloColors.Ink.copy(alpha = 0.06f))
                            ) {
                                AnimatedContent(
                                    targetState = channel,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "channelContent"
                                ) { ch ->
                                    when (ch) {
                                        PayChannel.EWALLET -> {
                                            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Text("Pilih Dompet Digital", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                                                Row(
                                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    WalletBrand.entries.forEach { w ->
                                                        val active = selectedWallet == w
                                                        FilterChip(
                                                            selected = active,
                                                            onClick = { selectedWallet = w },
                                                            label = { Text(w.label, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium) },
                                                            colors = FilterChipDefaults.filterChipColors(
                                                                selectedContainerColor = w.accent.copy(alpha = 0.14f),
                                                                selectedLabelColor = w.accent
                                                            )
                                                        )
                                                    }
                                                }
                                                KeloTextField(
                                                    value = walletPhone,
                                                    onValueChange = { if (it.length <= 16) { walletPhone = it; walletPhoneErr = null } },
                                                    label = "Nomor HP ${selectedWallet.label}",
                                                    placeholder = "081234567890",
                                                    leadingIcon = Icons.Filled.Phone,
                                                    error = walletPhoneErr,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                                                )
                                            }
                                        }

                                        PayChannel.QRIS -> {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("Pindai Kode QRIS", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                                                Text("KeloMart", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                                                Spacer(Modifier.height(14.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = KeloColors.Paper,
                                                    border = BorderStroke(1.5.dp, KeloColors.Lavender)
                                                ) {
                                                    DeterministicQrCode(
                                                        seed = order.orderCode + (order.paymentId ?: ""),
                                                        modifier = Modifier.padding(14.dp).size(184.dp)
                                                    )
                                                }
                                            }
                                        }

                                        PayChannel.VA -> {
                                            val prefix = when (selectedBank) {
                                                "BCA" -> "8808"
                                                "Mandiri" -> "8908"
                                                "BRI" -> "8888"
                                                else -> "8810"
                                            }
                                            val vaRaw = "$prefix${order.id.toString().padStart(10, '0')}"
                                            val vaDisplay = vaRaw.chunked(4).joinToString(" ")

                                            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                                Text("Pilih Bank", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                                                Spacer(Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    listOf("BCA", "Mandiri", "BRI", "BNI").forEach { bank ->
                                                        FilterChip(
                                                            selected = selectedBank == bank,
                                                            onClick = { selectedBank = bank },
                                                            label = { Text(bank) },
                                                            colors = FilterChipDefaults.filterChipColors(
                                                                selectedContainerColor = KeloColors.Red50,
                                                                selectedLabelColor = KeloColors.Red600
                                                            )
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(12.dp))
                                                Text("Nomor Virtual Account $selectedBank", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                                                Spacer(Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(KeloRadius.Field))
                                                        .background(KeloColors.Lavender50)
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = vaDisplay,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = KeloColors.Ink,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(vaRaw))
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            scope.launch { snackbar.showSnackbar("Nomor VA disalin") }
                                                        }
                                                    ) {
                                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin Nomor VA", tint = KeloColors.Red600)
                                                    }
                                                }
                                                Spacer(Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { showInstructions = !showInstructions }
                                                        .padding(vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Cara Transfer", style = MaterialTheme.typography.labelLarge, color = KeloColors.Red600, modifier = Modifier.weight(1f))
                                                    Icon(
                                                        if (showInstructions) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                                        contentDescription = null,
                                                        tint = KeloColors.Red600
                                                    )
                                                }
                                                AnimatedVisibility(visible = showInstructions) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                                                        Text("1. Buka m-Banking atau ATM $selectedBank.", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
                                                        Text("2. Pilih Transfer → Virtual Account, masukkan $vaDisplay.", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
                                                        Text("3. Pastikan nominal ${rupiah(order.totalPrice)} lalu konfirmasi.", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
                                                    }
                                                }
                                            }
                                        }

                                        PayChannel.CARD -> {
                                            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(Brush.linearGradient(listOf(KeloColors.Ink, KeloColors.Ink70)))
                                                        .padding(18.dp)
                                                ) {
                                                    Column {
                                                        Text("VISA", color = KeloColors.Paper, fontWeight = FontWeight.Bold)
                                                        Spacer(Modifier.height(16.dp))
                                                        Text(
                                                            text = cardNumber.chunked(4).joinToString(" ").ifEmpty { "•••• •••• •••• ••••" },
                                                            color = KeloColors.Paper,
                                                            fontSize = 17.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Spacer(Modifier.height(12.dp))
                                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                            Text(order.customerName.uppercase(), color = KeloColors.Paper.copy(alpha = 0.85f), fontSize = 12.sp)
                                                            Text("$cardExp  •  $cardCvv", color = KeloColors.Paper.copy(alpha = 0.85f), fontSize = 12.sp)
                                                        }
                                                    }
                                                }
                                                KeloTextField(
                                                    value = cardNumber,
                                                    onValueChange = { val d = it.filter(Char::isDigit); if (d.length <= 16) cardNumber = d },
                                                    label = "Nomor Kartu",
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    KeloTextField(
                                                        value = cardExp,
                                                        onValueChange = { if (it.length <= 5) cardExp = it },
                                                        label = "Berlaku (MM/YY)",
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    KeloTextField(
                                                        value = cardCvv,
                                                        onValueChange = { val d = it.filter(Char::isDigit); if (d.length <= 3) cardCvv = d },
                                                        label = "CVV",
                                                        isPassword = true,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }

            if (processingLabel != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(KeloColors.Ink.copy(alpha = 0.52f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(KeloRadius.Card),
                        color = KeloColors.Paper,
                        modifier = Modifier.padding(32.dp).fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = KeloColors.Red500)
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = processingLabel ?: "",
                                style = MaterialTheme.typography.titleSmall,
                                color = KeloColors.Ink,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWalletCheckoutSheet && loadedOrder != null) {
        WalletAppApprovalSheet(
            wallet = selectedWallet,
            phone = walletPhone,
            amount = loadedOrder.totalPrice,
            orderCode = loadedOrder.orderCode,
            onApprove = {
                showWalletCheckoutSheet = false
                executePayment(success = true, channelName = selectedWallet.label)
            },
            onFail = {
                showWalletCheckoutSheet = false
                executePayment(success = false, channelName = selectedWallet.label)
            },
            onDismiss = { showWalletCheckoutSheet = false }
        )
    }
}

/** Simulasi layar otorisasi aplikasi E-Wallet (DANA / OVO / GoPay / ShopeePay) dengan PIN 6 digit. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletAppApprovalSheet(
    wallet: WalletBrand,
    phone: String,
    amount: Int,
    orderCode: String,
    onApprove: () -> Unit,
    onFail: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var walletPin by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = KeloRadius.SheetTop, topEnd = KeloRadius.SheetTop),
        containerColor = KeloColors.Paper
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = KeloSpace.Screen)
                .padding(bottom = KeloSpace.Lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(KeloRadius.Pill),
                color = wallet.accent.copy(alpha = 0.12f)
            ) {
                Text(
                    text = wallet.label,
                    color = wallet.accent,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text("Konfirmasi Pembayaran", style = MaterialTheme.typography.headlineSmall, color = KeloColors.Ink)
            Spacer(Modifier.height(4.dp))
            Text("KeloMart • $orderCode • $phone", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
            Spacer(Modifier.height(8.dp))
            Text(rupiah(amount), style = KeloPriceStyle, color = wallet.accent)

            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = KeloColors.Lavender)

            Text("Masukkan PIN ${wallet.label} untuk menyetujui", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
            Spacer(Modifier.height(4.dp))
            PinPad(
                pin = walletPin,
                onPinChange = { walletPin = it },
                onComplete = { onApprove() }
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onFail) {
                Text("Batalkan / Tolak Pembayaran", color = KeloColors.Danger, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DeterministicQrCode(seed: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val grid = 21
        val cell = size.width / grid
        var hash = seed.hashCode().toLong()

        fun drawFinder(startX: Int, startY: Int) {
            drawRoundRect(
                color = KeloColors.Ink,
                topLeft = Offset(startX * cell, startY * cell),
                size = Size(7 * cell, 7 * cell),
                cornerRadius = CornerRadius(cell * 0.8f, cell * 0.8f)
            )
            drawRoundRect(
                color = KeloColors.Paper,
                topLeft = Offset((startX + 1) * cell, (startY + 1) * cell),
                size = Size(5 * cell, 5 * cell),
                cornerRadius = CornerRadius(cell * 0.5f, cell * 0.5f)
            )
            drawRoundRect(
                color = KeloColors.Ink,
                topLeft = Offset((startX + 2) * cell, (startY + 2) * cell),
                size = Size(3 * cell, 3 * cell),
                cornerRadius = CornerRadius(cell * 0.3f, cell * 0.3f)
            )
        }

        for (y in 0 until grid) {
            for (x in 0 until grid) {
                val inTopLeft = x < 8 && y < 8
                val inTopRight = x >= grid - 8 && y < 8
                val inBottomLeft = x < 8 && y >= grid - 8
                val inCenterLogo = x in 8..12 && y in 8..12
                if (inTopLeft || inTopRight || inBottomLeft || inCenterLogo) continue

                hash = (hash * 6364136223846793005L + 1442695040888963407L + x * 31 + y * 17)
                if ((hash ushr 16) % 2L == 0L) {
                    drawRoundRect(
                        color = KeloColors.Ink,
                        topLeft = Offset(x * cell + cell * 0.08f, y * cell + cell * 0.08f),
                        size = Size(cell * 0.84f, cell * 0.84f),
                        cornerRadius = CornerRadius(cell * 0.2f, cell * 0.2f)
                    )
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(grid - 7, 0)
        drawFinder(0, grid - 7)

        drawRoundRect(
            color = KeloColors.Red500,
            topLeft = Offset(8.5f * cell, 8.5f * cell),
            size = Size(4 * cell, 4 * cell),
            cornerRadius = CornerRadius(cell, cell)
        )
        drawCircle(
            color = KeloColors.Paper,
            radius = cell * 0.9f,
            center = Offset(10.5f * cell, 10.5f * cell)
        )
    }
}
