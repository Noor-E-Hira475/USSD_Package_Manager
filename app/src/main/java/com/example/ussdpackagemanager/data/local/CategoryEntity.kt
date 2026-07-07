package com.example.ussdpackagemanager.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Room Entity representing a Category (e.g. Monthly, Weekly) associated with a telecom network.
 */
@Entity(
    tableName = "categories",
    foreignKeys = [
        ForeignKey(
            entity = NetworkEntity::class,
            parentColumns = ["id"],
            childColumns = ["networkId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val networkId: Long,
    val name: String,
    val code: String, // e.g. "*310*", "*240*"
    val displayOrder: Int // for "1. Monthly", "2. Weekly" numbering
)
