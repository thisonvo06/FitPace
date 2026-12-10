package com.fitness.agent.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 息屏可达的到点提醒入口：由 AlarmManager 在目标时刻唤醒投递。
 * 应用协程在 Doze 下会被冻结，所以提醒不能依赖 ViewModel 里的定时器。
 */
class RestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val nextSet = intent.getIntExtra(RestAlarmScheduler.EXTRA_NEXT_SET, -1)
        RestNotifier.notifyRestOver(context, if (nextSet > 0) nextSet else null)
    }
}
