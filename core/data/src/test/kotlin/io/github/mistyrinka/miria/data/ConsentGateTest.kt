package io.github.mistyrinka.miria.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsentGateTest {

    @Test
    fun freshInstallRoutesToPrivacyConsentBeforeOnboarding() {
        val dest = ConsentGate.resolveLaunchDestination(
            acceptedPrivacyVersion = 0,
            onboardingCompleted = false,
            hasProviders = false,
            currentPrivacyVersion = 1
        )
        assertEquals(LaunchDestination.PRIVACY_CONSENT, dest)
    }

    @Test
    fun freshInstallAfterAcceptingPrivacyProceedsToOnboarding() {
        val dest = ConsentGate.resolveLaunchDestination(
            acceptedPrivacyVersion = 1,
            onboardingCompleted = false,
            hasProviders = false,
            currentPrivacyVersion = 1
        )
        assertEquals(LaunchDestination.ONBOARDING, dest)
    }

    @Test
    fun upgradingExistingUserSeesPrivacyConsentOnceThenChat() {
        val beforeAccept = ConsentGate.resolveLaunchDestination(
            acceptedPrivacyVersion = 0,
            onboardingCompleted = true,
            hasProviders = true,
            currentPrivacyVersion = 1
        )
        assertEquals(LaunchDestination.PRIVACY_CONSENT, beforeAccept)

        val afterAccept = ConsentGate.resolveLaunchDestination(
            acceptedPrivacyVersion = 1,
            onboardingCompleted = true,
            hasProviders = true,
            currentPrivacyVersion = 1
        )
        assertEquals(LaunchDestination.CHAT, afterAccept)
    }

    @Test
    fun privacyPolicyVersionBumpRePromptsExistingUser() {
        assertFalse(ConsentGate.needsPrivacyConsent(acceptedVersion = 1, currentVersion = 1))
        assertTrue(ConsentGate.needsPrivacyConsent(acceptedVersion = 1, currentVersion = 2))

        val dest = ConsentGate.resolveLaunchDestination(
            acceptedPrivacyVersion = 1,
            onboardingCompleted = true,
            hasProviders = true,
            currentPrivacyVersion = 2
        )
        assertEquals(LaunchDestination.PRIVACY_CONSENT, dest)
    }

    @Test
    fun storeDisclaimerGatesFirstEntryAndVersionBumps() {
        assertTrue(ConsentGate.needsStoreDisclaimer(acceptedVersion = 0, currentVersion = 1))
        assertFalse(ConsentGate.needsStoreDisclaimer(acceptedVersion = 1, currentVersion = 1))
        assertTrue(ConsentGate.needsStoreDisclaimer(acceptedVersion = 1, currentVersion = 2))
    }
}
