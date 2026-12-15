package com.kelomart.app.data

import com.google.gson.annotations.SerializedName

/** Bentuk respons seragam dari server: {success, message, data}. */
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?
)

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
    val phone: String? = null,
    val address: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    @SerializedName("has_pin") val hasPin: Boolean = false,
    @SerializedName("has_password") val hasPassword: Boolean = true,
    @SerializedName("profile_complete") val profileComplete: Boolean = false
) {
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
    @SerializedName("payment_method") val paymentMethod: String = PaymentMethod.TUNAI,
    @SerializedName("payment_status") val paymentStatus: String = PaymentStatus.BELUM_BAYAR,
    @SerializedName("payment_type") val paymentType: String? = null,
    @SerializedName("payment_id") val paymentId: String? = null,
    @SerializedName("payment_url") val paymentUrl: String? = null,
    @SerializedName("paid_at") val paidAt: String? = null,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("item_count") val itemCount: Int,
    val items: List<OrderItem>? = null
) {
    val isCourier: Boolean get() = deliveryMethod == DeliveryMethod.KURIR || deliveryMethod == "gosend"
}

data class AppNotification(
    val id: Int,
    val type: String,
    val title: String,
    val body: String,
    @SerializedName("order_id") val orderId: Int?,
    @SerializedName("is_read") val isRead: Boolean,
    @SerializedName("created_at") val createdAt: String
)

data class NotificationsResponse(
    val items: List<AppNotification>,
    @SerializedName("unread_count") val unreadCount: Int
)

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
data class GoogleLoginRequest(@SerializedName("id_token") val idToken: String)
data class ProfileRequest(val name: String, val phone: String, val address: String?)
data class PinUpdateRequest(val pin: String, @SerializedName("current_pin") val currentPin: String? = null)
data class PinResetRequest(
    @SerializedName("new_pin") val newPin: String,
    val password: String? = null,
    @SerializedName("id_token") val idToken: String? = null
)
data class NameRequest(val name: String)
data class StatusRequest(val status: String, val pin: String? = null)
data class PaySimulateRequest(
    val result: String,
    @SerializedName("payment_channel") val paymentChannel: String? = null
)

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
    @SerializedName("delivery_phone") val deliveryPhone: String? = null,
    @SerializedName("payment_method") val paymentMethod: String = PaymentMethod.TUNAI,
    val pin: String
)

/** Cara pesanan sampai ke pelanggan. */
object DeliveryMethod {
    const val TOKO = "ambil_di_toko"
    const val KURIR = "kurir"

    fun label(m: String?) = if (m == KURIR || m == "gosend") "Kurir" else "Ambil di toko"
}

object PaymentMethod {
    const val TUNAI = "tunai"
    const val XENDIT = "xendit"

    fun label(m: String?) = if (m == XENDIT || m == "midtrans") "Xendit Online" else "Tunai / Bayar di Tempat"
}

object PaymentStatus {
    const val BELUM_BAYAR = "belum_bayar"
    const val MENUNGGU = "menunggu_pembayaran"
    const val LUNAS = "lunas"
    const val GAGAL = "gagal"

    fun label(s: String?, method: String? = null) = when (s) {
        LUNAS -> "Lunas"
        MENUNGGU -> "Menunggu Pembayaran"
        GAGAL -> "Pembayaran Gagal"
        else -> if (method == PaymentMethod.XENDIT || method == "midtrans") "Belum Dibayar" else "Bayar di Tempat"
    }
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
        SIAP -> if (method == DeliveryMethod.KURIR || method == "gosend") "Siap Dikirim" else "Siap Diambil"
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
        val courier = method == DeliveryMethod.KURIR || method == "gosend"
        return when (s) {
            MENUNGGU -> "Terima & Proses"
            DIPROSES -> if (courier) "Siap Dikirim (Kurir)" else "Tandai Siap Diambil"
            SIAP -> if (courier) "Tandai Terkirim" else "Tandai Selesai"
            else -> ""
        }
    }

    fun canCancel(s: String) = s == MENUNGGU || s == DIPROSES || s == SIAP
}
