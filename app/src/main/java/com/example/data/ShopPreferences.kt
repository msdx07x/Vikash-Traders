package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.shopDataStore: DataStore<Preferences> by preferencesDataStore(name = "apni_dukan_prefs")

class ShopPreferences(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LANGUAGE_SELECTED = booleanPreferencesKey("language_selected")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val LAST_NOTICE_ID = stringPreferencesKey("last_notice_id")
        val LAST_PRODUCT_IDS = stringPreferencesKey("last_product_ids")
        val CUSTOMER_NAME = stringPreferencesKey("customer_name")
        val CUSTOMER_PHONE = stringPreferencesKey("customer_phone")
        val DELIVERY_NAME = stringPreferencesKey("delivery_name")
        val DELIVERY_MOBILE = stringPreferencesKey("delivery_mobile")
        val DELIVERY_ADDRESS = stringPreferencesKey("delivery_address")
        val CART_JSON = stringPreferencesKey("cart_json")
        val LIST_JSON = stringPreferencesKey("list_json")
    }

    val darkModeFlow: Flow<Boolean> = context.shopDataStore.data.map { it[Keys.DARK_MODE] ?: false }
    val notificationsEnabledFlow: Flow<Boolean> = context.shopDataStore.data.map { it[Keys.NOTIFICATIONS_ENABLED] ?: true }
    val appLanguageCodeFlow: Flow<String> = context.shopDataStore.data.map { it[Keys.APP_LANGUAGE] ?: "en" }
    val languageSelectedFlow: Flow<Boolean> = context.shopDataStore.data.map { it[Keys.LANGUAGE_SELECTED] ?: false }
    val lastNoticeIdFlow: Flow<String> = context.shopDataStore.data.map { it[Keys.LAST_NOTICE_ID] ?: "" }
    val lastProductIdsFlow: Flow<Set<String>?> = context.shopDataStore.data.map { prefs ->
        val raw = prefs[Keys.LAST_PRODUCT_IDS] ?: return@map null
        raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    val customerFlow: Flow<CustomerUser?> = context.shopDataStore.data.map { prefs ->
        val phone = prefs[Keys.CUSTOMER_PHONE].orEmpty()
        val name = prefs[Keys.CUSTOMER_NAME].orEmpty()
        if (phone.isNotBlank()) CustomerUser(name = name.ifBlank { "Customer" }, phone = phone) else null
    }

    val deliveryInfoFlow: Flow<DeliveryInfo> = context.shopDataStore.data.map { prefs ->
        DeliveryInfo(
            name = prefs[Keys.DELIVERY_NAME].orEmpty(),
            mobile = prefs[Keys.DELIVERY_MOBILE].orEmpty(),
            address = prefs[Keys.DELIVERY_ADDRESS].orEmpty()
        )
    }

    val cartFlow: Flow<List<CartItem>> = context.shopDataStore.data.map { prefs ->
        decodeCart(prefs[Keys.CART_JSON].orEmpty())
    }

    val shoppingListFlow: Flow<List<ShoppingListItem>> = context.shopDataStore.data.map { prefs ->
        decodeList(prefs[Keys.LIST_JSON].orEmpty())
    }

    suspend fun getOrCreateDeviceId(): String {
        val prefs = context.shopDataStore.data.first()
        val existing = prefs[Keys.DEVICE_ID]
        if (!existing.isNullOrBlank()) return existing
        val generated = "android_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        context.shopDataStore.edit { it[Keys.DEVICE_ID] = generated }
        return generated
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.shopDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.shopDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setLanguage(code: String) {
        context.shopDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = code
            prefs[Keys.LANGUAGE_SELECTED] = true
        }
    }

    suspend fun setLastNoticeId(id: String) {
        context.shopDataStore.edit { it[Keys.LAST_NOTICE_ID] = id }
    }

    suspend fun setLastProductIds(ids: Set<String>) {
        context.shopDataStore.edit { it[Keys.LAST_PRODUCT_IDS] = ids.joinToString(",") }
    }

    suspend fun saveCustomer(user: CustomerUser?) {
        context.shopDataStore.edit { prefs ->
            if (user == null) {
                prefs.remove(Keys.CUSTOMER_NAME)
                prefs.remove(Keys.CUSTOMER_PHONE)
            } else {
                prefs[Keys.CUSTOMER_NAME] = user.name
                prefs[Keys.CUSTOMER_PHONE] = user.phone
                if (prefs[Keys.DELIVERY_NAME].isNullOrBlank()) prefs[Keys.DELIVERY_NAME] = user.name
                if (prefs[Keys.DELIVERY_MOBILE].isNullOrBlank()) prefs[Keys.DELIVERY_MOBILE] = user.phone
            }
        }
    }

    suspend fun saveDeliveryInfo(info: DeliveryInfo) {
        context.shopDataStore.edit { prefs ->
            prefs[Keys.DELIVERY_NAME] = info.name
            prefs[Keys.DELIVERY_MOBILE] = info.mobile
            prefs[Keys.DELIVERY_ADDRESS] = info.address
        }
    }

    suspend fun saveCart(items: List<CartItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("productId", item.productId)
                    put("name", item.name)
                    put("price", item.price)
                    put("imageId", item.imageId)
                    put("quantity", item.quantity)
                }
            )
        }
        context.shopDataStore.edit { it[Keys.CART_JSON] = arr.toString() }
    }

    suspend fun saveShoppingList(items: List<ShoppingListItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("price", item.price)
                    put("quantity", item.quantity)
                    put("isCustom", item.isCustom)
                }
            )
        }
        context.shopDataStore.edit { it[Keys.LIST_JSON] = arr.toString() }
    }

    private fun decodeCart(raw: String): List<CartItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val seen = mutableSetOf<String>()
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val productId = obj.optString("productId", "").trim()
                if (productId.isEmpty() || !seen.add(productId)) return@mapNotNull null
                val rawPrice = obj.optDouble("price", 0.0)
                val safePrice = if (rawPrice.isFinite() && rawPrice >= 0.0) rawPrice else 0.0
                CartItem(
                    productId = productId,
                    name = obj.optString("name", "").trim(),
                    price = safePrice,
                    imageId = obj.optString("imageId", "").trim(),
                    quantity = obj.optInt("quantity", 1).coerceAtLeast(1)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun decodeList(raw: String): List<ShoppingListItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val seen = mutableSetOf<String>()
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id", "").trim().ifEmpty { "item_${UUID.randomUUID()}" }
                if (!seen.add(id)) return@mapNotNull null
                val rawPrice = obj.optDouble("price", 0.0)
                val safePrice = if (rawPrice.isFinite() && rawPrice >= 0.0) rawPrice else 0.0
                ShoppingListItem(
                    id = id,
                    name = obj.optString("name", "").trim(),
                    price = safePrice,
                    quantity = obj.optInt("quantity", 1).coerceAtLeast(1),
                    isCustom = obj.optBoolean("isCustom", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
