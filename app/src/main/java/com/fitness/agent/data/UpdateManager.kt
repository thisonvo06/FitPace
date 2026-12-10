package com.fitness.agent.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.fitness.agent.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** 一次更新检查的结果。 */
data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val downloadUrl: String,
    val notes: String,
)

/**
 * 应用内更新：检查 GitHub 最新 Release → 系统下载器下载 APK → 调起安装界面。
 * 所有失败都静默降级（返回 null / Toast 提示），不影响离线使用。
 */
object UpdateManager {
    const val LATEST_APK_URL: String = BuildConfig.LATEST_APK_URL
    private const val CHECK_URL = "https://api.github.com/repos/thisonvo06/FitPace/releases/latest"
    private const val APK_FILE = "FitPace-release.apk"
    private const val DOWNLOAD_DIR = "download"

    private const val PREF_NAME = "update_state"
    private const val KEY_LAST_CHECK = "last_check_ms"
    private const val CHECK_INTERVAL_MS = 30 * 60 * 1000L

    /** 未配置真实地址时不跳转，避免用户打开占位链接。 */
    fun isConfigured(): Boolean =
        LATEST_APK_URL.isNotBlank() && !LATEST_APK_URL.contains("example.com", ignoreCase = true)

    /** 第一步保留的备用入口：直接用浏览器打开下载页。 */
    fun openLatest(context: Context) {
        if (!isConfigured()) {
            Toast.makeText(
                context,
                "尚未配置下载地址：请在 local.properties 写入 latestApkUrl=https://你的域名/latest.apk",
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(LATEST_APK_URL))
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "无法打开浏览器：${it.message ?: "未知错误"}", Toast.LENGTH_SHORT).show()
        }
    }

    /** 启动时检查；30 分钟内查过就跳过，避免频繁打 GitHub API。 */
    suspend fun checkIfNeeded(context: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)
        if (now - last < CHECK_INTERVAL_MS) return@withContext null

        val info = checkNow()
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
        info
    }

    /** 忽略缓存、立即检查（「检查更新」按钮用）。 */
    suspend fun checkNow(): UpdateInfo? = withContext(Dispatchers.IO) {
        val text = try {
            val conn = URL(CHECK_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 5000
            conn.readTimeout = 5000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "FitPace-Android")
            conn.inputStream.use { it.bufferedReader(Charsets.UTF_8).readText() }
        } catch (t: Throwable) {
            return@withContext null
        }
        parseRelease(text)
    }

    /** 纯解析，便于 JVM 单测；版本号从 tag 与 assets 里取。 */
    fun parseRelease(text: String): UpdateInfo? {
        return try {
            val root = JSONObject(text)
            if (root.optBoolean("draft") || root.optBoolean("prerelease")) return null
        val tag = root.optString("tag_name").removePrefix("v")
        val code = versionCode(tag)
        // 与当前版本名按语义版本比较（Gradle 的 versionCode 是另一套自增计数，不能混用）
        if (code <= versionCode(BuildConfig.VERSION_NAME)) return null

            val assets = root.optJSONArray("assets") ?: return null
            var url: String? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name") == APK_FILE) {
                    url = a.optString("browser_download_url")
                    break
                }
            }
            if (url.isNullOrBlank()) return null

            UpdateInfo(
                versionName = tag,
                versionCode = code,
                downloadUrl = url,
                notes = root.optString("body").ifBlank { "修复若干问题，优化动作示范体验。" },
            )
        } catch (t: Throwable) {
            null
        }
    }

    /** v0.2.5 → 205，按语义版本展开成可比较整数。 */
    fun versionCode(tag: String): Int {
        val parts = tag.removePrefix("v").split(".").map { it.toIntOrNull() ?: return 0 }
        if (parts.isEmpty() || parts.size > 3) return 0
        var code = 0
        parts.forEach { code = code * 100 + it.coerceIn(0, 99) }
        repeat(3 - parts.size) { code *= 100 }
        return code
    }

    /** 用系统 DownloadManager 下载，完成广播由 ApkDownloadReceiver 接收。 */
    fun startDownload(context: Context, info: UpdateInfo): Long {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), DOWNLOAD_DIR)
        if (!dir.exists()) dir.mkdirs()
        val target = File(dir, APK_FILE)
        if (target.exists()) target.delete()

        val request = DownloadManager.Request(Uri.parse(info.downloadUrl)).apply {
            setTitle("FitPace ${info.versionName} 更新")
            setDescription("正在下载安装包")
            setMimeType("application/vnd.android.package-archive")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationUri(Uri.fromFile(target))
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = dm.enqueue(request)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putLong("download_id", id).apply()
        return id
    }

    /** 下载完成回调：校验状态后调起安装界面。 */
    fun onDownloadComplete(context: Context, downloadId: Long) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (prefs.getLong("download_id", -1L) != downloadId) return

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = dm.query(DownloadManager.Query().setFilterById(downloadId))
        val status = cursor?.use { c ->
            if (c.moveToFirst()) c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            else DownloadManager.STATUS_FAILED
        } ?: DownloadManager.STATUS_FAILED

        if (status != DownloadManager.STATUS_SUCCESSFUL) {
            Toast.makeText(context, "更新包下载失败，请稍后重试", Toast.LENGTH_LONG).show()
            return
        }
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), DOWNLOAD_DIR)
        val apk = File(dir, APK_FILE)
        if (!apk.exists()) {
            Toast.makeText(context, "更新包丢失，请重新下载", Toast.LENGTH_LONG).show()
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        install(context, uri)
    }

    /** 调起系统安装界面。Android 8+ 需用户允许「安装未知应用」。 */
    fun install(context: Context, uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(context, "请先允许 FitPace 安装未知来源应用", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "无法打开安装界面：${it.message ?: "未知错误"}", Toast.LENGTH_LONG).show()
        }
    }
}
