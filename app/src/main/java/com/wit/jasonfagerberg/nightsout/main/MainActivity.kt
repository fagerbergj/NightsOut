package com.wit.jasonfagerberg.nightsout.main

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wit.jasonfagerberg.nightsout.addDrink.AddDrinkViewModel
import com.wit.jasonfagerberg.nightsout.addDrink.ui.AddDrinkScreen
import com.wit.jasonfagerberg.nightsout.home.HomeViewModel
import com.wit.jasonfagerberg.nightsout.home.ui.HomeScreen
import com.wit.jasonfagerberg.nightsout.log.ui.LogNavScreen
import com.wit.jasonfagerberg.nightsout.log.ui.LogViewModel
import com.wit.jasonfagerberg.nightsout.manageDB.ui.ManageDBScreen
import com.wit.jasonfagerberg.nightsout.manageDB.ui.ManageDBViewModel
import com.wit.jasonfagerberg.nightsout.profile.ProfileScreen
import com.wit.jasonfagerberg.nightsout.profile.ProfileViewModel
import com.wit.jasonfagerberg.nightsout.settings.SettingsRepository
import com.wit.jasonfagerberg.nightsout.settings.SettingsScreen
import com.wit.jasonfagerberg.nightsout.settings.SettingsViewModel
import com.wit.jasonfagerberg.nightsout.settings.isDarkForMode
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutTheme
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : AppCompatActivity() {

    private val settingsRepo: SettingsRepository by inject()

    private val homeViewModel           : HomeViewModel       by viewModel()
    private val profileViewModel        : ProfileViewModel    by viewModel()
    private val addDrinkViewModel       : AddDrinkViewModel   by viewModel()
    private val manageDBViewModel       : ManageDBViewModel   by viewModel()
    private val logViewModel            : LogViewModel        by viewModel()
    private val settingsViewModel       : SettingsViewModel   by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val darkMode = isDarkForMode(themeMode, isSystemInDarkTheme())

            NightsOutTheme(darkMode = darkMode) {
                MainContent(isDarkMode = darkMode)
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Suppress("LongMethod")
    @Composable
    private fun MainContent(isDarkMode: Boolean) {
        val navController = rememberNavController()
        val onToggleTheme: (Boolean) -> Unit = { settingsViewModel.toggleDarkTheme(it) }

        val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
        val showBottomBar = currentRoute in listOf("home", "log", "profile")

        Scaffold(
            bottomBar = {
                if (showBottomBar) BottomNav(navController, currentRoute!!)
            },
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Column(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                NavHost(navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            viewModel = homeViewModel,
                            isDarkMode = isDarkMode,
                            onToggleTheme = onToggleTheme,
                            // canUnfavorite=true: adding from Home must append to tonight's session
                            onAddDrinkClicked = { navController.navigate("add_drink/true/false") },
                            onEditDrink = { index, drink ->
                                addDrinkViewModel.beginEdit(drink, index)
                                navController.navigate("add_drink/true/false")
                            },
                            onNavigateToProfile = {
                                navController.navigate("profile") { launchSingleTop = true }
                            },
                            onDrinksLoadFailed = {}
                        )
                    }

                    composable("log") {
                        LogNavScreen(viewModel = logViewModel, isDarkMode = isDarkMode, onToggleTheme = onToggleTheme)
                    }

                    composable("profile") {
                        ProfileRoute(navController, isDarkMode, onToggleTheme)
                    }

                    composable(
                        route = "add_drink/{canUnfavorite}/{favorited}",
                        arguments = listOf(
                            navArgument("canUnfavorite") { type = NavType.BoolType; defaultValue = true },
                            navArgument("favorited") { type = NavType.BoolType; defaultValue = false }
                        )
                    ) { entry ->
                        val canUnfavorite = runCatching {
                            entry.arguments?.getBoolean("canUnfavorite", true) ?: true
                        }.getOrElse { true }
                        val fAvorited = runCatching {
                            entry.arguments?.getBoolean("favorited", false) ?: false
                        }.getOrElse { false }

                        // wire callbacks + initial data once per destination entry
                        // (the ViewModel is activity-scoped, so callbacks must be
                        // set here — AddDrinkActivity does the same for its path)
                        LaunchedEffect(canUnfavorite, fAvorited) {
                            addDrinkViewModel.canUnfavorite = canUnfavorite
                            if (fAvorited) addDrinkViewModel.setFavorited(true)
                            addDrinkViewModel.loadInitialData()
                            addDrinkViewModel.onDrinkAdded = {
                                homeViewModel.refreshCurrentSession()
                                navController.popBackStack()
                            }
                            addDrinkViewModel.onNavigateBack = {
                                homeViewModel.refreshCurrentSession()
                                navController.popBackStack()
                            }
                            addDrinkViewModel.onErrorToast = { msg ->
                                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                        // Registered inside the destination so it sits above NavHost's
                        // internal BackHandler (Scaffold subcomposes NavHost after the
                        // outer BackHandler).
                        androidx.activity.compose.BackHandler {
                            addDrinkViewModel.navigateBack()
                        }
                        AddDrinkScreen(
                            viewModel = addDrinkViewModel,
                            isDarkMode = isDarkMode,
                            onToggleTheme = onToggleTheme
                        )
                    }

                    composable("settings") { SettingsRoute(navController) }

                    composable("manage_db") {
                        ManageDBScreen(
                            viewModel = manageDBViewModel,
                            onBack = { navController.popBackStack() },
                            onDeleteConfirmed = {}
                        )
                    }
                }
            }
        }

        androidx.activity.compose.BackHandler {
            if (!navController.popBackStack()) {
                onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    @Composable
    private fun BottomNav(
        navController: androidx.navigation.NavHostController, 
        currentRoute: String
    ) {
        NavigationBar {
            val items = listOf(
                BottomNavItem.Home, BottomNavItem.Log, BottomNavItem.Profile,
            )
            items.forEach { item ->
                val selected = currentRoute == item.route
                NavigationBarItem(
                    icon = {
                        Icon(
                            if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label
                        )
                    },
                    label = { Text(item.label) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    selected = selected,
                    onClick = {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    }

    @Composable
    private fun ProfileRoute(
        navController: androidx.navigation.NavHostController,
        isDarkMode: Boolean,
        onToggleTheme: (Boolean) -> Unit
    ) {
        val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
        val showBac by settingsViewModel.showBacNotification.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { profileViewModel.refreshFavorites() }

        // The form is always rendered; an unconfigured profile shows a setup
        // banner above it instead of a dead end.
        ProfileScreen(
            viewModel = profileViewModel,
            isDarkMode = isDarkMode,
            onToggleTheme = onToggleTheme,
            themeMode = themeMode,
            onAppearanceChange = settingsViewModel::setThemeMode,
            showBacNotification = showBac,
            onToggleBacNotification = { enabled -> setBacNotification(enabled) },
            onManageFavoritesRecents = { navController.navigate("add_drink/false/false") }
        )
    }

    private fun setBacNotification(enabled: Boolean) {
        lifecycleScope.launch {
            settingsRepo.setShowBacNotification(enabled)
            if (enabled) {
                val intent = android.content.Intent(
                    this@MainActivity, com.wit.jasonfagerberg.nightsout.notification.BacNotificationService::class.java).apply {
                        action = com.wit.jasonfagerberg.nightsout.constants.Constants.ACTION.START_SERVICE }
                startService(intent)
            } else {
                val intent = android.content.Intent(
                    application, com.wit.jasonfagerberg.nightsout.notification.BacNotificationService::class.java).apply {
                        action = com.wit.jasonfagerberg.nightsout.constants.Constants.ACTION.UPDATE_NOTIFICATION }
                startService(intent)
            }
        }
    }

    @Composable
    private fun SettingsRoute(navController: androidx.navigation.NavHostController) {
        val scope = lifecycleScope
        val showBac by settingsViewModel.showBacNotification.collectAsStateWithLifecycle()
        val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
        val isDarkMode = isDarkForMode(themeMode, isSystemInDarkTheme())
        val h24 by settingsViewModel.use24HourTime.collectAsStateWithLifecycle()

        // ponytail: onToggleBac/onToggle24h are non-suspend (Boolean) -> Unit; 
        SettingsScreen(
            showBac = showBac,
            isDarkMode = isDarkMode,
            use24h = h24,
            onBack = { navController.popBackStack() },
            onToggleBac = { enabled -> setBacNotification(enabled) },
            onToggleDarkMode = { toggledOn -> settingsViewModel.toggleDarkTheme(toggledOn) },
            onToggle24h = { use24 -> 
                scope.launch { settingsRepo.setUse24HourTime(use24) }
            }
        )
    }

    override fun onResume() {
        super.onResume()
        mApp?.mCurrentActivity = this
    }

    private var mApp: NightsOutApplication? = null
}

