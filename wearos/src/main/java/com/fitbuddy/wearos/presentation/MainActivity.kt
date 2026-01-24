package com.fitbuddy.wearos.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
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
                        onPlanSelected = {
                            planId ->
                            workoutViewModel.fetchForPlan(planId)
                            navController.navigate("summary")
                        },
                        onSessionSelected = {
                            sessionId ->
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
    }
}

@Composable
fun ChooseWorkoutScreen(
    trainingPlanViewModel: TrainingPlanViewModel,
    onPlanSelected: (Int) -> Unit,
    onSessionSelected: (Int) -> Unit // Nowa funkcja do obsługi sesji
) {
    val trainingPlans by trainingPlanViewModel.trainingPlans.collectAsState()
    val isLoading by trainingPlanViewModel.isLoading.collectAsState()
    val errorMessage by trainingPlanViewModel.errorMessage.collectAsState()
    val listState = rememberScalingLazyListState()

    var todaysWorkout by remember { mutableStateOf<TodaysSession?>(null) }
    var isTodaysWorkoutLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isTodaysWorkoutLoading = true
        withContext(Dispatchers.IO) {
            try {
                todaysWorkout = supabase.from("sessions").select {
                    filter {
                        eq("user_id", "ddfa087e-81cb-4474-bf9f-acb72786f92c")
                        eq("date", LocalDate.now().toString())
                    }
                }.decodeSingleOrNull<TodaysSession>()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                println("todaysWorkout: $todaysWorkout")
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
            if (isTodaysWorkoutLoading) {
                item { CircularProgressIndicator() }
            } else if (todaysWorkout != null) {
                item {
                    Text("Today's Workout", style = MaterialTheme.typography.title2)
                }
                item {
                    val workout = todaysWorkout
                    if (workout != null) {
                        Card(
                            onClick = { onSessionSelected(workout.session_id) }, // Wywołaj nową funkcję
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(workout.title, style = MaterialTheme.typography.title3)
                                workout.description?.let {
                                    Text(it, style = MaterialTheme.typography.body2)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Choose another workout", style = MaterialTheme.typography.title3)
            }

            if (isLoading) {
                item { CircularProgressIndicator() }
            } else if (errorMessage != null) {
                item { Text("Error: $errorMessage") }
            } else {
                items(trainingPlans) { plan ->
                    Card(
                        onClick = { onPlanSelected(plan.id) }, // Ta funkcja pozostaje bez zmian
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(plan.title, style = MaterialTheme.typography.title3)
                            plan.description?.let {
                                Text(it, style = MaterialTheme.typography.body2)
                            }
                        }
                    }
                }
            }
        }
    }
}
