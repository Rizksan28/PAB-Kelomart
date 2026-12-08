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

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _categoryId = MutableStateFlow<Int?>(null)
    val categoryId: StateFlow<Int?> = _categoryId.asStateFlow()

    private var searchJob: Job? = null

    init { refresh() }

    fun refresh() {
        viewModelScope.launch { repo.categories().onSuccess { _categories.value = it } }
        loadProducts()
    }

    fun onQueryChange(q: String) {
        _query.value = q
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350) // tunggu pengguna selesai mengetik
            loadProducts()
        }
    }

    fun onCategory(id: Int?) {
        _categoryId.value = id
        loadProducts()
    }

    private fun loadProducts() {
        _products.value = UiState.Loading
        viewModelScope.launch {
            repo.products(_query.value, _categoryId.value)
                .onSuccess { _products.value = UiState.Success(it) }
                .onFailure { _products.value = UiState.Error(it.message ?: "Gagal memuat produk") }
        }
    }

    fun find(id: Int): Product? = (products.value as? UiState.Success)?.data?.firstOrNull { it.id == id }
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
    data class Error(val message: String) : CheckoutState
}

class CartViewModel(private val repo: Repository) : ViewModel() {
    private val _lines = MutableStateFlow<List<CartLine>>(emptyList())
    val lines: StateFlow<List<CartLine>> = _lines.asStateFlow()

    private val _checkout = MutableStateFlow<CheckoutState>(CheckoutState.Idle)
    val checkout: StateFlow<CheckoutState> = _checkout.asStateFlow()

    val itemCount: Int get() = _lines.value.sumOf { it.quantity }
    val total: Int get() = _lines.value.sumOf { it.subtotal }

    /** Jumlah produk ini yang sudah ada di keranjang (semua varian). */
    fun quantityInCart(productId: Int): Int = _lines.value.filter { it.product.id == productId }.sumOf { it.quantity }

    /** @return pesan error bila stok tidak mencukupi, null bila berhasil. */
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

    fun remove(key: String) { _lines.update { list -> list.filterNot { it.key == key } } }

    fun clear() {
        _lines.value = emptyList()
        _checkout.value = CheckoutState.Idle
    }

    fun resetCheckout() { _checkout.value = CheckoutState.Idle }

    fun placeOrder(note: String, method: String, address: String, phone: String) {
        val current = _lines.value
        if (current.isEmpty()) return
        _checkout.value = CheckoutState.Loading
        viewModelScope.launch {
            val req = OrderRequest(
                items = current.map { OrderItemRequest(it.product.id, it.quantity, it.options.map { o -> o.id }, it.note.ifEmpty { null }) },
                note = note.trim().ifEmpty { null },
                deliveryMethod = method,
                deliveryAddress = if (method == DeliveryMethod.GOSEND) address.trim() else null,
                deliveryPhone = if (method == DeliveryMethod.GOSEND) phone.trim() else null
            )
            repo.createOrder(req)
                .onSuccess {
                    _lines.value = emptyList()
                    _checkout.value = CheckoutState.Success(it)
                }
                .onFailure { _checkout.value = CheckoutState.Error(it.message ?: "Gagal membuat pesanan") }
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

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private var statusFilter: String? = null

    fun load(status: String? = statusFilter) {
        statusFilter = status
        _orders.value = UiState.Loading
        viewModelScope.launch {
            repo.orders(status)
                .onSuccess { _orders.value = UiState.Success(it) }
                .onFailure { _orders.value = UiState.Error(it.message ?: "Gagal memuat pesanan") }
        }
    }

    fun loadDetail(id: Int) {
        _detail.value = UiState.Loading
        _actionError.value = null
        viewModelScope.launch {
            repo.order(id)
                .onSuccess { _detail.value = UiState.Success(it) }
                .onFailure { _detail.value = UiState.Error(it.message ?: "Gagal memuat pesanan") }
        }
    }

    fun changeStatus(id: Int, status: String) {
        _busy.value = true
        _actionError.value = null
        viewModelScope.launch {
            repo.updateOrderStatus(id, status)
                .onSuccess { _detail.value = UiState.Success(it) }
                .onFailure { _actionError.value = it.message }
            _busy.value = false
        }
    }
}
