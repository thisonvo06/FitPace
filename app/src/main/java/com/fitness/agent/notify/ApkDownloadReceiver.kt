package com.fitness.agent.notify

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fitness.agent.data.UpdateManager

/** 系统下载完成广播：转交给 UpdateManager 校验并调起安装界面。 */
class ApkDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        if (id < 0) return
        UpdateManager.onDownloadComplete(context, id)
    }
}
