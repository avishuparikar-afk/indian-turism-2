package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// 1. Open-Meteo Weather API (Free, zero API key)
@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    val current: OpenMeteoCurrent?,
    val daily: OpenMeteoDaily?
)

@JsonClass(generateAdapter = true)
data class OpenMeteoCurrent(
    @Json(name = "temperature_2m") val temperature2m: Double?,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int?,
    @Json(name = "apparent_temperature") val apparentTemperature: Double?,
    @Json(name = "is_day") val isDay: Int?,
    @Json(name = "weather_code") val weatherCode: Int?,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double?
)

@JsonClass(generateAdapter = true)
data class OpenMeteoDaily(
    val time: List<String>?,
    @Json(name = "weather_code") val weatherCode: List<Int>?,
    @Json(name = "temperature_2m_max") val temperatureMax: List<Double>?,
    @Json(name = "temperature_2m_min") val temperatureMin: List<Double>?
)

interface OpenMeteoService {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min",
        @Query("forecast_days") forecastDays: Int = 5,
        @Query("timezone") timezone: String = "Asia/Kolkata"
    ): OpenMeteoResponse
}

// 2. OpenStreetMap Nominatim Search API (India-only countrycodes=in)
@JsonClass(generateAdapter = true)
data class NominatimResultDto(
    @Json(name = "display_name") val displayName: String?,
    val name: String?,
    val lat: String?,
    val lon: String?,
    val type: String?,
    val address: NominatimAddressDto?
)

@JsonClass(generateAdapter = true)
data class NominatimAddressDto(
    val city: String?,
    val town: String?,
    val village: String?,
    val state: String?,
    @Json(name = "state_district") val stateDistrict: String?
)

interface NominatimService {
    @GET("search")
    suspend fun searchIndia(
        @Query("q") query: String,
        @Query("format") format: String = "jsonv2",
        @Query("countrycodes") countryCodes: String = "in",
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("limit") limit: Int = 8
    ): List<NominatimResultDto>
}

// 3. OSRM Public Driving Route API
@JsonClass(generateAdapter = true)
data class OsrmRouteResponse(
    val code: String?,
    val routes: List<OsrmRouteDto>?
)

@JsonClass(generateAdapter = true)
data class OsrmRouteDto(
    val distance: Double?,
    val duration: Double?,
    val geometry: OsrmGeometryDto?
)

@JsonClass(generateAdapter = true)
data class OsrmGeometryDto(
    val coordinates: List<List<Double>>?
)

interface OsrmService {
    @GET("route/v1/driving/{coordinates}")
    suspend fun getDrivingRoute(
        @Path("coordinates", encoded = true) coordinates: String,
        @Query("overview") overview: String = "simplified",
        @Query("geometries") geometries: String = "geojson"
    ): OsrmRouteResponse
}

// 4. Wikipedia REST API (Summary & Real Photo Gallery)
@JsonClass(generateAdapter = true)
data class WikiSummaryDto(
    val title: String?,
    val extract: String?,
    val thumbnail: WikiImageDto?,
    @Json(name = "originalimage") val originalImage: WikiImageDto?
)

@JsonClass(generateAdapter = true)
data class WikiImageDto(
    val source: String?,
    val width: Int?,
    val height: Int?
)

@JsonClass(generateAdapter = true)
data class WikiMediaListDto(
    val items: List<WikiMediaItemDto>?
)

@JsonClass(generateAdapter = true)
data class WikiMediaItemDto(
    val type: String?,
    val srcset: List<WikiSrcSetItemDto>?
)

@JsonClass(generateAdapter = true)
data class WikiSrcSetItemDto(
    val src: String?,
    val scale: String?
)

interface WikipediaService {
    @GET("api/rest_v1/page/summary/{title}")
    suspend fun getPageSummary(
        @Path("title") title: String
    ): WikiSummaryDto

    @GET("api/rest_v1/page/media-list/{title}")
    suspend fun getPageMediaList(
        @Path("title") title: String
    ): WikiMediaListDto
}
