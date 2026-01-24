package com.fitbuddy.phoneapp

import android.content.Context
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fitbuddy.phoneapp.ui.theme.FitBuddyTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Exercises : Screen("exercises", "Exercises", Icons.Default.Settings)
    object Workouts : Screen("workouts", "Workouts", Icons.Default.Build)
    object Calendar : Screen("calendar", "Calendar", Icons.Default.DateRange)
    object Profile : Screen("profile", "Profile", Icons.Default.Person)
    object DayDetails : Screen("day_details/{session_id}", "Day Details", Icons.Default.DateRange)
}

private const val HEART_RATE_PATH = "/heart_rate"
private const val HEART_RATE_KEY = "heart_rate"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FitBuddyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = { BottomNavigationBar(navController) }
    ) {
        Box(modifier = Modifier.padding(it)) {
            NavigationGraph(navController = navController)
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val items = listOf(
        Screen.Home,
        Screen.Exercises,
        Screen.Workouts,
        Screen.Calendar,
        Screen.Profile
    )
    NavigationBar {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        items.forEach { screen ->
            NavigationBarItem(
                icon = { Icon(screen.icon, contentDescription = screen.label) },
                label = { Text(screen.label) },
                selected = currentRoute == screen.route,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.startDestinationId)
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

@Composable
fun NavigationGraph(navController: NavHostController) {
    val publicData: PublicData = viewModel()

    NavHost(navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) {
            InstrumentsList()
        }
        composable(Screen.Exercises.route) {
            Exercises()
        }
        composable(Screen.Workouts.route) {
            Workouts()
        }
        composable(Screen.Calendar.route) {
            val sessions by publicData.sessions.collectAsState()
            Calendar(sessions = sessions, onDayClick = { _, sessionId ->
                if (sessionId != null) {
                    navController.navigate("day_details/$sessionId")
                }
            })
        }
        composable(Screen.Profile.route) {
            Profile()
        }
        composable(
            route = Screen.DayDetails.route,
            arguments = listOf(navArgument("session_id") { type = NavType.IntType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getInt("session_id")
            if (sessionId != null) {
                DayDetailsScreen(session_id = sessionId, onDismissRequest = { navController.popBackStack() })
            }
        }
    }
}

@Composable
fun InstrumentsList() {
    val context = LocalContext.current
    var heartRate by remember { mutableStateOf("...") }

    val dataClient = Wearable.getDataClient(context)

    val dataChangedListener = object : DataClient.OnDataChangedListener {
        override fun onDataChanged(dataEvents: DataEventBuffer) {
            dataEvents.forEach { event ->
                if (event.type == DataEvent.TYPE_CHANGED) {
                    val dataMapItem = DataMapItem.fromDataItem(event.dataItem)
                    if (event.dataItem.uri.path == HEART_RATE_PATH) {
                        heartRate = dataMapItem.dataMap.getInt(HEART_RATE_KEY, 0).toString()
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        dataClient.addListener(dataChangedListener)
        onDispose {
            dataClient.removeListener(dataChangedListener)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Heart Rate: $heartRate")
    }
}

suspend fun sendSessionToWatch(context: Context, accessToken: String, refreshToken: String) {
    val messageClient = Wearable.getMessageClient(context)
    try {
        // 1. Znajdź połączone węzły (zegarek)
        val nodes = Wearable.getNodeClient(context).connectedNodes.await()

        // 2. Przygotuj dane (najprościej jako string z separatorem lub JSON)
        // W pracy inżynierskiej lepiej użyć JSON, tu dla uproszczenia string
        val payload = "$accessToken:$refreshToken".toByteArray(Charsets.UTF_8)

        // 3. Wyślij do każdego połączonego urządzenia
        nodes.forEach { node ->
            messageClient.sendMessage(
                node.id,
                "/auth/session_sync", // Ścieżka, na którą nasłuchuje zegarek
                payload
            ).await()
            println("Wysłano sesję do: ${node.displayName}")
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}