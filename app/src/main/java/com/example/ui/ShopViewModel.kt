package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminTab
import com.example.data.ApiResult
import com.example.data.CartItem
import com.example.data.CustomerUser
import com.example.data.DeliveryInfo
import com.example.data.MainTab
import com.example.data.Product
import com.example.data.ProductQuestion
import com.example.data.ShopApiClient
import com.example.data.ShopNotice
import com.example.data.ShopPreferences
import com.example.data.ShopSetup
import com.example.data.ShoppingListItem
import com.example.util.AppLanguage
import com.example.util.NotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ShopUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val currentTab: MainTab = MainTab.HOME,
    val selectedProductId: String? = null,
    val searchQuery: String = "",
    val selectedCategory: String = "All",

    val shopSetup: ShopSetup = ShopSetup(),
    val categories: List<String> = emptyList(),
    val products: List<Product> = emptyList(),
    val questions: List<ProductQuestion> = emptyList(),
    val notice: ShopNotice? = null,
    val totalUsers: Int = 0,

    val cart: List<CartItem> = emptyList(),
    val shoppingList: List<ShoppingListItem> = emptyList(),
    val deliveryInfo: DeliveryInfo = DeliveryInfo(),

    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val languageLoaded: Boolean = false,
    val showLanguagePicker: Boolean = false,
    val customerUser: CustomerUser? = null,
    val authBusy: Boolean = false,
    val qaBusy: Boolean = false,

    val isAdminUnlocked: Boolean = false,
    val adminAuthBusy: Boolean = false,
    val adminTab: AdminTab = AdminTab.ADD_PRODUCT,
    val adminBusy: Boolean = false,
    val uploadProgressText: String? = null
) {
    val selectedProduct: Product?
        get() = selectedProductId?.let { id -> products.firstOrNull { it.id == id } }

    val cartCount: Int
        get() = cart.sumOf { it.quantity }

    val cartTotal: Double
        get() = cart.sumOf { it.subtotal }

    val listCount: Int
        get() = shoppingList.sumOf { it.quantity }

    val listTotalEstimate: Double
        get() = shoppingList.sumOf { it.subtotal }

    val filteredProducts: List<Product>
        get() = products.filter { product ->
            val catMatch = selectedCategory == "All" ||
                product.category.equals(selectedCategory, ignoreCase = true)
            catMatch && product.matchesSearch(searchQuery)
        }
}

sealed interface UiEvent {
    data class Toast(val message: String, val isError: Boolean = false) : UiEvent
}

class ShopViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ShopApiClient()
    private val prefs = ShopPreferences(application.applicationContext)

    private val _uiState = MutableStateFlow(ShopUiState())
    val uiState: StateFlow<ShopUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var loadJob: Job? = null
    private var deliverySaveJob: Job? = null

    init {
        observePreferences()
        loadAllData(initial = true)
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefs.darkModeFlow.collect { enabled ->
                _uiState.update { it.copy(darkMode = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.notificationsEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(notificationsEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.appLanguageCodeFlow.collect { code ->
                _uiState.update { it.copy(language = AppLanguage.fromCode(code)) }
            }
        }
        viewModelScope.launch {
            val alreadyPicked = prefs.languageSelectedFlow.first()
            _uiState.update {
                it.copy(
                    languageLoaded = true,
                    showLanguagePicker = !alreadyPicked
                )
            }
        }
        viewModelScope.launch {
            prefs.customerFlow.collect { user ->
                _uiState.update { it.copy(customerUser = user) }
            }
        }
        viewModelScope.launch {
            prefs.cartFlow.collect { cart ->
                _uiState.update { it.copy(cart = cart) }
            }
        }
        viewModelScope.launch {
            prefs.shoppingListFlow.collect { list ->
                _uiState.update { it.copy(shoppingList = list) }
            }
        }
        viewModelScope.launch {
            prefs.deliveryInfoFlow.collect { info ->
                _uiState.update { it.copy(deliveryInfo = info) }
            }
        }
    }

    fun loadAllData(initial: Boolean = false) {
        if (!initial && loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = initial && it.products.isEmpty(),
                    isRefreshing = !initial,
                    errorMessage = null
                )
            }

            val setupDef = async { api.getShopSetup() }
            val catsDef = async { api.getCategories() }
            val prodsDef = async { api.getProducts() }
            val qaDef = async { api.getQuestions() }
            val noticeDef = async { api.getNotice() }
            val trackDef = async {
                val deviceId = prefs.getOrCreateDeviceId()
                api.trackUser(deviceId)
            }

            val setupRes = setupDef.await()
            val catsRes = catsDef.await()
            val prodsRes = prodsDef.await()
            val qaRes = qaDef.await()
            val noticeRes = noticeDef.await()
            val trackRes = trackDef.await()

            val errors = mutableListOf<String>()

            val setup = when (setupRes) {
                is ApiResult.Success -> setupRes.data
                is ApiResult.Error -> {
                    errors.add(setupRes.message)
                    _uiState.value.shopSetup
                }
            }
            val cats = when (catsRes) {
                is ApiResult.Success -> catsRes.data
                is ApiResult.Error -> {
                    errors.add(catsRes.message)
                    _uiState.value.categories
                }
            }
            val products = when (prodsRes) {
                is ApiResult.Success -> prodsRes.data
                is ApiResult.Error -> {
                    errors.add(prodsRes.message)
                    _uiState.value.products
                }
            }
            val questions = when (qaRes) {
                is ApiResult.Success -> qaRes.data
                is ApiResult.Error -> _uiState.value.questions
            }
            val notice = when (noticeRes) {
                is ApiResult.Success -> noticeRes.data
                is ApiResult.Error -> _uiState.value.notice
            }
            val totalUsers = when (trackRes) {
                is ApiResult.Success -> trackRes.data
                is ApiResult.Error -> _uiState.value.totalUsers
            }

            _uiState.update { state ->
                val validSelectedCategory = if (state.selectedCategory == "All" || cats.any { it.equals(state.selectedCategory, ignoreCase = true) }) {
                    state.selectedCategory
                } else {
                    "All"
                }
                val validSelectedProductId = state.selectedProductId?.takeIf { id ->
                    products.any { it.id == id }
                }
                state.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = if (products.isEmpty() && errors.isNotEmpty()) errors.first() else null,
                    shopSetup = setup,
                    categories = cats,
                    selectedCategory = validSelectedCategory,
                    selectedProductId = validSelectedProductId,
                    products = products,
                    questions = questions,
                    notice = notice,
                    totalUsers = totalUsers
                )
            }

            val notificationsOn = prefs.notificationsEnabledFlow.first()

            if (notice != null && notice.hasContent) {
                val lastSeen = prefs.lastNoticeIdFlow.first()
                if (lastSeen.isNotBlank() && lastSeen != notice.id && notificationsOn) {
                    NotificationHelper.showNoticeNotification(
                        getApplication(),
                        notice.title.ifBlank { setup.shopName },
                        notice.message
                    )
                }
                prefs.setLastNoticeId(notice.id)
            }

            if (prodsRes is ApiResult.Success) {
                val currentIds = prodsRes.data.map { it.id }.toSet()
                val knownIds = prefs.lastProductIdsFlow.first()
                if (knownIds != null && notificationsOn) {
                    val newItems = prodsRes.data.filter { it.id !in knownIds }
                    if (newItems.isNotEmpty()) {
                        val first = newItems.first()
                        val msg = if (newItems.size == 1) {
                            "New item added: ${first.name}"
                        } else {
                            "${newItems.size} new items added including ${first.name}"
                        }
                        NotificationHelper.showNoticeNotification(
                            getApplication(),
                            setup.shopName.ifBlank { "Apni Dukan" },
                            msg
                        )
                    }
                }
                prefs.setLastProductIds(currentIds)
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(currentTab = tab, selectedProductId = null) }
    }

    fun openProductDetail(productId: String) {
        _uiState.update { it.copy(selectedProductId = productId) }
    }

    fun closeProductDetail() {
        _uiState.update { it.copy(selectedProductId = null) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectAdminTab(tab: AdminTab) {
        _uiState.update { it.copy(adminTab = tab) }
    }

    // Cart Management
    fun addToCart(product: Product) {
        if (product.outOfStock) {
            emitToast("This item is currently out of stock.", isError = true)
            return
        }
        viewModelScope.launch {
            val current = _uiState.value.cart.toMutableList()
            val idx = current.indexOfFirst { it.productId == product.id }
            if (idx >= 0) {
                val old = current[idx]
                current[idx] = old.copy(quantity = old.quantity + 1)
            } else {
                current.add(
                    CartItem(
                        productId = product.id,
                        name = product.name,
                        price = product.price,
                        imageId = product.primaryImageId.orEmpty(),
                        quantity = 1
                    )
                )
            }
            prefs.saveCart(current)
            emitToast("Added \"${product.name}\" to Cart")
        }
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        viewModelScope.launch {
            val current = _uiState.value.cart.toMutableList()
            val idx = current.indexOfFirst { it.productId == productId }
            if (idx < 0) return@launch
            val nextQty = current[idx].quantity + delta
            if (nextQty <= 0) {
                current.removeAt(idx)
            } else {
                current[idx] = current[idx].copy(quantity = nextQty)
            }
            prefs.saveCart(current)
        }
    }

    fun removeFromCart(productId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.cart.filterNot { it.productId == productId }
            prefs.saveCart(updated)
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            prefs.saveCart(emptyList())
        }
    }

    fun updateDeliveryInfo(name: String, mobile: String, address: String) {
        val info = DeliveryInfo(name = name, mobile = mobile, address = address)
        _uiState.update { it.copy(deliveryInfo = info) }
        deliverySaveJob?.cancel()
        deliverySaveJob = viewModelScope.launch {
            delay(250)
            prefs.saveDeliveryInfo(info)
        }
    }

    // Saman Ki Parchi (Shopping List)
    fun addToShoppingList(product: Product) {
        if (product.outOfStock) {
            emitToast("This item is currently out of stock.", isError = true)
            return
        }
        viewModelScope.launch {
            val current = _uiState.value.shoppingList.toMutableList()
            val idx = current.indexOfFirst { it.id == product.id && !it.isCustom }
            if (idx >= 0) {
                val old = current[idx]
                current[idx] = old.copy(quantity = old.quantity + 1)
            } else {
                current.add(
                    ShoppingListItem(
                        id = product.id,
                        name = product.name,
                        price = product.price,
                        quantity = 1,
                        isCustom = false
                    )
                )
            }
            prefs.saveShoppingList(current)
            emitToast("Added \"${product.name}\" to Parchi")
        }
    }

    fun addCustomListItem(name: String, priceText: String, qtyText: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            emitToast("Please enter an item name.", isError = true)
            return
        }
        val rawPrice = priceText.replace("₹", "").replace(",", "").trim().toDoubleOrNull() ?: 0.0
        val price = if (rawPrice.isFinite() && rawPrice >= 0.0) rawPrice else 0.0
        val qty = qtyText.trim().toIntOrNull()?.coerceAtLeast(1) ?: 1
        viewModelScope.launch {
            val updated = _uiState.value.shoppingList + ShoppingListItem(
                id = "custom_${UUID.randomUUID()}",
                name = cleanName,
                price = price,
                quantity = qty,
                isCustom = true
            )
            prefs.saveShoppingList(updated)
            emitToast("Added \"$cleanName\" to Parchi")
        }
    }

    fun updateListQuantity(itemId: String, delta: Int) {
        viewModelScope.launch {
            val current = _uiState.value.shoppingList.toMutableList()
            val idx = current.indexOfFirst { it.id == itemId }
            if (idx < 0) return@launch
            val nextQty = current[idx].quantity + delta
            if (nextQty <= 0) {
                current.removeAt(idx)
            } else {
                current[idx] = current[idx].copy(quantity = nextQty)
            }
            prefs.saveShoppingList(current)
        }
    }

    fun clearShoppingList() {
        viewModelScope.launch {
            prefs.saveShoppingList(emptyList())
            emitToast("Parchi cleared")
        }
    }

    // Q&A
    fun askQuestion(product: Product, customerName: String, questionText: String) {
        if (_uiState.value.qaBusy) return
        val cleanQ = questionText.trim()
        val isHindi = _uiState.value.language == AppLanguage.HINDI
        if (cleanQ.isEmpty()) {
            emitToast(
                if (isHindi) "कृपया पहले अपना सवाल लिखें।" else "Please type your question first.",
                isError = true
            )
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(qaBusy = true) }
            val name = customerName.trim().ifBlank { _uiState.value.customerUser?.name ?: "Guest Shopper" }
            when (val res = api.askQuestion(product.id, product.name, name, cleanQ)) {
                is ApiResult.Success -> {
                    emitToast(
                        if (isHindi) "सवाल भेज दिया गया! दुकानदार जल्द जवाब देंगे।"
                        else "Question sent! The shopkeeper will reply soon."
                    )
                    when (val qaRes = api.getQuestions()) {
                        is ApiResult.Success -> _uiState.update { it.copy(questions = qaRes.data) }
                        is ApiResult.Error -> Unit
                    }
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(qaBusy = false) }
        }
    }

    fun askGeneralQuestion(customerName: String, questionText: String) {
        if (_uiState.value.qaBusy) return
        val cleanQ = questionText.trim()
        val isHindi = _uiState.value.language == AppLanguage.HINDI
        if (cleanQ.isEmpty()) {
            emitToast(
                if (isHindi) "कृपया पहले अपना सवाल लिखें।" else "Please type your question first.",
                isError = true
            )
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(qaBusy = true) }
            val name = customerName.trim().ifBlank { _uiState.value.customerUser?.name ?: "Guest Shopper" }
            when (val res = api.askQuestion("general", "General Shop Q&A", name, cleanQ)) {
                is ApiResult.Success -> {
                    emitToast(
                        if (isHindi) "सवाल भेज दिया गया! दुकानदार जल्द जवाब देंगे।"
                        else "Question sent! The shopkeeper will reply soon."
                    )
                    when (val qaRes = api.getQuestions()) {
                        is ApiResult.Success -> _uiState.update { it.copy(questions = qaRes.data) }
                        is ApiResult.Error -> Unit
                    }
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(qaBusy = false) }
        }
    }

    // Preferences
    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setNotificationsEnabled(enabled) }
    }

    fun selectLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language, showLanguagePicker = false) }
        viewModelScope.launch { prefs.setLanguage(language.code) }
    }

    // Optional Customer Auth
    fun customerSignup(name: String, phone: String, password: String) {
        if (name.isBlank() || phone.filter { it.isDigit() }.length < 10 || password.length < 4) {
            emitToast("Enter valid name, 10-digit phone, and password (min 4 chars).", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true) }
            when (val res = api.customerSignup(name, phone, password)) {
                is ApiResult.Success -> {
                    prefs.saveCustomer(res.data)
                    emitToast("Account created! Welcome, ${res.data.name}.")
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(authBusy = false) }
        }
    }

    fun customerLogin(phone: String, password: String) {
        if (phone.filter { it.isDigit() }.length < 10 || password.isBlank()) {
            emitToast("Enter your 10-digit phone number and password.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true) }
            when (val res = api.customerLogin(phone, password)) {
                is ApiResult.Success -> {
                    prefs.saveCustomer(res.data)
                    emitToast("Welcome back, ${res.data.name}!")
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(authBusy = false) }
        }
    }

    fun customerLogout() {
        viewModelScope.launch {
            prefs.saveCustomer(null)
            emitToast("Signed out of customer account.")
        }
    }

    // Admin Login & Logout
    fun unlockAdmin(password: String) {
        if (password.isBlank()) {
            emitToast("Enter admin password.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminAuthBusy = true) }
            when (val res = api.adminLogin(password)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isAdminUnlocked = true) }
                    emitToast("Admin Panel unlocked")
                    refreshAdminCount()
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminAuthBusy = false) }
        }
    }

    fun lockAdmin() {
        _uiState.update { it.copy(isAdminUnlocked = false) }
        emitToast("Admin Panel locked")
    }

    private fun refreshAdminCount() {
        viewModelScope.launch {
            when (val res = api.getTrackedUserCount()) {
                is ApiResult.Success -> _uiState.update { it.copy(totalUsers = res.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    // Admin: Add Product with sequential photo uploads
    fun adminAddProduct(
        name: String,
        description: String,
        priceText: String,
        category: String,
        keywords: String,
        photoUris: List<Uri>,
        onSuccess: () -> Unit
    ) {
        val cleanName = name.trim()
        val price = priceText.replace("₹", "").replace(",", "").trim().toDoubleOrNull()
        if (cleanName.isEmpty()) {
            emitToast("Product name is required.", isError = true)
            return
        }
        if (price == null || !price.isFinite() || price <= 0.0) {
            emitToast("Enter a valid price in ₹.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusy = true, uploadProgressText = null) }
            val resolver = getApplication<Application>().contentResolver
            val uploadedIds = mutableListOf<String>()

            for ((index, uri) in photoUris.withIndex()) {
                _uiState.update {
                    it.copy(uploadProgressText = "Uploading photo ${index + 1} of ${photoUris.size}…")
                }
                when (val uploadRes = api.uploadPhoto(resolver, uri)) {
                    is ApiResult.Success -> uploadedIds.add(uploadRes.data)
                    is ApiResult.Error -> {
                        _uiState.update { it.copy(adminBusy = false, uploadProgressText = null) }
                        emitToast("Photo ${index + 1} failed: ${uploadRes.message}", isError = true)
                        return@launch
                    }
                }
            }

            _uiState.update { it.copy(uploadProgressText = "Saving product…") }
            when (val res = api.addProduct(cleanName, description, price, category, keywords, uploadedIds)) {
                is ApiResult.Success -> {
                    emitToast("Product \"$cleanName\" published!")
                    onSuccess()
                    loadAllData(initial = false)
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminBusy = false, uploadProgressText = null) }
        }
    }

    // Admin: Edit Product (keep/remove existing photos + upload new photos)
    fun adminEditProduct(
        product: Product,
        name: String,
        description: String,
        priceText: String,
        category: String,
        keywords: String,
        keptImageIds: List<String>,
        newPhotoUris: List<Uri>,
        onSuccess: () -> Unit
    ) {
        val cleanName = name.trim()
        val price = priceText.replace("₹", "").replace(",", "").trim().toDoubleOrNull()
        if (cleanName.isEmpty()) {
            emitToast("Product name is required.", isError = true)
            return
        }
        if (price == null || !price.isFinite() || price <= 0.0) {
            emitToast("Enter a valid price in ₹.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusy = true, uploadProgressText = null) }
            val resolver = getApplication<Application>().contentResolver
            val finalImages = keptImageIds.toMutableList()

            for ((index, uri) in newPhotoUris.withIndex()) {
                _uiState.update {
                    it.copy(uploadProgressText = "Uploading new photo ${index + 1} of ${newPhotoUris.size}…")
                }
                when (val uploadRes = api.uploadPhoto(resolver, uri)) {
                    is ApiResult.Success -> finalImages.add(uploadRes.data)
                    is ApiResult.Error -> {
                        _uiState.update { it.copy(adminBusy = false, uploadProgressText = null) }
                        emitToast("Photo ${index + 1} failed: ${uploadRes.message}", isError = true)
                        return@launch
                    }
                }
            }

            _uiState.update { it.copy(uploadProgressText = "Updating product…") }
            when (
                val res = api.editProduct(
                    id = product.id,
                    name = cleanName,
                    description = description,
                    price = price,
                    category = category,
                    keywords = keywords,
                    imageIds = finalImages,
                    outOfStock = product.outOfStock
                )
            ) {
                is ApiResult.Success -> {
                    val updatedProduct = product.copy(
                        name = cleanName,
                        description = description.trim(),
                        price = price,
                        category = category.trim(),
                        keywords = keywords.trim(),
                        images = finalImages
                    )
                    _uiState.update { state ->
                        state.copy(
                            products = state.products.map {
                                if (it.id == product.id) updatedProduct else it
                            }
                        )
                    }
                    // Keep matching items in Cart & Parchi synced with edited product details
                    val currentCart = _uiState.value.cart
                    if (currentCart.any { it.productId == product.id }) {
                        prefs.saveCart(
                            currentCart.map { item ->
                                if (item.productId == product.id) {
                                    item.copy(
                                        name = updatedProduct.name,
                                        price = updatedProduct.price,
                                        imageId = updatedProduct.primaryImageId.orEmpty()
                                    )
                                } else item
                            }
                        )
                    }
                    val currentList = _uiState.value.shoppingList
                    if (currentList.any { !it.isCustom && it.id == product.id }) {
                        prefs.saveShoppingList(
                            currentList.map { item ->
                                if (!item.isCustom && item.id == product.id) {
                                    item.copy(name = updatedProduct.name, price = updatedProduct.price)
                                } else item
                            }
                        )
                    }
                    emitToast("Product \"$cleanName\" updated!")
                    onSuccess()
                    loadAllData(initial = false)
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminBusy = false, uploadProgressText = null) }
        }
    }

    // Admin: Toggle Stock
    fun adminToggleStock(product: Product) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusy = true) }
            when (val res = api.toggleProductStock(product.id, product.outOfStock)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            products = state.products.map {
                                if (it.id == product.id) it.copy(outOfStock = !product.outOfStock) else it
                            }
                        )
                    }
                    emitToast(
                        if (!product.outOfStock) "Marked Out of Stock" else "Marked In Stock"
                    )
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminBusy = false) }
        }
    }

    // Admin: Delete Product
    fun adminDeleteProduct(product: Product) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusy = true) }
            when (val res = api.deleteProduct(product.id)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            products = state.products.filterNot { it.id == product.id },
                            selectedProductId = if (state.selectedProductId == product.id) null else state.selectedProductId
                        )
                    }
                    emitToast("Deleted \"${product.name}\"")
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminBusy = false) }
        }
    }

    // Admin: Save Shop Setup (with optional logo & banner upload)
    fun adminSaveShopSetup(
        shopName: String,
        ownerName: String,
        mobile: String,
        address: String,
        newLogoUri: Uri?,
        newBannerUri: Uri?
    ) {
        if (shopName.isBlank()) {
            emitToast("Shop name is required.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusy = true, uploadProgressText = null) }
            val resolver = getApplication<Application>().contentResolver
            var logoId = _uiState.value.shopSetup.logoId
            var bannerId = _uiState.value.shopSetup.bannerId

            if (newLogoUri != null) {
                _uiState.update { it.copy(uploadProgressText = "Uploading shop logo…") }
                when (val res = api.uploadPhoto(resolver, newLogoUri)) {
                    is ApiResult.Success -> logoId = res.data
                    is ApiResult.Error -> {
                        _uiState.update { it.copy(adminBusy = false, uploadProgressText = null) }
                        emitToast("Logo upload failed: ${res.message}", isError = true)
                        return@launch
                    }
                }
            }
            if (newBannerUri != null) {
                _uiState.update { it.copy(uploadProgressText = "Uploading home banner…") }
                when (val res = api.uploadPhoto(resolver, newBannerUri)) {
                    is ApiResult.Success -> bannerId = res.data
                    is ApiResult.Error -> {
                        _uiState.update { it.copy(adminBusy = false, uploadProgressText = null) }
                        emitToast("Banner upload failed: ${res.message}", isError = true)
                        return@launch
                    }
                }
            }

            val updated = ShopSetup(
                shopName = shopName.trim(),
                ownerName = ownerName.trim(),
                mobile = mobile.trim(),
                address = address.trim(),
                logoId = logoId,
                bannerId = bannerId
            )
            _uiState.update { it.copy(uploadProgressText = "Saving shop details…") }
            when (val res = api.saveShopSetup(updated)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(shopSetup = res.data) }
                    emitToast("Shop setup updated!")
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminBusy = false, uploadProgressText = null) }
        }
    }

    // Admin: Categories
    fun adminAddCategory(newCategory: String, onSuccess: () -> Unit) {
        val clean = newCategory.trim()
        if (clean.isEmpty()) {
            emitToast("Enter a category name.", isError = true)
            return
        }
        val current = _uiState.value.categories
        if (current.any { it.equals(clean, ignoreCase = true) }) {
            emitToast("Category already exists.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusy = true) }
            when (val res = api.saveCategories(current + clean)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(categories = res.data) }
                    onSuccess()
                    emitToast("Added category \"$clean\"")
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminBusy = false) }
        }
    }

    fun adminDeleteCategory(category: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusy = true) }
            val updated = _uiState.value.categories.filterNot { it == category }
            when (val res = api.saveCategories(updated)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            categories = res.data,
                            selectedCategory = if (it.selectedCategory == category) "All" else it.selectedCategory
                        )
                    }
                    emitToast("Removed category \"$category\"")
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminBusy = false) }
        }
    }

    // Admin: Publish Notice
    fun adminPublishNotice(title: String, message: String, onSuccess: () -> Unit) {
        if (message.isBlank()) {
            emitToast("Notice message cannot be empty.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusy = true) }
            when (val res = api.publishNotice(title.ifBlank { "Shop Announcement" }, message)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(notice = res.data) }
                    prefs.setLastNoticeId(res.data.id)
                    onSuccess()
                    emitToast("Notice published to all customers!")
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminBusy = false) }
        }
    }

    // Admin: Reply to Q&A
    fun adminReplyQuestion(questionId: String, reply: String) {
        if (reply.isBlank()) {
            emitToast("Reply cannot be empty.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusy = true) }
            when (val res = api.replyQuestion(questionId, reply)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            questions = state.questions.map {
                                if (it.id == questionId) it.copy(reply = reply.trim()) else it
                            }
                        )
                    }
                    emitToast("Reply saved!")
                }
                is ApiResult.Error -> emitToast(res.message, isError = true)
            }
            _uiState.update { it.copy(adminBusy = false) }
        }
    }

    fun showToast(message: String, isError: Boolean = false) {
        emitToast(message, isError)
    }

    private fun emitToast(message: String, isError: Boolean = false) {
        viewModelScope.launch {
            _events.emit(UiEvent.Toast(message, isError))
        }
    }
}
