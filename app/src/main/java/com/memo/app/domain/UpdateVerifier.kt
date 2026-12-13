package com.memo.app.domain

import java.security.MessageDigest

/** Comparación semántica de versiones (soporta prefijo 'v', sufijo '-debug' y pre-releases). */
object SemverComparator {

    data class Semver(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val preRelease: String?
    ) : Comparable<Semver> {
        override fun compareTo(other: Semver): Int {
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            if (patch != other.patch) return patch.compareTo(other.patch)

            // Una versión estable (sin preRelease) es mayor que un pre-release de igual X.Y.Z
            if (preRelease == null && other.preRelease == null) return 0
            if (preRelease == null) return 1
            if (other.preRelease == null) return -1
            return preRelease.compareTo(other.preRelease)
        }
    }

    fun parse(raw: String): Semver? {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val dashIdx = cleaned.indexOf('-')
        val core = if (dashIdx >= 0) cleaned.substring(0, dashIdx) else cleaned
        val pre = if (dashIdx >= 0) cleaned.substring(dashIdx + 1).takeIf { it.isNotBlank() } else null
        // Tratar "-debug" como compilación local equivalente a la versión base para comparar
        val normalizedPre = if (pre == "debug") null else pre

        val parts = core.split('.')
        if (parts.size < 3) return null
        val maj = parts[0].toIntOrNull() ?: return null
        val min = parts[1].toIntOrNull() ?: return null
        val pat = parts[2].toIntOrNull() ?: return null
        return Semver(maj, min, pat, normalizedPre)
    }

    fun isNewer(remoteTag: String, currentVersion: String): Boolean {
        val remote = parse(remoteTag) ?: return false
        val current = parse(currentVersion) ?: return false
        return remote > current
    }
}

/** Verificación de integridad SHA-256 para archivos APK descargados. */
object ChecksumVerifier {

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun matchesChecksumText(actualSha256Hex: String, checksumContent: String, expectedFileName: String? = null): Boolean {
        val normalizedActual = actualSha256Hex.trim().lowercase()
        val lines = checksumContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        for (line in lines) {
            val tokens = line.split(Regex("\\s+"))
            val hash = tokens.firstOrNull()?.lowercase() ?: continue
            if (tokens.size >= 2 && expectedFileName != null) {
                val filePart = tokens.last().removePrefix("*")
                if (filePart == expectedFileName && hash == normalizedActual) return true
            } else if (hash == normalizedActual) {
                return true
            }
        }
        return false
    }
}
