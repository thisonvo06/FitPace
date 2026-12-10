package com.fitness.agent.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 本地备份与导出（PRD F3）：全部写入系统「下载」目录，不需要任何权限、不联网。
 * - exportDatabase：与 Web 端同构的 SQLite 单文件，可直接互换；
 * - exportTrainingCsv / exportDietCsv / exportWellnessCsv：便于 Excel 查看的明细。
 */
object BackupManager {

    private fun stamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date())

    fun exportDatabase(context: Context, database: AppDatabase): String {
        // WAL 模式先做一次 checkpoint，避免最近写入还留在 -wal 文件里
        database.openHelper.writableDatabase.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
        val file = context.getDatabasePath("fitness_agent.db")
        return saveToDownloads(context, "FitPace_备份_${stamp()}.db", "application/octet-stream") { out ->
            file.inputStream().use { input -> input.copyTo(out) }
        }
    }

    fun exportTrainingCsv(context: Context, database: AppDatabase): String {
        val db = database.openHelper.readableDatabase
        val sb = StringBuilder("\uFEFF日期,会话,计划,动作,组序号,重量kg,次数,容量kg,自重,来源\n")
        val sessions = mutableMapOf<Long, Pair<String, String>>()
        db.query("SELECT id, title, planLabel FROM workout_session").use { c ->
            while (c.moveToNext()) {
                sessions[c.getLong(0)] = c.getString(1) to c.getString(2)
            }
        }
        db.query(
            "SELECT date, exerciseName, setNumber, weightKg, reps, isBodyweight, source, sessionId " +
                "FROM exercise_log ORDER BY date ASC, id ASC",
        ).use { c ->
            while (c.moveToNext()) {
                val date = c.getString(0)
                val name = c.getString(1)
                val setNo = c.getInt(2)
                val weight = c.getDouble(3)
                val reps = c.getInt(4)
                val bodyweight = c.getInt(5) != 0
                val source = c.getString(6)
                val sessionId = if (c.isNull(7)) -1L else c.getLong(7)
                val session = sessions[sessionId]
                sb.append(csv(date)).append(',')
                    .append(csv(session?.first ?: "历史记录")).append(',')
                    .append(csv(session?.second ?: "")).append(',')
                    .append(csv(name)).append(',')
                    .append(setNo).append(',')
                    .append(round2(weight)).append(',')
                    .append(reps).append(',')
                    .append(round2(weight * reps)).append(',')
                    .append(if (bodyweight) "是" else "否").append(',')
                    .append(csv(source)).append('\n')
            }
        }
        return saveToDownloads(context, "FitPace_训练记录_${stamp()}.csv", "text/csv") { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    fun exportDietCsv(context: Context, database: AppDatabase): String {
        val db = database.openHelper.readableDatabase
        val sb = StringBuilder("\uFEFF日期,餐次,食物,数量,单位,热量kcal,蛋白g,碳水g,脂肪g,来源\n")
        db.query(
            "SELECT date, foodName, quantity, caloriesPerBasis, proteinPerBasis, carbsPerBasis, " +
                "fatPerBasis, measureType, unitName, mealType, source FROM food_log ORDER BY date ASC, id ASC",
        ).use { c ->
            while (c.moveToNext()) {
                val quantity = c.getDouble(2)
                val measure = c.getString(7)
                val unit = c.getString(8)
                val factor = if (measure == MeasureType.COUNT) quantity else quantity / 100.0
                val unitLabel = if (measure == MeasureType.COUNT) unit.ifEmpty { "份" } else "g"
                sb.append(csv(c.getString(0))).append(',')
                    .append(csv(MealType.label(c.getString(9)))).append(',')
                    .append(csv(c.getString(1))).append(',')
                    .append(round2(quantity)).append(',')
                    .append(csv(unitLabel)).append(',')
                    .append(round2(factor * c.getDouble(3))).append(',')
                    .append(round2(factor * c.getDouble(4))).append(',')
                    .append(round2(factor * c.getDouble(5))).append(',')
                    .append(round2(factor * c.getDouble(6))).append(',')
                    .append(csv(c.getString(10))).append('\n')
            }
        }
        return saveToDownloads(context, "FitPace_饮食记录_${stamp()}.csv", "text/csv") { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    fun exportWellnessCsv(context: Context, database: AppDatabase): String {
        val db = database.openHelper.readableDatabase
        val weights = mutableMapOf<String, Double>()
        val water = mutableMapOf<String, Int>()
        db.query("SELECT date, weightKg FROM weight_log ORDER BY loggedAt ASC").use { c ->
            while (c.moveToNext()) weights[c.getString(0)] = c.getDouble(1)
        }
        db.query("SELECT date, SUM(amountMl) FROM water_log GROUP BY date").use { c ->
            while (c.moveToNext()) water[c.getString(0)] = c.getInt(1)
        }
        val sb = StringBuilder("\uFEFF日期,体重kg,饮水ml\n")
        (weights.keys + water.keys).toSortedSet().forEach { date ->
            sb.append(csv(date)).append(',')
                .append(weights[date]?.let { round2(it) } ?: "").append(',')
                .append(water[date]?.toString() ?: "").append('\n')
        }
        return saveToDownloads(context, "FitPace_体重饮水_${stamp()}.csv", "text/csv") { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    private fun csv(value: String): String {
        val v = value.replace("\"", "\"\"")
        return if (v.contains(',') || v.contains('"') || v.contains('\n')) "\"$v\"" else v
    }

    private fun round2(value: Double): String = String.format(Locale.CHINA, "%.2f", value)

    /** 返回保存后的文件名；Android 10+ 用 MediaStore，旧版本写应用外部下载目录。 */
    private fun saveToDownloads(
        context: Context,
        fileName: String,
        mime: String,
        write: (OutputStream) -> Unit,
    ): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("无法创建下载文件")
            context.contentResolver.openOutputStream(uri)?.use { out -> write(out) }
                ?: throw IllegalStateException("无法写入下载文件")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: throw IllegalStateException("外部存储不可用")
            if (!dir.exists()) dir.mkdirs()
            FileOutputStream(File(dir, fileName)).use { write(it) }
        }
        return fileName
    }
}
