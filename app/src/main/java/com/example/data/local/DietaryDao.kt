package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DietaryDao {
    @Query("SELECT * FROM dietary_profile WHERE id = 1 LIMIT 1")
    fun getProfile(): Flow<DietaryProfileEntity?>

    @Query("SELECT * FROM dietary_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileSnapshot(): DietaryProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(entity: DietaryProfileEntity)

    @Query("SELECT * FROM applied_ingredient_swaps ORDER BY createdAt DESC")
    fun getAllSwaps(): Flow<List<AppliedIngredientSwapEntity>>

    @Query("SELECT * FROM applied_ingredient_swaps ORDER BY createdAt DESC")
    suspend fun getAllSwapsSnapshot(): List<AppliedIngredientSwapEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSwap(entity: AppliedIngredientSwapEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSwaps(entities: List<AppliedIngredientSwapEntity>)

    @Query("DELETE FROM applied_ingredient_swaps WHERE recipeId = :recipeId AND ingredientKey = :ingredientKey")
    suspend fun deleteSwap(recipeId: String, ingredientKey: String)

    @Query("DELETE FROM applied_ingredient_swaps WHERE recipeId = :recipeId")
    suspend fun deleteSwapsForRecipe(recipeId: String)

    @Query("DELETE FROM applied_ingredient_swaps")
    suspend fun clearAllSwaps()
}
