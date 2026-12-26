package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CartItem
import com.example.ui.ShopUiState
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.WhatsAppGreen
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings
import java.net.URLEncoder

@Composable
fun CartScreen(
    state: ShopUiState,
    onQuantityChange: (productId: String, delta: Int) -> Unit,
    onRemoveItem: (productId: String) -> Unit,
    onClearCart: () -> Unit,
    onSaveDeliveryInfo: (name: String, mobile: String, address: String) -> Unit,
    onBrowseHome: () -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(state.deliveryInfo.name) }
    var mobile by remember { mutableStateOf(state.deliveryInfo.mobile) }
    var address by remember { mutableStateOf(state.deliveryInfo.address) }
    var hydrated by remember { mutableStateOf(false) }

    // Hydrate saved delivery info once without resetting cursor while typing
    LaunchedEffect(state.deliveryInfo) {
        if (!hydrated && (state.deliveryInfo.name.isNotBlank() || state.deliveryInfo.mobile.isNotBlank() || state.deliveryInfo.address.isNotBlank())) {
            if (name.isBlank()) name = state.deliveryInfo.name
            if (mobile.isBlank()) mobile = state.deliveryInfo.mobile
            if (address.isBlank()) address = state.deliveryInfo.address
            hydrated = true
        }
    }

    val s = LocalAppStrings.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = RoyalBlue,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = s.cartTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "${state.cartCount} ${s.totalItems}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                if (state.cart.isNotEmpty()) {
                    TextButton(
                        onClick = onClearCart,
                        modifier = Modifier.testTag("clear_cart_button")
                    ) {
                        Text(s.clearAll, color = Color.White)
                    }
                }
            }
        }

        if (state.cart.isEmpty()) {
            EmptyStateView(
                title = s.cartEmptyTitle,
                subtitle = s.cartEmptyHint,
                imageRes = R.drawable.img_empty_cart_1798275924480,
                imageContentDescription = stringResource(R.string.cd_empty_cart),
                actionLabel = s.browseProducts,
                onAction = onBrowseHome,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = state.cart,
                    key = { idx, item -> "${idx}_${item.productId}" }
                ) { _, item ->
                    CartItemRow(
                        item = item,
                        onDecrement = { onQuantityChange(item.productId, -1) },
                        onIncrement = { onQuantityChange(item.productId, 1) },
                        onRemove = { onRemoveItem(item.productId) }
                    )
                }

                // Bill Summary
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = s.billSummary,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = s.totalItems,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${state.cartCount}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.totalBill,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = FormatUtils.formatRupee(state.cartTotal),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Delivery Details & WhatsApp Order
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = s.deliveryDetails,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    onSaveDeliveryInfo(it, mobile, address)
                                },
                                label = { Text(s.yourName) },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cart_name_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = mobile,
                                onValueChange = {
                                    mobile = it
                                    onSaveDeliveryInfo(name, it, address)
                                },
                                label = { Text(s.mobileNumber) },
                                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cart_mobile_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = address,
                                onValueChange = {
                                    address = it
                                    onSaveDeliveryInfo(name, mobile, it)
                                },
                                label = { Text(s.deliveryAddress) },
                                leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cart_address_input")
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    if (name.isBlank() || mobile.filter { it.isDigit() }.length < 10 || address.isBlank()) {
                                        val msg = if (s.language == com.example.util.AppLanguage.HINDI) {
                                            "कृपया अपना नाम, 10 अंकों का मोबाइल नंबर और पूरा पता भरें।"
                                        } else {
                                            "Please fill your Name, 10-digit Mobile, and Address."
                                        }
                                        onShowMessage(msg, true)
                                        return@Button
                                    }
                                    val shopPhone = FormatUtils.sanitizePhoneForWhatsApp(state.shopSetup.mobile)
                                    val msg = FormatUtils.buildWhatsAppOrderMessage(
                                        shop = state.shopSetup,
                                        items = state.cart,
                                        delivery = state.deliveryInfo.copy(name = name, mobile = mobile, address = address),
                                        total = state.cartTotal
                                    )
                                    try {
                                        if (shopPhone.length >= 10) {
                                            val encoded = URLEncoder.encode(msg, "UTF-8").replace("+", "%20")
                                            val url = "https://wa.me/$shopPhone?text=$encoded"
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            context.startActivity(intent)
                                        } else {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Send Order"))
                                        }
                                    } catch (_: Exception) {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Send Order"))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppGreen,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("order_whatsapp_button")
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = s.orderOnWhatsApp,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelegramImage(
                fileId = item.imageId.ifBlank { null },
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${FormatUtils.formatRupee(item.price)} ${LocalAppStrings.current.eachSuffix}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuantityStepper(
                        quantity = item.quantity,
                        onDecrement = onDecrement,
                        onIncrement = onIncrement,
                        testTagPrefix = "cart_${item.productId}"
                    )
                    Text(
                        text = FormatUtils.formatRupee(item.subtotal),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("cart_remove_${item.productId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_remove_item),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
