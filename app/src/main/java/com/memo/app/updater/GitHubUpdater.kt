package com.memo.app.updater

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.memo.app.BuildConfig
import com.memo.app.data.local.SettingsRepository
import com.memo.app.domain.ChecksumVerifier
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.SemverComparator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class ReleaseCheckResult(
    val hasUpdate: Boolean,
    val latestVersion: String,
    val releaseNotes: String,
    val apkUrl: String,
    val checksumUrl: String
)

/**
 * Busca actualizaciones en GitHub Releases (repositorio público), descarga el APK por HTTPS,
 * verifica SHA-256 y firma, y lanza el instalador del sistema.
 */
@Singleton
class GitHubUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val settingsRepository: SettingsRepository,
    private val clock: ClockProvider
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestRelease(): Result<ReleaseCheckResult> = withContext(Dispatchers.IO) {
        runCatching {
            val owner = BuildConfig.GITHUB_OWNER
            val repo = BuildConfig.GITHUB_REPO
            val url = "https://api.github.com/repos/$owner/$repo/releases/latest"

            val request = Request.Builder()
                .url(url)
                .addHeader("Accept", "application/vnd.github+json")
                .get()
                .build()

            val bodyStr = okHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("No se pudo consultar GitHub Releases (HTTP ${resp.code})")
                }
                resp.body?.string() ?: error("Respuesta vacía de GitHub")
            }

            val obj = json.parseToJsonElement(bodyStr).jsonObject
            val tagName = obj["tag_name"]?.jsonPrimitive?.content.orEmpty()
            val bodyNotes = obj["body"]?.jsonPrimitive?.content.orEmpty()
            val assets = obj["assets"]?.jsonArray.orEmpty()

            val apkAsset = assets.firstOrNull {
                it.jsonObject["name"]?.jsonPrimitive?.content?.endsWith(".apk", ignoreCase = true) == true
            }?.jsonObject
            val checksumAsset = assets.firstOrNull {
                val name = it.jsonObject["name"]?.jsonPrimitive?.content.orEmpty()
                name.endsWith(".sha256", ignoreCase = true) || name.contains("SHA256", ignoreCase = true)
            }?.jsonObject

            val apkUrl = apkAsset?.get("browser_download_url")?.jsonPrimitive?.content.orEmpty()
            val checksumUrl = checksumAsset?.get("browser_download_url")?.jsonPrimitive?.content.orEmpty()

            if (apkUrl.isNotBlank() && !apkUrl.startsWith("https://")) {
                error("URL de descarga insegura")
            }

            settingsRepository.saveUpdateCheckResult(
                checkedAtEpoch = clock.nowMillis(),
                version = tagName,
                notes = bodyNotes,
                apkUrl = apkUrl,
                checksumUrl = checksumUrl
            )

            ReleaseCheckResult(
                hasUpdate = SemverComparator.isNewer(tagName, BuildConfig.VERSION_NAME),
                latestVersion = tagName,
                releaseNotes = bodyNotes,
                apkUrl = apkUrl,
                checksumUrl = checksumUrl
            )
        }
    }

    suspend fun downloadAndVerify(
        apkUrl: String,
        checksumUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(apkUrl.startsWith("https://")) { "Solo se permiten descargas HTTPS" }
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkName = apkUrl.substringAfterLast('/').ifBlank { "Memo-update.apk" }
            val targetFile = File(updatesDir, apkName)

            val request = Request.Builder().url(apkUrl).get().build()
            okHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("Error HTTP ${resp.code} descargando APK")
                val body = resp.body ?: error("APK vacío")
                val total = body.contentLength()
                body.byteStream().use { input ->
                    targetFile.outputStream().use { output ->
                        val buf = ByteArray(8192)
                        var downloaded = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            if (total > 0) {
                                onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }

            // Verificación obligatoria de checksum SHA-256 si está publicado en el Release
            if (checksumUrl.isNotBlank()) {
                require(checksumUrl.startsWith("https://")) { "URL de checksum insegura" }
                val sumReq = Request.Builder().url(checksumUrl).get().build()
                val sumText = okHttpClient.newCall(sumReq).execute().use { resp ->
                    if (!resp.isSuccessful) error("No se pudo descargar el checksum SHA-256")
                    resp.body?.string().orEmpty()
                }
                val fileHash = ChecksumVerifier.sha256Hex(targetFile.readBytes())
                if (!ChecksumVerifier.matchesChecksumText(fileHash, sumText, apkName)) {
                    targetFile.delete()
                    error("El checksum SHA-256 no coincide. Archivo rechazado por seguridad.")
                }
            }

            // Verificar que el APK esté firmado con la misma clave que la app instalada
            if (!hasMatchingSigningCertificate(targetFile)) {
                targetFile.delete()
                error("El APK está firmado con otra clave distinta a la app instalada.")
            }

            targetFile
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallUnknownAppsSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun launchInstaller(apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // PackageInstaller con USER_ACTION_NOT_REQUIRED cuando el sistema lo permita
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite("memo_update", 0, apkFile.length()).use { out ->
                    apkFile.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val callbackIntent = Intent(context, MainActivityLauncherPlaceholder::class.java)
                val pending = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    callbackIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                session.commit(pending.intentSender)
                return
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    @Suppress("DEPRECATION")
    private fun hasMatchingSigningCertificate(apkFile: File): Boolean {
        return try {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags) ?: return false

            val installedSigs = extractCertHashes(installedInfo)
            val archiveSigs = extractCertHashes(archiveInfo)
            installedSigs.isNotEmpty() && installedSigs.intersect(archiveSigs).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun extractCertHashes(pkgInfo: android.content.pm.PackageInfo): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.signingInfo?.apkContentsSigners?.toList().orEmpty()
        } else {
            pkgInfo.signatures?.toList().orEmpty()
        }
        return sigs.map { sig ->
            MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}

private class MainActivityLauncherPlaceholder
