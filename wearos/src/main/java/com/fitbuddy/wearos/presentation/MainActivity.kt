package com.fitbuddy.wearos.presentation

import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.gotrue.user.UserSession
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.launch
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.*
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class TodaysSession(
    val session_id: Int,
    val title: String,
    val description: String?
)

// Enum do zarządzania stanem logowania w UI
enum class AuthState {
    CHECKING,       // Sprawdzamy czy są tokeny
    WAITING_FOR_PHONE, // Nie ma tokenów, czekamy na telefon
    LOGGED_IN       // Mamy tokeny, pokazujemy aplikację
}

class MainActivity : ComponentActivity(), MessageClient.OnMessageReceivedListener {

    // Stan autoryzacji widoczny dla całej aktywności
    private val _authState = mutableStateOf(AuthState.CHECKING)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            // Obserwujemy stan autoryzacji
            val authState by _authState

            when (authState) {
                AuthState.CHECKING -> {
                    // Ekran startowy / ładowania
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    // Uruchamiamy sprawdzanie tylko raz
                    LaunchedEffect(Unit) {
                        checkAuth()
                    }
                }
                AuthState.WAITING_FOR_PHONE -> {
                    // Ekran informujący o oczekiwaniu na telefon
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Text(
                                "Łączenie z telefonem...",
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }
                AuthState.LOGGED_IN -> {
                    // Główna aplikacja
                    FitBuddyApp()
                }
            }
        }
    }

    // Funkcja sprawdzająca czy mamy tokeny zapisane lokalnie
    private fun checkAuth() {
        val masterKey = MasterKey.Builder(applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        val sharedPreferences = EncryptedSharedPreferences.create(
            applicationContext,
            "secret_shared_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        val accessToken = sharedPreferences.getString("ACCESS_TOKEN", null)
        val refreshToken = sharedPreferences.getString("REFRESH_TOKEN", null)

        if (accessToken != null && refreshToken != null) {
            // Mamy tokeny -> logujemy do Supabase i zmieniamy stan na zalogowany
            restoreSupabaseSession(accessToken, refreshToken)
            _authState.value = AuthState.LOGGED_IN
        } else {
            // Nie mamy tokenów -> prosimy telefon
            _authState.value = AuthState.WAITING_FOR_PHONE
            // Zakładam, że masz tę funkcję w Utils.kt (jak ustaliliśmy wcześniej)
            // Używamy coroutine scope lifecycleScope lub GlobalScope w ostateczności,
            // ale tutaj requestSessionFromPhone jest suspend, więc potrzebuje scope.
            // W Composable robiliśmy to w LaunchedEffect, tutaj w Activity:
            // Uwaga: requestSessionFromPhone musi być wywołane w kontekście korutyn.
            // Dla uproszczenia zakładam, że Utils ma odpowiednią obsługę lub wywołamy to w LaunchedEffect wyżej.
            // W tym przypadku najlepiej wywołać to w LaunchedEffect wewnątrz bloku CHECKING (poprawiłem wyżej logicznie).

            // FIX: Wywołanie żądania przenosimy do LaunchedEffect w Compose albo tutaj w backgroundzie
            kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) { // Tylko dla przykładu, użyj lifecycleScope
                requestSessionFromPhone(applicationContext)
            }
        }
    }

    // Główny kontener nawigacji (oddzielony od logiki Activity)
    @Composable
    fun FitBuddyApp() {
        val workoutViewModel: WorkoutViewModel = viewModel()
        val trainingPlanViewModel: TrainingPlanViewModel = viewModel()
        val navController = rememberSwipeDismissableNavController()

        SwipeDismissableNavHost(
            navController = navController,
            startDestination = "choose_workout"
        ) {
            composable("choose_workout") {
                ChooseWorkoutScreen(
                    trainingPlanViewModel = trainingPlanViewModel,
                    onPlanSelected = { planId ->
                        workoutViewModel.fetchForPlan(planId)
                        navController.navigate("summary")
                    },
                    onSessionSelected = { sessionId ->
                        workoutViewModel.fetchForSession(sessionId)
                        navController.navigate("summary")
                    }
                )
            }
            composable("summary") {
                WorkoutSummaryScreen(workoutViewModel) {
                    workoutViewModel.startWorkout()
                    navController.navigate("workout")
                }
            }
            composable("workout") {
                WorkoutScreen(workoutViewModel) {
                    navController.popBackStack()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Wearable.getMessageClient(this).addListener(this)
    }

    override fun onPause() {
        super.onPause()
        Wearable.getMessageClient(this).removeListener(this)
    }

    // Odbieranie tokenów z telefonu
    override fun onMessageReceived(messageEvent: MessageEvent) {
        // 1. Dodaj ten log, żeby widzieć KAŻDĄ wiadomość
        println("Zegarek: Coś przyszło! Ścieżka: ${messageEvent.path}")

        // 2. TUTAJ BYŁ BŁĄD - zmień na "/auth/session_response"
        if (messageEvent.path == "/auth/session_response") {
            val data = String(messageEvent.data, Charsets.UTF_8)
            val parts = data.split(":")

            if (parts.size == 2) {
                val accessToken = parts[0]
                val refreshToken = parts[1]

                println("Zegarek: Otrzymano tokeny! Access: ${accessToken.take(10)}...")

                saveTokensSecurely(accessToken, refreshToken)
                restoreSupabaseSession(accessToken, refreshToken)

                // Aktualizacja UI
                _authState.value = AuthState.LOGGED_IN
            }
        }
    }

    private fun restoreSupabaseSession(access: String, refresh: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                println("Zegarek: Próba importu sesji...")

                // Używamy UserSession zamiast Session
                val session = UserSession(
                    accessToken = access,
                    refreshToken = refresh,
                    expiresIn = 3600L, // Wymagany Long
                    tokenType = "Bearer",
                    user = null, // Supabase sobie to uzupełni
                    type = "recovery" // Wymagane w UserSession
                )

                // Importujemy
                supabase.auth.importSession(session)

                // Odświeżamy użytkownika
                val user = supabase.auth.retrieveUserForCurrentSession(updateSession = true)

                println("Zegarek: SUKCES! Zalogowano jako user_id: ${user.id}")

                // Opcjonalnie: Zaktualizuj UI
                _authState.value = AuthState.LOGGED_IN

            } catch (e: Exception) {
                println("Zegarek: BŁĄD importu sesji: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    private fun saveTokensSecurely(accessToken: String, refreshToken: String) {
        val masterKey = MasterKey.Builder(applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        val sharedPreferences = EncryptedSharedPreferences.create(
            applicationContext,
            "secret_shared_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        sharedPreferences.edit()
            .putString("ACCESS_TOKEN", accessToken)
            .putString("REFRESH_TOKEN", refreshToken)
            .apply()
    }
}

// ---------------------------------------------------------
// Ekran Wyboru Treningu (Poprawiony i wyczyszczony)
// ---------------------------------------------------------

@Composable
fun ChooseWorkoutScreen(
    trainingPlanViewModel: TrainingPlanViewModel,
    onPlanSelected: (Int) -> Unit,
    onSessionSelected: (Int) -> Unit
) {
    val trainingPlans by trainingPlanViewModel.trainingPlans.collectAsState()
    val isLoading by trainingPlanViewModel.isLoading.collectAsState()
    val errorMessage by trainingPlanViewModel.errorMessage.collectAsState()

    val listState = rememberScalingLazyListState()

    var todaysWorkout by remember { mutableStateOf<TodaysSession?>(null) }
    var isTodaysWorkoutLoading by remember { mutableStateOf(true) }

    // Pobieranie dzisiejszego treningu
    LaunchedEffect(Unit) {
        isTodaysWorkoutLoading = true
        withContext(Dispatchers.IO) {
            try {
                // Upewnij się, że 'supabase' jest dostępne (np. jako globalna zmienna lub wstrzyknięte)
                todaysWorkout = supabase.from("sessions").select {
                    filter {
                        // Tutaj warto pobierać ID użytkownika z aktualnej sesji Supabase, a nie na sztywno
                        // eq("user_id", supabase.auth.currentUserOrNull()?.id ?: "")
                        eq("user_id", "ddfa087e-81cb-4474-bf9f-acb72786f92c")
                        eq("date", LocalDate.now().toString())
                    }
                }.decodeSingleOrNull<TodaysSession>()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isTodaysWorkoutLoading = false
            }
        }
    }

    Scaffold(
        timeText = { TimeText() },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sekcja: Dzisiejszy trening
            if (isTodaysWorkoutLoading) {
                item {
                    Box(modifier = Modifier.padding(bottom = 10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.fillMaxWidth(0.2f))
                    }
                }
            } else if (todaysWorkout != null) {
                item {
                    Text(
                        "Today",
                        style = MaterialTheme.typography.title3,
                        color = MaterialTheme.colors.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                item {
                    val workout = todaysWorkout!!
                    Card(
                        onClick = { onSessionSelected(workout.session_id) },
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(workout.title, style = MaterialTheme.typography.button)
                            workout.description?.let {
                                Text(it, style = MaterialTheme.typography.caption2)
                            }
                        }
                    }
                }
                item {
                    // Odstęp
                    Box(modifier = Modifier.padding(8.dp))
                }
            }

            // Sekcja: Inne plany
            item {
                Text("Training Plans", style = MaterialTheme.typography.caption1)
            }

            if (isLoading) {
                item { CircularProgressIndicator() }
            } else if (errorMessage != null) {
                item { Text("Error: $errorMessage") }
            } else {
                items(trainingPlans) { plan ->
                    Card(
                        onClick = { onPlanSelected(plan.id) },
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(plan.title, style = MaterialTheme.typography.title3)
                        }
                    }
                }
            }
        }
    }
}