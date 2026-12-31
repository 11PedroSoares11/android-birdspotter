package com.example.cmu_8230289_8230125_8230178.data.local.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cmu_8230289_8230125_8230178.data.local.AppDatabase
import com.example.cmu_8230289_8230125_8230178.data.local.entity.UserEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class UserDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var userDao: UserDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        userDao = database.userDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        database.close()
    }

    private fun sampleUser(
        uid: String,
        name: String,
        isSynced: Boolean = true,
        streakDays: Int = 0
    ) = UserEntity(
        uid = uid,
        name = name,
        email = "$uid@mail.com",
        photoUrl = null,
        bio = "",
        totalDiscovered = 0,
        totalObservations = 0,
        streakDays = streakDays,
        lastActivityDate = "",
        isSynced = isSynced
    )

    @Test
    fun insertAndGetUserByIdFlow() = runTest {
        val user = sampleUser(uid = "u1", name = "Ana", streakDays = 5)
        userDao.insertUser(user)

        val loaded = userDao.getUserById("u1").first()
        assertNotNull(loaded)
        assertEquals("Ana", loaded?.name)
        assertEquals(5, loaded?.streakDays)
    }

    @Test
    fun getUserEntityById_Suspend_ReturnsUser() = runTest {
        val user = sampleUser(uid = "u1", name = "Rui")
        userDao.insertUser(user)

        val loaded = userDao.getUserEntityById("u1")
        assertEquals("Rui", loaded?.name)
    }

    @Test
    fun getUnsyncedUsers_ReturnsOnlyUnsyncedRecords() = runTest {
        val synced = sampleUser(uid = "u1", name = "Ana", isSynced = true)
        val unsynced = sampleUser(uid = "u2", name = "Rui", isSynced = false)

        userDao.insertUser(synced)
        userDao.insertUser(unsynced)

        val list = userDao.getUnsyncedUsers()
        assertEquals(listOf("u2"), list.map { it.uid })
    }

    @Test
    fun deleteUserById_RemovesUser() = runTest {
        val user = sampleUser(uid = "u1", name = "Ana")
        userDao.insertUser(user)

        userDao.deleteUserById("u1")
        val loaded = userDao.getUserEntityById("u1")
        assertNull(loaded)
    }
}