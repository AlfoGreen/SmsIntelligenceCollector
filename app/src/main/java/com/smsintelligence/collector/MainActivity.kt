package com.smsintelligence.collector

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.smsintelligence.collector.navigation.*
import com.smsintelligence.collector.ui.dashboard.DashboardScreen
import com.smsintelligence.collector.ui.messages.MessagesScreen
import com.smsintelligence.collector.ui.onboarding.OnboardingScreen
import com.smsintelligence.collector.ui.senders.SenderDetailScreen
import com.smsintelligence.collector.ui.senders.SendersScreen
import com.smsintelligence.collector.ui.senders.UnknownSendersScreen
import com.smsintelligence.collector.ui.categories.CategoriesScreen
import com.smsintelligence.collector.ui.export.ExportScreen
import com.smsintelligence.collector.ui.settings.SettingsScreen
import com.smsintelligence.collector.ui.theme.SmsCollectorTheme
import com.smsintelligence.core.data.datastore.PreferencesDataStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesDataStore: PreferencesDataStore

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SmsCollectorTheme {
                AppContent(
                    preferencesDataStore = preferencesDataStore,
                    onRequestSmsPermission = { requestSmsPermission() }
                )
            }
        }
    }

    private fun requestSmsPermission() {
        val permissions = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        requestPermissionLauncher.launch(permissions.toTypedArray())
    }
}

@Composable
fun AppContent(
    preferencesDataStore: PreferencesDataStore,
    onRequestSmsPermission: () -> Unit
) {
    val onboardingCompleted by produceState<Boolean?>(initialValue = null) {
        preferencesDataStore.isOnboardingCompleted.collect { value = it }
    }
    val scope = rememberCoroutineScope()
    val completed = onboardingCompleted
    if (completed == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()
    val startDestination = remember {
        if (completed) Screen.Dashboard.route else Screen.Onboarding.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onComplete = {
                    scope.launch { preferencesDataStore.setOnboardingCompleted() }
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                },
                onConsent = {
                    scope.launch { preferencesDataStore.setConsentGranted(true) }
                },
                onRequestPermission = onRequestSmsPermission
            )
        }

        composable(Screen.Dashboard.route) {
            MainScaffold(navController = navController, currentRoute = Screen.Dashboard.route) {
                DashboardScreen()
            }
        }

        composable(Screen.Messages.route) {
            MainScaffold(navController = navController, currentRoute = Screen.Messages.route) {
                MessagesScreen()
            }
        }

        composable(Screen.Senders.route) {
            MainScaffold(navController = navController, currentRoute = Screen.Senders.route) {
                SendersScreen(
                    onSenderClick = { senderId ->
                        navController.navigate(Screen.SenderDetail.createRoute(senderId))
                    }
                )
            }
        }

        composable(
            route = Screen.SenderDetail.route,
            arguments = listOf(navArgument("senderId") { type = NavType.LongType })
        ) { backStackEntry ->
            val senderId = backStackEntry.arguments?.getLong("senderId") ?: 0L
            SenderDetailScreen(senderId = senderId, onBack = { navController.popBackStack() })
        }

        composable(Screen.UnknownSenders.route) {
            MainScaffold(navController = navController, currentRoute = Screen.UnknownSenders.route) {
                UnknownSendersScreen()
            }
        }

        composable(Screen.Categories.route) {
            MainScaffold(navController = navController, currentRoute = Screen.Categories.route) {
                CategoriesScreen()
            }
        }

        composable(Screen.Export.route) {
            ExportScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.Settings.route) {
            MainScaffold(navController = navController, currentRoute = Screen.Settings.route) {
                SettingsScreen(
                    onNavigateToExport = { navController.navigate(Screen.Export.route) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    navController: NavController,
    currentRoute: String,
    content: @Composable (PaddingValues) -> Unit
) {
    val currentItem = bottomNavItems.find { it.screen.route == currentRoute }

    Scaffold(
        topBar = {
            if (currentItem != null) {
                TopAppBar(
                    title = { Text(currentItem.label) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        },
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = currentRoute == item.screen.route,
                        onClick = {
                            if (currentRoute != item.screen.route) {
                                navController.navigate(item.screen.route) {
                                    popUpTo(Screen.Dashboard.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            content(padding)
        }
    }
}