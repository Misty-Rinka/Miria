package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.*
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.IOException

class OpenMeteoTest {
    private lateinit var server: MockWebServer
    private lateinit var client: OpenMeteoClient
    private val city = WeatherCity("Taipei", 25.033, 121.5654)

    @Before fun setup() {
        server = MockWebServer()
        server.start()
        client = OpenMeteoClient(
            forecastUrl = server.url("/v1/forecast").toString(),
            geocodingUrl = server.url("/v1/search").toString()
        )
    }

    @After fun tearDown() = server.shutdown()

    private fun body(code: Int = 0, nextCode: Int = 0, probability: Int = 10, nextTemp: String = "21.0") =
        """
        {
          "current": {"time":"2027-01-02T10:15","temperature_2m":22.4,"weather_code":CODE},
          "hourly": {
            "time":["2027-01-02T09:00","2027-01-02T10:00","2027-01-02T11:00"],
            "temperature_2m":[5.0,22.4,TEMP],
            "weather_code":[95,CODE,NEXT],
            "precipitation_probability":[100,10,PROB],
            "precipitation":[2.0,0.0,null]
          }
        }
        """.replace("CODE", code.toString()).replace("NEXT", nextCode.toString())
            .replace("PROB", probability.toString()).replace("TEMP", nextTemp)

    @Test fun searchesCitiesAndHandlesNoResults() = runTest {
        server.enqueue(MockResponse().setBody("""
            {"results":[{"name":"台北","latitude":25.033,"longitude":121.5654,"admin1":"臺北市","country":"台灣"}]}
        """))
        val cities = client.searchCities("Taipei", "zh")
        assertEquals(1, cities.size)
        assertEquals("台北", cities[0].name)
        assertEquals(25.033, cities[0].latitude, 0.0001)
        val request = server.takeRequest().requestUrl!!
        assertEquals("/v1/search", request.encodedPath)
        assertEquals("Taipei", request.queryParameter("name"))
        assertEquals("zh", request.queryParameter("language"))

        server.enqueue(MockResponse().setBody("{}"))
        assertTrue(client.searchCities("Nowhere").isEmpty())
    }

    @Test fun parsesCurrentAndHourlyForecast() = runTest {
        server.enqueue(MockResponse().setBody(body()))
        val forecast = client.forecast(city)
        assertEquals(22.4, forecast.temperature, 0.001)
        assertEquals(0, forecast.weatherCode)
        assertEquals(3, forecast.hourly.size)
        assertNull(forecast.hourly[2].precipitation)
        // Ignore weather from hours before the current hour.
        assertTrue(WeatherAlerts.evaluate(forecast).isEmpty())
        val request = server.takeRequest().requestUrl!!
        assertEquals("25.033", request.queryParameter("latitude"))
        assertEquals("auto", request.queryParameter("timezone"))
        assertTrue(request.queryParameter("current")!!.contains("temperature_2m"))
    }

    @Test fun triggersRainStormSnowAndTemperatureAlerts() = runTest {
        suspend fun alerts(response: String): List<WeatherAlert> {
            server.enqueue(MockResponse().setBody(response))
            return WeatherAlerts.evaluate(client.forecast(city))
        }
        assertEquals(listOf(WeatherAlert.RAIN), alerts(body(code = 61)))
        assertEquals(listOf(WeatherAlert.RAIN), alerts(body(probability = 80)))
        assertEquals(listOf(WeatherAlert.STORM), alerts(body(nextCode = 95)))
        assertEquals(listOf(WeatherAlert.SNOW), alerts(body(nextCode = 73)))
        assertEquals(listOf(WeatherAlert.TEMPERATURE_DROP), alerts(body(nextTemp = "15.0")))
        assertEquals(
            listOf(WeatherAlert.RAIN, WeatherAlert.TEMPERATURE_DROP),
            alerts(body(nextCode = 63, nextTemp = "16.0"))
        )
        assertTrue(alerts(body(nextTemp = "17.0")).isEmpty())
    }

    @Test fun reportsHttpErrors() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        try {
            client.forecast(city)
            fail("Expected an HTTP error")
        } catch (_: IOException) {
        }
    }

    @org.junit.Test
    fun currentLocationRequiresPermissionAndPreservesFollowedCity() {
        val followed = io.github.mistyrinka.miria.core.model.WeatherCity("Taipei", 25.03, 121.56)
        val current = io.github.mistyrinka.miria.core.model.WeatherCity("Hong Kong", 22.32, 114.17)
        val manual = io.github.mistyrinka.miria.core.model.WeatherSettings(city = followed)
        org.junit.Assert.assertEquals(followed, manual.effectiveCity(true))
        org.junit.Assert.assertEquals(followed, manual.effectiveCity(false))
        val located = manual.copy(useCurrentLocation = true, currentLocation = current)
        org.junit.Assert.assertEquals(current, located.effectiveCity(true))
        org.junit.Assert.assertNull(located.effectiveCity(false))
        org.junit.Assert.assertEquals(followed, located.copy(useCurrentLocation = false).effectiveCity(false))
    }

    @Test
    fun parsesAirQualityAndDetectsUvAndPoorAirAlerts() {
        val aqJson = "{\"current\":{\"us_aqi\":135,\"pm2_5\":48.2,\"uv_index\":8.4},\"hourly\":{\"uv_index\":[0.0,2.1,9.2,7.5]}}"
        val aq = OpenMeteoClient.parseAirQuality(aqJson)
        org.junit.Assert.assertNotNull(aq)
        org.junit.Assert.assertEquals(135, aq!!.usAqi)
        org.junit.Assert.assertEquals(9.2, aq.maxUvToday!!, 0.01)
        val forecast = io.github.mistyrinka.miria.core.model.WeatherForecast(
            time = "2027-01-02T10:00",
            temperature = 28.0,
            weatherCode = 0,
            hourly = listOf(io.github.mistyrinka.miria.core.model.WeatherHour("2027-01-02T11:00", 29.0, 0, 10, 0.0)),
            airQuality = aq
        )
        val alerts = WeatherAlerts.evaluate(forecast)
        org.junit.Assert.assertTrue(alerts.contains(io.github.mistyrinka.miria.core.model.WeatherAlert.HIGH_UV))
        org.junit.Assert.assertTrue(alerts.contains(io.github.mistyrinka.miria.core.model.WeatherAlert.POOR_AIR))
    }
}
