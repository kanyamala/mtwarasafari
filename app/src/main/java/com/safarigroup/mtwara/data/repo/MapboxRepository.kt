package com.safarigroup.mtwara.data.repo

import com.safarigroup.mtwara.BuildConfig
import com.safarigroup.mtwara.data.model.GeoPoint
import com.safarigroup.mtwara.data.model.RouteInfo
import com.safarigroup.mtwara.data.remote.MapboxApi
import com.safarigroup.mtwara.util.Geo
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

data class SearchResult(val name: String, val address: String, val lat: Double, val lng: Double)

enum class TravelMode(val profile: String, val label: String, val fallbackKmh: Double) {
    DRIVING("driving", "Car", 40.0),
    WALKING("walking", "Walk", 5.0),
    CYCLING("cycling", "Bike", 15.0),
}

class MapboxRepository {
    private val token = BuildConfig.MAPBOX_TOKEN

    private val api: MapboxApi = Retrofit.Builder()
        .baseUrl("https://api.mapbox.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(MapboxApi::class.java)

    val hasToken: Boolean get() = token.isNotBlank()

    
    suspend fun search(query: String): List<SearchResult> {
        if (!hasToken || query.isBlank()) return emptyList()
        return runCatching {
            api.geocode(query, token).features.mapNotNull { f ->
                val c = f.geometry?.coordinates ?: return@mapNotNull null
                if (c.size < 2) return@mapNotNull null
                SearchResult(
                    name = f.properties?.name ?: query,
                    address = f.properties?.full_address ?: f.properties?.place_formatted.orEmpty(),
                    lat = c[1],
                    lng = c[0],
                )
            }
        }.getOrDefault(emptyList())
    }

    



    suspend fun route(from: GeoPoint, to: GeoPoint, mode: TravelMode): RouteInfo {
        if (hasToken) {
            val result = runCatching {
                val coords = "${from.lng},${from.lat};${to.lng},${to.lat}"
                api.directions(mode.profile, coords, token).routes.firstOrNull()
            }.getOrNull()
            if (result?.geometry != null && result.geometry.coordinates.isNotEmpty()) {
                return RouteInfo(
                    points = result.geometry.coordinates.map { GeoPoint(it[1], it[0]) },
                    distanceMeters = result.distance,
                    durationSeconds = result.duration,
                )
            }
        }
        val meters = Geo.distanceMeters(from, to)
        return RouteInfo(
            points = listOf(from, to),
            distanceMeters = meters,
            durationSeconds = meters / 1000.0 / mode.fallbackKmh * 3600.0,
            approximate = true,
        )
    }
}
