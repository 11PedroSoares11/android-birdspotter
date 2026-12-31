package com.example.cmu_8230289_8230125_8230178.workManager

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.cmu_8230289_8230125_8230178.WorkManager.SyncObservationsWorker
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SyncObservationsWorkerTest {

    @Test
    fun enqueueOneTime_ExecutesSafely() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        SyncObservationsWorker.enqueueOneTime(context)
    }

    @Test
    fun schedulePeriodic_ExecutesSafely() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        SyncObservationsWorker.schedulePeriodic(context)
    }

    @Test
    fun doWork_WhenUnauthenticated_ReturnsFailure() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val worker = TestListenableWorkerBuilder<SyncObservationsWorker>(context).build()
        val result = worker.doWork()

        if (FirebaseAuth.getInstance().currentUser == null) {
            assertEquals(ListenableWorker.Result.failure(), result)
        } else {
            assertNotNull(result)
        }
    }
}
