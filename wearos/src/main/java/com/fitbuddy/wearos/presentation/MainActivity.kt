package com.fitbuddy.wearos.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Button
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
import kotlinx.serialization.Serializable

@Serializable
data class SessionExercise(
    val session_id: Int,
    val exercise_id: Int,
    val exercise_title: String,
    val reps: Int,
    val weight: Double,
    val breakTime: Int,
    val order: Int,
)


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val workoutViewModel: WorkoutViewModel = viewModel()
            val navController = rememberSwipeDismissableNavController()

            SwipeDismissableNavHost(
                navController = navController,
                startDestination = "summary"
            ) {
                composable("summary") {
                    WorkoutSummaryScreen(workoutViewModel) {
                        navController.navigate("workout")
                    }
                }
                composable("workout") {
                    WorkoutScreen(workoutViewModel)
                }
            }
        }
    }
}

@Composable
fun WorkoutSummaryScreen(workoutViewModel: WorkoutViewModel, onStartClick: () -> Unit) {
    val sessionExercises by workoutViewModel.sessionExercises.collectAsState()
    val isLoading by workoutViewModel.isLoading.collectAsState()
    val errorMessage by workoutViewModel.errorMessage.collectAsState()
    val sessionTitle by workoutViewModel.sessionTitle.collectAsState()
    val listState = rememberScalingLazyListState()

    Scaffold(
        timeText = { TimeText() },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            state = listState
        ) {
            item {
                Text(
                    text = sessionTitle,
                    style = MaterialTheme.typography.title1,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }

            if (isLoading) {
                item {
                    CircularProgressIndicator()
                }
            } else if (errorMessage != null) {
                item {
                    Text("Błąd: $errorMessage")
                }
            } else if (sessionExercises.isEmpty()) {
                item {
                    Text("Brak ćwiczeń w tej sesji.")
                }
            } else {
                val groupedExercises = sessionExercises.groupBy { it.exercise_title }

                groupedExercises.forEach { (title, exercises) ->
                    item {
                        ExerciseItem(title = title, sets = exercises)
                    }
                }

                item {
                    Button(
                        onClick = onStartClick, // Wywołanie nawigacji
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Text("Start")
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseItem(title: String, sets: List<SessionExercise>) {
    Card(
        onClick = { /* Można tu dodać np. nawigację do szczegółów ćwiczenia */ },
        modifier = Modifier.fillMaxWidth(0.9f)
    ) {
        Column(
            modifier = Modifier.padding(8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.title3)
            Spacer(modifier = Modifier.height(4.dp))
            Column(modifier = Modifier.padding(start = 8.dp)) {
                sets.sortedBy { it.order }.forEachIndexed { index, set ->
                    SetItem(set = set, setNumber = index + 1)
                }
            }
        }
    }
}

@Composable
fun SetItem(set: SessionExercise, setNumber: Int) {
    Text(
        text = "Set $setNumber: ${set.reps} reps, ${set.weight}kg, ${set.breakTime}s break",
        style = MaterialTheme.typography.body2,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}
