package com.example.cmu_8230289_8230125_8230178.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cmu_8230289_8230125_8230178.data.local.entity.ObservationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ObservationDao {

    @Query("SELECT * FROM observations ORDER BY timestamp DESC")
    fun getAllObservations(): Flow<List<ObservationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertObservation(observation: ObservationEntity)

    @Delete
    suspend fun deleteObservation(observation: ObservationEntity)

    @Query("SELECT * FROM observations WHERE isSynced = 0")
    suspend fun getUnsyncedObservations(): List<ObservationEntity>
}