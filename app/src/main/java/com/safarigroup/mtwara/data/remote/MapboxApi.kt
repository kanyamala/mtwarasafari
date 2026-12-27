package com.safarigroup.mtwara.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface MapboxApi {
    @GET("search/geocode/v6/forward")
    suspend fun geocode(
        @Query("q") query: String,
        @Query("access_token") token: String,
        @Query("proximity") proximity: String = "40.1833,-10.2667",
        @Query("country") country: String = "tz",
        @Query("limit") limit: Int = 6,
    ): GeocodeResponse

    @GET("directions/v5/mapbox/{profile}/{coordinates}")
    suspend fun directions(
        @Path("profile") profile: String,
        @Path("coordinates", encoded = true) coordinates: String,
        @Query("access_token") token: String,
        @Query("geometries") geometries: String = "geojson",
        @Query("overview") overview: String = "full",
    ): DirectionsResponse
}

data class GeocodeResponse(val features: List<GeocodeFeature> = emptyList())
data class GeocodeFeature(val geometry: PointGeometry?, val properties: GeocodeProperties?)
data class PointGeometry(val coordinates: List<Double> = emptyList())
data class GeocodeProperties(
    val name: String? = null,
    val full_address: String? = null,
    val place_formatted: String? = null,
)

data class DirectionsResponse(val code: String? = null, val routes: List<DirectionsRoute> = emptyList())
data class DirectionsRoute(val distance: Double = 0.0, val duration: Double = 0.0, val geometry: LineGeometry? = null)
data class LineGeometry(val coordinates: List<List<Double>> = emptyList())
