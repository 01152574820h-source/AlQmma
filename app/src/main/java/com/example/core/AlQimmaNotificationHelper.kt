package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppNotificationCategory
import com.example.data.AppNotificationItem

object AlQimmaNotificationHelper {
    private const val CHANNEL_SOCIAL = "alqimma_social"
    private const val CHANNEL_CONTENT = "alqimma_content"
    private const val CHANNEL_ADMIN = "alqimma_admin"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val social = NotificationChannel(
            CHANNEL_SOCIAL,
            "الأصدقاء والرسائل الخاصة",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "طلبات الصداقة، قبول الطلبات، والرسائل الخاصة"
        }
        val content = NotificationChannel(
            CHANNEL_CONTENT,
            "المحاضرات والملفات والامتحانات",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "إشعارات الدروس والملفات والمنشورات الجديدة"
        }
        val admin = NotificationChannel(
            CHANNEL_ADMIN,
            "إعلانات الإدارة والدعم",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "إعلانات مالك منصة القمة وردود الدعم الفني"
        }
        manager.createNotificationChannels(listOf(social, content, admin))
    }

    fun showNotification(context: Context, item: AppNotificationItem) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val channelId = when (item.category) {
            AppNotificationCategory.FRIENDS,
            AppNotificationCategory.DIRECT_MESSAGE -> CHANNEL_SOCIAL
            AppNotificationCategory.ADMIN,
            AppNotificationCategory.APP_UPDATE -> CHANNEL_ADMIN
            else -> CHANNEL_CONTENT
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            item.id.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_alqimma_logo)
            .setContentTitle(item.title)
            .setContentText(item.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(item.body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(
                if (channelId == CHANNEL_CONTENT) NotificationCompat.PRIORITY_DEFAULT
                else NotificationCompat.PRIORITY_HIGH
            )
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(item.id.hashCode(), notification)
        }
    }
}
