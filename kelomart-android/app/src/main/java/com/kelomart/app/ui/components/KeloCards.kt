package com.kelomart.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kelomart.app.data.DeliveryMethod
import com.kelomart.app.data.OrderStatus
import com.kelomart.app.data.Product
import com.kelomart.app.ui.common.rupiah
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import com.kelomart.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ProductImage(url: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(KeloColors.Lavender50),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Filled.ShoppingBasket,
                contentDescription = null,
                tint = KeloColors.Ink30,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun ProductCard(
    product: Product,
    onClick: () -> Unit,
    onQuickAdd: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier,
    index: Int = 0,
    inCartCount: Int = 0,
    onQuickRemove: (() -> Unit)? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) 0.97f else 1f,
        animationSpec = KeloMotion.softSpring(),
        label = "cardPress"
    )

    // Staggered entrance reveal (GPU-only)
    var entered by remember(product.id) { mutableStateOf(reducedMotion) }
    LaunchedEffect(product.id) {
        if (!reducedMotion) {
            kotlinx.coroutines.delay((index.coerceAtMost(KeloMotion.Dur.StaggerMax) * KeloMotion.Dur.StaggerStep).toLong())
            entered = true
        }
    }
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = KeloMotion.screenTween(KeloMotion.Dur.Standard),
        label = "cardAlpha"
    )
    val enterSlide by animateFloatAsState(
        targetValue = if (entered) 0f else 28f,
        animationSpec = KeloMotion.softSpring(),
        label = "cardSlide"
    )

    var addBtnOrigin by remember { mutableStateOf(Offset.Zero) }

    Surface(
        modifier = modifier
            .graphicsLayer {
                alpha = enterAlpha
                translationY = enterSlide
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(KeloRadius.Card),
                ambientColor = KeloColors.Ink.copy(alpha = 0.06f),
                spotColor = KeloColors.Ink.copy(alpha = 0.08f)
            )
            .clip(RoundedCornerShape(KeloRadius.Card))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = RoundedCornerShape(KeloRadius.Card),
        color = KeloColors.Paper,
        border = if (inCartCount > 0) BorderStroke(1.dp, KeloColors.Red500.copy(alpha = 0.25f)) else null
    ) {
        Column(Modifier.padding(10.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                ProductImage(
                    url = product.imageUrl,
                    modifier = imageModifier.fillMaxSize()
                )
                if (!product.canOrder) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(KeloColors.Ink.copy(alpha = 0.56f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(KeloRadius.Pill),
                            color = KeloColors.Paper
                        ) {
                            Text(
                                text = "Stok habis",
                                color = KeloColors.Ink,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                } else {
                    if (inCartCount > 0 && onQuickRemove == null) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                            shape = RoundedCornerShape(KeloRadius.Pill),
                            color = KeloColors.Red500,
                            shadowElevation = 3.dp
                        ) {
                            Text(
                                text = "${inCartCount}× di keranjang",
                                color = KeloColors.Paper,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (product.isLowStock) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                            shape = RoundedCornerShape(KeloRadius.Pill),
                            color = KeloColors.Ink
                        ) {
                            Text(
                                text = "Sisa ${product.stock}",
                                color = KeloColors.Paper,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    val showStepper = inCartCount > 0 && onQuickRemove != null
                    AnimatedContent(
                        targetState = showStepper,
                        modifier = Modifier.align(Alignment.BottomEnd),
                        transitionSpec = {
                            if (reducedMotion) fadeIn() togetherWith fadeOut()
                            else (fadeIn(tween(180)) + scaleIn(initialScale = 0.88f, animationSpec = tween(180))) togetherWith
                                (fadeOut(tween(140)) + scaleOut(targetScale = 0.88f, animationSpec = tween(140)))
                        },
                        label = "cardCartControl"
                    ) { isStepper ->
                        if (isStepper) {
                            Surface(
                                modifier = Modifier
                                    .padding(6.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {},
                                shape = RoundedCornerShape(KeloRadius.Pill),
                                color = KeloColors.Paper,
                                border = BorderStroke(1.dp, KeloColors.Red500.copy(alpha = 0.22f)),
                                shadowElevation = 5.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(KeloColors.Red50)
                                            .clickable(role = Role.Button) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onQuickRemove?.invoke()
                                            }
                                            .semantics { contentDescription = "Kurangi ${product.name}" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = null,
                                            tint = KeloColors.Red600,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 26.dp)
                                            .padding(horizontal = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AnimatedContent(
                                            targetState = inCartCount,
                                            transitionSpec = {
                                                if (reducedMotion) fadeIn() togetherWith fadeOut()
                                                else {
                                                    val up = targetState > initialState
                                                    (slideInVertically { if (up) it / 2 else -it / 2 } + fadeIn()) togetherWith
                                                        (slideOutVertically { if (up) -it / 2 else it / 2 } + fadeOut())
                                                }.using(SizeTransform(clip = false))
                                            },
                                            label = "cardQtyNum"
                                        ) { n ->
                                            Text(
                                                text = n.toString(),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = KeloColors.Ink
                                            )
                                        }
                                    }
                                    val canAddMore = inCartCount < product.stock || product.optionList.isNotEmpty()
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .onGloballyPositioned { coords ->
                                                val pos = coords.positionInRoot()
                                                addBtnOrigin = Offset(
                                                    pos.x + coords.size.width / 2f,
                                                    pos.y + coords.size.height / 2f
                                                )
                                            }
                                            .clip(CircleShape)
                                            .background(if (canAddMore) KeloColors.Red500 else KeloColors.Lavender)
                                            .clickable(role = Role.Button) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onQuickAdd(addBtnOrigin)
                                            }
                                            .semantics { contentDescription = "Tambah ${product.name}" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = if (canAddMore) KeloColors.Paper else KeloColors.Ink30,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            // 48dp hit target at bottom-end
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .onGloballyPositioned { coords ->
                                        val pos = coords.positionInRoot()
                                        addBtnOrigin = Offset(
                                            pos.x + coords.size.width / 2f,
                                            pos.y + coords.size.height / 2f
                                        )
                                    }
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickAdd(addBtnOrigin)
                                    }
                                    .semantics { contentDescription = "Tambah ${product.name}" },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    modifier = Modifier.size(36.dp),
                                    shape = CircleShape,
                                    color = KeloColors.Red500,
                                    shadowElevation = 4.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = KeloColors.Paper,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = KeloColors.Ink,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = product.categoryName ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = KeloColors.Ink50,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val prefix = if (product.optionList.isNotEmpty()) "Mulai " else ""
                Text(
                    text = prefix + rupiah(product.price),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KeloColors.Red600
                )
            }
        }
    }
}

fun categoryIconFor(name: String): ImageVector {
    val lower = name.lowercase()
    return when {
        "snack" in lower || "ringan" in lower || "makan" in lower -> Icons.Filled.BakeryDining
        "racik" in lower || "sirup" in lower || "kopi" in lower -> Icons.Filled.LocalCafe
        "minum" in lower -> Icons.Filled.LocalDrink
        "masak" in lower || "dapur" in lower || "bumbu" in lower -> Icons.Filled.Kitchen
        "rumah" in lower || "bersih" in lower -> Icons.Filled.CleaningServices
        else -> Icons.Filled.Fastfood
    }
}

@Composable
fun CategoryBubble(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && selected) 1.06f else 1f,
        animationSpec = KeloMotion.bouncySpring(),
        label = "catScale"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) KeloColors.Red500 else KeloColors.Lavender50,
        label = "catBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) KeloColors.Paper else KeloColors.Ink,
        label = "catFg"
    )

    Column(
        modifier = modifier
            .width(74.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) KeloColors.Red600 else KeloColors.Ink70,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
    }
}

data class HighlightSlide(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val isDark: Boolean,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val imageUrl: String? = null,
    val priceText: String? = null,
    val originalPriceText: String? = null,
    val badge: String? = null
)

@Composable
fun HighlightCarousel(
    slides: List<HighlightSlide>,
    modifier: Modifier = Modifier
) {
    if (slides.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val reducedMotion = LocalReducedMotion.current

    LaunchedEffect(pagerState, slides.size, reducedMotion) {
        if (slides.size > 1) {
            while (true) {
                delay(3500)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % slides.size
                    if (reducedMotion) {
                        pagerState.scrollToPage(next)
                    } else {
                        pagerState.animateScrollToPage(next)
                    }
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = KeloSpace.Screen),
            pageSpacing = 12.dp
        ) { page ->
            val s = slides[page]
            val bgBrush = if (s.isDark) {
                Brush.linearGradient(listOf(KeloColors.Ink, KeloColors.Ink70))
            } else {
                Brush.linearGradient(listOf(KeloColors.Red500, KeloColors.Red600))
            }
            if (s.imageUrl != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .clip(RoundedCornerShape(KeloRadius.Card))
                        .background(bgBrush)
                        .clickable(onClick = s.onClick)
                        .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .aspectRatio(1f)
                    ) {
                        ProductImage(
                            url = s.imageUrl,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(KeloRadius.Card))
                        )
                        if (!s.badge.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(KeloRadius.Pill),
                                color = KeloColors.Paper,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = s.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KeloColors.Red600,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .align(Alignment.CenterStart),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(KeloRadius.Pill),
                            color = KeloColors.Paper.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = s.eyebrow,
                                color = KeloColors.Paper,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = s.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = KeloColors.Paper,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!s.priceText.isNullOrBlank()) {
                                Text(
                                    text = s.priceText,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KeloColors.Paper,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            if (!s.originalPriceText.isNullOrBlank()) {
                                Text(
                                    text = s.originalPriceText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = KeloColors.Paper.copy(alpha = 0.7f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .clip(RoundedCornerShape(KeloRadius.Card))
                        .background(bgBrush)
                        .clickable(onClick = s.onClick)
                        .padding(18.dp)
                ) {
                    // Editorial geometric accent circle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = 12.dp)
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(KeloColors.Paper.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = s.icon,
                            contentDescription = null,
                            tint = KeloColors.Paper.copy(alpha = 0.9f),
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(0.74f).align(Alignment.CenterStart),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(KeloRadius.Pill),
                            color = KeloColors.Paper.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = s.eyebrow,
                                color = KeloColors.Paper,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = s.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = KeloColors.Paper,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = s.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = KeloColors.Paper.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (slides.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(slides.size) { idx ->
                    val active = pagerState.currentPage == idx
                    val width by animateDpAsState(
                        targetValue = if (active) 22.dp else 7.dp,
                        animationSpec = if (reducedMotion) KeloMotion.screenTween(1) else KeloMotion.softSpring(),
                        label = "dotW"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(7.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(if (active) KeloColors.Red500 else KeloColors.Lavender)
                    )
                }
            }
        }
    }
}

@Composable
fun StatusChip(status: String, method: String? = null, modifier: Modifier = Modifier) {
    data class Style(val bg: Color, val fg: Color, val border: Color?, val icon: ImageVector)
    val style = when (status) {
        OrderStatus.MENUNGGU -> Style(KeloColors.Lavender, KeloColors.Ink, null, Icons.Filled.HourglassTop)
        OrderStatus.DIPROSES -> Style(KeloColors.Ink, KeloColors.Paper, null, Icons.Filled.Inventory2)
        OrderStatus.SIAP -> Style(
            KeloColors.Red50,
            KeloColors.Red600,
            null,
            if (method == DeliveryMethod.KURIR || method == "gosend") Icons.Filled.LocalShipping else Icons.Filled.Storefront
        )
        OrderStatus.SELESAI -> Style(KeloColors.Paper, KeloColors.Ink, KeloColors.Ink, Icons.Filled.Check)
        else -> Style(KeloColors.DangerSoft, KeloColors.Danger, KeloColors.Danger.copy(alpha = 0.35f), Icons.Filled.Close)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(KeloRadius.Pill),
        color = style.bg,
        border = style.border?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(style.icon, contentDescription = null, tint = style.fg, modifier = Modifier.size(13.dp))
            Text(
                text = OrderStatus.label(status, method),
                color = style.fg,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatusTimeline(status: String, method: String?, modifier: Modifier = Modifier) {
    if (status == OrderStatus.BATAL) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(KeloRadius.Card),
            color = KeloColors.DangerSoft,
            border = BorderStroke(1.dp, KeloColors.Danger.copy(alpha = 0.25f))
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Close, contentDescription = null, tint = KeloColors.Danger)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Pesanan Dibatalkan", fontWeight = FontWeight.Bold, color = KeloColors.Danger)
                    Text("Stok produk telah dikembalikan otomatis.", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink70)
                }
            }
        }
        return
    }

    val steps = listOf(OrderStatus.MENUNGGU, OrderStatus.DIPROSES, OrderStatus.SIAP, OrderStatus.SELESAI)
    val current = steps.indexOf(status).coerceAtLeast(0)
    val reducedMotion = LocalReducedMotion.current

    val pulse = if (reducedMotion) 1f else {
        val inf = rememberInfiniteTransition(label = "pulse")
        val p by inf.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "pulseDot"
        )
        p
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(KeloRadius.Card),
        color = KeloColors.Lavender50
    ) {
        Column(Modifier.padding(16.dp)) {
            steps.forEachIndexed { idx, step ->
                val done = idx < current || (idx == current && status == OrderStatus.SELESAI)
                val active = idx == current && status != OrderStatus.SELESAI
                val subtitle = when (step) {
                    OrderStatus.MENUNGGU -> "Menunggu konfirmasi toko"
                    OrderStatus.DIPROSES -> "Pesanan sedang disiapkan"
                    OrderStatus.SIAP -> if (method == DeliveryMethod.KURIR || method == "gosend") "Siap dikirim kurir" else "Siap diambil di toko"
                    OrderStatus.SELESAI -> "Pesanan selesai"
                    else -> ""
                }

                Row(verticalAlignment = Alignment.Top) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    if (active) {
                                        scaleX = pulse
                                        scaleY = pulse
                                    }
                                }
                                .clip(CircleShape)
                                .background(
                                    when {
                                        done -> KeloColors.Ink
                                        active -> KeloColors.Red500
                                        else -> KeloColors.Lavender
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                done -> Icon(Icons.Filled.Check, null, tint = KeloColors.Paper, modifier = Modifier.size(14.dp))
                                active -> Box(Modifier.size(8.dp).clip(CircleShape).background(KeloColors.Paper))
                            }
                        }
                        if (idx < steps.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(22.dp)
                                    .background(if (idx < current) KeloColors.Ink else KeloColors.Lavender)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.padding(top = 2.dp)) {
                        Text(
                            text = OrderStatus.label(step, method),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (done || active) KeloColors.Ink else KeloColors.Ink50,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (active) KeloColors.Red600 else KeloColors.Ink50
                        )
                    }
                }
            }
        }
    }
}

data class BarDatum(val label: String, val value: Int, val detail: String)

@Composable
fun AnimatedBarChart(
    data: List<BarDatum>,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val progress = remember(data) { Animatable(if (reducedMotion) 1f else 0f) }
    var selectedIdx by remember(data) { mutableStateOf<Int?>(null) }

    LaunchedEffect(data, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = KeloMotion.screenTween(KeloMotion.Dur.Hero))
        }
    }

    if (data.isEmpty()) return
    val maxVal = data.maxOf { it.value }.coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        selectedIdx?.let { idx ->
            val item = data.getOrNull(idx)
            if (item != null) {
                Surface(
                    shape = RoundedCornerShape(KeloRadius.Pill),
                    color = KeloColors.Ink,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "${item.label}: ${item.detail}",
                        color = KeloColors.Paper,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .pointerInput(data) {
                    detectTapGestures { offset ->
                        val slot = size.width.toFloat() / data.size
                        val idx = (offset.x / slot).toInt().coerceIn(0, data.lastIndex)
                        selectedIdx = if (selectedIdx == idx) null else idx
                    }
                }
        ) {
            val slotW = size.width / data.size
            val barW = (slotW * 0.48f).coerceAtMost(36.dp.toPx())
            val maxBarH = size.height - 8.dp.toPx()

            data.forEachIndexed { idx, d ->
                val ratio = d.value.toFloat() / maxVal.toFloat()
                val barH = (maxBarH * ratio * progress.value).coerceAtLeast(6.dp.toPx())
                val x = idx * slotW + (slotW - barW) / 2f
                val y = size.height - barH
                val color = when {
                    selectedIdx == idx -> KeloColors.Ink
                    idx == data.lastIndex -> KeloColors.Red500
                    else -> KeloColors.Red500.copy(alpha = 0.72f)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            data.forEachIndexed { idx, d ->
                Text(
                    text = d.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selectedIdx == idx) KeloColors.Ink else KeloColors.Ink50,
                    fontWeight = if (selectedIdx == idx) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
            }
        }
    }
}

data class FlyCartEvent(
    val id: Long,
    val imageUrl: String?,
    val startInRoot: Offset
)

@Composable
fun FlyToCartOverlay(
    event: FlyCartEvent?,
    targetInRoot: Offset,
    onFinished: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    if (event == null || reducedMotion || targetInRoot == Offset.Zero) {
        LaunchedEffect(event?.id) {
            if (event != null) onFinished()
        }
        return
    }

    val t = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id) {
        t.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = KeloMotion.EmphasizedEasing))
        onFinished()
    }

    val progress = t.value
    val control = Offset(
        (event.startInRoot.x + targetInRoot.x) / 2f,
        minOf(event.startInRoot.y, targetInRoot.y) - 180f
    )
    // Quadratic Bezier interpolation
    val oneMinusT = 1f - progress
    val x = oneMinusT * oneMinusT * event.startInRoot.x +
        2f * oneMinusT * progress * control.x +
        progress * progress * targetInRoot.x
    val y = oneMinusT * oneMinusT * event.startInRoot.y +
        2f * oneMinusT * progress * control.y +
        progress * progress * targetInRoot.y
    val scale = 1f - 0.55f * progress
    val alpha = if (progress > 0.85f) (1f - progress) / 0.15f else 1f

    Box(
        modifier = Modifier
            .offset { IntOffset((x - 24.dp.toPx()).roundToInt(), (y - 24.dp.toPx()).roundToInt()) }
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha.coerceIn(0f, 1f)
            }
            .clip(CircleShape)
            .background(KeloColors.Red500)
            .padding(3.dp)
    ) {
        ProductImage(event.imageUrl, Modifier.fillMaxSize().clip(CircleShape))
    }
}
