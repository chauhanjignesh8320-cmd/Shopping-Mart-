package com.example.ui.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PaymentMethod
import com.example.data.StoreOrder
import com.example.ui.screens.formatRupees

object OrderNotifier {
    const val CHANNEL_ID = "new_orders_channel"
    const val EXTRA_OPEN_ORDERS = "extra_open_orders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "New Customer Orders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Instant sound & banner alerts when a customer places an order."
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 250L, 120L, 250L)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showNewOrderNotification(context: Context, order: StoreOrder, orderProfit: Double) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ORDERS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            order.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val paymentLabel = PaymentMethod.fromRaw(order.paymentMethod).label
        val title = "New Order #${order.orderNumber} • ${formatRupees(order.sellingTotal)}"
        val shortBody = "${order.customerName} (${order.customerPhone}) — ${order.itemSummary}"
        val bigBody = buildString {
            appendLine("Customer: ${order.customerName}")
            appendLine("Mobile: ${order.customerPhone}")
            appendLine("Items: ${order.itemSummary}")
            appendLine("Payment: $paymentLabel • Total: ${formatRupees(order.sellingTotal)}")
            appendLine("Profit: +${formatRupees(orderProfit)}")
            append("Address: ${order.deliveryAddress}")
        }

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_order)
            .setContentTitle(title)
            .setContentText(shortBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0L, 250L, 120L, 250L))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(order.id.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime; ignore gracefully
        }
    }
}
