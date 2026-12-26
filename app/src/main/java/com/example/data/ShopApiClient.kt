package com.example.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

class ShopApiClient(
    private val baseUrl: String = ShopConfig.WORKER_BASE_URL
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private suspend fun executeGet(path: String): ApiResult<String> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$baseUrl$path")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext ApiResult.Error(
                        formatHttpError(response.code, body)
                    )
                }
                ApiResult.Success(body)
            }
        } catch (e: IOException) {
            ApiResult.Error("Network unavailable. Check your internet connection and retry.")
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Unexpected error while loading data.")
        }
    }

    private suspend fun executePostJson(path: String, payload: JSONObject): ApiResult<String> =
        withContext(Dispatchers.IO) {
            try {
                val requestBody = payload.toString().toRequestBody(jsonMediaType)
                val request = Request.Builder()
                    .url("$baseUrl$path")
                    .addHeader("Content-Type", "application/json")
                    .post(requestBody)
                    .build()
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext ApiResult.Error(
                            formatHttpError(response.code, body)
                        )
                    }
                    ApiResult.Success(body)
                }
            } catch (e: IOException) {
                ApiResult.Error("Network unavailable. Check your internet connection and retry.")
            } catch (e: Exception) {
                ApiResult.Error(e.message ?: "Unexpected error while saving data.")
            }
        }

    suspend fun getShopSetup(): ApiResult<ShopSetup> {
        return when (val res = executeGet("/shop-setup")) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val obj = safeJsonObject(res.data) ?: return ApiResult.Success(ShopSetup())
                val root = obj.optJSONObject("setup") ?: obj.optJSONObject("data") ?: obj
                ApiResult.Success(
                    ShopSetup(
                        shopName = root.optStringNonBlank("shopName") ?: "Apni Dukan",
                        ownerName = root.optString("ownerName", "").trim(),
                        mobile = root.optString("mobile", "").trim(),
                        address = root.optStringNonBlank("address") ?: "Your trusted neighborhood store",
                        logoId = root.optString("logoId", "").trim(),
                        bannerId = root.optString("bannerId", "").trim()
                    )
                )
            }
        }
    }

    suspend fun saveShopSetup(setup: ShopSetup): ApiResult<ShopSetup> {
        val payload = JSONObject().apply {
            put("shopName", setup.shopName.trim())
            put("ownerName", setup.ownerName.trim())
            put("mobile", setup.mobile.trim())
            put("address", setup.address.trim())
            put("logoId", setup.logoId.trim())
            put("bannerId", setup.bannerId.trim())
        }
        return when (val res = executePostJson("/shop-setup", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> checkSuccess(res.data, "Could not save shop setup.")?.let {
                ApiResult.Error(it)
            } ?: ApiResult.Success(setup)
        }
    }

    suspend fun getCategories(): ApiResult<List<String>> {
        return when (val res = executeGet("/categories")) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val arr = extractArray(res.data, "categories", "data")
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val value = when (val item = arr.opt(i)) {
                        is String -> item.trim()
                        is JSONObject -> item.optStringNonBlank("name") ?: item.optStringNonBlank("title").orEmpty()
                        else -> ""
                    }
                    if (
                        value.isNotEmpty() &&
                        !value.equals("All", ignoreCase = true) &&
                        list.none { it.equals(value, ignoreCase = true) }
                    ) {
                        list.add(value)
                    }
                }
                ApiResult.Success(list)
            }
        }
    }

    suspend fun saveCategories(categories: List<String>): ApiResult<List<String>> {
        val clean = categories
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("All", ignoreCase = true) }
            .distinctBy { it.lowercase() }
        val payload = JSONObject().apply {
            put("categories", JSONArray(clean))
        }
        return when (val res = executePostJson("/categories", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> checkSuccess(res.data, "Could not save categories.")?.let {
                ApiResult.Error(it)
            } ?: ApiResult.Success(clean)
        }
    }

    suspend fun getProducts(): ApiResult<List<Product>> {
        return when (val res = executeGet("/products")) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val arr = extractArray(res.data, "products", "items", "data")
                val byId = LinkedHashMap<String, Product>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val parsed = parseProduct(obj)
                    val existing = byId[parsed.id]
                    if (existing == null) {
                        byId[parsed.id] = parsed
                    } else if (existing.images.isEmpty() && parsed.images.isNotEmpty()) {
                        // Prefer duplicate record that has photos when legacy backend appended an edit
                        byId[parsed.id] = parsed
                    }
                }
                ApiResult.Success(byId.values.toList())
            }
        }
    }

    suspend fun addProduct(
        name: String,
        description: String,
        price: Double,
        category: String,
        keywords: String,
        imageIds: List<String>
    ): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("action", "add")
            put("id", UUID.randomUUID().toString())
            put("name", name.trim())
            put("description", description.trim())
            put("price", price)
            put("category", category.trim())
            put("keywords", keywords.trim())
            put("images", JSONArray(imageIds))
            put("photos", JSONArray(imageIds))
            put("outOfStock", false)
            put("createdAt", System.currentTimeMillis())
        }
        return when (val res = executePostJson("/products", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val obj = safeJsonObject(res.data)
                if (obj?.has("success") == true && !obj.optBoolean("success", true)) {
                    ApiResult.Error(obj.optStringNonBlank("error") ?: obj.optStringNonBlank("message") ?: "Could not add product.")
                } else {
                    ApiResult.Success(true)
                }
            }
        }
    }

    suspend fun editProduct(
        id: String,
        name: String,
        description: String,
        price: Double,
        category: String,
        keywords: String,
        imageIds: List<String>,
        outOfStock: Boolean
    ): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("action", "edit")
            put("id", id)
            put("name", name.trim())
            put("description", description.trim())
            put("price", price)
            put("category", category.trim())
            put("keywords", keywords.trim())
            put("images", JSONArray(imageIds))
            put("photos", JSONArray(imageIds))
            put("outOfStock", outOfStock)
            put("inStock", !outOfStock)
        }
        return when (val res = executePostJson("/products", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val obj = safeJsonObject(res.data)
                if (obj?.has("success") == true && !obj.optBoolean("success", true)) {
                    ApiResult.Error(obj.optStringNonBlank("error") ?: obj.optStringNonBlank("message") ?: "Could not update product.")
                } else {
                    ApiResult.Success(true)
                }
            }
        }
    }

    suspend fun toggleProductStock(productId: String, currentOutOfStock: Boolean): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("action", "toggle_stock")
            put("id", productId)
            put("outOfStock", !currentOutOfStock)
        }
        return when (val res = executePostJson("/products", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> checkSuccess(res.data, "Could not update stock status.")?.let {
                ApiResult.Error(it)
            } ?: ApiResult.Success(true)
        }
    }

    suspend fun deleteProduct(productId: String): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("action", "delete")
            put("id", productId)
        }
        return when (val res = executePostJson("/products", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> checkSuccess(res.data, "Could not delete product.")?.let {
                ApiResult.Error(it)
            } ?: ApiResult.Success(true)
        }
    }

    suspend fun getQuestions(): ApiResult<List<ProductQuestion>> {
        return when (val res = executeGet("/questions")) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val arr = extractArray(res.data, "questions", "data")
                val byId = LinkedHashMap<String, ProductQuestion>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optStringNonBlank("id") ?: UUID.randomUUID().toString()
                    val qText = obj.optStringNonBlank("question") ?: obj.optStringNonBlank("text") ?: continue
                    val parsed = ProductQuestion(
                        id = id,
                        productId = obj.optString("productId", "").trim(),
                        productName = obj.optString("productName", "").trim(),
                        customerName = obj.optStringNonBlank("customerName")
                            ?: obj.optStringNonBlank("userName")
                            ?: obj.optStringNonBlank("user")
                            ?: "Customer",
                        question = qText,
                        reply = obj.optString("reply", obj.optString("answer", "")).trim(),
                        timestamp = obj.optString("timestamp", obj.optString("createdAt", "")).trim()
                    )
                    val existing = byId[id]
                    if (existing == null || (existing.reply.isBlank() && parsed.reply.isNotBlank())) {
                        byId[id] = parsed
                    }
                }
                ApiResult.Success(byId.values.toList())
            }
        }
    }

    suspend fun askQuestion(
        productId: String,
        productName: String,
        customerName: String,
        question: String
    ): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("action", "ask")
            put("id", UUID.randomUUID().toString())
            put("productId", productId)
            put("productName", productName)
            put("customerName", customerName.ifBlank { "Guest Shopper" })
            put("user", customerName.ifBlank { "Guest Shopper" })
            put("question", question.trim())
            put("timestamp", System.currentTimeMillis().toString())
        }
        return when (val res = executePostJson("/questions", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> checkSuccess(res.data, "Could not send question.")?.let {
                ApiResult.Error(it)
            } ?: ApiResult.Success(true)
        }
    }

    suspend fun replyQuestion(questionId: String, reply: String): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("action", "reply")
            put("id", questionId)
            put("reply", reply.trim())
            put("answer", reply.trim())
        }
        return when (val res = executePostJson("/questions", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> checkSuccess(res.data, "Could not save reply.")?.let {
                ApiResult.Error(it)
            } ?: ApiResult.Success(true)
        }
    }

    suspend fun getNotice(): ApiResult<ShopNotice?> {
        return when (val res = executeGet("/notice")) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val obj = safeJsonObject(res.data) ?: return ApiResult.Success(null)
                val root = obj.optJSONObject("notice") ?: obj.optJSONObject("data") ?: obj
                val title = root.optString("title", "").trim()
                val message = root.optString("message", "").trim()
                if (title.isEmpty() && message.isEmpty()) {
                    ApiResult.Success(null)
                } else {
                    ApiResult.Success(
                        ShopNotice(
                            id = root.optStringNonBlank("id") ?: "$title:$message".hashCode().toString(),
                            title = title,
                            message = message,
                            timestamp = root.optString("timestamp", "").trim()
                        )
                    )
                }
            }
        }
    }

    suspend fun publishNotice(title: String, message: String): ApiResult<ShopNotice> {
        val id = UUID.randomUUID().toString()
        val payload = JSONObject().apply {
            put("id", id)
            put("title", title.trim())
            put("message", message.trim())
            put("timestamp", System.currentTimeMillis().toString())
        }
        return when (val res = executePostJson("/notice", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> checkSuccess(res.data, "Could not publish notice.")?.let {
                ApiResult.Error(it)
            } ?: ApiResult.Success(
                ShopNotice(id = id, title = title.trim(), message = message.trim())
            )
        }
    }

    suspend fun trackUser(deviceId: String): ApiResult<Int> {
        val payload = JSONObject().apply { put("deviceId", deviceId) }
        return when (val res = executePostJson("/track-user", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val obj = safeJsonObject(res.data)
                val total = obj?.optInt("totalUsers", obj.optInt("count", 0)) ?: 0
                ApiResult.Success(total)
            }
        }
    }

    suspend fun getTrackedUserCount(): ApiResult<Int> {
        return when (val res = executeGet("/track-user")) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val obj = safeJsonObject(res.data)
                val total = obj?.optInt("totalUsers", obj.optInt("count", 0)) ?: 0
                ApiResult.Success(total)
            }
        }
    }

    suspend fun adminLogin(password: String): ApiResult<Boolean> {
        val payload = JSONObject().apply { put("password", password) }
        return when (val res = executePostJson("/admin-login", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val obj = safeJsonObject(res.data)
                val success = obj?.optBoolean("success", false) ?: false
                if (success) {
                    ApiResult.Success(true)
                } else {
                    ApiResult.Error(obj?.optStringNonBlank("error") ?: obj?.optStringNonBlank("message") ?: "Incorrect admin password.")
                }
            }
        }
    }

    suspend fun customerSignup(name: String, phone: String, password: String): ApiResult<CustomerUser> {
        val payload = JSONObject().apply {
            put("name", name.trim())
            put("phone", phone.trim())
            put("password", password)
        }
        return when (val res = executePostJson("/signup", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val obj = safeJsonObject(res.data)
                if (obj?.has("success") == true && !obj.optBoolean("success", false)) {
                    ApiResult.Error(obj.optStringNonBlank("error") ?: obj.optStringNonBlank("message") ?: "Sign up failed.")
                } else {
                    val userObj = obj?.optJSONObject("user") ?: obj
                    ApiResult.Success(
                        CustomerUser(
                            name = userObj?.optStringNonBlank("name") ?: name.trim(),
                            phone = userObj?.optStringNonBlank("phone") ?: phone.trim()
                        )
                    )
                }
            }
        }
    }

    suspend fun customerLogin(phone: String, password: String): ApiResult<CustomerUser> {
        val payload = JSONObject().apply {
            put("phone", phone.trim())
            put("password", password)
        }
        return when (val res = executePostJson("/login", payload)) {
            is ApiResult.Error -> res
            is ApiResult.Success -> {
                val obj = safeJsonObject(res.data)
                if (obj?.has("success") == true && !obj.optBoolean("success", false)) {
                    ApiResult.Error(obj.optStringNonBlank("error") ?: obj.optStringNonBlank("message") ?: "Invalid phone or password.")
                } else {
                    val userObj = obj?.optJSONObject("user") ?: obj
                    ApiResult.Success(
                        CustomerUser(
                            name = userObj?.optStringNonBlank("name") ?: "Valued Customer",
                            phone = userObj?.optStringNonBlank("phone") ?: phone.trim()
                        )
                    )
                }
            }
        }
    }

    suspend fun uploadPhoto(contentResolver: ContentResolver, uri: Uri): ApiResult<String> =
        withContext(Dispatchers.IO) {
            try {
                val rawBytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext ApiResult.Error("Could not read selected image.")
                if (rawBytes.isEmpty()) {
                    return@withContext ApiResult.Error("Selected image file is empty.")
                }
                val (bytes, mimeType, fileName) = prepareImageForUpload(contentResolver, uri, rawBytes)

                val multipartBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart(
                        "photo",
                        fileName,
                        bytes.toRequestBody(mimeType.toMediaType())
                    )
                    .build()

                // Do NOT set Content-Type manually on multipart FormData uploads
                val request = Request.Builder()
                    .url("$baseUrl/upload-photo")
                    .post(multipartBody)
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext ApiResult.Error(
                            formatHttpError(response.code, body, "Photo upload failed")
                        )
                    }
                    val obj = safeJsonObject(body)
                    if (obj?.has("success") == true && !obj.optBoolean("success", true)) {
                        return@withContext ApiResult.Error(
                            obj.optStringNonBlank("error") ?: obj.optStringNonBlank("message") ?: "Photo upload failed."
                        )
                    }
                    val fileId = obj?.optStringNonBlank("file_id")
                        ?: obj?.optStringNonBlank("fileId")
                        ?: obj?.optStringNonBlank("id")
                    if (fileId.isNullOrBlank()) {
                        return@withContext ApiResult.Error("Server did not return a valid photo file ID.")
                    }
                    ApiResult.Success(fileId)
                }
            } catch (e: OutOfMemoryError) {
                ApiResult.Error("Image is too large. Please pick a smaller photo.")
            } catch (e: IOException) {
                ApiResult.Error("Network error while uploading photo.")
            } catch (e: Exception) {
                ApiResult.Error(e.message ?: "Unexpected error while uploading photo.")
            }
        }

    private fun prepareImageForUpload(
        contentResolver: ContentResolver,
        uri: Uri,
        rawBytes: ByteArray
    ): Triple<ByteArray, String, String> {
        val origMime = contentResolver.getType(uri) ?: "image/jpeg"
        val origName = resolveFileName(contentResolver, uri) ?: "photo_${System.currentTimeMillis()}.jpg"
        // Keep small JPEGs/PNGs untouched to avoid unnecessary re-encoding
        if (rawBytes.size <= 1_200_000 && (origMime == "image/jpeg" || origMime == "image/png" || origMime == "image/webp")) {
            return Triple(rawBytes, origMime, origName)
        }
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
            val maxDim = 1280
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return Triple(rawBytes, origMime, origName)
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bmp.recycle()
            val compressed = out.toByteArray()
            if (compressed.isNotEmpty() && compressed.size < rawBytes.size) {
                val baseName = origName.substringBeforeLast(".").ifBlank { "photo_${System.currentTimeMillis()}" }
                Triple(compressed, "image/jpeg", "$baseName.jpg")
            } else {
                Triple(rawBytes, origMime, origName)
            }
        } catch (_: Throwable) {
            Triple(rawBytes, origMime, origName)
        }
    }

    private fun resolveFileName(contentResolver: ContentResolver, uri: Uri): String? {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseProduct(obj: JSONObject): Product {
        val images = mutableListOf<String>()
        val imgArray = obj.optJSONArray("images")
            ?: obj.optJSONArray("photos")
            ?: obj.optJSONArray("photoIds")
            ?: obj.optJSONArray("fileIds")
        if (imgArray != null) {
            for (j in 0 until imgArray.length()) {
                val id = imgArray.optString(j, "").trim()
                if (id.isNotEmpty() && id != "null") images.add(id)
            }
        } else {
            val single = obj.optStringNonBlank("image")
                ?: obj.optStringNonBlank("photo")
                ?: obj.optStringNonBlank("imageId")
                ?: obj.optStringNonBlank("file_id")
            if (!single.isNullOrBlank()) images.add(single)
        }

        val rawPrice = when (val raw = obj.opt("price")) {
            is Number -> raw.toDouble()
            is String -> raw.replace("₹", "").replace(",", "").trim().toDoubleOrNull() ?: 0.0
            else -> 0.0
        }
        val priceDouble = if (rawPrice.isFinite() && rawPrice >= 0.0) rawPrice else 0.0

        val kwString = when (val kw = obj.opt("keywords")) {
            is JSONArray -> (0 until kw.length()).mapNotNull { kw.optString(it, "").trim().ifEmpty { null } }.joinToString(", ")
            is String -> kw.trim()
            else -> ""
        }

        return Product(
            id = obj.optStringNonBlank("id") ?: UUID.randomUUID().toString(),
            name = obj.optStringNonBlank("name") ?: obj.optStringNonBlank("title") ?: "Unnamed Product",
            description = obj.optString("description", "").trim(),
            price = priceDouble,
            category = obj.optString("category", "").trim(),
            keywords = kwString,
            images = images.distinct(),
            outOfStock = obj.optBoolean("outOfStock", false) || obj.optString("stock", "").equals("out", ignoreCase = true),
            createdAt = obj.optLong("createdAt", 0L)
        )
    }

    private fun extractArray(raw: String, vararg keys: String): JSONArray {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null") return JSONArray()
        if (trimmed.startsWith("[")) {
            return try {
                JSONArray(trimmed)
            } catch (_: Exception) {
                JSONArray()
            }
        }
        val obj = safeJsonObject(trimmed) ?: return JSONArray()
        for (key in keys) {
            val arr = obj.optJSONArray(key)
            if (arr != null) return arr
        }
        return JSONArray()
    }

    private fun safeJsonObject(raw: String): JSONObject? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null" || !trimmed.startsWith("{")) return null
        return try {
            JSONObject(trimmed)
        } catch (_: Exception) {
            null
        }
    }

    private fun formatHttpError(code: Int, raw: String, prefix: String = "Server error"): String {
        val jsonError = parseErrorMessage(raw)
        if (!jsonError.isNullOrBlank()) return jsonError
        val trimmed = raw.trim()
        if (trimmed.contains("error code: 1101", ignoreCase = true)) {
            return "Backend Worker crashed (Error 500 / 1101). Please check the SHOP_KV binding in Cloudflare Workers → Settings → Bindings."
        }
        return "$prefix ($code). Please try again."
    }

    private fun checkSuccess(raw: String, fallbackError: String): String? {
        val obj = safeJsonObject(raw) ?: return null
        return if (obj.has("success") && !obj.optBoolean("success", true)) {
            obj.optStringNonBlank("error") ?: obj.optStringNonBlank("message") ?: fallbackError
        } else {
            null
        }
    }

    private fun parseErrorMessage(raw: String): String? {
        val obj = safeJsonObject(raw) ?: return null
        return obj.optStringNonBlank("error") ?: obj.optStringNonBlank("message")
    }

    private fun JSONObject.optStringNonBlank(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key, "").trim()
        return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }
}
