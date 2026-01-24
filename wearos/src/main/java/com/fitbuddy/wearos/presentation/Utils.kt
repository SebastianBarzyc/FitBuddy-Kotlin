package com.fitbuddy.wearos.presentation // Upewnij się, że pakiet się zgadza

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await

// Funkcja pomocnicza do żądania sesji od telefonu
suspend fun requestSessionFromPhone(context: Context) {
    try {
        val nodeClient = Wearable.getNodeClient(context)
        // 1. Pobierz listę podłączonych urządzeń (telefonów)
        val nodes = nodeClient.connectedNodes.await()

        if (nodes.isEmpty()) {
            Log.w("Utils", "Brak połączenia z telefonem! Nie można pobrać sesji.")
            return
        }

        val messageClient = Wearable.getMessageClient(context)

        // 2. Wyślij prośbę do każdego podłączonego węzła
        nodes.forEach { node ->
            // Wysyłamy pustą wiadomość na ścieżkę "/auth/request_session"
            // To zadziała jak dzwonek do drzwi dla telefonu
            messageClient.sendMessage(node.id, "/auth/request_session", byteArrayOf()).await()
            Log.d("Utils", "Wysłano prośbę o sesję do: ${node.displayName}")
        }
    } catch (e: Exception) {
        e.printStackTrace()
        Log.e("Utils", "Błąd podczas wysyłania żądania: ${e.message}")
    }
}