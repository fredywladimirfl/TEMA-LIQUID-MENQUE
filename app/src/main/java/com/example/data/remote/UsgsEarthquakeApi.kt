package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class UsgsGeoJsonResponse(
    @Json(name = "features") val features: List<UsgsFeatureDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class UsgsFeatureDto(
    @Json(name = "id") val id: String,
    @Json(name = "properties") val properties: UsgsPropertiesDto? = null,
    @Json(name = "geometry") val geometry: UsgsGeometryDto? = null,
)

@JsonClass(generateAdapter = true)
data class UsgsPropertiesDto(
    @Json(name = "mag") val mag: Double? = null,
    @Json(name = "place") val place: String? = null,
    @Json(name = "time") val time: Long? = null,
    @Json(name = "url") val url: String? = null,
)

@JsonClass(generateAdapter = true)
data class UsgsGeometryDto(
    @Json(name = "coordinates") val coordinates: List<Double> = emptyList(),
)

interface UsgsEarthquakeApi {
    @GET("fdsnws/event/1/query")
    suspend fun getRecentChileEarthquakes(
        @Query("format") format: String = "geojson",
        @Query("orderby") orderBy: String = "time",
        @Query("limit") limit: Int = 15,
        @Query("minmagnitude") minMagnitude: Double = 2.5,
        @Query("minlatitude") minLat: Double = -56.0,
        @Query("maxlatitude") maxLat: Double = -17.0,
        @Query("minlongitude") minLon: Double = -76.0,
        @Query("maxlongitude") maxLon: Double = -66.0,
    ): UsgsGeoJsonResponse
}
