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
    version = 2,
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

        fun getInstance(context: Context): KaloriYarDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KaloriYarDatabase::class.java,
                    "kaloriyar_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
