package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MealPlanDao {

    @Query("SELECT * FROM meal_plan_entries ORDER BY dateKey ASC, addedAt ASC")
    fun getAllEntries(): Flow<List<MealPlanEntity>>

    @Query("SELECT * FROM meal_plan_entries ORDER BY dateKey ASC, addedAt ASC")
    suspend fun getAllEntriesSnapshot(): List<MealPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: MealPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<MealPlanEntity>)

    @Query("UPDATE meal_plan_entries SET plannedServings = :servings WHERE id = :id")
    suspend fun updateServings(id: Long, servings: Int)

    @Query("DELETE FROM meal_plan_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM meal_plan_entries WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey")
    suspend fun deleteForDateRange(startDateKey: String, endDateKey: String)

    @Query("DELETE FROM meal_plan_entries")
    suspend fun deleteAllEntries()
}
