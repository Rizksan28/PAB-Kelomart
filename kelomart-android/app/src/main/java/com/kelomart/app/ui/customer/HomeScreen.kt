package com.kelomart.app.ui.customer

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.kelomart.app.R
import com.kelomart.app.data.Product
import com.kelomart.app.data.User
import com.kelomart.app.ui.components.CatalogSkeleton
import com.kelomart.app.ui.components.CategoryBubble
import com.kelomart.app.ui.components.EmptyState
import com.kelomart.app.ui.components.ErrorState
import com.kelomart.app.ui.components.FlyCartEvent
import com.kelomart.app.ui.components.FlyToCartOverlay
import com.kelomart.app.ui.components.HighlightCarousel
import com.kelomart.app.ui.components.HighlightSlide
import com.kelomart.app.ui.components.ProductCard
import com.kelomart.app.ui.components.RefreshBox
import com.kelomart.app.ui.components.categoryIconFor
import com.kelomart.app.ui.common.PromoCatalog
import com.kelomart.app.ui.common.UiState
import com.kelomart.app.ui.common.rupiah
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    user: User?,
    vm: CatalogViewModel,
    cartCount: Int,
    unreadNotifs: Int,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onProduct: (Int) -> Unit,
    onCart: () -> Unit,
    onNotifications: () -> Unit,
    onQuickAdd: (Product) -> String?,
    onQuickRemove: (Product) -> Unit = {},
    onLoginClick: () -> Unit = {},
    onGuestAddAttempt: (Product) -> Unit = {},
    hasBottomDockBanner: Boolean = false,
    inCartByProduct: Map<Int, Int> = emptyMap(),
    onOpenExplore: (() -> Unit)? = null
) {
    val products by vm.products.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val bestSelling by vm.bestSelling.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val selectedCat by vm.categoryId.collectAsStateWithLifecycle()
    val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var cartTargetInRoot by remember { mutableStateOf(Offset.Zero) }
    var flyEvent by remember { mutableStateOf<FlyCartEvent?>(null) }

    val firstName = user?.name?.trim()?.split(" ")?.firstOrNull().orEmpty().ifEmpty { "Pelanggan" }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val loadedProducts = (products as? UiState.Success)?.data.orEmpty()
    val slides = remember(categories, bestSelling, loadedProducts) {
        buildList {
            for (p in PromoCatalog.promoProducts(loadedProducts)) {
                val promo = PromoCatalog.promoFor(p) ?: continue
                add(
                    HighlightSlide(
                        eyebrow = promo.label,
                        title = p.name,
                        subtitle = "Hemat ${promo.percent}% • Ketuk untuk beli",
                        ctaLabel = "Beli",
                        isDark = false,
                        icon = Icons.Filled.Whatshot,
                        imageUrl = p.imageUrl,
                        priceText = rupiah(p.price),
                        originalPriceText = rupiah(promo.originalPrice),
                        badge = "-${promo.percent}%",
                        onClick = { onProduct(p.id) }
                    )
                )
            }
            val racikan = categories.firstOrNull { "racik" in it.name.lowercase() }
            if (racikan != null) {
                add(
                    HighlightSlide(
                        eyebrow = "Minuman Racikan",
                        title = "Pilih rasa & ukuran gelasmu",
                        subtitle = "Mojito segar & Es Sirup dibuat langsung saat dipesan",
                        ctaLabel = "Lihat menu",
                        isDark = false,
                        icon = Icons.Filled.LocalCafe,
                        onClick = { vm.onCategory(racikan.id) }
                    )
                )
            }
            val top = bestSelling.firstOrNull()
            if (top != null) {
                add(
                    HighlightSlide(
                        eyebrow = "Terlaris Toko",
                        title = top.name,
                        subtitle = "Favorit pelanggan • Ketuk untuk lihat detail",
                        ctaLabel = "Lihat",
                        isDark = true,
                        icon = Icons.Filled.Whatshot,
                        onClick = { onProduct(top.id) }
                    )
                )
            }
            add(
                HighlightSlide(
                    eyebrow = "Pengiriman Fleksibel",
                    title = "Ambil di toko atau kirim via kurir",
                    subtitle = "Gratis ambil sendiri atau kirim cepat ke alamat Anda",
                    ctaLabel = "Belanja",
                    isDark = racikan == null && top == null,
                    icon = Icons.Filled.LocalShipping,
                    onClick = { vm.onCategory(null) }
                )
            )
        }
    }

    Box(Modifier.fillMaxSize().background(KeloColors.Paper)) {
        Column(Modifier.fillMaxSize()) {
            // Editorial header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = KeloSpace.Screen, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (user == null) KeloColors.Red500 else KeloColors.Red50)
                        .border(
                            1.5.dp,
                            if (user == null) KeloColors.Red500 else KeloColors.Lavender,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (user == null) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBasket,
                            contentDescription = "KeloMart",
                            tint = KeloColors.Paper,
                            modifier = Modifier.size(22.dp)
                        )
                    } else if (!user.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = user.avatarUrl,
                            contentDescription = "Foto profil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Text(
                            text = firstName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = KeloColors.Red600
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (user == null) "KeloMart" else "Halo, $firstName",
                        style = MaterialTheme.typography.titleLarge,
                        color = KeloColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user?.address ?: "Warung harian • Preview menu & harga",
                        style = MaterialTheme.typography.bodySmall,
                        color = KeloColors.Ink50,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (user == null) {
                    Surface(
                        onClick = onLoginClick,
                        shape = RoundedCornerShape(KeloRadius.Pill),
                        color = KeloColors.Red500
                    ) {
                        Text(
                            text = "Masuk",
                            style = MaterialTheme.typography.labelLarge,
                            color = KeloColors.Paper,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onNotifications,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifikasi",
                                tint = KeloColors.Ink
                            )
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
                    Box {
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

            // Search bar: 1-tap trigger pill to Cari tab for logged-in users (GoFood pattern), inline field for GuestShell
            if (onOpenExplore != null) {
                Surface(
                    onClick = onOpenExplore,
                    shape = RoundedCornerShape(KeloRadius.Pill),
                    color = KeloColors.Lavender50,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KeloSpace.Screen)
                        .padding(bottom = 10.dp)
                        .defaultMinSize(minHeight = 50.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = KeloColors.Ink50,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Mau belanja apa hari ini?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KeloColors.Ink50,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = vm::onQueryChange,
                    singleLine = true,
                    placeholder = { Text("Cari snack, minuman, kebutuhan...", color = KeloColors.Ink50) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = KeloColors.Ink50) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { vm.onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Bersihkan pencarian", tint = KeloColors.Ink50)
                            }
                        }
                    },
                    shape = RoundedCornerShape(KeloRadius.Pill),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = KeloColors.Lavender50,
                        unfocusedContainerColor = KeloColors.Lavender50,
                        focusedBorderColor = KeloColors.Ink,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = KeloColors.Red500
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KeloSpace.Screen)
                        .padding(bottom = 10.dp)
                )
            }

            RefreshBox(
                isRefreshing = refreshing,
                onRefresh = { vm.refresh(initial = false) },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                when (val state = products) {
                    is UiState.Loading -> CatalogSkeleton()
                    is UiState.Error -> ErrorState(state.message, onRetry = { vm.refresh(initial = true) })
                    is UiState.Success -> {
                        val list = state.data
                        val showBanners = query.isBlank() && selectedCat == null
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(
                                start = KeloSpace.Screen,
                                end = KeloSpace.Screen,
                                top = 4.dp,
                                bottom = if (user == null) 32.dp + navBottom else if (hasBottomDockBanner) 164.dp + navBottom else 104.dp + navBottom
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (user == null && showBanners) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "guest-hero") {
                                    Surface(
                                        shape = RoundedCornerShape(KeloRadius.Card),
                                        color = KeloColors.Red50,
                                        border = BorderStroke(1.dp, KeloColors.Red500.copy(alpha = 0.2f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(16.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(KeloRadius.Pill),
                                                color = KeloColors.Red500.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = "PREVIEW MENU & ORDER",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = KeloColors.Red600,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "Lihat menu dulu, masuk saat siap pesan",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = KeloColors.Ink
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Jelajahi stok warung, pilih varian minuman racikan, dan cek harga. Untuk menambahkan item ke keranjang, silakan masuk akun.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = KeloColors.Ink70
                                            )
                                            Spacer(Modifier.height(12.dp))
                                            Surface(
                                                onClick = onLoginClick,
                                                shape = RoundedCornerShape(KeloRadius.Pill),
                                                color = KeloColors.Ink
                                            ) {
                                                Text(
                                                    text = "Masuk / Daftar Sekarang",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = KeloColors.Paper,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (showBanners && slides.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "carousel") {
                                    // Bleed edge-to-edge by offsetting grid horizontal padding
                                    Box(Modifier.padding(bottom = 4.dp)) {
                                        HighlightCarousel(slides = slides)
                                    }
                                }
                            }

                            if (categories.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "categories") {
                                    Column {
                                        Text(
                                            text = "Kategori",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = KeloColors.Ink,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            item(key = "cat-all") {
                                                CategoryBubble(
                                                    label = "Semua",
                                                    icon = Icons.Filled.Storefront,
                                                    selected = selectedCat == null,
                                                    onClick = { vm.onCategory(null) }
                                                )
                                            }
                                            items(categories, key = { it.id }) { c ->
                                                CategoryBubble(
                                                    label = c.name,
                                                    icon = categoryIconFor(c.name),
                                                    selected = selectedCat == c.id,
                                                    onClick = {
                                                        vm.onCategory(if (selectedCat == c.id) null else c.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(span = { GridItemSpan(maxLineSpan) }, key = "catalog-title") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val catTitle = categories.firstOrNull { it.id == selectedCat }?.name
                                    Text(
                                        text = when {
                                            query.isNotBlank() -> "Hasil \"$query\""
                                            catTitle != null -> catTitle
                                            else -> "Semua Produk"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KeloColors.Ink
                                    )
                                    Text(
                                        text = "${list.size} produk",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KeloColors.Ink50
                                    )
                                }
                            }

                            if (list.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                                    EmptyState(
                                        title = "Produk tidak ditemukan",
                                        subtitle = "Coba kata kunci lain atau lihat semua kategori toko.",
                                        illustrationRes = R.drawable.illu_empty_cart,
                                        actionLabel = if (query.isNotEmpty() || selectedCat != null) "Tampilkan Semua" else null,
                                        onAction = {
                                            vm.onQueryChange("")
                                            vm.onCategory(null)
                                        },
                                        modifier = Modifier.height(340.dp)
                                    )
                                }
                            } else {
                                itemsIndexed(list, key = { _, p -> p.id }) { idx, p ->
                                    with(sharedTransitionScope) {
                                        ProductCard(
                                            product = p,
                                            index = idx,
                                            inCartCount = inCartByProduct[p.id] ?: 0,
                                            imageModifier = Modifier.sharedElement(
                                                state = rememberSharedContentState(key = "product-img-${p.id}"),
                                                animatedVisibilityScope = animatedVisibilityScope
                                            ),
                                            onClick = { onProduct(p.id) },
                                            onQuickAdd = { origin ->
                                                if (p.optionList.isNotEmpty()) {
                                                    onProduct(p.id)
                                                } else if (user == null) {
                                                    onGuestAddAttempt(p)
                                                } else {
                                                    val err = onQuickAdd(p)
                                                    if (err == null) {
                                                        flyEvent = FlyCartEvent(System.nanoTime(), p.imageUrl, origin)
                                                    } else {
                                                        scope.launch {
                                                            snackbar.currentSnackbarData?.dismiss()
                                                            snackbar.showSnackbar(err)
                                                        }
                                                    }
                                                }
                                            },
                                            onQuickRemove = if (user != null) {
                                                { onQuickRemove(p) }
                                            } else null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (hasBottomDockBanner) 156.dp + navBottom else 96.dp + navBottom)
        )

        FlyToCartOverlay(
            event = flyEvent,
            targetInRoot = cartTargetInRoot,
            onFinished = { flyEvent = null }
        )
    }
}
