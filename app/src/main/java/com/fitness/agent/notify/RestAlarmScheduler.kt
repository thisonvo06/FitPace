package com.fitness.agent.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock

/**
 * 用系统闹钟实现息屏可达的到点提醒（TDD 4.1）。
 * ViewModel 里的协程只负责刷新 UI；到点通知由本类注册的广播在唤醒后发出。
 */
class RestAlarmScheduler(context: Context) {

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    /** @param remainingMs 距到点的毫秒数；@param nextSetNumber 提醒文案里的下一组序号 */
    fun schedule(remainingMs: Long, nextSetNumber: Int) {
        if (remainingMs <= 0L) return
        val triggerAt = System.currentTimeMillis() + remainingMs
        val pi = pendingIntent(nextSetNumber)
        if (canScheduleExact()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            // 未授予精确闹钟权限时降级：仍能在 Doze 下触发，但可能被系统延后数分钟
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancel() {
        alarmManager.cancel(pendingIntent(lastScheduledNextSet ?: DEFAULT_NEXT_SET))
    }

    /** 系统未授予精确闹钟权限时降级为不精确闹钟（可能被合并延后）。 */
    fun canScheduleExact(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    private var lastScheduledNextSet: Int? = null

    private fun pendingIntent(nextSetNumber: Int): PendingIntent {
        lastScheduledNextSet = nextSetNumber
        val intent = Intent(appContext, RestAlarmReceiver::class.java).apply {
            putExtra(EXTRA_NEXT_SET, nextSetNumber)
        }
        return PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val EXTRA_NEXT_SET = "com.fitness.agent.extra.NEXT_SET"
        private const val REQUEST_CODE = 4201
        private const val DEFAULT_NEXT_SET = 0
    }
}
