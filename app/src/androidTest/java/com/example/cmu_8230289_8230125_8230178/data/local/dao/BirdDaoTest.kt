package com.example.cmu_8230289_8230125_8230178.data.local.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cmu_8230289_8230125_8230178.data.local.AppDatabase
import com.example.cmu_8230289_8230125_8230178.data.local.entity.BirdEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class BirdDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var birdDao: BirdDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        birdDao = database.birdDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        database.close()
    }

    private fun sampleBird(
        id: String = "1",
        name: String = "Águia-real",
        scientificName: String = "Aquila chrysaetos",
        description: String = "Descrição padrão"
    ) = BirdEntity(
        id = id,
        name = name,
        scientificName = scientificName,
        type = "Rapina",
        region = "Norte",
        description = description,
        imageUrl = "",
        isDiscovered = false,
        isFavorite = false,
        sightingsCount = 0,
        isCustom = false,
        isSynced = true
    )

    @Test
    fun insertAndGetBirdById() = runTest {
        val bird = sampleBird(id = "1", name = "Águia-real", scientificName = "Aquila chrysaetos")
        birdDao.insertBird(bird)

        val loaded = birdDao.getBirdById("1")
        assertNotNull(loaded)
        assertEquals("Águia-real", loaded?.name)
        assertEquals("Aquila chrysaetos", loaded?.scientificName)
    }

    @Test
    fun getAllBirds_ReturnsSortedByName() = runTest {
        val b1 = sampleBird(id = "1", name = "Pardal", scientificName = "Passer domesticus")
        val b2 = sampleBird(id = "2", name = "Aguia-real", scientificName = "Aquila chrysaetos")
        val b3 = sampleBird(id = "3", name = "Melro", scientificName = "Turdus merula")

        birdDao.insertBird(b1)
        birdDao.insertBird(b2)
        birdDao.insertBird(b3)

        val list = birdDao.getAllBirds().first()
        assertEquals(listOf("Aguia-real", "Melro", "Pardal"), list.map { it.name })
    }

    @Test
    fun getBirdByName_IgnoresCaseAndAccentsMatching() = runTest {
        val bird = sampleBird(id = "1", name = "Águia-real", scientificName = "Aquila chrysaetos")
        birdDao.insertBird(bird)

        val foundByName = birdDao.getBirdByName("águia-real")
        val foundByScientific = birdDao.getBirdByName("AQUILA CHRYSAETOS")

        assertNotNull(foundByName)
        assertEquals("1", foundByName?.id)
        assertNotNull(foundByScientific)
        assertEquals("1", foundByScientific?.id)
    }

    @Test
    fun insertBird_ConflictStrategyReplace_UpdatesExisting() = runTest {
        val bird = sampleBird(id = "1", name = "Pardal", description = "Antiga")
        birdDao.insertBird(bird)

        val updated = sampleBird(id = "1", name = "Pardal", description = "Atualizada")
        birdDao.insertBird(updated)

        val loaded = birdDao.getBirdById("1")
        assertEquals("Atualizada", loaded?.description)
    }

    @Test
    fun deleteBird_RemovesFromDatabase() = runTest {
        val bird = sampleBird(id = "1", name = "Pardal")
        birdDao.insertBird(bird)

        birdDao.deleteBird(bird)
        val loaded = birdDao.getBirdById("1")
        assertNull(loaded)
    }

    @Test
    fun clearAllBirds_EmptiesTable() = runTest {
        birdDao.insertBird(sampleBird(id = "1", name = "Pardal"))
        birdDao.insertBird(sampleBird(id = "2", name = "Melro"))

        birdDao.clearAllBirds()
        val list = birdDao.getAllBirds().first()
        assertTrue(list.isEmpty())
    }
}