package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CookingLogDao {
    @Query("SELECT * FROM cooking_logs ORDER BY cookedAt DESC")
    fun getAllLogs(): Flow<List<CookingLogEntity>>

    @Query("SELECT * FROM cooking_logs WHERE recipeId = :recipeId ORDER BY cookedAt DESC")
    fun getLogsForRecipe(recipeId: String): Flow<List<CookingLogEntity>>

    @Query("SELECT * FROM cooking_logs ORDER BY cookedAt DESC")
    suspend fun getAllLogsSnapshot(): List<CookingLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: CookingLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<CookingLogEntity>)

    @Query("DELETE FROM cooking_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM cooking_logs")
    suspend fun clearAllLogs()
}

@Dao
interface RecipeCollectionDao {
    @Query("SELECT * FROM recipe_collections ORDER BY createdAt ASC")
    fun getAllCollections(): Flow<List<RecipeCollectionEntity>>

    @Query("SELECT * FROM recipe_collections ORDER BY createdAt ASC")
    suspend fun getAllCollectionsSnapshot(): List<RecipeCollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: RecipeCollectionEntity): Long

    @Query("UPDATE recipe_collections SET name = :name WHERE id = :id")
    suspend fun renameCollection(id: Long, name: String)

    @Query("DELETE FROM recipe_collections WHERE id = :id")
    suspend fun deleteCollectionById(id: Long)

    @Query("SELECT * FROM recipe_collection_items ORDER BY addedAt DESC")
    fun getAllMappings(): Flow<List<RecipeCollectionItemEntity>>

    @Query("SELECT * FROM recipe_collection_items ORDER BY addedAt DESC")
    suspend fun getAllMappingsSnapshot(): List<RecipeCollectionItemEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addRecipeToCollection(item: RecipeCollectionItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addRecipesToCollections(items: List<RecipeCollectionItemEntity>)

    @Query("DELETE FROM recipe_collection_items WHERE collectionId = :collectionId AND recipeId = :recipeId")
    suspend fun removeRecipeFromCollection(collectionId: Long, recipeId: String)

    @Query("DELETE FROM recipe_collection_items WHERE collectionId = :collectionId")
    suspend fun deleteMappingsForCollection(collectionId: Long)

    @Query("DELETE FROM recipe_collection_items WHERE recipeId = :recipeId")
    suspend fun deleteMappingsForRecipe(recipeId: String)
}
