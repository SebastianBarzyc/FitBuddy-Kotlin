package com.fitbuddy.phoneapp

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.jan.supabase.gotrue.auth
// Upewnij się, że masz dostęp do obiektu supabase (zależnie jak go zdefiniowałeś w projekcie)
// import com.fitbuddy.phoneapp.supabase

import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun Profile(profileViewModel: ProfileViewModel = viewModel()) {
    val email by profileViewModel.email.collectAsState()
    val password by profileViewModel.password.collectAsState()
    val currentUser by profileViewModel.currentUser.collectAsState()

    // Pobieramy kontekst, potrzebny do zapisu plików
    val context = LocalContext.current

    // --- LOGIKA ZAPISYWANIA TOKENÓW ---
    // Ten kod uruchomi się automatycznie za każdym razem, gdy zmieni się 'currentUser'
    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            // 1. Użytkownik jest zalogowany -> Pobierz sesję
            val session = supabase.auth.currentSessionOrNull() // Użyj swojego obiektu supabase

            if (session != null) {
                // 2. Zapisz tokeny do bezpiecznego pliku
                TokenUtils.saveTokens(context, session.accessToken, session.refreshToken)
                // Opcjonalnie: Pokaż komunikat dla pewności
                // Toast.makeText(context, "Zalogowano i zapisano sesję", Toast.LENGTH_SHORT).show()
            }
        } else {
            // 3. Użytkownik się wylogował -> Wyczyść tokeny
            TokenUtils.clearTokens(context)
        }
    }
    // ----------------------------------

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (currentUser == null) {
            OutlinedTextField(
                value = email,
                onValueChange = { profileViewModel.email.value = it },
                label = { Text("Email") }
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { profileViewModel.password.value = it },
                label = { Text("Password") }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { profileViewModel.signIn() }) {
                Text("Sign In")
            }
        } else {
            val displayName = currentUser?.userMetadata?.get("display_name")?.jsonPrimitive?.contentOrNull ?: currentUser?.email
            Text("Welcome, $displayName")
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { profileViewModel.signOut() }) {
                Text("Sign Out")
            }
        }
    }
}