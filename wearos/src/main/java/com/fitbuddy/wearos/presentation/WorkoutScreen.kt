package com.fitbuddy.wearos.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
fun WorkoutScreen(workoutViewModel: WorkoutViewModel) {
    val currentStep by workoutViewModel.currentStep.collectAsState()
    val breakTimeRemaining by workoutViewModel.breakTimeRemaining.collectAsState()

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
                Text(text = "Przerwa", style = MaterialTheme.typography.title1)
                Text(text = "$breakTimeRemaining sekund", style = MaterialTheme.typography.title3)
            }
            is WorkoutStep.Finished -> {
                Text(text = "Trening zakończony!", style = MaterialTheme.typography.title1, textAlign = TextAlign.Center)
            }
            null -> {
                Text("Przygotowywanie treningu...")
            }
        }

        if (currentStep !is WorkoutStep.Finished) {
            Button(onClick = { workoutViewModel.onNextClicked() }, modifier = Modifier.padding(top = 16.dp)) {
                Text("Dalej")
            }
        }
    }
}
