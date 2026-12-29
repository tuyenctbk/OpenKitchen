package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SavedRecipeEntity::class,
        FavoriteEntity::class,
        GroceryItemEntity::class,
        MealPlanEntity::class,
        PantryItemEntity::class,
        CookingLogEntity::class,
        RecipeCollectionEntity::class,
        RecipeCollectionItemEntity::class,
        ImportedRecipeEntity::class,
        DietaryProfileEntity::class,
        AppliedIngredientSwapEntity::class,
        PantryAlertPreferencesEntity::class,
        PantryRescueLogEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun groceryDao(): GroceryDao
    abstract fun mealPlanDao(): MealPlanDao
    abstract fun pantryDao(): PantryDao
    abstract fun cookingLogDao(): CookingLogDao
    abstract fun recipeCollectionDao(): RecipeCollectionDao
    abstract fun importedRecipeDao(): ImportedRecipeDao
    abstract fun dietaryDao(): DietaryDao
    abstract fun pantryRescueDao(): PantryRescueDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `grocery_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `normalizedKey` TEXT NOT NULL,
                        `measureText` TEXT NOT NULL,
                        `aisle` TEXT NOT NULL,
                        `recipeId` TEXT,
                        `recipeName` TEXT,
                        `isChecked` INTEGER NOT NULL,
                        `addedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `meal_plan_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `mealSlot` TEXT NOT NULL,
                        `recipeId` TEXT NOT NULL,
                        `recipeName` TEXT NOT NULL,
                        `recipeThumbnailUrl` TEXT NOT NULL,
                        `recipeCategory` TEXT NOT NULL,
                        `recipeArea` TEXT NOT NULL,
                        `recipeInstructions` TEXT NOT NULL,
                        `ingredientsCsv` TEXT NOT NULL,
                        `measuresCsv` TEXT NOT NULL,
                        `baseServings` INTEGER NOT NULL,
                        `plannedServings` INTEGER NOT NULL,
                        `calories` INTEGER NOT NULL,
                        `addedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `saved_recipes` ADD COLUMN `isCustom` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `saved_recipes` ADD COLUMN `baseServings` INTEGER NOT NULL DEFAULT 4")
                db.execSQL("ALTER TABLE `saved_recipes` ADD COLUMN `prepTimeMinutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `saved_recipes` ADD COLUMN `difficulty` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pantry_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `normalizedKey` TEXT NOT NULL,
                        `measureText` TEXT NOT NULL,
                        `aisle` TEXT NOT NULL,
                        `expiryDateKey` TEXT,
                        `isLowStock` INTEGER NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cooking_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recipeId` TEXT NOT NULL,
                        `recipeName` TEXT NOT NULL,
                        `recipeThumbnailUrl` TEXT NOT NULL,
                        `recipeCategory` TEXT NOT NULL,
                        `rating` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `servingsMade` INTEGER NOT NULL,
                        `cookedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_collections` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_collection_items` (
                        `collectionId` INTEGER NOT NULL,
                        `recipeId` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`collectionId`, `recipeId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `imported_recipes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recipeId` TEXT NOT NULL,
                        `recipeName` TEXT NOT NULL,
                        `sourceType` TEXT NOT NULL,
                        `sourceUrl` TEXT,
                        `sourceDomain` TEXT NOT NULL,
                        `rawExcerpt` TEXT NOT NULL,
                        `importedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dietary_profile` (
                        `id` INTEGER NOT NULL,
                        `activePreferencesCsv` TEXT NOT NULL,
                        `customAvoidKeywordsCsv` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `applied_ingredient_swaps` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recipeId` TEXT NOT NULL,
                        `ingredientKey` TEXT NOT NULL,
                        `originalName` TEXT NOT NULL,
                        `replacementName` TEXT NOT NULL,
                        `ratioNote` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pantry_alert_preferences` (
                        `id` INTEGER NOT NULL,
                        `warningWindowDays` INTEGER NOT NULL,
                        `alertsEnabled` INTEGER NOT NULL,
                        `preferDietaryCompatible` INTEGER NOT NULL,
                        `dailyNotificationsEnabled` INTEGER NOT NULL,
                        `lastNotifiedDateKey` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pantry_rescue_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `itemName` TEXT NOT NULL,
                        `normalizedKey` TEXT NOT NULL,
                        `aisle` TEXT NOT NULL,
                        `outcome` TEXT NOT NULL,
                        `recipeId` TEXT,
                        `recipeName` TEXT,
                        `daysUntilExpiryAtAction` INTEGER,
                        `loggedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "open_kitchen.db"
                )
                    .addMigrations(
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
