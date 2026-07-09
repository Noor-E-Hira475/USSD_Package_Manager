package com.example.ussdpackagemanager.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Room Entity representing a Package (e.g. "100 GB, 2000 minutes") associated with a Category.
 */
@Entity(
    tableName = "packages",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PackageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val categoryId: Long,
    val name: String,
    val displayOrder: Int // Sequence number 1, 2, 3... per category
)
