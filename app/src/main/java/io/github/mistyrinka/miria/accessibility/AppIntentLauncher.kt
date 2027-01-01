package io.github.mistyrinka.miria.accessibility

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import io.github.mistyrinka.miria.core.model.AppIntentAction
import io.github.mistyrinka.miria.core.model.AppIntentSpec
import io.github.mistyrinka.miria.core.model.ControllableAppInfo
import io.github.mistyrinka.miria.data.AppControlSafety

object AppIntentLauncher {

    val DEFAULT_SUGGESTED_APPS: List<ControllableAppInfo> = listOf(
        ControllableAppInfo("com.google.android.apps.maps", "Google Maps"),
        ControllableAppInfo("com.spotify.music", "Spotify"),
        ControllableAppInfo("com.google.android.youtube", "YouTube"),
        ControllableAppInfo("jp.naver.line.android", "LINE"),
        ControllableAppInfo("com.google.android.apps.messaging", "Messages"),
        ControllableAppInfo("com.google.android.deskclock", "Clock"),
        ControllableAppInfo("com.google.android.gm", "Gmail"),
        ControllableAppInfo("com.google.android.calendar", "Calendar")
    )

    fun launchIntent(context: Context, spec: AppIntentSpec): String {
        val intent = when (spec.action) {
            AppIntentAction.DIAL -> Intent(Intent.ACTION_DIAL, Uri.parse(spec.uri))
            AppIntentAction.MAPS_SEARCH -> Intent(Intent.ACTION_VIEW, Uri.parse(spec.uri))
            AppIntentAction.SHARE_TEXT -> Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, spec.text)
                },
                null
            )
            AppIntentAction.SET_ALARM -> Intent(AlarmClock.ACTION_SET_ALARM).apply {
                spec.hour?.let { putExtra(AlarmClock.EXTRA_HOUR, it) }
                spec.minute?.let { putExtra(AlarmClock.EXTRA_MINUTES, it) }
                if (spec.label.isNotBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, spec.label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            }
            AppIntentAction.SET_TIMER -> Intent(AlarmClock.ACTION_SET_TIMER).apply {
                spec.durationSeconds?.let { putExtra(AlarmClock.EXTRA_LENGTH, it) }
                if (spec.label.isNotBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, spec.label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            "Launched intent ${spec.action.name.lowercase()}."
        }.getOrElse { err ->
            "Could not launch intent ${spec.action.name.lowercase()}: ${err.message}"
        }
    }

    fun launchPackageOrName(context: Context, packageOrName: String): String {
        val pm = context.packageManager
        val resolvedPkg = if (packageOrName.contains('.')) {
            packageOrName
        } else {
            DEFAULT_SUGGESTED_APPS.firstOrNull { it.label.equals(packageOrName, ignoreCase = true) }?.packageName
                ?: packageOrName
        }
        if (AppControlSafety.isAlwaysBlockedPackage(resolvedPkg)) {
            return "Blocked: $resolvedPkg is a protected app."
        }
        val launch = pm.getLaunchIntentForPackage(resolvedPkg)
            ?: return "App not installed or no launcher activity for $resolvedPkg."
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launch)
            "Launched $resolvedPkg."
        }.getOrElse { err -> "Failed to launch $resolvedPkg: ${err.message}" }
    }
}
