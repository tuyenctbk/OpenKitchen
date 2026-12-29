package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ImportedRecipeDao {
    @Query("SELECT * FROM imported_recipes ORDER BY importedAt DESC")
    fun getAllImports(): Flow<List<ImportedRecipeEntity>>

    @Query("SELECT * FROM imported_recipes ORDER BY importedAt DESC")
    suspend fun getAllImportsSnapshot(): List<ImportedRecipeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImport(entity: ImportedRecipeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImports(entities: List<ImportedRecipeEntity>)

    @Query("DELETE FROM imported_recipes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM imported_recipes WHERE recipeId = :recipeId")
    suspend fun deleteByRecipeId(recipeId: String)

    @Query("DELETE FROM imported_recipes")
    suspend fun clearAll()
}
