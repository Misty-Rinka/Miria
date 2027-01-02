package io.github.mistyrinka.miria.data

enum class LaunchDestination {
    PRIVACY_CONSENT,
    ONBOARDING,
    CHAT
}

object ConsentGate {
    const val CURRENT_PRIVACY_POLICY_VERSION = 2
    const val CURRENT_STORE_DISCLAIMER_VERSION = 1
    const val HOSTED_PRIVACY_POLICY_URL = "https://github.com/Misty-Rinka/Miria/blob/main/PRIVACY.md"
    const val STORE_DISCLAIMER_URL = "https://github.com/Misty-Rinka/miria-characters/blob/main/DISCLAIMER.md"
    const val STORE_REPORT_ISSUE_URL = "https://github.com/Misty-Rinka/miria-characters/issues/new?template=report-character.yml"

    fun needsPrivacyConsent(
        acceptedVersion: Int,
        currentVersion: Int = CURRENT_PRIVACY_POLICY_VERSION
    ): Boolean = acceptedVersion < currentVersion

    fun needsStoreDisclaimer(
        acceptedVersion: Int,
        currentVersion: Int = CURRENT_STORE_DISCLAIMER_VERSION
    ): Boolean = acceptedVersion < currentVersion

    fun resolveLaunchDestination(
        acceptedPrivacyVersion: Int,
        onboardingCompleted: Boolean,
        hasProviders: Boolean,
        currentPrivacyVersion: Int = CURRENT_PRIVACY_POLICY_VERSION
    ): LaunchDestination = when {
        needsPrivacyConsent(acceptedPrivacyVersion, currentPrivacyVersion) -> LaunchDestination.PRIVACY_CONSENT
        !onboardingCompleted && !hasProviders -> LaunchDestination.ONBOARDING
        else -> LaunchDestination.CHAT
    }
}
