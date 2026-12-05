package com.example.idem.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {

    @Test
    fun comparesNumericPartsNotStrings() {
        assertTrue(AppVersion.isNewer("2.10.0", "2.3.0"))
        assertTrue(AppVersion.isNewer("0.5.0", "0.4.9"))
        assertFalse(AppVersion.isNewer("0.4.0", "0.4.0"))
        assertFalse(AppVersion.isNewer("0.3.9", "0.4.0"))
    }

    @Test
    fun toleratesDifferentPartCountsAndSuffixes() {
        assertTrue(AppVersion.isNewer("1.0", "0.9.9"))
        assertFalse(AppVersion.isNewer("1.0.0", "1.0"))
        assertFalse(AppVersion.isNewer("garbage", "1.0.0"))
    }
}
