package com.fitbuddy.wearos.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text

@Composable
fun WorkoutScreen(workoutViewModel: WorkoutViewModel, onFinish: () -> Unit) {
    val currentStep by workoutViewModel.currentStep.collectAsState()
    val breakTimeRemaining by workoutViewModel.breakTimeRemaining.collectAsState()
    val totalWorkoutDuration by workoutViewModel.totalWorkoutDuration.collectAsState()
    val totalWeightLifted by workoutViewModel.totalWeightLifted.collectAsState()
    val currentStepIndex by workoutViewModel.currentStepIndex.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (val step = currentStep) {
            is WorkoutStep.Exercise -> {
                Text(text = step.exercise.exercise_title, style = MaterialTheme.typography.title1, textAlign = TextAlign.Center)
                Text(text = "Set ${step.setNumber} of ${step.totalSets}", style = MaterialTheme.typography.caption1)
                Text(text = "${step.exercise.reps} reps at ${step.exercise.weight}kg", style = MaterialTheme.typography.title3)
            }
            is WorkoutStep.Break -> {
                Text(text = "Break", style = MaterialTheme.typography.title1)
                Text(text = "$breakTimeRemaining seconds", style = MaterialTheme.typography.title3)
            }
            is WorkoutStep.Finished -> {
                Text(text = "Workout Finished!", style = MaterialTheme.typography.title1, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Duration: $totalWorkoutDuration", style = MaterialTheme.typography.body1)
                Text(text = "Total Weight: ${totalWeightLifted}kg", style = MaterialTheme.typography.body1)
            }
            null -> {
                Text("Preparing workout...")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (currentStep is WorkoutStep.Finished) {
            Button(onClick = onFinish) {
                Text("Finish")
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStepIndex > 0) {
                    Button(onClick = { workoutViewModel.onPreviousClicked() }) {
                        Text("Back")
                    }
                }
                Button(onClick = { workoutViewModel.onNextClicked() }) {
                    Text("Next")
                }
            }
        }
    }
}
