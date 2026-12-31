package com.example.cmu_8230289_8230125_8230178

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.cmu_8230289_8230125_8230178.data.local.UserPreferences
import com.example.cmu_8230289_8230125_8230178.navigation.RootNavGraph
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.cmu_8230289_8230125_8230178.WorkManager.DailyRainWorker

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        DailyRainWorker.schedule(applicationContext)
        setContent {
            val context = LocalContext.current
            val userPrefs = remember { UserPreferences(context) }
            val isDarkTheme by userPrefs.isDarkThemeFlow.collectAsState(initial = false)

            CMU_8230289_8230125_8230178Theme(
                darkTheme = isDarkTheme
            ) {
                RootNavGraph()
            }
        }
    }
}