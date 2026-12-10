"""SQLite 建库与预置数据落库。表结构、列名、默认值、索引与 Android Room v5 完全一致，
因此同一个 .db 文件可以在手机端和网页端之间直接互换。

与 App 保持同一策略：只重灌 source='preset' 的预置动作/食物，
用户自建条目与全部训练、饮食、体重历史都不受影响。
v5 仅把预置动作的 kcalCoefficient 元数据从 v1 系数刷新为 v2 系数（表结构未变），
消耗本身在查询时按 logs 实时计算，历史统计会自动按新口径重算。"""

import os
import sqlite3
from pathlib import Path

from . import catalog

DATA_DIR = Path(__file__).resolve().parent.parent / "data"
DB_PATH = Path(os.environ.get("FITNESS_DB") or (DATA_DIR / "fitness_agent.db"))

# 与 app/schemas/com.fitness.agent.data.AppDatabase/5.json 的 identityHash 一致。
# v4/v5 都未改表结构，hash 与 v3 相同；写入这两张 Room 元表 + user_version，
# Web 生成的库才能被 Android Room 直接打开，不会因 user_version=0 反复跑迁移。
ROOM_VERSION = 5
ROOM_IDENTITY_HASH = "77a775fedf83fe900066dae4dbaa5a3b"

def connect() -> sqlite3.Connection:
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    return conn


def init_db() -> None:
    conn = connect()
    try:
        cur = conn.cursor()
        cur.executescript(
            """
            CREATE TABLE IF NOT EXISTS `exercise_log` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL,
                `exerciseName` TEXT NOT NULL, `setNumber` INTEGER NOT NULL,
                `weightKg` REAL NOT NULL, `reps` INTEGER NOT NULL,
                `isBodyweight` INTEGER NOT NULL, `source` TEXT NOT NULL,
                `sessionId` INTEGER, `createdAt` INTEGER NOT NULL DEFAULT 0);
            CREATE INDEX IF NOT EXISTS `index_exercise_log_date` ON `exercise_log` (`date`);
            CREATE INDEX IF NOT EXISTS `index_exercise_log_sessionId` ON `exercise_log` (`sessionId`);

            CREATE TABLE IF NOT EXISTS `exercise_library` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL,
                `category` TEXT NOT NULL, `defaultBodyweightKg` REAL NOT NULL,
                `targetRestSeconds` INTEGER, `kcalCoefficient` REAL NOT NULL,
                `source` TEXT NOT NULL, `bodyPart` TEXT NOT NULL DEFAULT '其他',
                `subBodyPart` TEXT, `equipment` TEXT NOT NULL DEFAULT '其他',
                `isFeatured` INTEGER NOT NULL DEFAULT 0);
            CREATE UNIQUE INDEX IF NOT EXISTS `index_exercise_library_name` ON `exercise_library` (`name`);

            CREATE TABLE IF NOT EXISTS `food_log` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL,
                `foodName` TEXT NOT NULL, `quantity` REAL NOT NULL,
                `caloriesPerBasis` REAL NOT NULL, `proteinPerBasis` REAL NOT NULL,
                `carbsPerBasis` REAL NOT NULL, `fatPerBasis` REAL NOT NULL,
                `source` TEXT NOT NULL, `measureType` TEXT NOT NULL, `unitName` TEXT NOT NULL,
                `mealType` TEXT NOT NULL DEFAULT '', `loggedAt` INTEGER NOT NULL DEFAULT 0);
            CREATE INDEX IF NOT EXISTS `index_food_log_date` ON `food_log` (`date`);

            CREATE TABLE IF NOT EXISTS `food_library` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL,
                `caloriesPerBasis` REAL NOT NULL, `proteinPerBasis` REAL NOT NULL,
                `carbsPerBasis` REAL NOT NULL, `fatPerBasis` REAL NOT NULL,
                `source` TEXT NOT NULL, `measureType` TEXT NOT NULL, `unitName` TEXT NOT NULL);
            CREATE UNIQUE INDEX IF NOT EXISTS `index_food_library_name` ON `food_library` (`name`);

            CREATE TABLE IF NOT EXISTS `workout_session` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL,
                `title` TEXT NOT NULL, `planLabel` TEXT NOT NULL,
                `startedAt` INTEGER NOT NULL, `endedAt` INTEGER,
                `plannedExercises` TEXT NOT NULL);
            CREATE INDEX IF NOT EXISTS `index_workout_session_date` ON `workout_session` (`date`);

            CREATE TABLE IF NOT EXISTS `template_folder` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL);

            CREATE TABLE IF NOT EXISTS `workout_template` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `folderId` INTEGER NOT NULL,
                `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL);
            CREATE INDEX IF NOT EXISTS `index_workout_template_folderId` ON `workout_template` (`folderId`);

            CREATE TABLE IF NOT EXISTS `template_item` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `templateId` INTEGER NOT NULL,
                `exerciseName` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL);
            CREATE INDEX IF NOT EXISTS `index_template_item_templateId` ON `template_item` (`templateId`);

            CREATE TABLE IF NOT EXISTS `nutrition_goal` (
                `id` INTEGER NOT NULL, `calorieTarget` REAL, `proteinTargetG` REAL,
                `carbTargetG` REAL, `fatTargetG` REAL, `waterTargetMl` INTEGER,
                PRIMARY KEY(`id`));

            CREATE TABLE IF NOT EXISTS `water_log` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL,
                `amountMl` INTEGER NOT NULL, `loggedAt` INTEGER NOT NULL);
            CREATE INDEX IF NOT EXISTS `index_water_log_date` ON `water_log` (`date`);

            CREATE TABLE IF NOT EXISTS `weight_log` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL,
                `weightKg` REAL NOT NULL, `loggedAt` INTEGER NOT NULL);
            CREATE INDEX IF NOT EXISTS `index_weight_log_date` ON `weight_log` (`date`);
            """
        )
        # Room 元信息：让 Web 建出的库与 Android Room v5 完全等价、可直接互换。
        cur.execute("PRAGMA user_version = %d" % ROOM_VERSION)
        cur.execute("CREATE TABLE IF NOT EXISTS `android_metadata` (`locale` TEXT)")
        cur.execute(
            "INSERT INTO `android_metadata` (`locale`) "
            "SELECT 'zh_CN' WHERE NOT EXISTS (SELECT 1 FROM `android_metadata`)"
        )
        cur.execute(
            "CREATE TABLE IF NOT EXISTS `room_master_table` "
            "(`id` INTEGER PRIMARY KEY, `identity_hash` TEXT)"
        )
        cur.execute(
            "INSERT OR REPLACE INTO `room_master_table` (`id`, `identity_hash`) VALUES (42, ?)",
            (ROOM_IDENTITY_HASH,),
        )
        seed_exercises(cur)
        seed_foods(cur)
        conn.commit()
    finally:
        conn.close()


def seed_exercises(cur: sqlite3.Cursor) -> None:
    for name, body_part, sub, equipment, isolation, rest, featured in catalog.EXERCISES:
        cur.execute(
            "INSERT INTO `exercise_library` (`name`, `category`, `defaultBodyweightKg`, "
            "`targetRestSeconds`, `kcalCoefficient`, `source`, `bodyPart`, `subBodyPart`, "
            "`equipment`, `isFeatured`) VALUES (?,?,?,?,?,?,?,?,?,?) "
            "ON CONFLICT(`name`) DO UPDATE SET "
            "`category`=excluded.`category`, `targetRestSeconds`=excluded.`targetRestSeconds`, "
            "`kcalCoefficient`=excluded.`kcalCoefficient`, `bodyPart`=excluded.`bodyPart`, "
            "`subBodyPart`=excluded.`subBodyPart`, `equipment`=excluded.`equipment`, "
            "`isFeatured`=excluded.`isFeatured` "
            "WHERE `exercise_library`.`source` = 'preset'",
            (
                name,
                catalog.CATEGORY_ISOLATION if isolation else catalog.CATEGORY_COMPOUND,
                60.0,
                rest,
                catalog.ISOLATION_COEFFICIENT if isolation else catalog.COMPOUND_COEFFICIENT,
                catalog.SOURCE_PRESET,
                body_part,
                sub,
                equipment,
                1 if featured else 0,
            ),
        )


def seed_foods(cur: sqlite3.Cursor) -> None:
    for name, kcal, protein, carbs, fat, measure, unit in catalog.FOODS:
        cur.execute(
            "INSERT INTO `food_library` (`name`, `caloriesPerBasis`, `proteinPerBasis`, "
            "`carbsPerBasis`, `fatPerBasis`, `source`, `measureType`, `unitName`) "
            "VALUES (?,?,?,?,?,?,?,?) "
            "ON CONFLICT(`name`) DO UPDATE SET "
            "`caloriesPerBasis`=excluded.`caloriesPerBasis`, "
            "`proteinPerBasis`=excluded.`proteinPerBasis`, "
            "`carbsPerBasis`=excluded.`carbsPerBasis`, `fatPerBasis`=excluded.`fatPerBasis`, "
            "`measureType`=excluded.`measureType`, `unitName`=excluded.`unitName` "
            "WHERE `food_library`.`source` = 'preset'",
            (name, kcal, protein, carbs, fat, catalog.SOURCE_PRESET, measure, unit),
        )
