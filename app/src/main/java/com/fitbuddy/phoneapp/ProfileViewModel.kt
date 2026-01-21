package com.fitbuddy.phoneapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {

    val email = MutableStateFlow("")
    val password = MutableStateFlow("")

    private val _currentUser = MutableStateFlow(supabase.auth.currentUserOrNull())
    val currentUser = _currentUser.asStateFlow()

    fun signIn() {
        viewModelScope.launch {
            try {
                supabase.auth.signInWith(Email) {
                    email = this@ProfileViewModel.email.value
                    password = this@ProfileViewModel.password.value
                }
                _currentUser.value = supabase.auth.currentUserOrNull()
            } catch (e: Exception) {
                e.printStackTrace()
                // Tutaj można obsłużyć błąd, np. wyświetlając komunikat
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                supabase.auth.signOut()
                _currentUser.value = null
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}