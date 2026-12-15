package com.kelomart.app.ui.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kelomart.app.R
import com.kelomart.app.data.Category
import com.kelomart.app.data.Product
import com.kelomart.app.data.Repository
import com.kelomart.app.data.SessionStore
import com.kelomart.app.ui.common.PromoCatalog
import com.kelomart.app.ui.common.UiState
import com.kelomart.app.ui.components.CatalogSkeleton
import com.kelomart.app.ui.components.EmptyState
import com.kelomart.app.ui.components.ErrorState
import com.kelomart.app.ui.components.FlyCartEvent
import com.kelomart.app.ui.components.FlyToCartOverlay
import com.kelomart.app.ui.components.ProductCard
import com.kelomart.app.ui.components.ProductImage
import com.kelomart.app.ui.components.RefreshBox
import com.kelomart.app.ui.components.SkeletonBox
import com.kelomart.app.ui.components.categoryIconFor
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ExploreSort(val label: String) {
    RELEVANT("Paling Sesuai"),
    POPULAR("Terlaris"),
    CHEAPEST("Termurah"),
    PRICIEST("Termahal")
}

private data class SmartQuickPrompt(
    val label: String,
    val onClick: () -> Unit
)

class ExploreViewModel(
    private val repo: Repository,
    private val session: SessionStore
) : ViewModel() {
    private val _products = MutableStateFlow<UiState<List<Product>>>(UiState.Loading)
    val products: StateFlow<UiState<List<Product>>> = _products.asStateFlow()

    private val _allProducts = MutableStateFlow<List<Product>>(emptyList())
    val allProducts: StateFlow<List<Product>> = _allProducts.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _bestSelling = MutableStateFlow<List<Product>>(emptyList())
    val bestSelling: StateFlow<List<Product>> = _bestSelling.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _categoryId = MutableStateFlow<Int?>(null)
    val categoryId: StateFlow<Int?> = _categoryId.asStateFlow()

    private val _onlyAvailable = MutableStateFlow(false)
    val onlyAvailable: StateFlow<Boolean> = _onlyAvailable.asStateFlow()

    private val _onlyPromo = MutableStateFlow(false)
    val onlyPromo: StateFlow<Boolean> = _onlyPromo.asStateFlow()

    private val _sort = MutableStateFlow(ExploreSort.RELEVANT)
    val sort: StateFlow<ExploreSort> = _sort.asStateFlow()

    private val _recentSearches = MutableStateFlow(session.getRecentSearches())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var searchJob: Job? = null

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        if (!initial) _isRefreshing.value = true
        viewModelScope.launch { repo.categories().onSuccess { _categories.value = it } }
        viewModelScope.launch { repo.bestSelling(6).onSuccess { _bestSelling.value = it } }
        if (_allProducts.value.isEmpty() && (_query.value.isNotBlank() || _categoryId.value != null)) {
            viewModelScope.launch { repo.products(null, null).onSuccess { _allProducts.value = it } }
        }
        loadProducts(showSkeleton = initial)
    }

    fun onQueryChange(q: String) {
        _query.value = q
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(280)
            loadProducts(showSkeleton = false)
        }
    }

    fun submitQuery(q: String = _query.value) {
        val clean = q.trim()
        _query.value = clean
        if (clean.length >= 2) {
            session.addRecentSearch(clean)
            _recentSearches.value = session.getRecentSearches()
        }
        searchJob?.cancel()
        loadProducts(showSkeleton = true)
    }

    fun clearHistory() {
        session.clearRecentSearches()
        _recentSearches.value = emptyList()
    }

    fun onCategory(id: Int?) {
        _categoryId.value = id
        loadProducts(showSkeleton = false)
    }

    fun toggleOnlyAvailable() {
        _onlyAvailable.value = !_onlyAvailable.value
    }

    fun toggleOnlyPromo() {
        _onlyPromo.value = !_onlyPromo.value
    }

    fun openPromoFilter() {
        searchJob?.cancel()
        _query.value = ""
        _categoryId.value = null
        _onlyPromo.value = true
        _onlyAvailable.value = false
        _sort.value = ExploreSort.RELEVANT
        loadProducts(showSkeleton = true)
    }

    fun applyQuickCategory(id: Int) {
        searchJob?.cancel()
        _query.value = ""
        _categoryId.value = id
        _onlyPromo.value = false
        loadProducts(showSkeleton = true)
    }

    fun applyCheapestFilter() {
        searchJob?.cancel()
        _query.value = ""
        _categoryId.value = null
        _onlyPromo.value = false
        _onlyAvailable.value = true
        _sort.value = ExploreSort.CHEAPEST
        loadProducts(showSkeleton = true)
    }

    fun onSort(s: ExploreSort) {
        _sort.value = s
    }

    fun resetFilters() {
        searchJob?.cancel()
        _query.value = ""
        _categoryId.value = null
        _onlyAvailable.value = false
        _onlyPromo.value = false
        _sort.value = ExploreSort.RELEVANT
        loadProducts(showSkeleton = false)
    }

    private fun loadProducts(showSkeleton: Boolean) {
        if (showSkeleton) _products.value = UiState.Loading
        val q = _query.value
        val catId = _categoryId.value
        viewModelScope.launch {
            repo.products(q, catId)
                .onSuccess { list ->
                    _products.value = UiState.Success(list)
                    if (q.isBlank() && catId == null) {
                        _allProducts.value = list
                    }
                }
                .onFailure { _products.value = UiState.Error(it.message ?: "Gagal memuat produk") }
            _isRefreshing.value = false
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    vm: ExploreViewModel,
    cartVm: CartViewModel? = null,
    cartCount: Int,
    onBack: () -> Unit,
    onProduct: (Int) -> Unit,
    onCart: () -> Unit,
    onGuestAddAttempt: (Product) -> Unit = {}
) {
    val productsState by vm.products.collectAsStateWithLifecycle()
    val allProducts by vm.allProducts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val bestSelling by vm.bestSelling.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val selectedCat by vm.categoryId.collectAsStateWithLifecycle()
    val onlyAvailable by vm.onlyAvailable.collectAsStateWithLifecycle()
    val onlyPromo by vm.onlyPromo.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val recentSearches by vm.recentSearches.collectAsStateWithLifecycle()
    val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val lines = if (cartVm != null) cartVm.lines.collectAsStateWithLifecycle().value else emptyList()

    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var cartTargetInRoot by remember { mutableStateOf(Offset.Zero) }
    var flyEvent by remember { mutableStateOf<FlyCartEvent?>(null) }

    val isSearchActive = query.isNotBlank() ||
        selectedCat != null ||
        onlyAvailable ||
        onlyPromo ||
        sort != ExploreSort.RELEVANT

    LaunchedEffect(Unit) {
        if (!isSearchActive) {
            focusRequester.requestFocus()
        }
    }

    BackHandler(enabled = isSearchActive) {
        vm.resetFilters()
    }

    val bestSellingRank = remember(bestSelling) {
        bestSelling.mapIndexed { idx, p -> p.id to (bestSelling.size - idx) }.toMap()
    }
    val inCartByProduct = remember(lines) {
        lines.groupBy { it.product.id }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }
    val promoProducts = remember(allProducts) {
        allProducts.filter { PromoCatalog.promoFor(it) != null }
    }
    val maxDiscount = remember(promoProducts) {
        promoProducts.mapNotNull { PromoCatalog.promoFor(it)?.percent }.maxOrNull() ?: 30
    }
    val smartPrompts = remember(categories) {
        buildSmartPrompts(categories, vm)
    }
    val trendingTerms = remember(bestSelling, allProducts, categories) {
        buildTrendingTerms(bestSelling, allProducts, categories)
    }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().background(KeloColors.Paper)) {
        Column(Modifier.fillMaxSize()) {
            // Persistent Top Search Bar Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = KeloColors.Paper
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(
                                start = 4.dp,
                                end = if (isSearchActive) 8.dp else 16.dp,
                                top = 8.dp,
                                bottom = 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                if (isSearchActive) vm.resetFilters() else onBack()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = KeloColors.Ink
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = KeloColors.Lavender50,
                            border = BorderStroke(
                                1.dp,
                                if (isFocused) KeloColors.Ink else KeloColors.Lavender
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (query.isEmpty()) {
                                        Text(
                                            text = "Cari kebutuhan kamu di sini",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KeloColors.Ink50,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = query,
                                        onValueChange = vm::onQueryChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = KeloColors.Ink),
                                        cursorBrush = SolidColor(KeloColors.Red500),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = {
                                                vm.submitQuery()
                                                focusManager.clearFocus()
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                            .onFocusChanged { isFocused = it.isFocused }
                                    )
                                }
                                if (query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { vm.onQueryChange("") },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Bersihkan pencarian",
                                            tint = KeloColors.Ink50,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (isSearchActive) {
                            Spacer(Modifier.width(4.dp))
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
                    }
                    HorizontalDivider(color = KeloColors.Lavender.copy(alpha = 0.7f))
                }
            }

            if (!isSearchActive) {
                if (productsState is UiState.Loading && allProducts.isEmpty()) {
                    SearchDiscoverySkeleton(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    // State A: Full-Screen Search Discovery View
                    LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .imePadding(),
                    contentPadding = PaddingValues(bottom = 28.dp + navBottom),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // 1. Smart Quick-Search Card
                    item(key = "smart-prompts") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(KeloColors.Red50.copy(alpha = 0.78f), KeloColors.Paper)
                                    )
                                )
                                .padding(horizontal = KeloSpace.Screen, vertical = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = KeloColors.Red500.copy(alpha = 0.10f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(64.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Cari lebih cepat di KeloMart",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KeloColors.Ink
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = KeloColors.Red500,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "Pilih kebutuhan harian & minuman racikan favoritmu langsung dengan satu ketukan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KeloColors.Ink70
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    smartPrompts.forEach { prompt ->
                                        SmartPromptPill(
                                            text = prompt.label,
                                            onClick = {
                                                focusManager.clearFocus()
                                                prompt.onClick()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Riwayat Pencarian
                    if (recentSearches.isNotEmpty()) {
                        item(key = "recent") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = KeloSpace.Screen),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Riwayat Pencarian",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KeloColors.Ink
                                    )
                                    Text(
                                        text = "Hapus Riwayat",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KeloColors.Red600,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(KeloRadius.Pill))
                                            .clickable(role = Role.Button, onClick = vm::clearHistory)
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    recentSearches.forEach { term ->
                                        DiscoveryPill(
                                            text = term,
                                            highlighted = false,
                                            onClick = {
                                                focusManager.clearFocus()
                                                vm.submitQuery(term)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Promo KeloMart Banner
                    item(key = "promo-banner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = KeloSpace.Screen)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(96.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(KeloColors.Red600, KeloColors.Red500, Color(0xFFFF5A6E))
                                        )
                                    )
                                    .clickable(role = Role.Button) {
                                        focusManager.clearFocus()
                                        vm.openPromoFilter()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 24.dp, y = 24.dp)
                                        .size(96.dp)
                                        .clip(CircleShape)
                                        .background(KeloColors.Paper.copy(alpha = 0.12f))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-32).dp, y = (-28).dp)
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(KeloColors.Paper.copy(alpha = 0.09f))
                                )

                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(KeloRadius.Pill),
                                            color = KeloColors.Paper.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "PROMO KELOMART",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = KeloColors.Paper,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "Harga Hemat s/d $maxDiscount%",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = KeloColors.Paper,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (promoProducts.isNotEmpty()) {
                                                "${promoProducts.size} produk pilihan lagi diskon • Lihat semua"
                                            } else {
                                                "Diskon spesial kebutuhan harian • Lihat semua"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KeloColors.Paper.copy(alpha = 0.9f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(Modifier.width(12.dp))
                                    val thumbs = promoProducts.take(2)
                                    if (thumbs.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                                            thumbs.forEach { p ->
                                                ProductImage(
                                                    url = p.imageUrl,
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .border(1.5.dp, KeloColors.Paper, RoundedCornerShape(14.dp))
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(KeloColors.Paper.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Whatshot,
                                                contentDescription = null,
                                                tint = KeloColors.Paper,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Sedang Trend
                    if (trendingTerms.isNotEmpty()) {
                        item(key = "trending") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = KeloSpace.Screen),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Sedang Trend",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KeloColors.Ink
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Whatshot,
                                        contentDescription = null,
                                        tint = KeloColors.Red500,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    trendingTerms.forEach { (term, highlighted) ->
                                        DiscoveryPill(
                                            text = term,
                                            highlighted = highlighted,
                                            onClick = {
                                                focusManager.clearFocus()
                                                vm.submitQuery(term)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Kategori Pilihan
                    if (categories.isNotEmpty()) {
                        item(key = "categories") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = KeloSpace.Screen),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Kategori Pilihan",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KeloColors.Ink
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    categories.chunked(2).forEach { rowCats ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowCats.forEach { cat ->
                                                DiscoveryCategoryCard(
                                                    category = cat,
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        vm.applyQuickCategory(cat.id)
                                                    }
                                                )
                                            }
                                            if (rowCats.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            } else {
                // State B: Search Results View
                LazyRow(
                    contentPadding = PaddingValues(horizontal = KeloSpace.Screen, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "promo") {
                        FilterChip(
                            selected = onlyPromo,
                            onClick = vm::toggleOnlyPromo,
                            leadingIcon = {
                                Icon(
                                    imageVector = if (onlyPromo) Icons.Filled.Check else Icons.Filled.LocalOffer,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Promo") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KeloColors.Red500,
                                selectedLabelColor = KeloColors.Paper,
                                selectedLeadingIconColor = KeloColors.Paper
                            )
                        )
                    }
                    item(key = "avail") {
                        FilterChip(
                            selected = onlyAvailable,
                            onClick = vm::toggleOnlyAvailable,
                            leadingIcon = if (onlyAvailable) {
                                { Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text("Stok Tersedia") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KeloColors.Ink,
                                selectedLabelColor = KeloColors.Paper,
                                selectedLeadingIconColor = KeloColors.Paper
                            )
                        )
                    }
                    items(ExploreSort.entries.filter { it != ExploreSort.RELEVANT }, key = { it.name }) { s ->
                        val active = sort == s
                        FilterChip(
                            selected = active,
                            onClick = { vm.onSort(if (active) ExploreSort.RELEVANT else s) },
                            label = { Text(s.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KeloColors.Red50,
                                selectedLabelColor = KeloColors.Red600
                            )
                        )
                    }
                    items(categories, key = { "cat-${it.id}" }) { c ->
                        val active = selectedCat == c.id
                        FilterChip(
                            selected = active,
                            onClick = { vm.onCategory(if (active) null else c.id) },
                            label = { Text(c.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KeloColors.Red50,
                                selectedLabelColor = KeloColors.Red600
                            )
                        )
                    }
                    item(key = "reset") {
                        TextButton(onClick = vm::resetFilters) {
                            Text("Reset", color = KeloColors.Red600, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                RefreshBox(
                    isRefreshing = refreshing,
                    onRefresh = { vm.refresh(initial = false) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    when (val s = productsState) {
                        is UiState.Loading -> CatalogSkeleton()
                        is UiState.Error -> ErrorState(s.message, onRetry = { vm.refresh(initial = true) })
                        is UiState.Success -> {
                            val processed = remember(s.data, onlyPromo, onlyAvailable, sort, bestSellingRank) {
                                val promoFiltered = if (onlyPromo) s.data.filter { PromoCatalog.promoFor(it) != null } else s.data
                                val availFiltered = if (onlyAvailable) promoFiltered.filter { it.canOrder } else promoFiltered
                                when (sort) {
                                    ExploreSort.RELEVANT -> availFiltered
                                    ExploreSort.POPULAR -> availFiltered.sortedByDescending { bestSellingRank[it.id] ?: 0 }
                                    ExploreSort.CHEAPEST -> availFiltered.sortedBy { it.price }
                                    ExploreSort.PRICIEST -> availFiltered.sortedByDescending { it.price }
                                }
                            }

                            val gridState = rememberLazyGridState()
                            val pageSize = 10
                            var visibleCount by remember(processed) { mutableIntStateOf(pageSize) }
                            var isLoadingMore by remember(processed) { mutableStateOf(false) }
                            val visibleProducts = remember(processed, visibleCount) {
                                processed.take(visibleCount)
                            }
                            val shouldLoadMore by remember(processed.size) {
                                derivedStateOf {
                                    val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                    visibleCount < processed.size && lastVisible >= visibleProducts.size - 2
                                }
                            }

                            LaunchedEffect(shouldLoadMore) {
                                if (shouldLoadMore && !isLoadingMore) {
                                    isLoadingMore = true
                                    delay(260)
                                    visibleCount = (visibleCount + pageSize).coerceAtMost(processed.size)
                                    isLoadingMore = false
                                }
                            }

                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(2),
                                contentPadding = PaddingValues(
                                    start = KeloSpace.Screen,
                                    end = KeloSpace.Screen,
                                    top = 8.dp,
                                    bottom = 28.dp + navBottom
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "result-header") {
                                    val catTitle = categories.firstOrNull { it.id == selectedCat }?.name
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when {
                                                query.isNotBlank() -> "Hasil \"$query\""
                                                onlyPromo -> "Produk Promo KeloMart"
                                                catTitle != null -> catTitle
                                                sort != ExploreSort.RELEVANT -> sort.label
                                                else -> "Produk Tersedia"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = KeloColors.Ink
                                        )
                                        Text(
                                            text = "${processed.size} produk",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KeloColors.Ink50
                                        )
                                    }
                                }

                                if (processed.isEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                                        EmptyState(
                                            title = "Produk tidak ditemukan",
                                            subtitle = "Coba kata kunci lain atau ubah filter pencarian Anda.",
                                            illustrationRes = R.drawable.illu_empty_cart,
                                            actionLabel = "Reset Filter",
                                            onAction = vm::resetFilters,
                                            modifier = Modifier.height(320.dp)
                                        )
                                    }
                                } else {
                                    itemsIndexed(visibleProducts, key = { _, p -> p.id }) { idx, p ->
                                        ProductCard(
                                            product = p,
                                            index = idx,
                                            inCartCount = inCartByProduct[p.id] ?: 0,
                                            onClick = {
                                                if (query.trim().length >= 2) vm.submitQuery()
                                                onProduct(p.id)
                                            },
                                            onQuickAdd = { origin ->
                                                if (query.trim().length >= 2) vm.submitQuery()
                                                if (p.optionList.isNotEmpty()) {
                                                    onProduct(p.id)
                                                } else if (cartVm == null) {
                                                    onGuestAddAttempt(p)
                                                } else {
                                                    val err = cartVm.add(p, 1, emptyList(), "")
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
                                            onQuickRemove = if (cartVm != null) {
                                                { cartVm.decrementProduct(p.id) }
                                            } else null
                                        )
                                    }

                                    if (isLoadingMore || visibleCount < processed.size) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "lazy-loading-skeleton") {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                repeat(2) {
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(KeloRadius.Card))
                                                            .background(KeloColors.Paper)
                                                            .padding(8.dp)
                                                    ) {
                                                        SkeletonBox(Modifier.fillMaxWidth().height(120.dp), cornerRadius = 14.dp)
                                                        Spacer(Modifier.height(8.dp))
                                                        SkeletonBox(Modifier.fillMaxWidth(0.8f).height(12.dp), cornerRadius = 6.dp)
                                                        Spacer(Modifier.height(6.dp))
                                                        SkeletonBox(Modifier.fillMaxWidth(0.45f).height(12.dp), cornerRadius = 6.dp)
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
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp + navBottom)
        )

        FlyToCartOverlay(
            event = flyEvent,
            targetInRoot = cartTargetInRoot,
            onFinished = { flyEvent = null }
        )
    }
}

private fun buildSmartPrompts(
    categories: List<Category>,
    vm: ExploreViewModel
): List<SmartQuickPrompt> {
    val racikCat = categories.firstOrNull { "racik" in it.name.lowercase() }
    val snackCat = categories.firstOrNull {
        val lower = it.name.lowercase()
        "snack" in lower || "ringan" in lower
    }
    val dapurCat = categories.firstOrNull {
        val lower = it.name.lowercase()
        "masak" in lower || "dapur" in lower
    }
    return listOf(
        SmartQuickPrompt("minuman racikan segar") {
            if (racikCat != null) vm.applyQuickCategory(racikCat.id)
            else vm.submitQuery("mojito")
        },
        SmartQuickPrompt("camilan & snack") {
            if (snackCat != null) vm.applyQuickCategory(snackCat.id)
            else vm.submitQuery("wafer")
        },
        SmartQuickPrompt("kebutuhan dapur") {
            if (dapurCat != null) vm.applyQuickCategory(dapurCat.id)
            else vm.submitQuery("minyak")
        },
        SmartQuickPrompt("produk paling hemat") {
            vm.applyCheapestFilter()
        }
    )
}

private val defaultTrendingKeywords = listOf(
    "wafer",
    "keripik",
    "mojito",
    "es sirup",
    "air mineral",
    "teh",
    "susu",
    "biskuit",
    "minyak goreng",
    "kecap",
    "deterjen",
    "kacang",
    "kopi",
    "mie"
)

private fun buildTrendingTerms(
    bestSelling: List<Product>,
    allProducts: List<Product>,
    categories: List<Category>
): List<Pair<String, Boolean>> {
    val out = mutableListOf<Pair<String, Boolean>>()
    val seen = mutableSetOf<String>()

    fun addTerm(term: String, highlighted: Boolean) {
        val clean = term.trim()
        if (clean.length < 2 || out.size >= 10) return
        val key = clean.lowercase()
        if (seen.add(key)) {
            out.add(clean to highlighted)
        }
    }

    bestSelling.take(4).forEach { p ->
        addTerm(p.name, highlighted = true)
    }

    defaultTrendingKeywords.forEach { kw ->
        if (out.size >= 10) return@forEach
        if (allProducts.any { it.name.contains(kw, ignoreCase = true) }) {
            addTerm(kw, highlighted = out.size < 4)
        }
    }

    if (out.size < 6) {
        allProducts.forEach { p ->
            if (out.size >= 10) return@forEach
            val shortName = p.name.split(" ").take(2).joinToString(" ")
            addTerm(shortName, highlighted = false)
        }
    }

    if (out.size < 4) {
        categories.forEach { c ->
            if (out.size >= 10) return@forEach
            val shortCat = c.name.split(" ").firstOrNull().orEmpty()
            addTerm(shortCat, highlighted = false)
        }
    }

    return out
}

@Composable
private fun SmartPromptPill(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(KeloRadius.Pill),
        color = KeloColors.Paper,
        border = BorderStroke(1.dp, KeloColors.Red500.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = KeloColors.Red500,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = KeloColors.Ink
            )
        }
    }
}

@Composable
private fun DiscoveryPill(
    text: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(KeloRadius.Pill),
        color = KeloColors.Paper,
        border = BorderStroke(
            1.dp,
            if (highlighted) KeloColors.Red500.copy(alpha = 0.45f) else KeloColors.Lavender
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (highlighted) KeloColors.Red600 else KeloColors.Ink70,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun DiscoveryCategoryCard(
    category: Category,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = KeloColors.Lavender50,
        border = BorderStroke(1.dp, KeloColors.Lavender.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(KeloColors.Red50),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconFor(category.name),
                    contentDescription = null,
                    tint = KeloColors.Red600,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = KeloColors.Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${category.productCount} produk",
                    style = MaterialTheme.typography.labelSmall,
                    color = KeloColors.Ink50
                )
            }
        }
    }
}

@Composable
private fun SearchDiscoverySkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(horizontal = KeloSpace.Screen, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Smart quick-search skeleton
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonBox(Modifier.fillMaxWidth(0.62f).height(20.dp), cornerRadius = 8.dp)
            SkeletonBox(Modifier.fillMaxWidth(0.92f).height(14.dp), cornerRadius = 7.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBox(Modifier.width(140.dp).height(34.dp), cornerRadius = KeloRadius.Pill)
                SkeletonBox(Modifier.width(120.dp).height(34.dp), cornerRadius = KeloRadius.Pill)
            }
        }

        // Promo banner skeleton
        SkeletonBox(Modifier.fillMaxWidth().height(96.dp), cornerRadius = 16.dp)

        // Trending pills skeleton
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonBox(Modifier.width(130.dp).height(18.dp), cornerRadius = 7.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBox(Modifier.width(86.dp).height(34.dp), cornerRadius = KeloRadius.Pill)
                SkeletonBox(Modifier.width(104.dp).height(34.dp), cornerRadius = KeloRadius.Pill)
                SkeletonBox(Modifier.width(92.dp).height(34.dp), cornerRadius = KeloRadius.Pill)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBox(Modifier.width(110.dp).height(34.dp), cornerRadius = KeloRadius.Pill)
                SkeletonBox(Modifier.width(84.dp).height(34.dp), cornerRadius = KeloRadius.Pill)
            }
        }

        // Category grid skeleton
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonBox(Modifier.width(140.dp).height(18.dp), cornerRadius = 7.dp)
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkeletonBox(Modifier.weight(1f).height(62.dp), cornerRadius = 14.dp)
                    SkeletonBox(Modifier.weight(1f).height(62.dp), cornerRadius = 14.dp)
                }
            }
        }
    }
}
