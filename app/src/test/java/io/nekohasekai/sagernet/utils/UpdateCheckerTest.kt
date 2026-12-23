package io.nekohasekai.sagernet.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    private val current = "1.5.7-mod-01"

    @Test
    fun parseVersionHandlesOurTagFormat() {
        assertEquals(
            UpdateChecker.Version(1, 5, 7, 1),
            UpdateChecker.parseVersion("v1.5.7-mod-01-singbox-1.14.10")
        )
        assertEquals(UpdateChecker.Version(1, 5, 7, 1), UpdateChecker.parseVersion("1.5.7-mod-01"))
        assertEquals(UpdateChecker.Version(1, 5, 10, 1), UpdateChecker.parseVersion("v1.5.10-mod-01-singbox-1.14.10"))
        assertEquals(UpdateChecker.Version(1, 6, 0, 12), UpdateChecker.parseVersion("v1.6.0-mod-12-singbox-1.14.10"))
        assertNull(UpdateChecker.parseVersion(""))
        assertNull(UpdateChecker.parseVersion(null))
        assertNull(UpdateChecker.parseVersion("preview"))
        assertNull(UpdateChecker.parseVersion("release-1.5.8"))
    }

    @Test
    fun remoteNewerPromptsUpdate() {
        assertTrue(UpdateChecker.isNewer("v1.5.8-mod-01-singbox-1.14.10", current))
        assertTrue(UpdateChecker.isNewer("v1.5.7-mod-02-singbox-1.14.10", current))
        assertTrue(UpdateChecker.isNewer("v1.5.10-mod-01-singbox-1.14.10", current))
        assertTrue(UpdateChecker.isNewer("v1.6.0-mod-01-singbox-1.14.10", current))
        assertTrue(UpdateChecker.isNewer("v2.0.0-mod-01-singbox-1.14.10", current))
    }

    @Test
    fun equalDoesNotPrompt() {
        assertFalse(UpdateChecker.isNewer("v1.5.7-mod-01-singbox-1.14.10", current))
        assertFalse(UpdateChecker.isNewer("1.5.7-mod-01", "1.5.7-mod-01"))
    }

    @Test
    fun olderDoesNotPrompt() {
        assertFalse(UpdateChecker.isNewer("v1.5.6-mod-01-singbox-1.14.10", current))
        assertFalse(UpdateChecker.isNewer("v1.4.2-mod-08-singbox-1.14.10", current))
        assertFalse(UpdateChecker.isNewer("v1.5.7-mod-00-singbox-1.14.10", current))
        assertFalse(UpdateChecker.isNewer("v1.5.6-mod-99-singbox-1.14.10", current))
        assertFalse(UpdateChecker.isNewer("v1.5.9-mod-01-singbox-1.14.10", "1.5.10-mod-01"))
    }

    @Test
    fun malformedTagNeverPrompts() {
        assertFalse(UpdateChecker.isNewer("", current))
        assertFalse(UpdateChecker.isNewer(null, current))
        assertFalse(UpdateChecker.isNewer("preview", current))
        assertFalse(UpdateChecker.isNewer("release-1.5.8", current))
        assertFalse(UpdateChecker.isNewer("v1.x.y", current))
        assertFalse(UpdateChecker.isNewer("v1.5.8-mod-01-singbox-1.14.10", "garbage-current"))
        assertFalse(UpdateChecker.isNewer("v1.5.8-mod-01-singbox-1.14.10", ""))
    }

    @Test
    fun pickApkAssetMatchesOurNamingByAbi() {
        val names = listOf(
            "NekoBox-1.5.8-mod-01-armeabi-v7a.apk",
            "NekoBox-1.5.8-mod-01-arm64-v8a.apk",
            "NekoBox-1.5.8-mod-01-x86.apk",
            "NekoBox-1.5.8-mod-01-x86_64.apk",
        )
        assertEquals(
            "NekoBox-1.5.8-mod-01-arm64-v8a.apk",
            UpdateChecker.pickApkAsset(names, listOf("arm64-v8a", "armeabi-v7a", "armeabi"))
        )
        assertEquals(
            "NekoBox-1.5.8-mod-01-x86_64.apk",
            UpdateChecker.pickApkAsset(names, listOf("x86_64", "x86"))
        )
        assertEquals(
            "NekoBox-1.5.8-mod-01-x86.apk",
            UpdateChecker.pickApkAsset(names, listOf("x86"))
        )
        assertNull(UpdateChecker.pickApkAsset(names, listOf("mips")))
        assertNull(UpdateChecker.pickApkAsset(emptyList(), listOf("arm64-v8a")))
    }
}
