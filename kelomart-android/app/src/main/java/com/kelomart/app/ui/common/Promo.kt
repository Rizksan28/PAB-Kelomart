package com.kelomart.app.ui.common

import com.kelomart.app.data.Product

data class PromoInfo(
    val percent: Int,
    val label: String,
    val originalPrice: Int
)

object PromoCatalog {
    private val percents = listOf(10, 15, 20, 25, 30)
    private val labels = listOf(
        "Flash Sale",
        "Promo Hemat",
        "Diskon Spesial",
        "Harga Gila",
        "Promo Kelomart"
    )

    fun promoFor(p: Product): PromoInfo? {
        if (!p.canOrder || p.imageUrl.isNullOrBlank() || p.id % 3 != 0) return null
        val percent = percents[p.id % percents.size]
        val label = labels[p.id % labels.size]
        val rawOriginal = p.price * 100 / (100 - percent)
        val originalPrice = ((rawOriginal + 499) / 500) * 500
        return PromoInfo(
            percent = percent,
            label = label,
            originalPrice = originalPrice
        )
    }

    fun promoProducts(products: List<Product>): List<Product> =
        products.filter { promoFor(it) != null }.take(4)
}
