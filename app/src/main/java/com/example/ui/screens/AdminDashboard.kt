package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AdminTab
import com.example.data.Product
import com.example.ui.ShopUiState
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.MarigoldDark
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.StockRed
import com.example.ui.theme.StockRedSoft
import com.example.util.AppLanguage
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings

@Composable
fun AdminDashboardCard(
    state: ShopUiState,
    onLockAdmin: () -> Unit,
    onSelectTab: (AdminTab) -> Unit,
    onAddProduct: (String, String, String, String, String, List<Uri>, () -> Unit) -> Unit,
    onEditProduct: (Product, String, String, String, String, String, List<String>, List<Uri>, () -> Unit) -> Unit,
    onToggleStock: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onSaveShopSetup: (String, String, String, String, Uri?, Uri?) -> Unit,
    onAddCategory: (String, () -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onPublishNotice: (String, String, () -> Unit) -> Unit,
    onReplyQuestion: (String, String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Admin Header + Live Joined Users Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = LocalAppStrings.current.adminDashboard,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${state.products.size} products • ${state.categories.size} categories",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onLockAdmin,
                    modifier = Modifier.testTag("admin_lock_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(LocalAppStrings.current.lock)
                }
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, MarigoldYellow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MarigoldDark,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = LocalAppStrings.current.joinedShoppers,
                            style = MaterialTheme.typography.titleSmall,
                            color = MarigoldDark
                        )
                    }
                    Text(
                        text = state.totalUsers.toString(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MarigoldDark
                    )
                }
            }

            if (state.uploadProgressText != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = state.uploadProgressText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 6 Scrollable Admin Tabs
            val isHindi = LocalAppStrings.current.language == AppLanguage.HINDI
            val unansweredCount = state.questions.count { it.reply.isBlank() }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                itemsIndexed(AdminTab.entries, key = { _, tab -> tab.name }) { _, tab ->
                    val baseLabel = if (isHindi) {
                        when (tab) {
                            AdminTab.ADD_PRODUCT -> "सामान जोड़ें"
                            AdminTab.MANAGE_STOCK -> "स्टॉक मैनेज"
                            AdminTab.SHOP_SETUP -> "दुकान सेटअप"
                            AdminTab.CATEGORIES -> "कैटेगरी"
                            AdminTab.NOTICE_BOARD -> "नोटिस"
                            AdminTab.QA_REPLIES -> "सवाल-जवाब"
                        }
                    } else {
                        tab.label
                    }
                    val label = if (tab == AdminTab.QA_REPLIES && unansweredCount > 0) {
                        "$baseLabel ($unansweredCount)"
                    } else {
                        baseLabel
                    }
                    FilterChip(
                        selected = state.adminTab == tab,
                        onClick = { onSelectTab(tab) },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            when (state.adminTab) {
                AdminTab.ADD_PRODUCT -> AddProductTab(state, onAddProduct)
                AdminTab.MANAGE_STOCK -> ManageStockTab(state, onEditProduct, onToggleStock, onDeleteProduct)
                AdminTab.SHOP_SETUP -> ShopSetupTab(state, onSaveShopSetup)
                AdminTab.CATEGORIES -> CategoriesTab(state, onAddCategory, onDeleteCategory)
                AdminTab.NOTICE_BOARD -> NoticeBoardTab(state, onPublishNotice)
                AdminTab.QA_REPLIES -> QaRepliesTab(state, onReplyQuestion)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddProductTab(
    state: ShopUiState,
    onAddProduct: (String, String, String, String, String, List<Uri>, () -> Unit) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(state.categories.firstOrNull().orEmpty()) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var keywords by remember { mutableStateOf("") }
    var selectedPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }

    LaunchedEffect(state.categories) {
        if (category.isBlank() && state.categories.isNotEmpty()) {
            category = state.categories.first()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) selectedPhotos = uris
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Product Name") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_product_name")
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = price,
            onValueChange = { price = it },
            label = { Text("Direct Price (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_product_price")
        )
        ExposedDropdownMenuBox(
            expanded = categoryExpanded,
            onExpandedChange = { categoryExpanded = !categoryExpanded }
        ) {
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                readOnly = state.categories.isNotEmpty(),
                label = { Text("Category") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                modifier = Modifier
                    .menuAnchor(
                        if (state.categories.isNotEmpty()) MenuAnchorType.PrimaryNotEditable
                        else MenuAnchorType.PrimaryEditable
                    )
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = categoryExpanded,
                onDismissRequest = { categoryExpanded = false }
            ) {
                if (state.categories.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("General (add categories in Categories tab)") },
                        onClick = {
                            category = "General"
                            categoryExpanded = false
                        }
                    )
                } else {
                    state.categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = keywords,
            onValueChange = { keywords = it },
            label = { Text("Search Keywords (comma-separated)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_pick_photos_button")
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                if (selectedPhotos.isEmpty()) "Select Product Photos (up to 5)"
                else "${selectedPhotos.size} Photo(s) Selected"
            )
        }

        if (selectedPhotos.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(selectedPhotos, key = { idx, uri -> "${idx}_$uri" }) { _, uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = "Selected product photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = {
                onAddProduct(name, description, price, category, keywords, selectedPhotos) {
                    name = ""
                    description = ""
                    price = ""
                    keywords = ""
                    selectedPhotos = emptyList()
                }
            },
            enabled = !state.adminBusy,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_publish_product_button")
        ) {
            if (state.adminBusy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text(LocalAppStrings.current.publishProduct)
            }
        }
    }
}

@Composable
private fun ManageStockTab(
    state: ShopUiState,
    onEditProduct: (Product, String, String, String, String, String, List<String>, List<Uri>, () -> Unit) -> Unit,
    onToggleStock: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<Product?>(null) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }

    editingProduct?.let { target ->
        EditProductDialog(
            product = target,
            categories = state.categories,
            isBusy = state.adminBusy,
            onDismiss = { if (!state.adminBusy) editingProduct = null },
            onSave = { name, desc, price, cat, keywords, keptImages, newPhotos ->
                onEditProduct(target, name, desc, price, cat, keywords, keptImages, newPhotos) {
                    editingProduct = null
                }
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Product?") },
            text = { Text("Remove \"${target.name}\" permanently from your catalog?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(target)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StockRed)
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (state.products.isEmpty()) {
        Text(
            text = "No products added yet. Use Add Product to publish your first item.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.products.forEach { product ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TelegramImage(
                                fileId = product.primaryImageId,
                                contentDescription = product.name,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${FormatUtils.formatRupee(product.price)}${if (product.category.isNotBlank()) " • ${product.category}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { editingProduct = product },
                                enabled = !state.adminBusy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_edit_${product.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(LocalAppStrings.current.edit, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onToggleStock(product) },
                                enabled = !state.adminBusy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (product.outOfStock) StockRedSoft else EmeraldSoft,
                                    contentColor = if (product.outOfStock) StockRed else EmeraldGreen
                                ),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(48.dp)
                                    .testTag("admin_stock_${product.id}")
                            ) {
                                Text(
                                    text = if (product.outOfStock) "Out of Stock" else "In Stock",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { pendingDelete = product },
                                enabled = !state.adminBusy,
                                modifier = Modifier.testTag("admin_delete_${product.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.delete),
                                    tint = StockRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProductDialog(
    product: Product,
    categories: List<String>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, List<String>, List<Uri>) -> Unit
) {
    var name by remember(product.id) { mutableStateOf(product.name) }
    var description by remember(product.id) { mutableStateOf(product.description) }
    var price by remember(product.id) {
        mutableStateOf(
            if (product.price % 1.0 == 0.0) product.price.toInt().toString() else product.price.toString()
        )
    }
    var category by remember(product.id) { mutableStateOf(product.category) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var keywords by remember(product.id) { mutableStateOf(product.keywords) }
    var keptImageIds by remember(product.id) { mutableStateOf(product.images) }
    var newPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) newPhotos = uris
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Product") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Direct Price (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        readOnly = categories.isNotEmpty(),
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor(
                                if (categories.isNotEmpty()) MenuAnchorType.PrimaryNotEditable
                                else MenuAnchorType.PrimaryEditable
                            )
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it },
                    label = { Text("Search Keywords") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (keptImageIds.isNotEmpty()) {
                    Text("Saved Photos", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(keptImageIds, key = { idx, imgId -> "${idx}_$imgId" }) { _, imgId ->
                            Box(modifier = Modifier.size(72.dp)) {
                                TelegramImage(
                                    fileId = imgId,
                                    contentDescription = product.name,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                IconButton(
                                    onClick = { keptImageIds = keptImageIds.filterNot { it == imgId } },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove photo",
                                        tint = StockRed,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (newPhotos.isEmpty()) "Add New Photos"
                        else "${newPhotos.size} New Photo(s) Selected"
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, description, price, category, keywords, keptImageIds, newPhotos)
                },
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun ShopSetupTab(
    state: ShopUiState,
    onSaveShopSetup: (String, String, String, String, Uri?, Uri?) -> Unit
) {
    var shopName by remember { mutableStateOf(state.shopSetup.shopName) }
    var ownerName by remember { mutableStateOf(state.shopSetup.ownerName) }
    var mobile by remember { mutableStateOf(state.shopSetup.mobile) }
    var address by remember { mutableStateOf(state.shopSetup.address) }
    var logoUri by remember { mutableStateOf<Uri?>(null) }
    var bannerUri by remember { mutableStateOf<Uri?>(null) }
    var isDirty by remember { mutableStateOf(false) }

    LaunchedEffect(state.shopSetup) {
        if (!isDirty) {
            shopName = state.shopSetup.shopName
            ownerName = state.shopSetup.ownerName
            mobile = state.shopSetup.mobile
            address = state.shopSetup.address
        }
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) logoUri = uri }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) bannerUri = uri }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = shopName,
            onValueChange = { shopName = it; isDirty = true },
            label = { Text("Shop Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = ownerName,
            onValueChange = { ownerName = it; isDirty = true },
            label = { Text("Owner Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it; isDirty = true },
            label = { Text("WhatsApp Mobile Number") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it; isDirty = true },
            label = { Text("Full Shop Address") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        // Live Logo & Banner Previews
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Logo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                if (logoUri != null) {
                    AsyncImage(
                        model = logoUri,
                        contentDescription = "New shop logo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    ShopLogoBadge(logoId = state.shopSetup.logoId, size = 64.dp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Home Banner", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                if (bannerUri != null) {
                    AsyncImage(
                        model = bannerUri,
                        contentDescription = "New home banner preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    TelegramImage(
                        fileId = state.shopSetup.bannerId,
                        contentDescription = "Current home banner preview",
                        fallbackRes = R.drawable.img_hero_banner_1798275925936,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(if (logoUri != null) "Logo Selected" else "Upload Logo", maxLines = 1)
            }
            OutlinedButton(
                onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(if (bannerUri != null) "Banner Selected" else "Upload Banner", maxLines = 1)
            }
        }

        Button(
            onClick = {
                isDirty = false
                onSaveShopSetup(shopName, ownerName, mobile, address, logoUri, bannerUri)
            },
            enabled = !state.adminBusy,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_save_setup_button")
        ) {
            Text(LocalAppStrings.current.saveShopSetup)
        }
    }
}

@Composable
private fun CategoriesTab(
    state: ShopUiState,
    onAddCategory: (String, () -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    var newCategory by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newCategory,
                onValueChange = { newCategory = it },
                label = { Text("New category name") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onAddCategory(newCategory) { newCategory = "" } },
                enabled = !state.adminBusy,
                modifier = Modifier.height(52.dp)
            ) {
                Text("Add")
            }
        }
        if (state.categories.isEmpty()) {
            Text(
                text = "No categories yet. Add categories like Kirana, Snacks, Dairy, Electronics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            state.categories.forEach { cat ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(cat, style = MaterialTheme.typography.titleSmall)
                        IconButton(
                            onClick = { onDeleteCategory(cat) },
                            enabled = !state.adminBusy
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete $cat",
                                tint = StockRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeBoardTab(
    state: ShopUiState,
    onPublishNotice: (String, String, () -> Unit) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.notice != null && state.notice.hasContent) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, MarigoldYellow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = LocalAppStrings.current.currentLiveNotice,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MarigoldDark
                    )
                    Text(
                        text = state.notice.title.ifBlank { "Shop Update" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MarigoldDark
                    )
                    Text(
                        text = state.notice.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MarigoldDark.copy(alpha = 0.85f)
                    )
                }
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Announcement Title") },
            leadingIcon = { Icon(Icons.Rounded.Campaign, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text("Offer / Announcement Message") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                onPublishNotice(title, message) {
                    title = ""
                    message = ""
                }
            },
            enabled = !state.adminBusy,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(LocalAppStrings.current.publishNotice)
        }
    }
}

@Composable
private fun QaRepliesTab(
    state: ShopUiState,
    onReplyQuestion: (String, String) -> Unit
) {
    if (state.questions.isEmpty()) {
        Text(
            text = "No customer questions yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.questions.forEach { qa ->
                var draftReply by remember(qa.id, qa.reply) { mutableStateOf(qa.reply) }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (qa.productName.isNotBlank()) {
                            Text(
                                text = qa.productName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Q: ${qa.question}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "By ${qa.customerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = draftReply,
                            onValueChange = { draftReply = it },
                            label = { Text("Your reply") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { onReplyQuestion(qa.id, draftReply) },
                            enabled = !state.adminBusy,
                            modifier = Modifier
                                .align(Alignment.End)
                                .height(48.dp)
                        ) {
                            Text(LocalAppStrings.current.saveReply)
                        }
                    }
                }
            }
        }
    }
}
