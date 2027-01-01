package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.WeatherAlert
import io.github.mistyrinka.miria.core.model.WeatherAlerts
import io.github.mistyrinka.miria.core.model.WeatherForecast
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import kotlin.math.roundToInt

val LocalMiriaWeather = staticCompositionLocalOf<WeatherForecast?> { null }

@Composable
fun weatherText(weather: WeatherForecast): String {
    val code = weather.weatherCode
    val condition = stringResource(
        when {
            code == 0 || code == 1 -> R.string.weather_clear
            code == 2 || code == 3 -> R.string.weather_cloudy
            code == 45 || code == 48 -> R.string.weather_fog
            WeatherAlerts.isRain(code) -> R.string.weather_rain
            WeatherAlerts.isSnow(code) -> R.string.weather_snow
            WeatherAlerts.isStorm(code) -> R.string.weather_storm
            else -> R.string.weather_cloudy
        }
    )
    val alerts = WeatherAlerts.evaluate(weather)
    val advice = when {
        WeatherAlert.STORM in alerts || WeatherAlert.RAIN in alerts -> stringResource(R.string.weather_umbrella)
        WeatherAlert.TEMPERATURE_DROP in alerts || WeatherAlert.SNOW in alerts -> stringResource(R.string.weather_warm)
        WeatherAlert.POOR_AIR in alerts -> "AQI " + (weather.airQuality?.usAqi ?: "")
        WeatherAlert.HIGH_UV in alerts -> "UV " + ((weather.airQuality?.maxUvToday ?: weather.airQuality?.uvIndex)?.roundToInt() ?: "")
        else -> null
    }
    return weather.temperature.roundToInt().toString() + "°C " + condition +
        (advice?.let { " · " + it } ?: "")
}

@Composable
internal fun GlanceWeather(color: Color, scale: Float) {
    val weather = LocalMiriaWeather.current ?: return
    Text(
        text = weatherText(weather),
        modifier = Modifier.padding(top = 4.dp),
        color = color,
        fontFamily = LocalMiriaFontFamily.current,
        fontWeight = miriaWeight(FontWeight.Medium),
        fontSize = (12.5f * scale).sp,
        lineHeight = (17f * scale).sp,
        maxLines = 3
    )
}
