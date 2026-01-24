package com.fitbuddy.phoneapp // lub com.fitbuddy.services - upewnij się co do pakietu!

import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class WearableSessionService : WearableListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val TAG = "WearableService"

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == "/auth/request_session") {
            Log.i(TAG, "Telefon: Otrzymano prośbę od zegarka! ID węzła: ${messageEvent.sourceNodeId}")

            scope.launch {
                try {
                    // 1. Próbujemy odczytać tokeny
                    Log.d(TAG, "Telefon: Próbuję odczytać tokeny z EncryptedSharedPreferences...")
                    val (accessToken, refreshToken) = getTokensFromSecureStorage()

                    Log.d(TAG, "Telefon: Odczytano. AccessToken długość: ${accessToken.length}, RefreshToken długość: ${refreshToken.length}")

                    if (accessToken.isNotEmpty()) {
                        // 2. Mamy tokeny - wysyłamy
                        Log.i(TAG, "Telefon: Tokeny znalezione! Wysyłam do zegarka...")
                        sendTokensBackToWatch(messageEvent.sourceNodeId, accessToken, refreshToken)
                    } else {
                        // 3. PUSTO - To jest Twój obecny problem
                        Log.e(TAG, "Telefon: BŁĄD! Tokeny są PUSTE. Użytkownik nie jest zalogowany na telefonie.")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Telefon: WYJĄTEK krytyczny w serwisie: ${e.message}")
                    e.printStackTrace()
                }
            }
        }
    }

    private suspend fun sendTokensBackToWatch(nodeId: String, access: String, refresh: String) {
        val payload = "$access:$refresh".toByteArray(Charsets.UTF_8)
        try {
            Wearable.getMessageClient(this)
                .sendMessage(nodeId, "/auth/session_response", payload)
                .await()
            Log.i(TAG, "Telefon: SUKCES! Wysłano odpowiedź do zegarka.")
        } catch (e: Exception) {
            Log.e(TAG, "Telefon: Błąd wysyłania: ${e.message}")
        }
    }

    private fun getTokensFromSecureStorage(): Pair<String, String> {
        return try {
            val masterKey = MasterKey.Builder(applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            val sharedPreferences = EncryptedSharedPreferences.create(
                applicationContext,
                "secret_shared_prefs", // Ta nazwa musi być identyczna jak w TokenUtils
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            val access = sharedPreferences.getString("ACCESS_TOKEN", "") ?: ""
            val refresh = sharedPreferences.getString("REFRESH_TOKEN", "") ?: ""

            Pair(access, refresh)
        } catch (e: Exception) {
            Log.e(TAG, "Telefon: Błąd odczytu EncryptedSharedPreferences: ${e.message}")
            Pair("", "")
        }
    }
}