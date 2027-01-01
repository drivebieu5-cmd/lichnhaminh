package com.example.weather

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.DailyWeather
import com.example.data.model.LocationPreset
import com.example.data.model.WeatherForecast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

sealed class WeatherFetchResult {
    data class Success(val forecast: WeatherForecast) : WeatherFetchResult()
    data class Skipped(val reasonVi: String) : WeatherFetchResult()
    data class Error(val messageVi: String) : WeatherFetchResult()
}

/**
 * Battery-friendly weather repository using Open-Meteo (free, no API key required).
 * Caches the latest forecast locally for offline reading & respects Wi-Fi-only preference.
 */
class WeatherRepository(private val context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val _cachedForecast = MutableStateFlow(loadCachedForecast())
    val cachedForecast: StateFlow<WeatherForecast?> = _cachedForecast.asStateFlow()

    fun getCached(): WeatherForecast? = _cachedForecast.value ?: loadCachedForecast().also {
        _cachedForecast.value = it
    }

    fun isNetworkAllowed(wifiOnly: Boolean): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return false
        return if (wifiOnly) {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } else {
            true
        }
    }

    suspend fun refreshWeather(
        locationName: String,
        latitude: Double,
        longitude: Double,
        wifiOnly: Boolean,
        ignoreWifiConstraint: Boolean = false
    ): WeatherFetchResult = withContext(Dispatchers.IO) {
        val enforceWifi = wifiOnly && !ignoreWifiConstraint
        if (!isNetworkAllowed(enforceWifi)) {
            val reason = if (enforceWifi && isNetworkAllowed(false)) {
                "Đang dùng 4G/dữ liệu di động — đã bỏ qua vì bật chế độ chỉ cập nhật qua Wi-Fi."
            } else {
                "Không có kết nối Internet — đang dùng dữ liệu đã lưu trên máy."
            }
            return@withContext WeatherFetchResult.Skipped(reason)
        }

        try {
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,cloud_cover" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,sunshine_duration,cloud_cover_mean" +
                "&timezone=Asia%2FBangkok&forecast_days=10"

            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext WeatherFetchResult.Error(
                        "Không tải được dự báo thời tiết (mã ${response.code})."
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext WeatherFetchResult.Error("Dữ liệu thời tiết trả về trống.")
                }
                val parsed = parseOpenMeteoResponse(body, locationName, latitude, longitude)
                saveForecastToCache(parsed)
                _cachedForecast.value = parsed
                WeatherFetchResult.Success(parsed)
            }
        } catch (e: Exception) {
            WeatherFetchResult.Error(
                "Lỗi kết nối thời tiết: ${e.localizedMessage ?: "vui lòng thử lại sau"}."
            )
        }
    }

    suspend fun searchLocations(query: String): Result<List<LocationPreset>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext Result.success(emptyList())
        if (!isNetworkAllowed(false)) {
            return@withContext Result.failure(IllegalStateException("Cần kết nối Internet để tìm địa điểm."))
        }
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=vi&format=json"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Không tìm được địa điểm (mã ${response.code}).")
                    )
                }
                val json = JSONObject(response.body?.string().orEmpty())
                val results = json.optJSONArray("results") ?: return@withContext Result.success(emptyList())
                val list = mutableListOf<LocationPreset>()
                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    val name = obj.optString("name")
                    val admin = obj.optString("admin1").ifBlank { obj.optString("country") }
                    val lat = obj.optDouble("latitude", Double.NaN)
                    val lon = obj.optDouble("longitude", Double.NaN)
                    if (name.isNotBlank() && !lat.isNaN() && !lon.isNaN()) {
                        list.add(LocationPreset(name, admin, lat, lon))
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseOpenMeteoResponse(
        rawJson: String,
        locationName: String,
        latitude: Double,
        longitude: Double
    ): WeatherForecast {
        val root = JSONObject(rawJson)
        val current = root.getJSONObject("current")
        val daily = root.getJSONObject("daily")

        val dates = daily.getJSONArray("time")
        val codes = daily.getJSONArray("weather_code")
        val maxTemps = daily.getJSONArray("temperature_2m_max")
        val minTemps = daily.getJSONArray("temperature_2m_min")
        val rainProbs = daily.optJSONArray("precipitation_probability_max")
        val precipSums = daily.optJSONArray("precipitation_sum")
        val sunshineDurs = daily.optJSONArray("sunshine_duration")
        val cloudMeans = daily.optJSONArray("cloud_cover_mean")

        val days = mutableListOf<DailyWeather>()
        for (i in 0 until dates.length()) {
            val sunshineSeconds = sunshineDurs?.optDouble(i, 0.0) ?: 0.0
            val sunshineHours = if (sunshineSeconds.isNaN()) 0.0 else (sunshineSeconds / 3600.0 * 10.0).roundToInt() / 10.0
            days.add(
                DailyWeather(
                    dateIso = dates.getString(i),
                    weatherCode = codes.optInt(i, 0),
                    tempMaxC = maxTemps.optDouble(i, 0.0),
                    tempMinC = minTemps.optDouble(i, 0.0),
                    rainProbabilityPercent = rainProbs?.optInt(i, 0) ?: 0,
                    precipitationMm = precipSums?.optDouble(i, 0.0) ?: 0.0,
                    sunshineHours = sunshineHours,
                    cloudCoverPercent = cloudMeans?.optInt(i, 0) ?: 0
                )
            )
        }

        return WeatherForecast(
            locationName = locationName,
            latitude = latitude,
            longitude = longitude,
            currentTempC = current.optDouble("temperature_2m", 0.0),
            currentHumidityPercent = current.optInt("relative_humidity_2m", 0),
            currentWeatherCode = current.optInt("weather_code", 0),
            currentWindKmh = current.optDouble("wind_speed_10m", 0.0),
            currentCloudCoverPercent = current.optInt("cloud_cover", 0),
            updatedAtEpochMs = System.currentTimeMillis(),
            days = days
        )
    }

    private fun saveForecastToCache(forecast: WeatherForecast) {
        val daysArr = JSONArray()
        forecast.days.forEach { d ->
            daysArr.put(
                JSONObject().apply {
                    put("dateIso", d.dateIso)
                    put("weatherCode", d.weatherCode)
                    put("tempMaxC", d.tempMaxC)
                    put("tempMinC", d.tempMinC)
                    put("rainProbabilityPercent", d.rainProbabilityPercent)
                    put("precipitationMm", d.precipitationMm)
                    put("sunshineHours", d.sunshineHours)
                    put("cloudCoverPercent", d.cloudCoverPercent)
                }
            )
        }
        val obj = JSONObject().apply {
            put("locationName", forecast.locationName)
            put("latitude", forecast.latitude)
            put("longitude", forecast.longitude)
            put("currentTempC", forecast.currentTempC)
            put("currentHumidityPercent", forecast.currentHumidityPercent)
            put("currentWeatherCode", forecast.currentWeatherCode)
            put("currentWindKmh", forecast.currentWindKmh)
            put("currentCloudCoverPercent", forecast.currentCloudCoverPercent)
            put("updatedAtEpochMs", forecast.updatedAtEpochMs)
            put("days", daysArr)
        }
        prefs.edit().putString(KEY_CACHE_JSON, obj.toString()).apply()
    }

    private fun loadCachedForecast(): WeatherForecast? {
        val raw = prefs.getString(KEY_CACHE_JSON, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val arr = obj.getJSONArray("days")
            val days = mutableListOf<DailyWeather>()
            for (i in 0 until arr.length()) {
                val d = arr.getJSONObject(i)
                days.add(
                    DailyWeather(
                        dateIso = d.getString("dateIso"),
                        weatherCode = d.optInt("weatherCode", 0),
                        tempMaxC = d.optDouble("tempMaxC", 0.0),
                        tempMinC = d.optDouble("tempMinC", 0.0),
                        rainProbabilityPercent = d.optInt("rainProbabilityPercent", 0),
                        precipitationMm = d.optDouble("precipitationMm", 0.0),
                        sunshineHours = d.optDouble("sunshineHours", 0.0),
                        cloudCoverPercent = d.optInt("cloudCoverPercent", 0)
                    )
                )
            }
            WeatherForecast(
                locationName = obj.getString("locationName"),
                latitude = obj.optDouble("latitude", 15.1214),
                longitude = obj.optDouble("longitude", 108.8044),
                currentTempC = obj.optDouble("currentTempC", 0.0),
                currentHumidityPercent = obj.optInt("currentHumidityPercent", 0),
                currentWeatherCode = obj.optInt("currentWeatherCode", 0),
                currentWindKmh = obj.optDouble("currentWindKmh", 0.0),
                currentCloudCoverPercent = obj.optInt("currentCloudCoverPercent", 0),
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
                days = days
            )
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "lich_nha_minh_weather_cache"
        private const val KEY_CACHE_JSON = "cached_forecast_json"
    }
}
