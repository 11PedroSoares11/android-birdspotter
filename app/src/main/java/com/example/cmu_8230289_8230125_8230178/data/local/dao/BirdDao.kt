package com.example.cmu_8230289_8230125_8230178.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cmu_8230289_8230125_8230178.data.local.entity.BirdEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BirdDao {

    @Query("SELECT * FROM birds ORDER BY name ASC")
    fun getAllBirds(): Flow<List<BirdEntity>>

    @Query("SELECT * FROM birds WHERE id = :birdId LIMIT 1")
    suspend fun getBirdById(birdId: String): BirdEntity?

    @Query("SELECT * FROM birds WHERE LOWER(name) = LOWER(:name) OR LOWER(scientificName) = LOWER(:name) LIMIT 1")
    suspend fun getBirdByName(name: String): BirdEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBird(bird: BirdEntity)

    @Delete
    suspend fun deleteBird(bird: BirdEntity)

    @Query("DELETE FROM birds")
    suspend fun clearAllBirds()
}