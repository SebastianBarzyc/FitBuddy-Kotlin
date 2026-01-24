package com.fitbuddy.phoneapp // Upewnij się, że pakiet pasuje

import android.content.Context
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object TokenUtils {
    private const val FILE_NAME = "secret_shared_prefs" // Ta nazwa MUSI być taka sama jak w serwisie

    fun saveTokens(context: Context, accessToken: String, refreshToken: String) {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            val sharedPreferences = EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            sharedPreferences.edit()
                .putString("ACCESS_TOKEN", accessToken)
                .putString("REFRESH_TOKEN", refreshToken)
                .apply()

            Log.d("TokenUtils", "Tokeny zapisane pomyślnie na telefonie.")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun clearTokens(context: Context) {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            val sharedPreferences = EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            sharedPreferences.edit().clear().apply()
            Log.d("TokenUtils", "Tokeny usunięte z telefonu.")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}