package com.memo.app.cloud

import com.memo.app.BuildConfig
import com.memo.app.data.local.SecurePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cliente HTTP opcional para respaldar y restaurar el backup JSON en la API personal.
 * Nunca loguea la API key ni la incluye hardcodeada.
 */
@Singleton
class CloudBackupClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val securePreferences: SecurePreferences
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun uploadBackup(projectId: String, jsonContent: String): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = securePreferences.getCloudApiKey()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Falta configurar la API key en Ajustes"))
        }
        if (projectId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Falta indicar el ID de proyecto de Storage"))
        }

        runCatching {
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "files",
                    "memo-backup.json",
                    jsonContent.toRequestBody("application/json".toMediaType())
                )
                .build()

            val request = Request.Builder()
                .url("${BuildConfig.CLOUD_BASE_URL}/storage/projects/$projectId/files")
                .addHeader("X-API-KEY", apiKey)
                .post(body)
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Error HTTP ${response.code} al subir backup")
                }
                "Backup subido correctamente"
            }
        }
    }

    suspend fun downloadLatestBackup(projectId: String): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = securePreferences.getCloudApiKey()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Falta configurar la API key en Ajustes"))
        }
        if (projectId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Falta indicar el ID de proyecto de Storage"))
        }

        runCatching {
            val listReq = Request.Builder()
                .url("${BuildConfig.CLOUD_BASE_URL}/storage/projects/$projectId/files")
                .addHeader("X-API-KEY", apiKey)
                .get()
                .build()

            val fileId = okHttpClient.newCall(listReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Error HTTP ${resp.code} al listar archivos")
                val raw = resp.body?.string().orEmpty()
                val arr = json.parseToJsonElement(raw).jsonArray
                val match = arr.lastOrNull {
                    it.jsonObject["name"]?.jsonPrimitive?.content == "memo-backup.json" ||
                        it.jsonObject["filename"]?.jsonPrimitive?.content == "memo-backup.json"
                } ?: arr.lastOrNull() ?: error("No se encontraron backups en el proyecto")
                match.jsonObject["id"]?.jsonPrimitive?.content ?: error("Archivo sin ID")
            }

            val dlReq = Request.Builder()
                .url("${BuildConfig.CLOUD_BASE_URL}/storage/files/$fileId")
                .addHeader("X-API-KEY", apiKey)
                .get()
                .build()

            okHttpClient.newCall(dlReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Error HTTP ${resp.code} al descargar backup")
                resp.body?.string() ?: error("Backup vacío")
            }
        }
    }
}
