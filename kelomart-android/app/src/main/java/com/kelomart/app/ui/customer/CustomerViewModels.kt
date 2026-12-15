package com.kelomart.app.ui.customer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kelomart.app.data.Category
import com.kelomart.app.data.DeliveryMethod
import com.kelomart.app.data.Order
import com.kelomart.app.data.OrderItemRequest
import com.kelomart.app.data.OrderRequest
import com.kelomart.app.data.Product
import com.kelomart.app.data.ProductOption
import com.kelomart.app.data.Repository
import com.kelomart.app.ui.common.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------- Katalog ----------------

class CatalogViewModel(private val repo: Repository) : ViewModel() {
    private val _products = MutableStateFlow<UiState<List<Product>>>(UiState.Loading)
    val products: StateFlow<UiState<List<Product>>> = _products.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _bestSelling = MutableStateFlow<List<Product>>(emptyList())
    val bestSelling: StateFlow<List<Product>> = _bestSelling.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _categoryId = MutableStateFlow<Int?>(null)
    val categoryId: StateFlow<Int?> = _categoryId.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var searchJob: Job? = null

    init { refresh(initial = true) }

    fun refresh(initial: Boolean = false) {
        if (!initial) _isRefreshing.value = true
        viewModelScope.launch { repo.categories().onSuccess { _categories.value = it } }
        viewModelScope.launch { repo.bestSelling(6).onSuccess { _bestSelling.value = it } }
        loadProducts(showSkeleton = initial)
    }

    fun onQueryChange(q: String) {
        _query.value = q
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(320)
            loadProducts(showSkeleton = false)
        }
    }

    fun onCategory(id: Int?) {
        _categoryId.value = id
        loadProducts(showSkeleton = false)
    }

    private fun loadProducts(showSkeleton: Boolean) {
        if (showSkeleton) _products.value = UiState.Loading
        viewModelScope.launch {
            repo.products(_query.value, _categoryId.value)
                .onSuccess { _products.value = UiState.Success(it) }
                .onFailure { _products.value = UiState.Error(it.message ?: "Gagal memuat produk") }
            _isRefreshing.value = false
        }
    }

    fun find(id: Int): Product? =
        (products.value as? UiState.Success)?.data?.firstOrNull { it.id == id }
            ?: _bestSelling.value.firstOrNull { it.id == id }
}

// ---------------- Keranjang ----------------

data class CartLine(
    val key: String,
    val product: Product,
    val quantity: Int,
    val options: List<ProductOption>,
    val note: String
) {
    val unitPrice: Int get() = product.price + options.sumOf { it.extraPrice }
    val subtotal: Int get() = unitPrice * quantity
}

sealed interface CheckoutState {
    data object Idle : CheckoutState
    data object Loading : CheckoutState
    data class Success(val order: Order) : CheckoutState
    data class Error(val message: String, val isPinError: Boolean = false) : CheckoutState
}

class CartViewModel(private val repo: Repository) : ViewModel() {
    private val _lines = MutableStateFlow<List<CartLine>>(emptyList())
    val lines: StateFlow<List<CartLine>> = _lines.asStateFlow()

    private val _checkout = MutableStateFlow<CheckoutState>(CheckoutState.Idle)
    val checkout: StateFlow<CheckoutState> = _checkout.asStateFlow()

    private var lastRemoved: Pair<Int, CartLine>? = null

    val itemCount: Int get() = _lines.value.sumOf { it.quantity }
    val total: Int get() = _lines.value.sumOf { it.subtotal }

    fun quantityInCart(productId: Int): Int =
        _lines.value.filter { it.product.id == productId }.sumOf { it.quantity }

    fun add(product: Product, qty: Int, options: List<ProductOption>, note: String): String? {
        if (quantityInCart(product.id) + qty > product.stock) {
            return "Stok ${product.name} hanya ${product.stock}"
        }
        val key = product.id.toString() + "|" + options.map { it.id }.sorted().joinToString(",") + "|" + note.trim()
        _lines.update { list ->
            val existing = list.firstOrNull { it.key == key }
            if (existing != null) list.map { if (it.key == key) it.copy(quantity = it.quantity + qty) else it }
            else list + CartLine(key, product, qty, options, note.trim())
        }
        return null
    }

    fun setQuantity(key: String, qty: Int) {
        _lines.update { list -> list.map { if (it.key == key) it.copy(quantity = qty) else it } }
    }

    fun decrementProduct(productId: Int) {
        val current = _lines.value
        val simpleKey = "$productId||"
        val target = current.firstOrNull { it.key == simpleKey }
            ?: current.lastOrNull { it.product.id == productId }
            ?: return
        if (target.quantity > 1) {
            setQuantity(target.key, target.quantity - 1)
        } else {
            remove(target.key)
        }
    }

    fun remove(key: String): CartLine? {
        val current = _lines.value
        val idx = current.indexOfFirst { it.key == key }
        if (idx < 0) return null
        val removed = current[idx]
        lastRemoved = idx to removed
        _lines.value = current.filterNot { it.key == key }
        return removed
    }

    fun undoRemove() {
        val (idx, line) = lastRemoved ?: return
        lastRemoved = null
        _lines.update { list ->
            if (list.any { it.key == line.key }) list
            else {
                val m = list.toMutableList()
                m.add(idx.coerceIn(0, m.size), line)
                m
            }
        }
    }

    fun clear() {
        _lines.value = emptyList()
        _checkout.value = CheckoutState.Idle
        lastRemoved = null
    }

    fun resetCheckout() { _checkout.value = CheckoutState.Idle }
    fun clearCheckoutError() {
        if (_checkout.value is CheckoutState.Error) _checkout.value = CheckoutState.Idle
    }

    /** Masukkan ulang barang dari pesanan lama ke keranjang (ala "Pesan Lagi" GoFood). */
    fun reorder(orderId: Int, onDone: (addedCount: Int, skippedCount: Int) -> Unit) {
        viewModelScope.launch {
            val detailRes = repo.order(orderId)
            val catalogRes = repo.products(null, null)
            val order = detailRes.getOrNull()
            val catalog = catalogRes.getOrNull()
            if (order == null || catalog == null) {
                onDone(0, 1)
                return@launch
            }
            val byId = catalog.associateBy { it.id }
            var added = 0
            var skipped = 0
            (order.items ?: emptyList()).forEach { item ->
                val prod = byId[item.productId]
                if (prod == null || !prod.canOrder) {
                    skipped++
                } else {
                    val optNames = item.optionsText
                        ?.split(",")
                        ?.map { it.trim().lowercase() }
                        ?.filter { it.isNotEmpty() }
                        .orEmpty()
                    val matchedOpts = if (optNames.isEmpty()) emptyList()
                    else prod.optionList.filter { it.name.trim().lowercase() in optNames }
                    val avail = (prod.stock - quantityInCart(prod.id)).coerceAtLeast(0)
                    val qtyToAdd = item.quantity.coerceAtMost(avail)
                    if (qtyToAdd > 0) {
                        add(prod, qtyToAdd, matchedOpts, item.note ?: "")
                        added += qtyToAdd
                        if (qtyToAdd < item.quantity) skipped++
                    } else {
                        skipped++
                    }
                }
            }
            onDone(added, skipped)
        }
    }

    fun placeOrder(
        note: String,
        method: String,
        paymentMethod: String,
        address: String,
        phone: String,
        pin: String
    ) {
        val current = _lines.value
        if (current.isEmpty()) return
        _checkout.value = CheckoutState.Loading
        viewModelScope.launch {
            val req = OrderRequest(
                items = current.map {
                    OrderItemRequest(it.product.id, it.quantity, it.options.map { o -> o.id }, it.note.ifEmpty { null })
                },
                note = note.trim().ifEmpty { null },
                deliveryMethod = method,
                deliveryAddress = if (method == DeliveryMethod.KURIR) address.trim() else null,
                deliveryPhone = if (method == DeliveryMethod.KURIR) phone.trim() else null,
                paymentMethod = paymentMethod,
                pin = pin
            )
            repo.createOrder(req)
                .onSuccess {
                    _lines.value = emptyList()
                    _checkout.value = CheckoutState.Success(it)
                }
                .onFailure { e ->
                    val api = e as? com.kelomart.app.data.ApiException
                    val isPin = api?.fieldErrors?.containsKey("pin") == true || api?.statusCode in setOf(423, 428)
                    _checkout.value = CheckoutState.Error(e.message ?: "Gagal membuat pesanan", isPin)
                }
        }
    }
}

// ---------------- Pesanan (dipakai customer dan admin) ----------------

class OrdersViewModel(private val repo: Repository) : ViewModel() {
    private val _orders = MutableStateFlow<UiState<List<Order>>>(UiState.Loading)
    val orders: StateFlow<UiState<List<Order>>> = _orders.asStateFlow()

    private val _detail = MutableStateFlow<UiState<Order>>(UiState.Loading)
    val detail: StateFlow<UiState<Order>> = _detail.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var statusFilter: String? = null

    fun load(status: String? = statusFilter, refresh: Boolean = false) {
        statusFilter = status
        if (refresh) _isRefreshing.value = true else _orders.value = UiState.Loading
        viewModelScope.launch {
            repo.orders(status)
                .onSuccess { _orders.value = UiState.Success(it) }
                .onFailure { _orders.value = UiState.Error(it.message ?: "Gagal memuat pesanan") }
            _isRefreshing.value = false
        }
    }

    fun loadDetail(id: Int) {
        _detail.value = UiState.Loading
        _actionError.value = null
        _pinError.value = null
        viewModelScope.launch {
            repo.order(id)
                .onSuccess { _detail.value = UiState.Success(it) }
                .onFailure { _detail.value = UiState.Error(it.message ?: "Gagal memuat pesanan") }
        }
    }

    fun clearPinError() { _pinError.value = null }

    fun changeStatus(id: Int, status: String, pin: String? = null, onSuccess: () -> Unit = {}) {
        _busy.value = true
        _actionError.value = null
        _pinError.value = null
        viewModelScope.launch {
            repo.updateOrderStatus(id, status, pin)
                .onSuccess {
                    _detail.value = UiState.Success(it)
                    load(statusFilter, refresh = true)
                    onSuccess()
                }
                .onFailure { e ->
                    if (pin != null) _pinError.value = e.message
                    else _actionError.value = e.message
                }
            _busy.value = false
        }
    }

    fun syncPayment(id: Int, onResult: (Order) -> Unit = {}) {
        _busy.value = true
        _actionError.value = null
        viewModelScope.launch {
            repo.syncPayment(id)
                .onSuccess {
                    _detail.value = UiState.Success(it)
                    load(statusFilter, refresh = true)
                    onResult(it)
                }
                .onFailure { _actionError.value = it.message }
            _busy.value = false
        }
    }

    fun simulatePayment(id: Int, success: Boolean, channel: String, onResult: (Order) -> Unit = {}) {
        _busy.value = true
        _actionError.value = null
        viewModelScope.launch {
            repo.simulatePayment(id, if (success) "success" else "failed", channel)
                .onSuccess {
                    _detail.value = UiState.Success(it)
                    load(statusFilter, refresh = true)
                    onResult(it)
                }
                .onFailure { _actionError.value = it.message }
            _busy.value = false
        }
    }
}
