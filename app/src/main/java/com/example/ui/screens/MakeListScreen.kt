package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ShopUiState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ParchiAccent
import com.example.ui.theme.ParchiBorder
import com.example.ui.theme.ParchiInk
import com.example.ui.theme.ParchiMuted
import com.example.ui.theme.ParchiPaper
import com.example.ui.theme.RoyalBlue
import com.example.util.FormatUtils
import com.example.util.LocalAppStrings
import com.example.util.ParchiGenerator
import kotlinx.coroutines.launch

@Composable
fun MakeListScreen(
    state: ShopUiState,
    onQuantityChange: (itemId: String, delta: Int) -> Unit,
    onAddCustomItem: (name: String, priceText: String, qtyText: String) -> Unit,
    onClearList: () -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var customName by remember { mutableStateOf("") }
    var customPrice by remember { mutableStateOf("") }
    var customQty by remember { mutableStateOf("1") }
    var isExporting by remember { mutableStateOf(false) }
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = LocalAppStrings.current.parchiTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = LocalAppStrings.current.parchiSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                if (state.shoppingList.isNotEmpty()) {
                    TextButton(
                        onClick = onClearList,
                        modifier = Modifier.testTag("clear_parchi_button")
                    ) {
                        Text(LocalAppStrings.current.clearSlip, color = Color.White)
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Quick Add Custom Item Card
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = s.addCustomItem,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text(s.itemNameHint) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("parchi_custom_name")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customPrice,
                                onValueChange = { customPrice = it },
                                label = { Text(s.estPrice) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parchi_custom_price")
                            )
                            OutlinedTextField(
                                value = customQty,
                                onValueChange = { customQty = it.filter { ch -> ch.isDigit() } },
                                label = { Text(s.qty) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .width(84.dp)
                                    .testTag("parchi_custom_qty")
                            )
                            Button(
                                onClick = {
                                    onAddCustomItem(customName, customPrice, customQty)
                                    customName = ""
                                    customPrice = ""
                                    customQty = "1"
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("parchi_add_custom_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.add)
                            }
                        }
                    }
                }
            }

            if (state.shoppingList.isEmpty()) {
                item {
                    EmptyStateView(
                        title = s.parchiEmptyTitle,
                        subtitle = s.parchiEmptyHint,
                        imageRes = R.drawable.img_empty_cart_1798275924480,
                        imageContentDescription = null
                    )
                }
            } else {
                // Export Actions Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isExporting) return@Button
                                isExporting = true
                                scope.launch {
                                    try {
                                        val bitmap = ParchiGenerator.renderParchiBitmap(
                                            context = context,
                                            shop = state.shopSetup,
                                            items = state.shoppingList,
                                            totalEstimate = state.listTotalEstimate
                                        )
                                        val result = ParchiGenerator.saveParchiToGallery(context, bitmap)
                                        if (result.isSuccess) {
                                            onShowMessage("Parchi saved to Gallery (Pictures/ApniDukan)!", false)
                                        } else {
                                            onShowMessage(
                                                result.exceptionOrNull()?.message ?: "Could not save Parchi image.",
                                                true
                                            )
                                        }
                                    } catch (e: Exception) {
                                        onShowMessage(e.message ?: "Failed to generate Parchi.", true)
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            enabled = !isExporting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ParchiAccent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("download_parchi_button")
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.savePng, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (isExporting) return@OutlinedButton
                                isExporting = true
                                scope.launch {
                                    try {
                                        val bitmap = ParchiGenerator.renderParchiBitmap(
                                            context = context,
                                            shop = state.shopSetup,
                                            items = state.shoppingList,
                                            totalEstimate = state.listTotalEstimate
                                        )
                                        val result = ParchiGenerator.saveParchiToCacheForSharing(context, bitmap)
                                        val uri = result.getOrNull()
                                        if (uri != null) {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_TEXT, "Saman Ki Parchi — ${state.shopSetup.shopName}")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Parchi"))
                                        } else {
                                            onShowMessage("Could not prepare Parchi for sharing.", true)
                                        }
                                    } catch (e: Exception) {
                                        onShowMessage(e.message ?: "Failed to share Parchi.", true)
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            enabled = !isExporting,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_parchi_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.share, maxLines = 1)
                        }
                    }
                }

                // Traditional Indian Receipt ("Parchi") Preview Card
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ParchiPaper),
                        border = BorderStroke(1.5.dp, ParchiBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parchi_receipt_card")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Top traditional saffron accent bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .background(ParchiAccent)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ShopLogoBadge(logoId = state.shopSetup.logoId, size = 56.dp)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = state.shopSetup.shopName.ifBlank { "Apni Dukan" },
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ParchiInk,
                                    textAlign = TextAlign.Center
                                )
                                if (state.shopSetup.ownerName.isNotBlank()) {
                                    Text(
                                        text = "Prop: ${state.shopSetup.ownerName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ParchiMuted
                                    )
                                }
                                if (state.shopSetup.mobile.isNotBlank()) {
                                    Text(
                                        text = "Ph: ${state.shopSetup.mobile}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ParchiMuted
                                    )
                                }
                                if (state.shopSetup.address.isNotBlank()) {
                                    Text(
                                        text = state.shopSetup.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ParchiMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Spacer(Modifier.height(12.dp))
                                DashedDivider(color = ParchiBorder)
                                Spacer(Modifier.height(10.dp))

                                Text(
                                    text = "★ SAMAN KI PARCHI ★",
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = ParchiAccent
                                )
                                Text(
                                    text = "Date: ${FormatUtils.shortDate()}",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    color = ParchiMuted
                                )

                                Spacer(Modifier.height(10.dp))
                                DashedDivider(color = ParchiBorder)
                                Spacer(Modifier.height(8.dp))

                                // Table Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "ITEM",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = ParchiInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "QTY",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = ParchiInk,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(104.dp)
                                    )
                                    Text(
                                        text = "AMT",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = ParchiInk,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(70.dp)
                                    )
                                }

                                Spacer(Modifier.height(6.dp))
                                DashedDivider(color = ParchiBorder)
                                Spacer(Modifier.height(6.dp))

                                state.shoppingList.forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}. ${item.name}",
                                            fontFamily = JetBrainsMono,
                                            fontSize = 12.sp,
                                            color = ParchiInk,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.width(104.dp)
                                        ) {
                                            IconButton(
                                                onClick = { onQuantityChange(item.id, -1) },
                                                modifier = Modifier.testTag("parchi_dec_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Remove,
                                                    contentDescription = stringResource(R.string.cd_decrease_qty),
                                                    tint = ParchiAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = "${item.quantity}",
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = ParchiInk
                                            )
                                            IconButton(
                                                onClick = { onQuantityChange(item.id, 1) },
                                                modifier = Modifier.testTag("parchi_inc_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = stringResource(R.string.cd_increase_qty),
                                                    tint = ParchiInk,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (item.price > 0) FormatUtils.formatRupee(item.subtotal) else "—",
                                            fontFamily = JetBrainsMono,
                                            fontSize = 12.sp,
                                            color = ParchiInk,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.width(70.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                DashedDivider(color = ParchiBorder)
                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.totalEstimate,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = ParchiInk
                                    )
                                    Text(
                                        text = FormatUtils.formatRupee(state.listTotalEstimate),
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = ParchiAccent
                                    )
                                }

                                Spacer(Modifier.height(10.dp))
                                DashedDivider(color = ParchiBorder)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = s.parchiThanks,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchiMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
