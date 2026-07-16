package com.example.ussdpackagemanager.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

/**
 * Data Access Object (DAO) for the packages table.
 */
@Dao
interface PackageDao {

    @Query("SELECT * FROM packages WHERE categoryId = :categoryId ORDER BY displayOrder ASC")
    suspend fun getPackagesForCategory(categoryId: Long): List<PackageEntity>

    /**
     * Retrieves all packages for a given network by joining packages and categories.
     * Orders first by the category displayOrder, then by package displayOrder.
     */
    @Query("""
        SELECT p.* FROM packages p 
        INNER JOIN categories c ON p.categoryId = c.id 
        WHERE c.networkId = :networkId 
        ORDER BY c.displayOrder ASC, p.displayOrder ASC
    """)
    suspend fun getPackagesForNetwork(networkId: Long): List<PackageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPackage(pkg: PackageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPackages(packages: List<PackageEntity>)

    @Update
    suspend fun updatePackage(pkg: PackageEntity)

    @Update
    suspend fun updatePackages(packages: List<PackageEntity>)

    @Delete
    suspend fun deletePackage(pkg: PackageEntity)
}
