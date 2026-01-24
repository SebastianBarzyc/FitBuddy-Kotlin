package com.fitbuddy.wearos.presentation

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

@Composable
fun WorkoutSummaryScreen(workoutViewModel: WorkoutViewModel, onStartClick: () -> Unit) {
    val workoutExercises by workoutViewModel.workoutExercises.collectAsState()
    val isLoading by workoutViewModel.isLoading.collectAsState()
    val errorMessage by workoutViewModel.errorMessage.collectAsState()
    val workoutTitle by workoutViewModel.workoutTitle.collectAsState()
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
                    text = workoutTitle,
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
                    Text("Error: $errorMessage")
                }
            } else if (workoutExercises.isEmpty()) {
                item {
                    Text("No exercises in this session.")
                }
            } else {
                // 2. Poprawiona logika grupowania
                val groupedExercises = workoutExercises.groupBy { it.exercise_title }

                groupedExercises.forEach { (title, exercises) ->
                    item {
                        ExerciseItem(title = title, sets = exercises)
                    }
                }

                item {
                    Button(
                        onClick = onStartClick,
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
fun ExerciseItem(title: String, sets: List<WorkoutExercise>) { // 3. Poprawiony typ parametru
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
fun SetItem(set: WorkoutExercise, setNumber: Int) { // 4. Poprawiony typ parametru
    Text(
        text = "Set $setNumber: ${set.reps} reps, ${set.weight}kg, ${set.breakTime}s break",
        style = MaterialTheme.typography.body2,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}
