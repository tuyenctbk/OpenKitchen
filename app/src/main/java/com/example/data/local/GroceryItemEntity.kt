package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "grocery_items")
data class GroceryItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val normalizedKey: String,
    val measureText: String = "",
    val aisle: String = "OTHER",
    val recipeId: String? = null,
    val recipeName: String? = null,
    val isChecked: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)
