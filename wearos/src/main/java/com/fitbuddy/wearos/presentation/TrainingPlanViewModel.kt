package com.fitbuddy.wearos.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class TrainingPlan(
    val id: Int,
    val title: String,
    val description: String?,
    val user_id: String
)

@Serializable
data class TrainingPlan2(
    val session_id: Int,
    val title: String,
    val description: String?,
    val user_id: String
)

class TrainingPlanViewModel : ViewModel() {

    private val _trainingPlans = MutableStateFlow<List<TrainingPlan>>(emptyList())
    val trainingPlans = _trainingPlans.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    init {
        fetchTrainingPlans()
    }

    private fun fetchTrainingPlans() {
        viewModelScope.launch {
            _isLoading.value = true
            withContext(Dispatchers.IO) {
                try {
                    _trainingPlans.value = supabase.from("training_plans").select {
                        filter {
                            eq("user_id", "ddfa087e-81cb-4474-bf9f-acb72786f92c")
                        }
                    }.decodeList<TrainingPlan>()
                } catch (e: Exception) {
                    e.printStackTrace()
                    _errorMessage.value = e.message
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }
}
