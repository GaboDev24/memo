package com.memo.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVerifierTest {

    @Test
    fun semver_comparison_handles_v_prefix_and_prereleases() {
        assertTrue(SemverComparator.isNewer("v1.1.0", "1.0.0"))
        assertTrue(SemverComparator.isNewer("1.0.1", "v1.0.0-debug"))
        assertFalse(SemverComparator.isNewer("v1.0.0", "1.0.0"))
        assertFalse(SemverComparator.isNewer("v1.0.0-rc.1", "1.0.0"))
        assertTrue(SemverComparator.isNewer("v1.0.0", "1.0.0-rc.1"))
        assertFalse(SemverComparator.isNewer("v0.9.9", "1.0.0"))
    }

    @Test
    fun checksum_verifier_computes_and_matches_sha256() {
        val sample = "memo-apk-bytes".toByteArray()
        val hash = ChecksumVerifier.sha256Hex(sample)
        assertEquals(64, hash.length)

        val shaFile = "$hash  Memo-v1.1.0.apk\n"
        assertTrue(ChecksumVerifier.matchesChecksumText(hash, shaFile, "Memo-v1.1.0.apk"))
        assertFalse(ChecksumVerifier.matchesChecksumText(hash, shaFile, "Otro.apk"))
        assertFalse(ChecksumVerifier.matchesChecksumText("0".repeat(64), shaFile, "Memo-v1.1.0.apk"))
    }
}
