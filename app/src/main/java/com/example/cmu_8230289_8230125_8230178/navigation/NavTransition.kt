package com.example.cmu_8230289_8230125_8230178.navigation

import android.content.res.Configuration
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cmu_8230289_8230125_8230178.data.local.AppDatabase
import com.example.cmu_8230289_8230125_8230178.data.local.UserPreferences
import com.example.cmu_8230289_8230125_8230178.data.repository.CollectionRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.ObservationRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.SpeciesRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.UserRepository
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.LoginScreen
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.forgotPassword.ForgotPasswordScreen
import com.example.cmu_8230289_8230125_8230178.presentation.auth.register.RegisterScreen
import com.example.cmu_8230289_8230125_8230178.presentation.auth.welcomeScreen.WelcomeScreen
import com.example.cmu_8230289_8230125_8230178.presentation.collection.CollectionScreen
import com.example.cmu_8230289_8230125_8230178.presentation.collection.CollectionViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.home.HomeScreen
import com.example.cmu_8230289_8230125_8230178.presentation.home.HomeViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationScreen
import com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.EditProfileScreen
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.MySightingsMapScreen
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.ProfileStatisticsScreen
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileScreen
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.social.SocialScreen
import com.example.cmu_8230289_8230125_8230178.ui.adaptive.isTabletDevice
import com.google.firebase.auth.FirebaseAuth
import java.util.Locale

object AuthRoutes {
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val MAIN_APP = "main_app"
}

object ProfileRoutes {
    const val EDIT_PROFILE = "edit_profile"
    const val MY_SIGHTINGS_MAP = "my_sightings_map"
    const val STATISTICS = "profile_statistics"
}

private fun NavController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun RootNavGraph() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val currentConfig = LocalConfiguration.current
    val userPrefs = remember { UserPreferences(context) }
    val currentLanguageChoice by userPrefs.languageFlow.collectAsState(initial = "pt")

    val localizedContext = remember(currentLanguageChoice, currentConfig) {
        val locale = Locale.forLanguageTag(currentLanguageChoice)
        Locale.setDefault(locale)
        val config = Configuration(currentConfig)
        config.setLocale(locale)
        context.createConfigurationContext(config)
    }

    val activityOwner = context as? ActivityResultRegistryOwner

    if (activityOwner != null) {
        CompositionLocalProvider(
            LocalContext provides localizedContext,
            LocalConfiguration provides localizedContext.resources.configuration,
            LocalActivityResultRegistryOwner provides activityOwner
        ) {
            AppNavHost(navController)
        }
    } else {
        CompositionLocalProvider(
            LocalContext provides localizedContext,
            LocalConfiguration provides localizedContext.resources.configuration
        ) {
            AppNavHost(navController)
        }
    }
}

@Composable
private fun AppNavHost(navController: NavHostController) {
    val currentUser = remember { FirebaseAuth.getInstance().currentUser }
    val initialRoute = if (currentUser != null) AuthRoutes.MAIN_APP else AuthRoutes.WELCOME

    NavHost(
        navController = navController,
        startDestination = initialRoute
    ) {
        composable(AuthRoutes.WELCOME) {
            WelcomeScreen(
                onNavigateToLogin = {
                    navController.navigate(AuthRoutes.LOGIN)
                },
                onNavigateToRegister = {
                    navController.navigate(AuthRoutes.REGISTER)
                }
            )
        }

        composable(AuthRoutes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(AuthRoutes.MAIN_APP) {
                        popUpTo(AuthRoutes.WELCOME) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(AuthRoutes.REGISTER)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(AuthRoutes.FORGOT_PASSWORD)
                }
            )
        }

        composable(AuthRoutes.REGISTER) {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(AuthRoutes.MAIN_APP) {
                        popUpTo(AuthRoutes.WELCOME) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                },
                onBackToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(AuthRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onBackToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(AuthRoutes.MAIN_APP) {
            MainAppContent(
                onLogout = {
                    FirebaseAuth.getInstance().signOut()
                    navController.navigate(AuthRoutes.WELCOME) {
                        popUpTo(AuthRoutes.MAIN_APP) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

@Composable
fun MainAppContent(
    onLogout: () -> Unit
) {
    val innerNavController = rememberNavController()
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    val isTablet = isTabletDevice()
    val navBackStackEntry by innerNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val items = listOf(
        Screen.Home,
        Screen.Collection,
        Screen.Observation,
        Screen.Social,
        Screen.Profile
    )

    val isScreenSelected: (Screen) -> Boolean = { screen ->
        currentRoute == screen.route ||
                (screen == Screen.Profile && currentRoute != null && currentRoute in setOf(
                    ProfileRoutes.EDIT_PROFILE,
                    ProfileRoutes.MY_SIGHTINGS_MAP,
                    ProfileRoutes.STATISTICS
                ))
    }

    Scaffold(
        bottomBar = {
            if (!isTablet) {
                NavigationBar {
                    items.forEach { screen ->
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = screen.icon,
                                    contentDescription = stringResource(screen.titleRes)
                                )
                            },
                            label = {
                                Text(stringResource(screen.titleRes))
                            },
                            selected = isScreenSelected(screen),
                            onClick = {
                                if (!isScreenSelected(screen)) {
                                    innerNavController.navigateToTab(screen.route)
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isTablet) {
                TabletNavigationSidebar(
                    items = items,
                    isSelected = isScreenSelected,
                    onNavigate = { screen ->
                        if (!isScreenSelected(screen)) {
                            innerNavController.navigateToTab(screen.route)
                        }
                    }
                )
            }

            NavHost(
                navController = innerNavController,
                startDestination = Screen.Home.route,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                composable(Screen.Home.route) {
                    val userRepo = remember {
                        UserRepository(database.userDao())
                    }
                    val homeViewModel: HomeViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return HomeViewModel(userRepo) as T
                            }
                        }
                    )

                    HomeScreen(
                        viewModel = homeViewModel,
                        onRegisterSightingClick = {
                            innerNavController.navigateToTab(Screen.Observation.route)
                        },
                        onExploreMapClick = {
                            innerNavController.navigateToTab(Screen.Observation.route)
                        },
                        onViewInFeedClick = {
                            innerNavController.navigateToTab(Screen.Social.route)
                        }
                    )
                }

                composable(Screen.Collection.route) {
                    val collectionRepo = remember {
                        CollectionRepository(database.birdDao())
                    }
                    val collectionViewModel: CollectionViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return CollectionViewModel(collectionRepo) as T
                            }
                        }
                    )

                    CollectionScreen(viewModel = collectionViewModel)
                }

                composable(Screen.Observation.route) {
                    val observationRepo = remember {
                        ObservationRepository(
                            database.observationDao(),
                            database.birdDao(),
                            database.userDao()
                        )
                    }
                    val speciesRepo = remember {
                        SpeciesRepository(database.birdDao())
                    }
                    val observationViewModel: ObservationViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return ObservationViewModel(
                                    observationRepo,
                                    speciesRepo
                                ) as T
                            }
                        }
                    )

                    ObservationScreen(viewModel = observationViewModel)
                }

                composable(Screen.Social.route) {
                    SocialScreen()
                }

                composable(Screen.Profile.route) {
                    val userRepo = remember {
                        UserRepository(database.userDao())
                    }
                    val profileViewModel: ProfileViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return ProfileViewModel(userRepo) as T
                            }
                        }
                    )

                    ProfileScreen(
                        onEditProfileClick = {
                            innerNavController.navigate(ProfileRoutes.EDIT_PROFILE)
                        },
                        onMySightingsMapClick = {
                            innerNavController.navigate(ProfileRoutes.MY_SIGHTINGS_MAP)
                        },
                        onStatisticsClick = {
                            innerNavController.navigate(ProfileRoutes.STATISTICS)
                        },
                        onLogoutClick = onLogout,
                        viewModel = profileViewModel
                    )
                }

                composable(ProfileRoutes.EDIT_PROFILE) {
                    val userRepo = remember {
                        UserRepository(database.userDao())
                    }
                    val profileViewModel: ProfileViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return ProfileViewModel(userRepo) as T
                            }
                        }
                    )

                    EditProfileScreen(
                        onBackClick = {
                            innerNavController.popBackStack()
                        },
                        viewModel = profileViewModel
                    )
                }

                composable(ProfileRoutes.MY_SIGHTINGS_MAP) {
                    val userRepo = remember {
                        UserRepository(database.userDao())
                    }
                    val profileViewModel: ProfileViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return ProfileViewModel(userRepo) as T
                            }
                        }
                    )

                    MySightingsMapScreen(
                        onBackClick = {
                            innerNavController.popBackStack()
                        },
                        viewModel = profileViewModel
                    )
                }

                composable(ProfileRoutes.STATISTICS) {
                    val userRepo = remember {
                        UserRepository(database.userDao())
                    }
                    val profileViewModel: ProfileViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return ProfileViewModel(userRepo) as T
                            }
                        }
                    )

                    ProfileStatisticsScreen(
                        onBackClick = {
                            innerNavController.popBackStack()
                        },
                        viewModel = profileViewModel
                    )
                }
            }
        }
    }
}