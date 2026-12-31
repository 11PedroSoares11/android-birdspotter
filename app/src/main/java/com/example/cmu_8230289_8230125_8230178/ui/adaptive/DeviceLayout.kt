package com.example.cmu_8230289_8230125_8230178.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

private const val TABLET_MIN_SMALLEST_WIDTH_DP = 600

@Composable
fun isTabletDevice(): Boolean {
    return LocalConfiguration.current.smallestScreenWidthDp >= TABLET_MIN_SMALLEST_WIDTH_DP
}