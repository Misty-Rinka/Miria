package io.github.mistyrinka.miria.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import io.github.mistyrinka.miria.core.model.WeatherCity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

object CoarseLocation {
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun resolve(context: Context, locale: Locale, fallbackName: String): WeatherCity? {
        val app = context.applicationContext
        if (!hasPermission(app)) return null
        val location = withContext(Dispatchers.IO) { locate(app) } ?: return null
        val lat = (location.latitude * 100).roundToInt() / 100.0
        val lon = (location.longitude * 100).roundToInt() / 100.0
        val address = withContext(Dispatchers.IO) { reverse(app, lat, lon, locale) }
        val name = listOfNotNull(address?.locality, address?.subAdminArea, address?.adminArea, address?.countryName)
            .firstOrNull { it.isNotBlank() } ?: fallbackName
        return WeatherCity(name = name, latitude = lat, longitude = lon)
    }

    @SuppressLint("MissingPermission")
    private suspend fun locate(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        var known: Location? = null
        try {
            val available = manager.allProviders
            val providers = buildList {
                add(LocationManager.NETWORK_PROVIDER)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
                add(LocationManager.PASSIVE_PROVIDER)
            }.filter { it in available }
            known = providers.mapNotNull { provider ->
                try { manager.getLastKnownLocation(provider) } catch (_: SecurityException) { null }
            }.maxByOrNull { it.elapsedRealtimeNanos }
            val cached = known
            if (cached != null && SystemClock.elapsedRealtimeNanos() - cached.elapsedRealtimeNanos < TimeUnit.MINUTES.toNanos(10)) {
                return cached
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return known
            for (provider in providers) {
                if (!manager.isProviderEnabled(provider)) continue
                val signal = CancellationSignal()
                val result = try {
                    withTimeoutOrNull(8_000L) {
                        suspendCancellableCoroutine<Location?> { cont ->
                            cont.invokeOnCancellation { signal.cancel() }
                            manager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                                if (cont.isActive) cont.resume(location)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                } finally {
                    signal.cancel()
                }
                if (result != null) return result
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null
        }
        return known
    }

    @Suppress("DEPRECATION")
    private suspend fun reverse(context: Context, lat: Double, lon: Double, locale: Locale): Address? {
        return try {
            if (!Geocoder.isPresent()) return null
            val geocoder = Geocoder(context, locale)
            withTimeoutOrNull(4_000L) {
                if (Build.VERSION.SDK_INT >= 33) {
                    suspendCancellableCoroutine<Address?> { cont ->
                        geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }
                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }
                } else {
                    geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
