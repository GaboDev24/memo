package com.memo.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Almacenamiento cifrado mediante Android Keystore para secretos (API key de nube). */
@Singleton
class SecurePreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "memo_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun getCloudApiKey(): String = prefs.getString(KEY_CLOUD_API_KEY, "") ?: ""

    fun setCloudApiKey(apiKey: String) {
        prefs.edit().putString(KEY_CLOUD_API_KEY, apiKey.trim()).apply()
    }

    fun clearCloudApiKey() {
        prefs.edit().remove(KEY_CLOUD_API_KEY).apply()
    }

    private companion object {
        const val KEY_CLOUD_API_KEY = "cloud_api_key"
    }
}
