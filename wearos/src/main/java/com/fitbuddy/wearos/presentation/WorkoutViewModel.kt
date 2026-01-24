package com.fitbuddy.wearos.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

// Reprezentuje pojedynczy krok w treningu (ćwiczenie lub przerwę)
sealed class WorkoutStep {
    data class Exercise(val exercise: SessionExercise, val setNumber: Int, val totalSets: Int) : WorkoutStep()
    data class Break(val duration: Int) : WorkoutStep()
    object Finished : WorkoutStep()
}

class WorkoutViewModel : ViewModel() {

    private val _sessionExercises = MutableStateFlow<List<SessionExercise>>(emptyList())
    val sessionExercises = _sessionExercises.asStateFlow()

    private val _sessionTitle = MutableStateFlow("Ładowanie...")
    val sessionTitle = _sessionTitle.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    // Stan aktywnego treningu
    private var workoutSteps: List<WorkoutStep> = emptyList()
    private val _currentStepIndex = MutableStateFlow(0)
    val currentStep = MutableStateFlow<WorkoutStep?>(null)

    // Nowe stany dla odliczania
    private val _breakTimeRemaining = MutableStateFlow(0)
    val breakTimeRemaining = _breakTimeRemaining.asStateFlow()
    private var countdownJob: Job? = null


    init {
        fetchWorkoutData()
    }

    private fun fetchWorkoutData() {
        viewModelScope.launch {
            _isLoading.value = true
            withContext(Dispatchers.IO) {
                try {
                    val exercises = supabase.from("session_exercises").select {
                        filter { eq("session_id", 370) }
                        order("order", io.github.jan.supabase.postgrest.query.Order.ASCENDING)
                    }.decodeList<SessionExercise>()
                    _sessionExercises.value = exercises

                    val jsonResult = supabase.from("sessions").select(columns = Columns.list("title")) {
                        filter { eq("session_id", 370) }
                    }.decodeSingle<JsonObject>()
                    val fetchedTitle = jsonResult["title"]?.jsonPrimitive?.content
                    _sessionTitle.value = fetchedTitle ?: "Trening"
                    
                    prepareWorkoutSteps(exercises)

                } catch (e: Exception) {
                    e.printStackTrace()
                    _errorMessage.value = e.message
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }
    
    private fun prepareWorkoutSteps(exercises: List<SessionExercise>) {
        val steps = mutableListOf<WorkoutStep>()
        val grouped = exercises.groupBy { it.exercise_title }
        
        exercises.sortedBy { it.order }.forEach { exercise ->
            val totalSets = grouped[exercise.exercise_title]?.size ?: 1
            val currentSetNumber = grouped[exercise.exercise_title]?.sortedBy { it.order }?.indexOfFirst { it.order == exercise.order }?.plus(1) ?: 1
            steps.add(WorkoutStep.Exercise(exercise, currentSetNumber, totalSets))
            if (exercise.breakTime > 0) {
                 steps.add(WorkoutStep.Break(exercise.breakTime))
            }
        }
        
        if (steps.lastOrNull() is WorkoutStep.Break) {
            steps.removeLast()
        }

        workoutSteps = steps
        val firstStep = workoutSteps.getOrNull(0)
        currentStep.value = firstStep

        if (firstStep is WorkoutStep.Break) {
            startCountdown(firstStep.duration)
        }
    }

    fun onNextClicked() {
        countdownJob?.cancel() // Zawsze anuluj poprzedni timer
        val nextIndex = _currentStepIndex.value + 1
        if (nextIndex < workoutSteps.size) {
            _currentStepIndex.value = nextIndex
            val nextStep = workoutSteps[nextIndex]
            currentStep.value = nextStep
            if (nextStep is WorkoutStep.Break) {
                startCountdown(nextStep.duration)
            }
        } else {
            currentStep.value = WorkoutStep.Finished
        }
    }

    private fun startCountdown(duration: Int) {
        _breakTimeRemaining.value = duration
        countdownJob = viewModelScope.launch {
            for (time in duration downTo 1) {
                _breakTimeRemaining.value = time
                delay(1000)
            }
            onNextClicked() // Automatyczne przejście do następnego kroku
        }
    }

}
