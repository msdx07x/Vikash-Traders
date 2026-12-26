package com.example.util

import com.example.data.CartItem
import com.example.data.DeliveryInfo
import com.example.data.ShopSetup
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val indianCurrencyFormat = object : ThreadLocal<NumberFormat>() {
        override fun initialValue(): NumberFormat =
            NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                maximumFractionDigits = 2
                minimumFractionDigits = 0
            }
    }

    private val fullDateFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("en", "IN"))
    }

    private val shortDateFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy", Locale("en", "IN"))
    }

    fun formatRupee(amount: Double): String {
        val clean = if (!amount.isFinite() || amount < 0.0) 0.0 else amount
        val formatter = indianCurrencyFormat.get() ?: NumberFormat.getNumberInstance(Locale("en", "IN"))
        return "₹${formatter.format(clean)}"
    }

    fun todayDate(): String {
        val fmt = fullDateFormat.get() ?: SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("en", "IN"))
        return fmt.format(Date())
    }

    fun shortDate(): String {
        val fmt = shortDateFormat.get() ?: SimpleDateFormat("dd MMM yyyy", Locale("en", "IN"))
        return fmt.format(Date())
    }

    fun sanitizePhoneForWhatsApp(rawMobile: String): String {
        val digits = rawMobile.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun buildWhatsAppOrderMessage(
        shop: ShopSetup,
        items: List<CartItem>,
        delivery: DeliveryInfo,
        total: Double
    ): String {
        val sb = StringBuilder()
        sb.append("*New Order — ${shop.shopName}*\n")
        sb.append("Date: ${todayDate()}\n")
        sb.append("──────────────────\n")
        items.forEachIndexed { index, item ->
            sb.append("${index + 1}. ${item.name} × ${item.quantity} = ${formatRupee(item.subtotal)}\n")
        }
        sb.append("──────────────────\n")
        sb.append("*Total Bill: ${formatRupee(total)}*\n\n")
        sb.append("*Customer Details:*\n")
        sb.append("Name: ${delivery.name.trim()}\n")
        sb.append("Mobile: ${delivery.mobile.trim()}\n")
        sb.append("Address: ${delivery.address.trim()}")
        return sb.toString()
    }
}
