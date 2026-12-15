package com.kelomart.app.ui.customer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.data.Product
import com.kelomart.app.data.ProductOption
import com.kelomart.app.ui.common.PromoCatalog
import com.kelomart.app.ui.common.UiState
import com.kelomart.app.ui.common.rupiah
import com.kelomart.app.ui.components.AnimatedPrice
import com.kelomart.app.ui.components.ErrorState
import com.kelomart.app.ui.components.FlyCartEvent
import com.kelomart.app.ui.components.FlyToCartOverlay
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloTextField
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.components.ListSkeleton
import com.kelomart.app.ui.components.ProductImage
import com.kelomart.app.ui.components.QtyStepper
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.KeloPriceStyle
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class AddedCartBanner(
    val id: Long,
    val productName: String,
    val imageUrl: String?,
    val subtitle: String
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ProductDetailScreen(
    productId: Int,
    catalogVm: CatalogViewModel,
    cartVm: CartViewModel?,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onCart: () -> Unit,
    onRequireLogin: ((String) -> Unit)? = null
) {
    val state by catalogVm.products.collectAsStateWithLifecycle()
    val cartLines = cartVm?.lines?.collectAsStateWithLifecycle()?.value.orEmpty()
    val cartCount = cartLines.sumOf { it.quantity }
    val product = catalogVm.find(productId)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var cartTargetInRoot by remember { mutableStateOf(Offset.Zero) }
    var flyEvent by remember { mutableStateOf<FlyCartEvent?>(null) }
    var addedBanner by remember { mutableStateOf<AddedCartBanner?>(null) }
    val cartBadgeScale = remember { Animatable(1f) }

    LaunchedEffect(addedBanner?.id) {
        val currentId = addedBanner?.id ?: return@LaunchedEffect
        delay(2800)
        if (addedBanner?.id == currentId) {
            addedBanner = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = KeloColors.Paper,
            topBar = {
                KeloTopBar(
                    title = "Detail Produk",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = onCart,
                            modifier = Modifier
                                .size(48.dp)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    cartTargetInRoot = Offset(
                                        pos.x + coords.size.width / 2f,
                                        pos.y + coords.size.height / 2f
                                    )
                                }
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = cartBadgeScale.value
                                    scaleY = cartBadgeScale.value
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingCart,
                                    contentDescription = "Keranjang",
                                    tint = KeloColors.Ink
                                )
                                if (cartCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 6.dp, y = (-4).dp)
                                            .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                            .clip(CircleShape)
                                            .background(KeloColors.Red500)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cartCount.toString(),
                                            color = KeloColors.Paper,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                if (product == null) {
                    if (state is UiState.Loading) ListSkeleton(count = 3, itemHeight = 140.dp)
                    else ErrorState("Produk tidak ditemukan", onRetry = onBack)
                } else {
                    ProductDetailContent(
                        p = product,
                        inCart = cartVm?.quantityInCart(product.id) ?: 0,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onAdd = { qty, opts, note, originInRoot ->
                            if (cartVm == null) {
                                onRequireLogin?.invoke(product.name)
                                return@ProductDetailContent
                            }
                            val err = cartVm.add(product, qty, opts, note)
                            if (err != null) {
                                scope.launch {
                                    snackbar.currentSnackbarData?.dismiss()
                                    snackbar.showSnackbar(err)
                                }
                            } else {
                                flyEvent = FlyCartEvent(System.nanoTime(), product.imageUrl, originInRoot)
                                val optionText = opts.joinToString(" • ") { it.name }
                                val subtitle = if (optionText.isNotBlank()) {
                                    "$optionText • ${qty}x ditambahkan"
                                } else {
                                    "${qty}x ditambahkan ke keranjang"
                                }
                                addedBanner = AddedCartBanner(
                                    id = System.nanoTime(),
                                    productName = product.name,
                                    imageUrl = product.imageUrl,
                                    subtitle = subtitle
                                )
                            }
                        }
                    )
                }
            }
        }

        // Custom animated floating cart confirmation pill
        AnimatedVisibility(
            visible = addedBanner != null,
            enter = slideInVertically(animationSpec = KeloMotion.softSpring()) { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = KeloSpace.Screen)
                .padding(bottom = 84.dp)
        ) {
            addedBanner?.let { banner ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(KeloRadius.Pill))
                        .clip(RoundedCornerShape(KeloRadius.Pill))
                        .clickable(onClick = onCart),
                    shape = RoundedCornerShape(KeloRadius.Pill),
                    color = KeloColors.Ink
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(40.dp)) {
                            ProductImage(
                                url = banner.imageUrl,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .border(1.5.dp, KeloColors.Paper.copy(alpha = 0.25f), CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(KeloColors.Red500)
                                    .border(1.5.dp, KeloColors.Ink, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = KeloColors.Paper,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "${banner.productName} masuk keranjang",
                                color = KeloColors.Paper,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = banner.subtitle,
                                color = KeloColors.Paper.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(KeloRadius.Pill),
                            color = KeloColors.Red500
                        ) {
                            Text(
                                text = "Lihat",
                                color = KeloColors.Paper,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        FlyToCartOverlay(
            event = flyEvent,
            targetInRoot = cartTargetInRoot,
            onFinished = {
                flyEvent = null
                scope.launch {
                    cartBadgeScale.snapTo(1f)
                    cartBadgeScale.animateTo(1.26f, animationSpec = KeloMotion.bouncySpring())
                    cartBadgeScale.animateTo(1f, animationSpec = KeloMotion.softSpring())
                }
            }
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ProductDetailContent(
    p: Product,
    inCart: Int,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onAdd: (Int, List<ProductOption>, String, Offset) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val groups = remember(p.id) { p.optionList.groupBy { it.type } }
    var selected by remember(p.id) { mutableStateOf(groups.mapValues { it.value.first().id }) }
    var qty by rememberSaveable(p.id) { mutableStateOf(1) }
    var note by rememberSaveable(p.id) { mutableStateOf("") }
    var addButtonCenterInRoot by remember { mutableStateOf(Offset.Zero) }

    val chosen = groups.values.mapNotNull { g -> g.firstOrNull { it.id == selected[g.first().type] } }
    val unitPrice = p.price + chosen.sumOf { it.extraPrice }
    val maxQty = (p.stock - inCart).coerceAtLeast(0)
    val safeQty = if (maxQty > 0) qty.coerceIn(1, maxQty) else 1

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KeloSpace.Screen, vertical = 8.dp)
        ) {
            with(sharedTransitionScope) {
                ProductImage(
                    url = p.imageUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.25f)
                        .sharedElement(
                            state = rememberSharedContentState(key = "product-img-${p.id}"),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!p.categoryName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(KeloRadius.Pill),
                        color = KeloColors.Lavender50
                    ) {
                        Text(
                            text = p.categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = KeloColors.Ink70,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(KeloRadius.Pill),
                    color = if (p.canOrder) KeloColors.Red50 else KeloColors.DangerSoft
                ) {
                    Text(
                        text = if (!p.canOrder) "Stok habis" else "Stok: ${p.stock}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (p.canOrder) KeloColors.Red600 else KeloColors.Danger,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(p.name, style = MaterialTheme.typography.headlineMedium, color = KeloColors.Ink)
            Spacer(Modifier.height(6.dp))
            val promo = remember(p.id) { PromoCatalog.promoFor(p) }
            if (promo != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedPrice(amount = unitPrice, style = KeloPriceStyle, color = KeloColors.Red500)
                    Text(
                        text = rupiah(promo.originalPrice + (unitPrice - p.price)),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = TextDecoration.LineThrough
                        ),
                        color = KeloColors.Ink70
                    )
                    Surface(
                        shape = RoundedCornerShape(KeloRadius.Pill),
                        color = KeloColors.Red500
                    ) {
                        Text(
                            text = "-${promo.percent}% ${promo.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KeloColors.Paper,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            } else {
                AnimatedPrice(amount = unitPrice, style = KeloPriceStyle, color = KeloColors.Red500)
            }

            if (!p.description.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(p.description, style = MaterialTheme.typography.bodyLarge, color = KeloColors.Ink70)
            }

            // Segmented option selector
            groups.forEach { (type, opts) ->
                Spacer(Modifier.height(20.dp))
                Text(
                    text = if (type == "rasa") "Pilih Rasa" else "Pilih Ukuran Gelas",
                    style = MaterialTheme.typography.titleSmall,
                    color = KeloColors.Ink
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    opts.forEach { o ->
                        val isSelected = selected[type] == o.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(KeloRadius.Field))
                                .clickable(role = Role.RadioButton) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selected = selected + (type to o.id)
                                },
                            shape = RoundedCornerShape(KeloRadius.Field),
                            color = if (isSelected) KeloColors.Red50 else KeloColors.Lavender50,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) KeloColors.Red500 else Color.Transparent
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = o.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) KeloColors.Red600 else KeloColors.Ink,
                                    modifier = Modifier.weight(1f)
                                )
                                if (o.extraPrice > 0) {
                                    Text(
                                        text = "+${rupiah(o.extraPrice)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) KeloColors.Red600 else KeloColors.Ink50
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                if (isSelected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KeloColors.Red500)
                                }
                            }
                        }
                    }
                }
            }

            if (p.canOrder) {
                Spacer(Modifier.height(20.dp))
                KeloTextField(
                    value = note,
                    onValueChange = { if (it.length <= 120) note = it },
                    label = "Catatan khusus (opsional)",
                    placeholder = "Contoh: kurangi es, tanpa gula",
                    supportingHint = "${note.length}/120 karakter"
                )
            }
            Spacer(Modifier.height(20.dp))
        }

        HorizontalDivider(color = KeloColors.Lavender)
        Surface(
            color = KeloColors.Paper,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = KeloSpace.Screen, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (p.canOrder && maxQty > 0) {
                    QtyStepper(value = safeQty, onChange = { qty = it }, max = maxQty)
                    Spacer(Modifier.width(12.dp))
                    KeloButton(
                        text = "Tambah • ${rupiah(unitPrice * safeQty)}",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAdd(safeQty, chosen, note, addButtonCenterInRoot)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                addButtonCenterInRoot = Offset(
                                    pos.x + coords.size.width / 2f,
                                    pos.y + coords.size.height / 2f
                                )
                            }
                    )
                } else {
                    Text(
                        text = if (p.canOrder) "Semua stok sudah ada di keranjang" else "Produk sedang tidak tersedia",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KeloColors.Ink50,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    }
}
