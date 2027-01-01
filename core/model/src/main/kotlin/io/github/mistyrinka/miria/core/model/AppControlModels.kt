package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
data class AppControlSettings(
    val enabled: Boolean = false,
    val disclosureAccepted: Boolean = false,
    val allowedPackages: Set<String> = emptySet(),
    val maxStepsPerTask: Int = 12,
    val taskTimeoutSeconds: Int = 90
)

@Serializable
data class UiNodeElement(
    val id: Int,
    val className: String,
    val text: String = "",
    val contentDescription: String = "",
    val clickable: Boolean = false,
    val editable: Boolean = false,
    val scrollable: Boolean = false,
    val isPassword: Boolean = false,
    val bounds: String = ""
)

@Serializable
data class ScreenSnapshot(
    val packageName: String,
    val windowTitle: String = "",
    val elements: List<UiNodeElement> = emptyList(),
    val isSecureWindow: Boolean = false,
    val hasPasswordField: Boolean = false
)

@Serializable
enum class AppControlRiskCategory {
    SEND_MESSAGE,
    POST_PUBLISH,
    PAYMENT_PURCHASE,
    DELETE_DATA,
    CHANGE_SETTINGS,
    PLACE_CALL
}

@Serializable
data class PendingAppControlConfirmation(
    val id: String,
    val category: AppControlRiskCategory,
    val packageName: String,
    val targetDescription: String,
    val toolName: String,
    val argumentsJson: String
)

@Serializable
enum class AppIntentAction {
    DIAL,
    MAPS_SEARCH,
    SHARE_TEXT,
    SET_ALARM,
    SET_TIMER
}

@Serializable
data class AppIntentSpec(
    val action: AppIntentAction,
    val uri: String = "",
    val text: String = "",
    val hour: Int? = null,
    val minute: Int? = null,
    val durationSeconds: Int? = null,
    val label: String = ""
)

@Serializable
data class ControllableAppInfo(
    val packageName: String,
    val label: String
)
