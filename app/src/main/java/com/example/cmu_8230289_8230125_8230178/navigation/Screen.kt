package com.example.cmu_8230289_8230125_8230178.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.cmu_8230289_8230125_8230178.R

sealed class Screen(val route: String, @StringRes val titleRes: Int, val title: String, val icon: ImageVector) {
    object Home : Screen("home", R.string.nav_home, "Início", Icons.Default.Home)
    object Collection : Screen("collection", R.string.nav_collection, "Coleção", Icons.Default.Star)
    object Observation : Screen("observation", R.string.nav_observation, "Observação", Icons.Default.Explore)
    object Social : Screen("social", R.string.nav_social, "Social", Icons.Default.Person)
    object Profile : Screen("profile", R.string.nav_profile, "Perfil", Icons.Default.Pets)
}