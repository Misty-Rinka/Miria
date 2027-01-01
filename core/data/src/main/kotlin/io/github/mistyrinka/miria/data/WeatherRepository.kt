package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class OpenMeteoClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
    private val forecastUrl: String = "https://api.open-meteo.com/v1/forecast",
    private val geocodingUrl: String = "https://geocoding-api.open-meteo.com/v1/search",
    private val airQualityUrl: String = "https://air-quality-api.open-meteo.com/v1/air-quality"
) {
    suspend fun searchCities(query: String, language: String = "en"): List<WeatherCity> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val url = geocodingUrl.toHttpUrl().newBuilder()
            .addQueryParameter("name", query.trim())
            .addQueryParameter("count", "8")
            .addQueryParameter("language", language)
            .addQueryParameter("format", "json")
            .build()
        parseCities(get(url.toString()))
    }

    suspend fun forecast(city: WeatherCity): WeatherForecast = withContext(Dispatchers.IO) {
        val url = forecastUrl.toHttpUrl().newBuilder()
            .addQueryParameter("latitude", city.latitude.toString())
            .addQueryParameter("longitude", city.longitude.toString())
            .addQueryParameter("current", "temperature_2m,weather_code")
            .addQueryParameter("hourly", "temperature_2m,weather_code,precipitation_probability,precipitation")
            .addQueryParameter("forecast_days", "2")
            .addQueryParameter("timezone", "auto")
            .build()
        val base = parseForecast(get(url.toString()))
        val airQuality = runCatching { fetchAirQuality(city) }.getOrNull()
        base.copy(airQuality = airQuality)
    }

    suspend fun fetchAirQuality(city: WeatherCity): AirQualityData = withContext(Dispatchers.IO) {
        val url = airQualityUrl.toHttpUrl().newBuilder()
            .addQueryParameter("latitude", city.latitude.toString())
            .addQueryParameter("longitude", city.longitude.toString())
            .addQueryParameter("current", "us_aqi,pm2_5,uv_index")
            .addQueryParameter("hourly", "uv_index,us_aqi")
            .addQueryParameter("forecast_days", "1")
            .addQueryParameter("timezone", "auto")
            .build()
        parseAirQuality(get(url.toString()))
    }

    private fun get(url: String): String {
        val request = Request.Builder().url(url).header("Accept", "application/json").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Weather request failed: HTTP " + response.code)
            return response.body?.string() ?: throw IOException("Empty weather response")
        }
    }

    companion object {
        private fun array(obj: JsonObject?, key: String): JsonArray =
            obj?.get(key) as? JsonArray ?: JsonArray(emptyList())

        private fun JsonElement?.primitive(): JsonPrimitive? =
            (this as? JsonPrimitive)?.takeUnless { it is JsonNull }

        fun parseCities(body: String): List<WeatherCity> {
            val root = Json.parseToJsonElement(body).jsonObject
            return array(root, "results").mapNotNull { element ->
                val o = element as? JsonObject ?: return@mapNotNull null
                val name = o["name"].primitive()?.contentOrNull ?: return@mapNotNull null
                val lat = o["latitude"].primitive()?.doubleOrNull ?: return@mapNotNull null
                val lon = o["longitude"].primitive()?.doubleOrNull ?: return@mapNotNull null
                val region = listOfNotNull(
                    o["admin1"].primitive()?.contentOrNull,
                    o["country"].primitive()?.contentOrNull
                ).filter { it.isNotBlank() && it != name }.distinct().joinToString(", ")
                WeatherCity(name, lat, lon, region)
            }
        }

        fun parseForecast(body: String): WeatherForecast {
            val root = Json.parseToJsonElement(body).jsonObject
            val current = root["current"]?.jsonObject ?: throw IOException("Missing current weather")
            val temperature = current["temperature_2m"].primitive()?.doubleOrNull
                ?: throw IOException("Missing current temperature")
            val code = current["weather_code"].primitive()?.intOrNull
                ?: throw IOException("Missing weather condition")
            val time = current["time"].primitive()?.contentOrNull.orEmpty()
            val hourly = root["hourly"] as? JsonObject
            val times = array(hourly, "time")
            val temps = array(hourly, "temperature_2m")
            val codes = array(hourly, "weather_code")
            val probs = array(hourly, "precipitation_probability")
            val rain = array(hourly, "precipitation")
            return WeatherForecast(
                time = time,
                temperature = temperature,
                weatherCode = code,
                hourly = times.mapIndexed { i, t ->
                    WeatherHour(
                        time = t.primitive()?.contentOrNull.orEmpty(),
                        temperature = temps.getOrNull(i).primitive()?.doubleOrNull,
                        weatherCode = codes.getOrNull(i).primitive()?.intOrNull,
                        precipitationProbability = probs.getOrNull(i).primitive()?.doubleOrNull?.toInt(),
                        precipitation = rain.getOrNull(i).primitive()?.doubleOrNull
                    )
                }
            )
        }

        fun parseAirQuality(body: String): AirQualityData {
            val root = Json.parseToJsonElement(body).jsonObject
            val current = root["current"] as? JsonObject
            val hourly = root["hourly"] as? JsonObject
            val usAqi = current?.get("us_aqi").primitive()?.doubleOrNull?.toInt()
            val pm25 = current?.get("pm2_5").primitive()?.doubleOrNull
            val uvIndex = current?.get("uv_index").primitive()?.doubleOrNull
            val maxUv = array(hourly, "uv_index")
                .mapNotNull { it.primitive()?.doubleOrNull }
                .maxOrNull()
            return AirQualityData(
                usAqi = usAqi,
                pm25 = pm25,
                uvIndex = uvIndex,
                maxUvToday = maxUv ?: uvIndex
            )
        }
    }
}

private val Context.weatherDataStore by preferencesDataStore(name = "miria_weather")

class WeatherPreferences(context: Context) {
    private val store = context.applicationContext.weatherDataStore
    private val cityKey = stringPreferencesKey("city")
    private val alertsKey = booleanPreferencesKey("alerts_enabled")
    private val useCurrentKey = booleanPreferencesKey("use_current_location")
    private val currentKey = stringPreferencesKey("current_location")

    val flow: Flow<WeatherSettings> = store.data.map { prefs ->
        WeatherSettings(
            city = prefs[cityKey]?.let { raw ->
                runCatching { Json.decodeFromString<WeatherCity>(raw) }.getOrNull()
            },
            alertsEnabled = prefs[alertsKey] ?: false,
            useCurrentLocation = prefs[useCurrentKey] ?: false,
            currentLocation = prefs[currentKey]?.let { raw ->
                runCatching { Json.decodeFromString<WeatherCity>(raw) }.getOrNull()
            }
        )
    }

    suspend fun setCity(city: WeatherCity?) {
        store.edit {
            it[useCurrentKey] = false
            if (city == null) it.remove(cityKey) else it[cityKey] = Json.encodeToString(city)
        }
    }

    suspend fun setCurrentLocation(city: WeatherCity) {
        store.edit {
            it[currentKey] = Json.encodeToString(city)
            it[useCurrentKey] = true
        }
    }

    suspend fun refreshCurrentLocation(city: WeatherCity) {
        store.edit {
            if (it[useCurrentKey] == true) it[currentKey] = Json.encodeToString(city)
        }
    }

    suspend fun useFollowedCity() {
        store.edit { it[useCurrentKey] = false }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        store.edit { it[alertsKey] = enabled }
    }
}
