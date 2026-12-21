package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        FoodLogEntity::class,
        CustomFoodEntity::class,
        FavoriteFoodEntity::class,
        ActivityLogEntity::class,
        WaterLogEntity::class,
        WeightEntryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class KaloriYarDatabase : RoomDatabase() {
    abstract fun dao(): KaloriYarDao

    companion object {
        @Volatile
        private var INSTANCE: KaloriYarDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food_logs ADD COLUMN sugar REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE food_logs ADD COLUMN salt REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE food_logs ADD COLUMN transFat REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE custom_foods ADD COLUMN sugarPer100g REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE custom_foods ADD COLUMN saltPer100g REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE custom_foods ADD COLUMN transFatPer100g REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val logColumns = listOf(
                    "calciumMg", "ironMg", "magnesiumMg", "phosphorusMg", "potassiumMg",
                    "sodiumMg", "zincMg", "copperMg", "manganeseMg", "seleniumMcg", "iodineMcg",
                    "vitaminAMcg", "vitaminCMg", "vitaminDMcg", "vitaminEMg", "vitaminKMcg",
                    "vitaminB1Mg", "vitaminB2Mg", "vitaminB3Mg", "vitaminB5Mg", "vitaminB6Mg",
                    "vitaminB7Mcg", "vitaminB9Mcg", "vitaminB12Mcg"
                )
                logColumns.forEach { col ->
                    db.execSQL("ALTER TABLE food_logs ADD COLUMN $col REAL NOT NULL DEFAULT 0.0")
                }
                val customColumns = listOf(
                    "calciumMgPer100g", "ironMgPer100g", "magnesiumMgPer100g", "phosphorusMgPer100g",
                    "potassiumMgPer100g", "sodiumMgPer100g", "zincMgPer100g", "copperMgPer100g",
                    "manganeseMgPer100g", "seleniumMcgPer100g", "iodineMcgPer100g",
                    "vitaminAMcgPer100g", "vitaminCMgPer100g", "vitaminDMcgPer100g",
                    "vitaminEMgPer100g", "vitaminKMcgPer100g", "vitaminB1MgPer100g",
                    "vitaminB2MgPer100g", "vitaminB3MgPer100g", "vitaminB5MgPer100g",
                    "vitaminB6MgPer100g", "vitaminB7McgPer100g", "vitaminB9McgPer100g",
                    "vitaminB12McgPer100g"
                )
                customColumns.forEach { col ->
                    db.execSQL("ALTER TABLE custom_foods ADD COLUMN $col REAL NOT NULL DEFAULT 0.0")
                }
            }
        }

        fun getInstance(context: Context): KaloriYarDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KaloriYarDatabase::class.java,
                    "kaloriyar_database.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
