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
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class WorkoutExercise(
    val exercise_id: Int,
    val reps: Int,
    val weight: Double,
    val breakTime: Int,
    val order: Int,
    val exercise_title: String,
    val plan_id: Int? = null,
    val session_id: Int? = null
)

sealed class WorkoutStep {
    data class Exercise(val exercise: WorkoutExercise, val setNumber: Int, val totalSets: Int) : WorkoutStep()
    data class Break(val duration: Int) : WorkoutStep()
    object Finished : WorkoutStep()
}

class WorkoutViewModel : ViewModel() {

    private val _workoutExercises = MutableStateFlow<List<WorkoutExercise>>(emptyList())
    val workoutExercises = _workoutExercises.asStateFlow()

    private val _workoutTitle = MutableStateFlow("Loading...")
    val workoutTitle = _workoutTitle.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private var workoutSteps: List<WorkoutStep> = emptyList()
    private val _currentStepIndex = MutableStateFlow(0)
    val currentStepIndex = _currentStepIndex.asStateFlow()
    val currentStep = MutableStateFlow<WorkoutStep?>(null)

    private val _breakTimeRemaining = MutableStateFlow(0)
    val breakTimeRemaining = _breakTimeRemaining.asStateFlow()
    private var countdownJob: Job? = null

    private val _totalWeightLifted = MutableStateFlow(0.0)
    val totalWeightLifted = _totalWeightLifted.asStateFlow()
    private val _totalWorkoutDuration = MutableStateFlow("")
    val totalWorkoutDuration = _totalWorkoutDuration.asStateFlow()
    private var workoutStartTime: Long = 0L

    // 2. Nowa funkcja do pobierania danych dla PLANU
    fun fetchForPlan(planId: Int) {
        fetchData(
            sourceTable = "plan_exercises",
            filterColumn = "plan_id",
            filterValue = planId,
            titleSourceTable = "training_plans",
            titleFilterColumn = "id",
            titleFilterValue = planId
        )
    }

    // 3. Nowa funkcja do pobierania danych dla SESJI
    fun fetchForSession(sessionId: Int) {
        fetchData(
            sourceTable = "session_exercises",
            filterColumn = "session_id",
            filterValue = sessionId,
            titleSourceTable = "sessions",
            titleFilterColumn = "session_id",
            titleFilterValue = sessionId
        )
    }

    private fun fetchData(
        sourceTable: String,
        filterColumn: String,
        filterValue: Int,
        titleSourceTable: String,
        titleFilterColumn: String,
        titleFilterValue: Int
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            withContext(Dispatchers.IO) {
                try {
                    val exercises = supabase.from(sourceTable).select() {
                        filter { eq(filterColumn, filterValue) }
                        order("order", io.github.jan.supabase.postgrest.query.Order.ASCENDING)
                    }.decodeList<WorkoutExercise>()
                    _workoutExercises.value = exercises

                    val jsonResult = supabase.from(titleSourceTable).select(columns = Columns.list("title")) {
                        filter { eq(titleFilterColumn, titleFilterValue) }
                    }.decodeSingle<JsonObject>()
                    _workoutTitle.value = jsonResult["title"]?.jsonPrimitive?.content ?: "Workout"

                    prepareWorkoutSteps(exercises)

                } catch (e: Exception) {
                    e.printStackTrace()
                    _errorMessage.value = "Error: ${e.message}"
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }


    private fun prepareWorkoutSteps(exercises: List<WorkoutExercise>) {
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
    }

    fun startWorkout() {
        workoutStartTime = System.currentTimeMillis()
        _currentStepIndex.value = 0
        val firstStep = workoutSteps.getOrNull(0)
        currentStep.value = firstStep
        countdownJob?.cancel()
        if (firstStep is WorkoutStep.Break) {
            startCountdown(firstStep.duration)
        }
    }

    fun onNextClicked() {
        countdownJob?.cancel()
        val nextIndex = _currentStepIndex.value + 1
        if (nextIndex < workoutSteps.size) {
            _currentStepIndex.value = nextIndex
            val nextStep = workoutSteps[nextIndex]
            currentStep.value = nextStep
            if (nextStep is WorkoutStep.Break) {
                startCountdown(nextStep.duration)
            }
        } else {
            val durationMillis = System.currentTimeMillis() - workoutStartTime
            val durationSeconds = durationMillis / 1000
            val minutes = durationSeconds / 60
            val seconds = durationSeconds % 60
            _totalWorkoutDuration.value = String.format("%d min %02d s", minutes, seconds)
            _totalWeightLifted.value = _workoutExercises.value.sumOf { it.reps * it.weight }
            currentStep.value = WorkoutStep.Finished
        }
    }

    fun onPreviousClicked() {
        countdownJob?.cancel()
        val currentIndex = _currentStepIndex.value
        if (currentIndex <= 0) return

        var targetIndex = currentIndex - 1
        if (workoutSteps.getOrNull(targetIndex) is WorkoutStep.Break) {
            targetIndex--
        }

        if (targetIndex >= 0) {
            _currentStepIndex.value = targetIndex
            currentStep.value = workoutSteps[targetIndex]
        }
    }

    private fun startCountdown(duration: Int) {
        _breakTimeRemaining.value = duration
        countdownJob = viewModelScope.launch {
            for (time in duration downTo 1) {
                _breakTimeRemaining.value = time
                delay(1000)
            }
            onNextClicked()
        }
    }
}
