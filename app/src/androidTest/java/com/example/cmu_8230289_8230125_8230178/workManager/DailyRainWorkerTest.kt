package com.example.cmu_8230289_8230125_8230178.workManager

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.example.cmu_8230289_8230125_8230178.WorkManager.DailyRainWorker
import com.example.cmu_8230289_8230125_8230178.data.local.UserPreferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class DailyRainWorkerTest {

    @Test
    fun schedule_ExecutesSafely() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        DailyRainWorker.schedule(context)
    }

    @Test
    fun doWork_WhenAlreadyNotifiedToday_ReturnsSuccess() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = UserPreferences(context)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        prefs.saveLastRainNotificationDate(today)

        val worker = TestListenableWorkerBuilder<DailyRainWorker>(context).build()
        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun doWork_WhenCatchUp_ExecutesWithoutCrashing() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val worker = TestListenableWorkerBuilder<DailyRainWorker>(context)
            .setInputData(workDataOf("catch_up" to true))
            .build()
        val result = worker.doWork()

        assertNotNull(result)
    }
}
