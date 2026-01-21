package com.fitbuddy.phoneapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PublicData : ViewModel() {

    private val _sessions = MutableStateFlow<List<Session>>(emptyList())
    val sessions: StateFlow<List<Session>> = _sessions.asStateFlow()

    init {
        fetchSessions()
    }

    private fun fetchSessions() {
        viewModelScope.launch {
            val result = try {
                withContext(Dispatchers.IO) {
                    supabase.from("sessions").select {
                        filter {
                            eq("user_id", "ddfa087e-81cb-4474-bf9f-acb72786f92c")
                        }
                        order("date", order = Order.ASCENDING)
                    }.decodeList<Session>()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                emptyList<Session>()
            }
            _sessions.value = result
        }
    }
}