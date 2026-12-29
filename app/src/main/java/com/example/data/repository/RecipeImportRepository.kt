package com.example.data.repository

import com.example.data.local.ImportedRecipeDao
import com.example.data.local.ImportedRecipeEntity
import com.example.data.model.ImportedRecipeDraft
import kotlinx.coroutines.flow.Flow

class RecipeImportRepository(
    private val importedRecipeDao: ImportedRecipeDao
) {
    val importHistory: Flow<List<ImportedRecipeEntity>> = importedRecipeDao.getAllImports()

    suspend fun recordImport(draft: ImportedRecipeDraft, savedRecipeId: String, savedRecipeName: String): Long {
        return importedRecipeDao.insertImport(
            ImportedRecipeEntity(
                recipeId = savedRecipeId,
                recipeName = savedRecipeName,
                sourceType = draft.sourceType.name,
                sourceUrl = draft.sourceUrl,
                sourceDomain = draft.sourceDomain,
                rawExcerpt = draft.rawExcerpt.take(240),
                importedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteImport(id: Long) {
        importedRecipeDao.deleteById(id)
    }

    suspend fun deleteForRecipe(recipeId: String) {
        importedRecipeDao.deleteByRecipeId(recipeId)
    }
}
