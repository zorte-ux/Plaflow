package com.perso.garderobe

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume

/** Météo (Open-Meteo, gratuit, sans clé) + localisation du téléphone. */
object WeatherApi {

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.requestMethod = "GET"
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchWeather(place: Place): Weather = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${place.lat}&longitude=${place.lon}" +
            "&current=temperature_2m,apparent_temperature,precipitation,snowfall,wind_speed_10m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max" +
            "&timezone=auto&forecast_days=1"
        val json = JSONObject(httpGet(url))
        val cur = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        Weather(
            city = place.name,
            temperature = cur.optDouble("temperature_2m", 15.0),
            feelsLike = cur.optDouble("apparent_temperature", 15.0),
            precipitation = cur.optDouble("precipitation", 0.0),
            snowfall = cur.optDouble("snowfall", 0.0),
            windKmh = cur.optDouble("wind_speed_10m", 0.0),
            code = cur.optInt("weather_code", 0),
            tempMin = daily.getJSONArray("temperature_2m_min").optDouble(0, 10.0),
            tempMax = daily.getJSONArray("temperature_2m_max").optDouble(0, 20.0),
            rainSumToday = daily.getJSONArray("precipitation_sum").optDouble(0, 0.0),
            rainChance = daily.optJSONArray("precipitation_probability_max")?.optDouble(0, 0.0) ?: 0.0
        )
    }

    /** Cherche une ville par son nom (géocodage Open-Meteo). */
    suspend fun geocode(name: String): Place? = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(name.trim(), "UTF-8")
        val json = JSONObject(
            httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=fr&format=json")
        )
        val results = json.optJSONArray("results")
        if (results == null || results.length() == 0) {
            null
        } else {
            val r = results.getJSONObject(0)
            Place(r.getString("name"), r.getDouble("latitude"), r.getDouble("longitude"))
        }
    }

    /** Position du téléphone (dernière connue, sinon une nouvelle mesure). Null si indisponible. */
    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    suspend fun currentLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            for (p in listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )) {
                val last = try {
                    lm.getLastKnownLocation(p)
                } catch (e: IllegalArgumentException) {
                    null
                }
                if (last != null) return last
            }

            val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .firstOrNull { lm.isProviderEnabled(it) } ?: return null

            return withTimeoutOrNull(12_000) {
                suspendCancellableCoroutine<Location?> { cont ->
                    if (Build.VERSION.SDK_INT >= 30) {
                        lm.getCurrentLocation(provider, null, context.mainExecutor) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    } else {
                        val listener = object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                if (cont.isActive) cont.resume(location)
                            }

                            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                            override fun onProviderEnabled(provider: String) {}
                            override fun onProviderDisabled(provider: String) {}
                        }
                        lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                        cont.invokeOnCancellation { lm.removeUpdates(listener) }
                    }
                }
            }
        } catch (e: SecurityException) {
            return null
        }
    }

    /** Description française d'un code météo WMO. */
    fun describe(code: Int): String = when (code) {
        0 -> "Ciel dégagé"
        1, 2 -> "Peu nuageux"
        3 -> "Couvert"
        45, 48 -> "Brouillard"
        in 51..57 -> "Bruine"
        in 61..67 -> "Pluie"
        in 71..77 -> "Neige"
        in 80..82 -> "Averses"
        85, 86 -> "Averses de neige"
        in 95..99 -> "Orage"
        else -> "Météo variable"
    }
}
