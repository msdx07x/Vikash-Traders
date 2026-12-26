package com.example.data

import java.net.URLEncoder

object ShopConfig {
    const val WORKER_BASE_URL = "https://lively-violet-4277.guptagudiya080.workers.dev"
    const val TELEGRAM_CHAT_ID = "-1005962222415"

    fun imageUrl(fileId: String?): String? {
        val clean = fileId?.trim().orEmpty()
        if (clean.isEmpty()) return null
        if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
        return "$WORKER_BASE_URL/image?id=${URLEncoder.encode(clean, "UTF-8")}"
    }
}

data class ShopSetup(
    val shopName: String = "Apni Dukan",
    val ownerName: String = "",
    val mobile: String = "",
    val address: String = "Your trusted neighborhood store",
    val logoId: String = "",
    val bannerId: String = ""
)

data class Product(
    val id: String,
    val name: String,
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "",
    val keywords: String = "",
    val images: List<String> = emptyList(),
    val outOfStock: Boolean = false,
    val createdAt: Long = 0L
) {
    val primaryImageId: String?
        get() = images.firstOrNull { it.isNotBlank() }

    fun matchesSearch(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return name.lowercase().contains(q) ||
            description.lowercase().contains(q) ||
            keywords.lowercase().contains(q) ||
            category.lowercase().contains(q)
    }
}

data class ProductQuestion(
    val id: String,
    val productId: String,
    val productName: String = "",
    val customerName: String = "Customer",
    val question: String,
    val reply: String = "",
    val timestamp: String = ""
)

data class ShopNotice(
    val id: String,
    val title: String = "",
    val message: String = "",
    val timestamp: String = ""
) {
    val hasContent: Boolean
        get() = title.isNotBlank() || message.isNotBlank()
}

data class CustomerUser(
    val name: String,
    val phone: String
)

data class CartItem(
    val productId: String,
    val name: String,
    val price: Double,
    val imageId: String = "",
    val quantity: Int = 1
) {
    val subtotal: Double
        get() = price * quantity
}

data class ShoppingListItem(
    val id: String,
    val name: String,
    val price: Double = 0.0,
    val quantity: Int = 1,
    val isCustom: Boolean = false
) {
    val subtotal: Double
        get() = price * quantity
}

data class DeliveryInfo(
    val name: String = "",
    val mobile: String = "",
    val address: String = ""
)

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val message: String) : ApiResult<Nothing>
}

enum class MainTab {
    HOME, LIST, CART, SETTINGS
}

enum class AdminTab(val label: String) {
    ADD_PRODUCT("Add Product"),
    MANAGE_STOCK("Manage Stock"),
    SHOP_SETUP("Shop Setup"),
    CATEGORIES("Categories"),
    NOTICE_BOARD("Notices"),
    QA_REPLIES("Q&A Replies")
}
