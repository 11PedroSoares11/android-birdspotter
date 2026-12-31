package com.example.cmu_8230289_8230125_8230178.data.local.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cmu_8230289_8230125_8230178.data.local.AppDatabase
import com.example.cmu_8230289_8230125_8230178.data.local.entity.ObservationEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class ObservationDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var observationDao: ObservationDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        observationDao = database.observationDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        database.close()
    }

    private fun sampleObservation(
        id: String,
        speciesName: String,
        timestamp: Long = System.currentTimeMillis(),
        isSynced: Boolean = false
    ) = ObservationEntity(
        id = id,
        userId = "u1",
        observerName = "Ana",
        speciesName = speciesName,
        scientificName = "Nome científico",
        birdType = "Comum",
        comments = "",
        latitude = 0.0,
        longitude = 0.0,
        imageUrl = null,
        timestamp = timestamp,
        isSynced = isSynced
    )

    @Test
    fun insertAndGetAllObservations_SortedByTimestampDesc() = runTest {
        val obs1 = sampleObservation(id = "o1", speciesName = "Pardal", timestamp = 100L)
        val obs2 = sampleObservation(id = "o2", speciesName = "Melro", timestamp = 300L)
        val obs3 = sampleObservation(id = "o3", speciesName = "Águia", timestamp = 200L)

        observationDao.insertObservation(obs1)
        observationDao.insertObservation(obs2)
        observationDao.insertObservation(obs3)

        val list = observationDao.getAllObservations().first()
        assertEquals(listOf("o2", "o3", "o1"), list.map { it.id })
    }

    @Test
    fun getUnsyncedObservations_ReturnsOnlyUnsyncedRecords() = runTest {
        val synced = sampleObservation(id = "sync", speciesName = "Pardal", isSynced = true)
        val unsynced1 = sampleObservation(id = "unsync1", speciesName = "Melro", isSynced = false)
        val unsynced2 = sampleObservation(id = "unsync2", speciesName = "Corvo", isSynced = false)

        observationDao.insertObservation(synced)
        observationDao.insertObservation(unsynced1)
        observationDao.insertObservation(unsynced2)

        val list = observationDao.getUnsyncedObservations()
        assertEquals(listOf("unsync1", "unsync2"), list.map { it.id })
    }

    @Test
    fun deleteObservation_RemovesFromDatabase() = runTest {
        val obs = sampleObservation(id = "o1", speciesName = "Pardal")
        observationDao.insertObservation(obs)

        observationDao.deleteObservation(obs)
        val list = observationDao.getAllObservations().first()
        assertTrue(list.isEmpty())
    }
}