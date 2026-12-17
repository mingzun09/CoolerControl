package com.cooler.control

import com.cooler.control.update.UpdateChecker
import com.cooler.control.update.VersionUtil
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionUtilTest {

    @Test
    fun newerPatch() {
        assertTrue(VersionUtil.isNewer("0.19.1", "0.19.0"))
    }

    @Test
    fun olderIsNotNewer() {
        assertFalse(VersionUtil.isNewer("0.18.9", "0.19.0"))
    }

    @Test
    fun sameVersion() {
        assertFalse(VersionUtil.isNewer("0.19.0", "0.19.0"))
    }

    @Test
    fun minorBeatsPatch() {
        assertTrue(VersionUtil.isNewer("1.0.0", "0.99.99"))
    }

    @Test
    fun differentLength() {
        assertTrue(VersionUtil.isNewer("1.0.1", "1.0"))
        assertFalse(VersionUtil.isNewer("1.0", "1.0.0"))
    }

    @Test
    fun handlesPrefixAndPreRelease() {
        assertTrue(VersionUtil.isNewer("v0.27.0", "0.26.0"))
        assertFalse(VersionUtil.isNewer("1.0.0-beta.1", "1.0.0"))
        assertTrue(VersionUtil.isNewer("1.0.0", "1.0.0-beta.1"))
        assertTrue(VersionUtil.isNewer("1.0.0-beta.2", "1.0.0-beta.1"))
        assertFalse(VersionUtil.isNewer("invalid", "1.0.0"))
    }

    @Test
    fun validatesTrustedReleaseUrls() {
        assertTrue(UpdateChecker.isTrustedReleaseUrl("https://github.com/mingzun09/CoolerControl/releases/tag/v0.27.0"))
        assertTrue(UpdateChecker.isTrustedReleaseUrl("https://objects.githubusercontent.com/assets/app.apk"))
        assertFalse(UpdateChecker.isTrustedReleaseUrl("http://github.com/mingzun09/CoolerControl"))
        assertFalse(UpdateChecker.isTrustedReleaseUrl("https://evil.example.com/fake.apk"))
        assertFalse(UpdateChecker.isTrustedReleaseUrl("intent://scan/#Intent;end"))
        assertFalse(UpdateChecker.isTrustedReleaseUrl("javascript:alert(1)"))
    }
}
