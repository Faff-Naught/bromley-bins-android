package dev.local.binpreview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeStateTest {
    @Test fun freshInstallShowsWelcome() {
        assertTrue(shouldShowWelcome(null, false))
    }

    @Test fun explicitSampleChoiceSkipsWelcome() {
        assertFalse(shouldShowWelcome(null, true))
    }

    @Test fun savedAddressSkipsWelcomeEvenWithoutSampleChoice() {
        assertFalse(shouldShowWelcome(CouncilAddress("123", "Bromley"), false))
    }
}
