package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
data class WeatherCity(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val region: String = ""
) {
    val displayName: String get() = listOf(name, region).filter { it.isNotBlank() }.joinToString(", ")
}

data class WeatherHour(
    val time: String,
    val temperature: Double?,
    val weatherCode: Int?,
    val precipitationProbability: Int?,
    val precipitation: Double?
)

data class AirQualityData(
    val usAqi: Int? = null,
    val pm25: Double? = null,
    val uvIndex: Double? = null,
    val maxUvToday: Double? = null
)

data class WeatherForecast(
    val time: String,
    val temperature: Double,
    val weatherCode: Int,
    val hourly: List<WeatherHour>,
    val airQuality: AirQualityData? = null
)

enum class WeatherAlert {
    STORM, RAIN, SNOW, TEMPERATURE_DROP, HIGH_UV, POOR_AIR
}

data class WeatherSettings(
    val city: WeatherCity? = null,
    val alertsEnabled: Boolean = false,
    val useCurrentLocation: Boolean = false,
    val currentLocation: WeatherCity? = null
) {
    fun effectiveCity(locationGranted: Boolean): WeatherCity? =
        if (useCurrentLocation) currentLocation.takeIf { locationGranted } else city
}

object WeatherAlerts {
    fun isStorm(code: Int?) = code == 95 || code == 96 || code == 99
    fun isRain(code: Int?) = code != null && (code in 51..67 || code in 80..82)
    fun isSnow(code: Int?) = code != null && (code in 71..77 || code in 85..86)

    fun evaluate(forecast: WeatherForecast): List<WeatherAlert> {
        val start = if (forecast.time.length >= 13) forecast.time.take(13) + ":00" else forecast.time
        val upcoming = forecast.hourly.filter { it.time >= start }.take(13)
        val alerts = mutableListOf<WeatherAlert>()
        if (isStorm(forecast.weatherCode) || upcoming.any { isStorm(it.weatherCode) }) {
            alerts += WeatherAlert.STORM
        } else if (
            isRain(forecast.weatherCode) ||
            upcoming.any {
                isRain(it.weatherCode) ||
                    (it.precipitationProbability ?: 0) >= 60 ||
                    (it.precipitation ?: 0.0) >= 0.5
            }
        ) {
            alerts += WeatherAlert.RAIN
        }
        if (isSnow(forecast.weatherCode) || upcoming.any { isSnow(it.weatherCode) }) {
            alerts += WeatherAlert.SNOW
        }
        val coldest = upcoming.mapNotNull { it.temperature }.minOrNull()
        if (coldest != null && forecast.temperature - coldest >= 6.0) {
            alerts += WeatherAlert.TEMPERATURE_DROP
        }
        val uv = listOfNotNull(forecast.airQuality?.uvIndex, forecast.airQuality?.maxUvToday).maxOrNull()
        if (uv != null && uv >= 8.0) {
            alerts += WeatherAlert.HIGH_UV
        }
        val aqi = forecast.airQuality?.usAqi
        if (aqi != null && aqi >= 101) {
            alerts += WeatherAlert.POOR_AIR
        }
        return alerts
    }
}
