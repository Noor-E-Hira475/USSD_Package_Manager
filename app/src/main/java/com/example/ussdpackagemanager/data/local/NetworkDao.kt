package com.example.ussdpackagemanager.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

/**
 * Data Access Object (DAO) for the networks table.
 */
@Dao
interface NetworkDao {

    @Query("SELECT * FROM networks ORDER BY id ASC")
    suspend fun getAllNetworks(): List<NetworkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNetwork(network: NetworkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNetworks(networks: List<NetworkEntity>)

    @Update
    suspend fun updateNetwork(network: NetworkEntity)

    @Delete
    suspend fun deleteNetwork(network: NetworkEntity)
}
