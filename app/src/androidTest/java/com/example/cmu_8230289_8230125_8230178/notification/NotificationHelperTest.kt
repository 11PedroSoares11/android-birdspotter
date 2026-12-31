package com.example.cmu_8230289_8230125_8230178.notification

import android.Manifest
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationHelperTest {

    private fun canPostNotifications(): Boolean {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    @Test
    fun showRainNotification_MatchesPermissionStateWithoutThrowing() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val expectedShown = canPostNotifications()

        val shownRain = NotificationHelper.showRainNotification(
            context = context,
            locationName = "Porto",
            probability = 75,
            willRain = true
        )
        assertEquals(expectedShown, shownRain)

        val shownNoRain = NotificationHelper.showRainNotification(
            context = context,
            locationName = "Lisboa",
            probability = 10,
            willRain = false
        )
        assertEquals(expectedShown, shownNoRain)
    }

    @Test
    fun showSyncNotification_ExecutesSafely() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        NotificationHelper.showSyncNotification(context = context, count = 1)
        NotificationHelper.showSyncNotification(context = context, count = 5)
    }

    @Test
    fun showNotification_CreatesChannelsOnAndroidO() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        NotificationHelper.showSyncNotification(context = context, count = 1)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && canPostNotifications()) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val syncChannel = manager.getNotificationChannel("sync_channel")
            val weatherChannel = manager.getNotificationChannel("weather_channel")
            assertNotNull(syncChannel)
            assertNotNull(weatherChannel)
        }
    }
}