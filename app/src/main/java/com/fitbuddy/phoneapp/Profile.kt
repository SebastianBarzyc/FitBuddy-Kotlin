package com.fitbuddy.phoneapp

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun Profile(profileViewModel: ProfileViewModel = viewModel()) {
    val email by profileViewModel.email.collectAsState()
    val password by profileViewModel.password.collectAsState()
    val currentUser by profileViewModel.currentUser.collectAsState()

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
