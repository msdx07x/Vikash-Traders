package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.ShopConfig
import com.example.data.ShopSetup
import com.example.data.ShoppingListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ParchiGenerator {
    suspend fun renderParchiBitmap(
        context: Context,
        shop: ShopSetup,
        items: List<ShoppingListItem>,
        totalEstimate: Double
    ): Bitmap = withContext(Dispatchers.IO) {
        val width = 1080
        val padding = 64f
        val contentWidth = width - padding * 2f

        val logoBitmap = loadLogoBitmap(context, shop.logoId)

        val inkColor = Color.parseColor("#221E18")
        val mutedColor = Color.parseColor("#6B6254")
        val accentColor = Color.parseColor("#B33F14")
        val paperColor = Color.parseColor("#FFFDF5")
        val borderColor = Color.parseColor("#D8CCB2")

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 27f
            typeface = Typeface.DEFAULT
            textAlign = Paint.Align.CENTER
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 28f
            typeface = Typeface.MONOSPACE
        }
        val monoBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 30f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 3f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 4f
            style = Paint.Style.STROKE
        }

        val shopNameText = shop.shopName.ifBlank { "Apni Dukan" }
        val shopNameLayout = StaticLayout.Builder.obtain(
            shopNameText,
            0,
            shopNameText.length,
            TextPaint(titlePaint).apply { textAlign = Paint.Align.LEFT },
            (contentWidth - 20f).toInt()
        ).setAlignment(Layout.Alignment.ALIGN_CENTER).build()

        val addrLayout = if (shop.address.isNotBlank()) {
            StaticLayout.Builder.obtain(
                shop.address,
                0,
                shop.address.length,
                TextPaint(subtitlePaint).apply { textAlign = Paint.Align.LEFT },
                (contentWidth - 40f).toInt()
            ).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        } else {
            null
        }

        // Pre-measure height dynamically based on item list wrapping
        val itemNameWidth = (contentWidth * 0.54f).toInt()
        val itemLayouts = items.mapIndexed { idx, item ->
            val label = "${idx + 1}. ${item.name}"
            val layout = StaticLayout.Builder.obtain(
                label, 0, label.length, monoPaint, itemNameWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1f)
                .build()
            item to layout
        }

        var calculatedHeight = 88f // top outer margin + top inner padding
        calculatedHeight += if (logoBitmap != null) 140f else 16f
        calculatedHeight += shopNameLayout.height.toFloat() + 18f
        if (shop.ownerName.isNotBlank()) calculatedHeight += 38f
        if (shop.mobile.isNotBlank()) calculatedHeight += 38f
        if (addrLayout != null) calculatedHeight += addrLayout.height.toFloat() + 26f
        calculatedHeight += 108f // Parchi title + date + divider
        calculatedHeight += 56f // table header
        itemLayouts.forEach { (_, layout) ->
            calculatedHeight += layout.height.toFloat().coerceAtLeast(42f) + 22f
        }
        calculatedHeight += 170f // total + footer
        calculatedHeight += 80f // bottom padding

        val height = calculatedHeight.toInt().coerceAtLeast(780)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Subtle warm outer frame + ivory receipt sheet
        canvas.drawColor(Color.parseColor("#ECE5D5"))
        val cardRect = RectF(28f, 28f, width - 28f, height - 28f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paperColor }
        canvas.drawRoundRect(cardRect, 28f, 28f, cardPaint)
        canvas.drawRoundRect(cardRect, 28f, 28f, borderPaint)

        // Top saffron stripe
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, 44f), 28f, 28f, stripePaint)
        canvas.drawRect(28f, 36f, width - 28f, 46f, stripePaint)

        var y = 84f

        // Logo
        if (logoBitmap != null) {
            val logoSize = 112
            val scaled = Bitmap.createScaledBitmap(logoBitmap, logoSize, logoSize, true)
            val left = (width - logoSize) / 2f
            canvas.drawBitmap(scaled, left, y, null)
            if (scaled !== logoBitmap) scaled.recycle()
            y += logoSize + 24f
        } else {
            y += 12f
        }

        // Shop Info Header (wrapped safely)
        canvas.save()
        canvas.translate(padding + 10f, y)
        shopNameLayout.draw(canvas)
        canvas.restore()
        y += shopNameLayout.height + 16f

        if (shop.ownerName.isNotBlank()) {
            canvas.drawText("Prop: ${shop.ownerName}", width / 2f, y + 24f, subtitlePaint)
            y += 38f
        }
        if (shop.mobile.isNotBlank()) {
            canvas.drawText("Ph / WhatsApp: ${shop.mobile}", width / 2f, y + 24f, subtitlePaint)
            y += 38f
        }
        if (addrLayout != null) {
            canvas.save()
            canvas.translate(padding + 20f, y + 4f)
            addrLayout.draw(canvas)
            canvas.restore()
            y += addrLayout.height + 24f
        }

        // Dashed line
        canvas.drawLine(padding, y, width - padding, y, dashPaint)
        y += 36f

        canvas.drawText("★ SAMAN KI PARCHI ★", width / 2f, y, badgePaint)
        y += 34f
        canvas.drawText("Date: ${FormatUtils.todayDate()}", width / 2f, y, subtitlePaint)
        y += 28f

        canvas.drawLine(padding, y, width - padding, y, dashPaint)
        y += 36f

        // Table headers
        val qtyX = padding + contentWidth * 0.64f
        val amtX = width - padding
        val amtPaint = TextPaint(monoBoldPaint).apply { textAlign = Paint.Align.RIGHT }
        val qtyPaint = TextPaint(monoBoldPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("ITEM", padding, y, monoBoldPaint)
        canvas.drawText("QTY", qtyX, y, qtyPaint)
        canvas.drawText("AMT", amtX, y, amtPaint)
        y += 18f
        canvas.drawLine(padding, y, width - padding, y, dashPaint)
        y += 26f

        // Rows
        val rowAmtPaint = TextPaint(monoPaint).apply { textAlign = Paint.Align.RIGHT }
        val rowQtyPaint = TextPaint(monoPaint).apply { textAlign = Paint.Align.CENTER }
        itemLayouts.forEach { (item, layout) ->
            canvas.save()
            canvas.translate(padding, y)
            layout.draw(canvas)
            canvas.restore()

            val textY = y + 28f
            canvas.drawText("× ${item.quantity}", qtyX, textY, rowQtyPaint)
            val amtText = if (item.price > 0) FormatUtils.formatRupee(item.subtotal) else "—"
            canvas.drawText(amtText, amtX, textY, rowAmtPaint)

            y += layout.height.toFloat().coerceAtLeast(42f) + 18f
        }

        y += 6f
        canvas.drawLine(padding, y, width - padding, y, dashPaint)
        y += 44f

        // Total Estimate
        val totalLabelPaint = TextPaint(monoBoldPaint).apply { textSize = 36f }
        val totalAmtPaint = TextPaint(monoBoldPaint).apply {
            textSize = 38f
            color = accentColor
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("TOTAL ESTIMATE", padding, y, totalLabelPaint)
        canvas.drawText(FormatUtils.formatRupee(totalEstimate), amtX, y, totalAmtPaint)
        y += 40f
        canvas.drawLine(padding, y, width - padding, y, dashPaint)
        y += 44f

        canvas.drawText("Thank you for shopping with us!", width / 2f, y, subtitlePaint)
        y += 30f
        canvas.drawText(
            "Items: ${items.sumOf { it.quantity }} • Estimate only",
            width / 2f,
            y,
            TextPaint(subtitlePaint).apply { textSize = 22f }
        )

        bitmap
    }

    suspend fun saveParchiToGallery(context: Context, bitmap: Bitmap): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val filename = "Parchi_${System.currentTimeMillis()}.png"
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ApniDukan")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to create image entry in Gallery."))

                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        resolver.delete(uri, null, null)
                        return@withContext Result.failure(IllegalStateException("Failed to compress Parchi PNG."))
                    }
                } ?: run {
                    resolver.delete(uri, null, null)
                    return@withContext Result.failure(IllegalStateException("Unable to write to Gallery."))
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
                Result.success(uri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun saveParchiToCacheForSharing(context: Context, bitmap: Bitmap): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "parchi").apply { mkdirs() }
                val file = File(dir, "saman_ki_parchi_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        return@withContext Result.failure(IllegalStateException("Failed to create shareable Parchi image."))
                    }
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                Result.success(uri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private suspend fun loadLogoBitmap(context: Context, logoId: String): Bitmap? {
        val url = ShopConfig.imageUrl(logoId) ?: return null
        return try {
            val loader = Coil.imageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .size(160, 160)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) result.drawable.toBitmap() else null
        } catch (_: Exception) {
            null
        }
    }
}
