package com.example.ussdpackagemanager.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Entity representing a telecom network.
 */
@Entity(tableName = "networks")
data class NetworkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val isCustom: Boolean = false
)
