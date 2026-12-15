package com.kelomart.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kelomart.app.data.ApiException
import com.kelomart.app.data.Category
import com.kelomart.app.data.Dashboard
import com.kelomart.app.data.DayRow
import com.kelomart.app.data.OptionRequest
import com.kelomart.app.data.Product
import com.kelomart.app.data.ProductRequest
import com.kelomart.app.data.Repository
import com.kelomart.app.data.SalesReport
import com.kelomart.app.ui.common.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ---------------- Dashboard ----------------

data class DashboardData(
    val summary: Dashboard,
    val lowStock: List<Product>,
    val weeklyDays: List<DayRow>
)

class DashboardViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<DashboardData>>(UiState.Loading)
    val state: StateFlow<UiState<DashboardData>> = _state.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init { load() }

    fun load(refresh: Boolean = false) {
        if (refresh) _isRefreshing.value = true
        else if (_state.value !is UiState.Success) _state.value = UiState.Loading

        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val to = fmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -6)
        val from = fmt.format(cal.time)

        viewModelScope.launch {
            val summary = repo.dashboard()
            val low = repo.lowStock()
            val weekly = repo.sales(from, to)
            val err = summary.exceptionOrNull() ?: low.exceptionOrNull()
            _state.value = if (err != null) {
                UiState.Error(err.message ?: "Gagal memuat dashboard")
            } else {
                UiState.Success(
                    DashboardData(
                        summary = summary.getOrThrow(),
                        lowStock = low.getOrThrow(),
                        weeklyDays = weekly.getOrNull()?.days ?: emptyList()
                    )
                )
            }
            _isRefreshing.value = false
        }
    }
}

// ---------------- Kelola Produk ----------------

class AdminProductsViewModel(private val repo: Repository) : ViewModel() {
    private val _products = MutableStateFlow<UiState<List<Product>>>(UiState.Loading)
    val products: StateFlow<UiState<List<Product>>> = _products.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var searchJob: Job? = null

    init { load() }

    fun consumeMessage() { _message.value = null }

    fun onQueryChange(q: String) {
        _query.value = q
        searchJob?.cancel()
        searchJob = viewModelScope.launch { delay(320); load(showLoading = false) }
    }

    fun load(showLoading: Boolean = true, refresh: Boolean = false) {
        if (refresh) _isRefreshing.value = true
        else if (showLoading) _products.value = UiState.Loading

        viewModelScope.launch {
            repo.products(_query.value, null)
                .onSuccess { _products.value = UiState.Success(it) }
                .onFailure { _products.value = UiState.Error(it.message ?: "Gagal memuat produk") }
            _isRefreshing.value = false
        }
    }

    fun toggleAvailability(p: Product) {
        viewModelScope.launch {
            repo.updateProduct(p.id, ProductRequest(isAvailable = !p.isAvailable))
                .onSuccess { updated ->
                    (_products.value as? UiState.Success)?.let { s ->
                        _products.value = UiState.Success(s.data.map { if (it.id == updated.id) updated else it })
                    }
                }
                .onFailure { _message.value = it.message }
        }
    }

    fun delete(p: Product) {
        viewModelScope.launch {
            repo.deleteProduct(p.id)
                .onSuccess { _message.value = "${p.name} dihapus"; load(showLoading = false) }
                .onFailure { _message.value = it.message }
        }
    }
}

// ---------------- Form Produk ----------------

data class OptionDraft(val type: String, val name: String, val extraPrice: String)

sealed interface SaveState {
    data object Idle : SaveState
    data object Saving : SaveState
    data object Saved : SaveState
    data class Error(val message: String, val fields: Map<String, String> = emptyMap()) : SaveState
}

class ProductFormViewModel(private val repo: Repository, private val productId: Int?) : ViewModel() {
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _existing = MutableStateFlow<UiState<Product?>>(if (productId == null) UiState.Success(null) else UiState.Loading)
    val existing: StateFlow<UiState<Product?>> = _existing.asStateFlow()

    private val _save = MutableStateFlow<SaveState>(SaveState.Idle)
    val save: StateFlow<SaveState> = _save.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch { repo.categories().onSuccess { _categories.value = it } }
        if (productId != null) {
            _existing.value = UiState.Loading
            viewModelScope.launch {
                repo.product(productId)
                    .onSuccess { _existing.value = UiState.Success(it) }
                    .onFailure { _existing.value = UiState.Error(it.message ?: "Gagal memuat produk") }
            }
        }
    }

    fun submit(
        name: String, categoryId: Int?, price: String, stock: String, stockMin: String,
        description: String, available: Boolean, options: List<OptionDraft>,
        imageBytes: ByteArray?, imageMime: String?
    ) {
        val errors = mutableMapOf<String, String>()
        if (name.isBlank()) errors["name"] = "Nama produk wajib diisi"
        if (categoryId == null) errors["category_id"] = "Pilih kategori"
        val p = price.toIntOrNull()
        if (p == null || p < 0) errors["price"] = "Harga harus berupa angka"
        val s = stock.toIntOrNull()
        if (s == null || s < 0) errors["stock"] = "Stok harus berupa angka"
        val m = stockMin.toIntOrNull()
        if (m == null || m < 0) errors["stock_min"] = "Stok minimum harus berupa angka"
        val cleanOptions = options.filter { it.name.isNotBlank() }
        if (cleanOptions.any { it.extraPrice.isNotBlank() && it.extraPrice.toIntOrNull() == null }) errors["options"] = "Harga tambahan opsi harus berupa angka"
        if (errors.isNotEmpty()) { _save.value = SaveState.Error("Periksa kembali isian Anda", errors); return }

        _save.value = SaveState.Saving
        viewModelScope.launch {
            val req = ProductRequest(
                name = name.trim(), categoryId = categoryId, description = description.trim(),
                price = p, stock = s, stockMin = m, isAvailable = available,
                options = cleanOptions.map { OptionRequest(it.type, it.name.trim(), it.extraPrice.toIntOrNull() ?: 0) }
            )
            val result = if (productId == null) repo.addProduct(req) else repo.updateProduct(productId, req)
            result.onSuccess { saved ->
                if (imageBytes != null && imageMime != null) {
                    repo.uploadImage(saved.id, imageBytes, imageMime).onFailure {
                        _save.value = SaveState.Error("Produk tersimpan, tetapi gambar gagal diunggah: ${it.message}")
                        return@launch
                    }
                }
                _save.value = SaveState.Saved
            }.onFailure {
                _save.value = SaveState.Error(it.message ?: "Gagal menyimpan", (it as? ApiException)?.fieldErrors ?: emptyMap())
            }
        }
    }
}

// ---------------- Kategori ----------------

class CategoriesViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<Category>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Category>>> = _state.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init { load() }

    fun consumeMessage() { _message.value = null }

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            repo.categories()
                .onSuccess { _state.value = UiState.Success(it) }
                .onFailure { _state.value = UiState.Error(it.message ?: "Gagal memuat kategori") }
        }
    }

    private fun act(call: suspend () -> Result<*>) {
        viewModelScope.launch {
            call().onSuccess { reload() }.onFailure { _message.value = it.message }
        }
    }

    private suspend fun reload() {
        repo.categories().onSuccess { _state.value = UiState.Success(it) }
    }

    fun add(name: String) = act { repo.addCategory(name) }
    fun rename(id: Int, name: String) = act { repo.renameCategory(id, name) }
    fun delete(id: Int) = act { repo.deleteCategory(id) }
}

// ---------------- Laporan ----------------

enum class ReportRange(val label: String, val days: Int) {
    TODAY("Hari ini", 0), WEEK("7 hari", 6), MONTH("30 hari", 29)
}

class ReportsViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<SalesReport>>(UiState.Loading)
    val state: StateFlow<UiState<SalesReport>> = _state.asStateFlow()

    private val _range = MutableStateFlow(ReportRange.WEEK)
    val range: StateFlow<ReportRange> = _range.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init { load(ReportRange.WEEK) }

    fun load(range: ReportRange = _range.value, refresh: Boolean = false) {
        _range.value = range
        if (refresh) _isRefreshing.value = true else _state.value = UiState.Loading
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val to = fmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -range.days)
        val from = fmt.format(cal.time)
        viewModelScope.launch {
            repo.sales(from, to)
                .onSuccess { _state.value = UiState.Success(it) }
                .onFailure { _state.value = UiState.Error(it.message ?: "Gagal memuat laporan") }
            _isRefreshing.value = false
        }
    }
}
