package io.github.mistyrinka.miria.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.WeatherCity
import io.github.mistyrinka.miria.core.model.WeatherSettings
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale

private class WeatherPermissionLauncher(private val action: (String) -> Unit) {
    fun launch(permission: String) = action(permission)
}

@Composable
private fun rememberWeatherPermissionLauncher(onResult: (Boolean) -> Unit): WeatherPermissionLauncher {
    var current: android.content.Context? = LocalContext.current
    var hasOwner = false
    while (current != null) {
        if (current is androidx.activity.result.ActivityResultRegistryOwner) {
            hasOwner = true
            break
        }
        current = if (current is android.content.ContextWrapper) current.baseContext else null
    }
    if (androidx.compose.ui.platform.LocalInspectionMode.current || !hasOwner) {
        return WeatherPermissionLauncher {}
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
    return WeatherPermissionLauncher { launcher.launch(it) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherSettingsSection(
    settings: WeatherSettings,
    onSearch: suspend (String) -> List<WeatherCity>,
    onCitySelected: (WeatherCity?) -> Unit,
    onAlertsChanged: (Boolean) -> Unit,
    onCurrentLocationSelected: (WeatherCity) -> Unit = {},
    onFollowedCityMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val font = LocalMiriaFontFamily.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WeatherCity>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    var permissionDenied by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val quickCities = listOf(
        WeatherCity(stringResource(R.string.weather_city_taipei), 25.0330, 121.5654),
        WeatherCity(stringResource(R.string.weather_city_hongkong), 22.3193, 114.1694),
        WeatherCity(stringResource(R.string.weather_city_tokyo), 35.6762, 139.6503),
        WeatherCity(stringResource(R.string.weather_city_seoul), 37.5665, 126.9780)
    )

    var locationJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var locating by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<Int?>(null) }
    var locationGranted by remember { mutableStateOf(io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(context)) }
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                locationGranted = io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(context)
                if (locationGranted && locationMessage == R.string.weather_location_denied) locationMessage = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun cancelLocation() {
        locationJob?.cancel()
        locating = false
        locationMessage = null
    }

    fun select(city: WeatherCity?) {
        cancelLocation()
        searchJob?.cancel()
        loading = false
        results = emptyList()
        error = null
        query = ""
        onCitySelected(city)
    }

    fun search() {
        if (query.isBlank()) return
        searchJob?.cancel()
        val requested = query.trim()
        searchJob = scope.launch {
            loading = true
            error = null
            results = emptyList()
            try {
                results = onSearch(requested)
                if (results.isEmpty()) error = R.string.weather_no_results
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = R.string.weather_error
            } finally {
                loading = false
            }
        }
    }

    val permissionLauncher = rememberWeatherPermissionLauncher( { granted ->
        permissionDenied = !granted
        onAlertsChanged(granted)
    })

    fun locate() {
        locationJob?.cancel()
        locationGranted = io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(context)
        if (!locationGranted) {
            locationMessage = R.string.weather_location_denied
            return
        }
        locationJob = scope.launch {
            locating = true
            locationMessage = null
            try {
                val language = Locale.forLanguageTag(context.getString(R.string.miria_locale))
                val result = io.github.mistyrinka.miria.data.CoarseLocation.resolve(
                    context, language, context.getString(R.string.weather_current_location)
                )
                if (result != null) onCurrentLocationSelected(result)
                else locationMessage = R.string.weather_location_unavailable
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                locationMessage = R.string.weather_location_unavailable
            } finally {
                locating = false
            }
        }
    }

    val locationLauncher = rememberWeatherPermissionLauncher( { granted ->
        locationGranted = granted || io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(context)
        if (locationGranted) locate() else locationMessage = R.string.weather_location_denied
    })

    fun chooseCurrentLocation() {
        locationGranted = io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(context)
        if (locationGranted) locate()
        else locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    val effectiveCity = settings.effectiveCity(locationGranted)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MiriaColors.CardMuted)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(stringResource(R.string.weather_title), color = MiriaColors.BodyDark, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = settings.useCurrentLocation,
                onClick = { chooseCurrentLocation() },
                enabled = !locating,
                label = { Text(stringResource(R.string.weather_use_current_location), fontFamily = font) }
            )
            FilterChip(
                selected = !settings.useCurrentLocation,
                onClick = {
                    cancelLocation()
                    onFollowedCityMode()
                },
                label = { Text(stringResource(R.string.weather_followed_city), fontFamily = font) }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                effectiveCity?.displayName ?: stringResource(
                    if (settings.useCurrentLocation) R.string.weather_current_location else R.string.weather_no_city
                ),
                color = if (effectiveCity != null) MiriaColors.BodyDark else MiriaColors.SecondaryText,
                fontFamily = font, fontSize = 14.sp, modifier = Modifier.weight(1f)
            )
            if (settings.useCurrentLocation) {
                TextButton(onClick = { chooseCurrentLocation() }, enabled = !locating) {
                    Text(stringResource(R.string.weather_location_refresh), color = MiriaColors.SecondaryText, fontSize = 12.sp)
                }
            } else if (settings.city != null) {
                TextButton(onClick = { select(null) }) {
                    Text(stringResource(R.string.weather_remove), color = MiriaColors.SecondaryText, fontSize = 12.sp)
                }
            }
        }
        if (locating) Text(stringResource(R.string.weather_locating), color = MiriaColors.SecondaryText, fontSize = 13.sp)
        val shownLocationMessage = locationMessage ?: if (settings.useCurrentLocation && !locationGranted) R.string.weather_location_denied else null
        shownLocationMessage?.let { message ->
            Text(stringResource(message), color = MiriaColors.SecondaryText, fontSize = 12.5.sp)
            if (message == R.string.weather_location_denied) {
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.fromParts("package", context.packageName, null)
                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }) {
                    Text(stringResource(R.string.weather_open_system_settings), color = MiriaColors.BodyDark)
                }
            }
        }
        if (!settings.useCurrentLocation) {
        Text(stringResource(R.string.weather_followed_city), color = MiriaColors.BodyDark, fontFamily = font, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(80) },
            placeholder = { Text(stringResource(R.string.weather_city_hint), color = MiriaColors.SecondaryText) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MiriaColors.BodyDark,
                unfocusedTextColor = MiriaColors.BodyDark,
                focusedLabelColor = MiriaColors.BodyDark,
                unfocusedLabelColor = MiriaColors.SecondaryText,
                focusedBorderColor = MiriaColors.SecondaryText,
                unfocusedBorderColor = MiriaColors.Hairline,
                cursorColor = MiriaColors.BodyDark
            ),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { search() }),
            trailingIcon = {
                TextButton(onClick = { search() }, enabled = query.isNotBlank() && !loading) {
                    Text(stringResource(R.string.weather_search), color = MiriaColors.BodyDark)
                }
            }
        )
        if (loading) Text(stringResource(R.string.weather_loading), color = MiriaColors.SecondaryText, fontSize = 13.sp)
        error?.let { Text(stringResource(it), color = MiriaColors.SecondaryText, fontSize = 13.sp) }
        results.forEach { city ->
            Text(
                text = city.displayName,
                color = MiriaColors.BodyDark,
                fontFamily = font,
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .clickable { select(city) }.padding(vertical = 10.dp, horizontal = 4.dp)
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quickCities.forEach { city ->
                Text(
                    text = city.name,
                    color = MiriaColors.BodyDark,
                    fontFamily = font,
                    fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.Card)
                        .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(16.dp))
                        .clickable { select(city) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.weather_alerts), color = MiriaColors.BodyDark, fontFamily = font, fontSize = 15.sp)
                Text(stringResource(R.string.weather_alerts_desc), color = MiriaColors.SecondaryText, fontFamily = font, fontSize = 12.5.sp)
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = settings.alertsEnabled,
                enabled = effectiveCity != null || settings.alertsEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        permissionDenied = enabled && !androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
                        onAlertsChanged(enabled)
                    }
                }
            )
        }
        if (permissionDenied) {
            Text(stringResource(R.string.weather_permission), color = MiriaColors.SecondaryText, fontSize = 12.5.sp)
        }
        Text(stringResource(R.string.weather_source), color = MiriaColors.SecondaryText, fontSize = 11.5.sp)
    }
}
