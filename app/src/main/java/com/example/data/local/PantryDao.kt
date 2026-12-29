package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {
    @Query("SELECT * FROM pantry_items ORDER BY aisle ASC, name COLLATE NOCASE ASC")
    fun getAllItems(): Flow<List<PantryItemEntity>>

    @Query("SELECT * FROM pantry_items ORDER BY aisle ASC, name COLLATE NOCASE ASC")
    suspend fun getAllItemsSnapshot(): List<PantryItemEntity>

    @Query("SELECT * FROM pantry_items WHERE normalizedKey = :key LIMIT 1")
    suspend fun findByNormalizedKey(key: String): PantryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: PantryItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<PantryItemEntity>)

    @Update
    suspend fun updateItem(item: PantryItemEntity)

    @Query("UPDATE pantry_items SET isLowStock = :isLowStock, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setLowStock(id: Long, isLowStock: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE pantry_items SET expiryDateKey = :expiryDateKey, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setExpiryDate(id: Long, expiryDateKey: String?, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM pantry_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pantry_items")
    suspend fun deleteAllItems()
}
