package com.liquidvelo.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.liquidvelo.app.MainActivity
import com.liquidvelo.app.R
import java.util.Locale

class CyclingTrackingService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "h_ride_tracking_channel_v67"
        const val NOTIFICATION_ID = 1001

        @Volatile
        var isServiceRunning: Boolean = false

        fun startService(context: Context) {
            try {
                val appContext = context.applicationContext
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                ensureChannel(nm)
                isServiceRunning = true
                nm.notify(NOTIFICATION_ID, buildSafeNotification(appContext, 0f, 0.0, 0L))
            } catch (t: Throwable) {
                t.printStackTrace()
            }
        }

        fun updateMetrics(context: Context, speedKmh: Float, distanceKm: Double, elapsedSeconds: Long) {
            if (!isServiceRunning) return
            try {
                val appContext = context.applicationContext
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                nm.notify(NOTIFICATION_ID, buildSafeNotification(appContext, speedKmh, distanceKm, elapsedSeconds))
            } catch (t: Throwable) {
                t.printStackTrace()
            }
        }

        fun stopService(context: Context) {
            isServiceRunning = false
            try {
                val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
            } catch (t: Throwable) {
                t.printStackTrace()
            }
        }

        private fun ensureChannel(nm: NotificationManager) {
            runCatching {
                nm.deleteNotificationChannel("h_ride_tracking_channel_v1")
                nm.deleteNotificationChannel("h_ride_tracking_channel_v2")
                nm.deleteNotificationChannel("h_ride_tracking_channel_v3")
            }
            val channel = NotificationChannel(
                CHANNEL_ID,
                "H RIDE 骑行实时遥测",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "在锁屏与后台实时通知骑行速度与里程"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }

        private fun getAppIconBitmap(context: Context): Bitmap? {
            return runCatching {
                val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) ?: return null
                val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 192
                val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 192
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bitmap
            }.getOrNull()
        }

        private fun buildSafeNotification(
            context: Context,
            speedKmh: Float,
            distanceKm: Double,
            elapsedSeconds: Long
        ): Notification {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val hours = elapsedSeconds / 3600L
            val minutes = (elapsedSeconds % 3600L) / 60L
            val seconds = elapsedSeconds % 60L
            val timeStr = if (hours > 0L) {
                String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02d:%02d:%02d", minutes, seconds)
            }

            val contentText = String.format(
                Locale.US,
                "速度 %04.1f km/h  ·  里程 %.2f km  ·  耗时 %s",
                speedKmh.coerceAtLeast(0f),
                distanceKm.coerceAtLeast(0.0),
                timeStr
            )

            val largeIcon = getAppIconBitmap(context)
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setContentTitle("H RIDE · 正在骑行记录")
                .setContentText(contentText)
                .setSmallIcon(R.drawable.ic_stat_notification)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_WORKOUT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

            if (largeIcon != null) {
                builder.setLargeIcon(largeIcon)
            }
            return builder.build()
        }
    }
}
