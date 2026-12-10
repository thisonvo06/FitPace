package com.fitness.agent.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fitness.agent.data.dao.ExerciseLibraryDao
import com.fitness.agent.data.dao.ExerciseLogDao
import com.fitness.agent.data.dao.FoodLibraryDao
import com.fitness.agent.data.dao.FoodLogDao
import com.fitness.agent.data.dao.NutritionDao
import com.fitness.agent.data.dao.WorkoutSessionDao
import com.fitness.agent.data.dao.WorkoutTemplateDao
import com.fitness.agent.data.entity.ExerciseLibrary
import com.fitness.agent.data.entity.ExerciseLog
import com.fitness.agent.data.entity.FoodLibrary
import com.fitness.agent.data.entity.FoodLog
import com.fitness.agent.data.entity.NutritionGoal
import com.fitness.agent.data.entity.TemplateFolder
import com.fitness.agent.data.entity.TemplateItem
import com.fitness.agent.data.entity.WaterLog
import com.fitness.agent.data.entity.WeightLog
import com.fitness.agent.data.entity.WorkoutSession
import com.fitness.agent.data.entity.WorkoutTemplate
import com.fitness.agent.domain.TrainingCalculator

@Database(
    entities = [
        ExerciseLog::class,
        ExerciseLibrary::class,
        FoodLog::class,
        FoodLibrary::class,
        WorkoutSession::class,
        TemplateFolder::class,
        WorkoutTemplate::class,
        TemplateItem::class,
        NutritionGoal::class,
        WaterLog::class,
        WeightLog::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseLogDao(): ExerciseLogDao
    abstract fun exerciseLibraryDao(): ExerciseLibraryDao
    abstract fun foodLogDao(): FoodLogDao
    abstract fun foodLibraryDao(): FoodLibraryDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun workoutTemplateDao(): WorkoutTemplateDao
    abstract fun nutritionDao(): NutritionDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "fitness_agent.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        seedExercises(db)
                        seedFoods(db)
                    }
                })
                .build()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `food_library_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                        "`caloriesPerBasis` REAL NOT NULL, `proteinPerBasis` REAL NOT NULL, " +
                        "`carbsPerBasis` REAL NOT NULL, `fatPerBasis` REAL NOT NULL, " +
                        "`source` TEXT NOT NULL, `measureType` TEXT NOT NULL, `unitName` TEXT NOT NULL)",
                )
                db.execSQL(
                    "INSERT INTO `food_library_new` (`id`, `name`, `caloriesPerBasis`, " +
                        "`proteinPerBasis`, `carbsPerBasis`, `fatPerBasis`, `source`, " +
                        "`measureType`, `unitName`) SELECT `id`, `name`, `caloriesPer100g`, " +
                        "`proteinPer100g`, `carbsPer100g`, `fatPer100g`, `source`, " +
                        "'${MeasureType.WEIGHT}', '' FROM `food_library`",
                )
                db.execSQL("DROP TABLE `food_library`")
                db.execSQL("ALTER TABLE `food_library_new` RENAME TO `food_library`")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_food_library_name` " +
                        "ON `food_library` (`name`)",
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `food_log_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, " +
                        "`foodName` TEXT NOT NULL, `quantity` REAL NOT NULL, " +
                        "`caloriesPerBasis` REAL NOT NULL, `proteinPerBasis` REAL NOT NULL, " +
                        "`carbsPerBasis` REAL NOT NULL, `fatPerBasis` REAL NOT NULL, " +
                        "`source` TEXT NOT NULL, `measureType` TEXT NOT NULL, `unitName` TEXT NOT NULL)",
                )
                db.execSQL(
                    "INSERT INTO `food_log_new` (`id`, `date`, `foodName`, `quantity`, " +
                        "`caloriesPerBasis`, `proteinPerBasis`, `carbsPerBasis`, `fatPerBasis`, " +
                        "`source`, `measureType`, `unitName`) SELECT `id`, `date`, `foodName`, " +
                        "`amountG`, `caloriesPer100g`, `proteinPer100g`, `carbsPer100g`, " +
                        "`fatPer100g`, `source`, '${MeasureType.WEIGHT}', '' FROM `food_log`",
                )
                db.execSQL("DROP TABLE `food_log`")
                db.execSQL("ALTER TABLE `food_log_new` RENAME TO `food_log`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_food_log_date` ON `food_log` (`date`)",
                )
            }
        }

        /** v3：动作库分类、训练会话、模版、营养目标 / 饮水 / 体重、餐次。 */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `exercise_library` ADD COLUMN `bodyPart` TEXT NOT NULL DEFAULT '其他'",
                )
                db.execSQL("ALTER TABLE `exercise_library` ADD COLUMN `subBodyPart` TEXT")
                db.execSQL(
                    "ALTER TABLE `exercise_library` ADD COLUMN `equipment` TEXT NOT NULL DEFAULT '其他'",
                )
                db.execSQL(
                    "ALTER TABLE `exercise_library` ADD COLUMN `isFeatured` INTEGER NOT NULL DEFAULT 0",
                )

                db.execSQL("ALTER TABLE `exercise_log` ADD COLUMN `sessionId` INTEGER")
                db.execSQL(
                    "ALTER TABLE `exercise_log` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_exercise_log_sessionId` " +
                        "ON `exercise_log` (`sessionId`)",
                )

                db.execSQL(
                    "ALTER TABLE `food_log` ADD COLUMN `mealType` TEXT NOT NULL DEFAULT ''",
                )
                db.execSQL(
                    "ALTER TABLE `food_log` ADD COLUMN `loggedAt` INTEGER NOT NULL DEFAULT 0",
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workout_session` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `planLabel` TEXT NOT NULL, " +
                        "`startedAt` INTEGER NOT NULL, `endedAt` INTEGER, " +
                        "`plannedExercises` TEXT NOT NULL)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_workout_session_date` " +
                        "ON `workout_session` (`date`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `template_folder` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workout_template` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `folderId` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_workout_template_folderId` " +
                        "ON `workout_template` (`folderId`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `template_item` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`templateId` INTEGER NOT NULL, `exerciseName` TEXT NOT NULL, " +
                        "`orderIndex` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_template_item_templateId` " +
                        "ON `template_item` (`templateId`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `nutrition_goal` (" +
                        "`id` INTEGER NOT NULL, `calorieTarget` REAL, `proteinTargetG` REAL, " +
                        "`carbTargetG` REAL, `fatTargetG` REAL, `waterTargetMl` INTEGER, " +
                        "PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `water_log` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, " +
                        "`amountMl` INTEGER NOT NULL, `loggedAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_water_log_date` ON `water_log` (`date`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `weight_log` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, " +
                        "`weightKg` REAL NOT NULL, `loggedAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_weight_log_date` ON `weight_log` (`date`)",
                )

                // 预置动作补齐部位/器械信息：先清掉旧预置行再整体重灌，用户自建动作不受影响
                db.execSQL("DELETE FROM `exercise_library` WHERE `source` = 'preset'")
                seedExercises(db)
            }
        }

        /**
         * v4：动作库从 54 个扩充到 400+ 个，食物库从 27 种扩充到 80+ 种。
         * 仅重灌 source = preset 的预置行，用户自建动作/食物与全部训练记录不受影响；
         * 训练日志按名称存快照，不依赖动作库外键，因此历史统计完全保留。
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM `exercise_library` WHERE `source` = 'preset'")
                seedExercises(db)
                db.execSQL("DELETE FROM `food_library` WHERE `source` = 'preset'")
                seedFoods(db)
            }
        }

        /**
         * v5：消耗估算系数从 v1（0.00045 / 0.00025）修正为 v2（0.009 / 0.006）+ 每组基线。
         * 只刷新预置动作落库的 kcalCoefficient 元数据；表结构、用户自建动作与全部历史记录不变。
         * 消耗本身是查询时按 logs 实时计算的，历史统计会自动按新口径重算。
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE `exercise_library` SET `kcalCoefficient` = " +
                        "CASE WHEN `category` = '${TrainingCalculator.CATEGORY_ISOLATION}' " +
                        "THEN ${TrainingCalculator.DEFAULT_ISOLATION_COEFFICIENT} " +
                        "ELSE ${TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT} END " +
                        "WHERE `source` = '${Source.PRESET}'",
                )
            }
        }

        private fun seedExercises(db: SupportSQLiteDatabase) {
            PresetCatalog.exercises.forEach { e ->
                db.execSQL(
                    "INSERT OR IGNORE INTO `exercise_library` " +
                        "(`name`, `category`, `defaultBodyweightKg`, `targetRestSeconds`, " +
                        "`kcalCoefficient`, `source`, `bodyPart`, `subBodyPart`, `equipment`, `isFeatured`) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    arrayOf(
                        e.name,
                        e.category,
                        e.bodyweightKg,
                        e.restSec,
                        e.kcalCoefficient,
                        Source.PRESET,
                        e.bodyPart,
                        e.subBodyPart,
                        e.equipment,
                        if (e.featured) 1 else 0,
                    ),
                )
            }
        }

        private fun seedFoods(db: SupportSQLiteDatabase) {
            PresetCatalog.foods.forEach { f ->
                db.execSQL(
                    "INSERT OR IGNORE INTO `food_library` " +
                        "(`name`, `caloriesPerBasis`, `proteinPerBasis`, `carbsPerBasis`, " +
                        "`fatPerBasis`, `source`, `measureType`, `unitName`) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    arrayOf(
                        f.name,
                        f.kcal,
                        f.protein,
                        f.carbs,
                        f.fat,
                        Source.PRESET,
                        f.measureType,
                        f.unitName,
                    ),
                )
            }
        }
    }
}
