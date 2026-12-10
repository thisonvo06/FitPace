package com.fitness.agent.notify

import android.content.Context
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import com.fitness.agent.R

/** 组间歇到点提醒的唯一出口：闹钟回调与前台到点都走这里，避免重复发。 */
object RestNotifier {
    const val CHANNEL_ID = "rest_timer"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "组间歇", NotificationManager.IMPORTANCE_HIGH)
                .apply {
                    description = "组间歇倒计时结束提醒"
                    vibrationPattern = longArrayOf(0, 500, 200, 500)
                },
        )
    }

    fun notifyRestOver(context: Context, nextSetNumber: Int?) {
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rest_notification)
            .setContentTitle("组间歇结束")
            .setContentText(nextSetNumber?.let { "可以开始第 $it 组了" } ?: "可以开始下一组了")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }
}
