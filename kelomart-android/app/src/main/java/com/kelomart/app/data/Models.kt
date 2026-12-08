package com.kelomart.app.data

import com.google.gson.annotations.SerializedName

/** Bentuk respons seragam dari server: {success, message, data}. */
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?
)

data class User(val id: Int, val name: String, val email: String, val role: String) {
    val isAdmin get() = role == "admin"
}

data class AuthData(val token: String, val user: User)

data class Category(
    val id: Int,
    val name: String,
    @SerializedName("product_count") val productCount: Int = 0
)

data class ProductOption(
    val id: Int,
    val type: String, // "rasa" | "ukuran"
    val name: String,
    @SerializedName("extra_price") val extraPrice: Int
)

data class Product(
    val id: Int,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("category_name") val categoryName: String?,
    val name: String,
    val description: String?,
    val price: Int,
    val stock: Int,
    @SerializedName("stock_min") val stockMin: Int,
    @SerializedName("is_available") val isAvailable: Boolean,
    @SerializedName("is_low_stock") val isLowStock: Boolean,
    @SerializedName("image_url") val imageUrl: String?,
    val options: List<ProductOption>? = null
) {
    val optionList: List<ProductOption> get() = options ?: emptyList()
    val canOrder: Boolean get() = isAvailable && stock > 0
}

data class OrderItem(
    @SerializedName("product_id") val productId: Int,
    @SerializedName("product_name") val productName: String,
    @SerializedName("options_text") val optionsText: String?,
    val note: String?,
    val quantity: Int,
    @SerializedName("unit_price") val unitPrice: Int,
    val subtotal: Int
)

data class Order(
    val id: Int,
    @SerializedName("order_code") val orderCode: String,
    @SerializedName("customer_name") val customerName: String,
    @SerializedName("total_price") val totalPrice: Int,
    val status: String,
    val note: String?,
    @SerializedName("delivery_method") val deliveryMethod: String? = null,
    @SerializedName("delivery_address") val deliveryAddress: String? = null,
    @SerializedName("delivery_phone") val deliveryPhone: String? = null,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("item_count") val itemCount: Int,
    val items: List<OrderItem>? = null
) {
    val isGoSend: Boolean get() = deliveryMethod == DeliveryMethod.GOSEND
}

data class BestSeller(
    @SerializedName("product_id") val productId: Int,
    @SerializedName("product_name") val productName: String,
    val sold: Int,
    val revenue: Int
)

data class Dashboard(
    @SerializedName("today_revenue") val todayRevenue: Int,
    @SerializedName("today_transactions") val todayTransactions: Int,
    @SerializedName("pending_orders") val pendingOrders: Int,
    @SerializedName("low_stock_count") val lowStockCount: Int,
    @SerializedName("total_products") val totalProducts: Int,
    @SerializedName("best_selling") val bestSelling: List<BestSeller>
)

data class DayRow(val date: String, val transactions: Int, val revenue: Int)

data class SalesReport(
    val from: String,
    val to: String,
    @SerializedName("total_revenue") val totalRevenue: Int,
    @SerializedName("total_transactions") val totalTransactions: Int,
    val days: List<DayRow>,
    @SerializedName("best_selling") val bestSelling: List<BestSeller>
)

// ---------- Request body ----------

data class LoginRequest(val email: String, val password: String)
data class RegisterRequest(val name: String, val email: String, val password: String)
data class NameRequest(val name: String)
data class StatusRequest(val status: String)

data class OptionRequest(
    val type: String,
    val name: String,
    @SerializedName("extra_price") val extraPrice: Int
)

/** Semua field nullable agar bisa dipakai untuk create maupun update parsial (Gson membuang null). */
data class ProductRequest(
    val name: String? = null,
    @SerializedName("category_id") val categoryId: Int? = null,
    val description: String? = null,
    val price: Int? = null,
    val stock: Int? = null,
    @SerializedName("stock_min") val stockMin: Int? = null,
    @SerializedName("is_available") val isAvailable: Boolean? = null,
    val options: List<OptionRequest>? = null
)

data class OrderItemRequest(
    @SerializedName("product_id") val productId: Int,
    val quantity: Int,
    @SerializedName("option_ids") val optionIds: List<Int>,
    val note: String?
)

data class OrderRequest(
    val items: List<OrderItemRequest>,
    val note: String?,
    @SerializedName("delivery_method") val deliveryMethod: String = DeliveryMethod.TOKO,
    @SerializedName("delivery_address") val deliveryAddress: String? = null,
    @SerializedName("delivery_phone") val deliveryPhone: String? = null
)

/** Cara pesanan sampai ke pelanggan. */
object DeliveryMethod {
    const val TOKO = "ambil_di_toko"
    const val GOSEND = "gosend"

    fun label(m: String?) = if (m == GOSEND) "GoSend" else "Ambil di toko"
}

object OrderStatus {
    const val MENUNGGU = "menunggu"
    const val DIPROSES = "diproses"
    const val SIAP = "siap_diambil"
    const val SELESAI = "selesai"
    const val BATAL = "dibatalkan"

    val all = listOf(MENUNGGU, DIPROSES, SIAP, SELESAI, BATAL)

    fun label(s: String, method: String? = null) = when (s) {
        MENUNGGU -> "Menunggu Konfirmasi"
        DIPROSES -> "Diproses"
        SIAP -> if (method == DeliveryMethod.GOSEND) "Siap Dikirim" else "Siap Diambil"
        SELESAI -> "Selesai"
        BATAL -> "Dibatalkan"
        else -> s
    }

    /** Langkah berikutnya yang boleh dilakukan admin (sesuai alur di server). */
    fun next(s: String): String? = when (s) {
        MENUNGGU -> DIPROSES
        DIPROSES -> SIAP
        SIAP -> SELESAI
        else -> null
    }

    fun nextLabel(s: String, method: String? = null): String {
        val gosend = method == DeliveryMethod.GOSEND
        return when (s) {
            MENUNGGU -> "Terima dan Proses"
            DIPROSES -> if (gosend) "Siap Dikirim (pesan GoSend)" else "Tandai Siap Diambil"
            SIAP -> if (gosend) "Tandai Terkirim" else "Tandai Selesai"
            else -> ""
        }
    }

    fun canCancel(s: String) = s == MENUNGGU || s == DIPROSES || s == SIAP
}
