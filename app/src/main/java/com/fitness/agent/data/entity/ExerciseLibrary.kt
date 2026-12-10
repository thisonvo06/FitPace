package com.fitness.agent.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitness.agent.data.BodyPart
import com.fitness.agent.data.Equipment

@Entity(
    tableName = "exercise_library",
    indices = [Index(value = ["name"], unique = true)],
)
data class ExerciseLibrary(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** compound（复合动作）或 isolation（孤立动作），影响消耗系数 */
    val category: String,
    /** 自重动作未填体重时使用的默认负荷（kg） */
    val defaultBodyweightKg: Double,
    /** 期望组间歇时长（秒）；null 时取全局默认 */
    val targetRestSeconds: Int?,
    val kcalCoefficient: Double,
    val source: String,
    @ColumnInfo(defaultValue = "'其他'") val bodyPart: String = BodyPart.OTHER,
    /** 胸部的「上胸 / 中下胸」等二级分类，仅用于动作库侧栏过滤 */
    val subBodyPart: String? = null,
    @ColumnInfo(defaultValue = "'其他'") val equipment: String = Equipment.OTHER,
    /** 动作库「精选动作」横向区展示 */
    @ColumnInfo(defaultValue = "0") val isFeatured: Boolean = false,
)
