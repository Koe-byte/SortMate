package com.example.sortmate.domain

import com.example.sortmate.domain.model.PresenceStatus
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** The two places SortMate tracks with Android geofences. */
enum class GeofenceArea {
    HOME,
    CAMPUS,
}

/** A circular boundary matching the shape Play Services monitors. */
data class GeofenceCircle(
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float,
) {
    fun contains(latitude: Double, longitude: Double): Boolean =
        distanceMeters(this.latitude, this.longitude, latitude, longitude) <= radiusMeters
}

/**
 * Pure state machine for overlapping geofences.
 *
 * Android delivers one transition event at a time and does not tell us which
 * other fences the device is inside. Resolving against the current status keeps
 * the result correct for the common cases:
 *
 * - entering home always wins;
 * - leaving home only marks you away if campus is not the current status;
 * - leaving campus only marks you away if home is not the current status.
 */
object PresenceResolver {

    fun resolve(
        current: PresenceStatus,
        entered: Set<GeofenceArea> = emptySet(),
        exited: Set<GeofenceArea> = emptySet(),
    ): PresenceStatus {
        var next = current

        when {
            GeofenceArea.HOME in entered -> next = PresenceStatus.HOME
            GeofenceArea.CAMPUS in entered -> next = PresenceStatus.CAMPUS
        }

        if (GeofenceArea.HOME in exited && next == PresenceStatus.HOME) {
            next = if (GeofenceArea.CAMPUS in entered) {
                PresenceStatus.CAMPUS
            } else {
                PresenceStatus.AWAY
            }
        }

        if (GeofenceArea.CAMPUS in exited && next == PresenceStatus.CAMPUS) {
            next = if (GeofenceArea.HOME in entered) {
                PresenceStatus.HOME
            } else {
                PresenceStatus.AWAY
            }
        }

        return next
    }

    /**
     * Resolves presence from a single GPS fix instead of waiting for a
     * transition. Used when the app starts or a boundary is saved, so a stale
     * badge does not survive until the next physical crossing.
     *
     * Home wins when the circles overlap, matching [resolve].
     */
    fun resolveFromLocation(
        home: GeofenceCircle?,
        campus: GeofenceCircle?,
        latitude: Double,
        longitude: Double,
    ): PresenceStatus = when {
        home?.contains(latitude, longitude) == true -> PresenceStatus.HOME
        campus?.contains(latitude, longitude) == true -> PresenceStatus.CAMPUS
        else -> PresenceStatus.AWAY
    }
}

/** Great-circle distance in metres. Keeps presence logic testable off-device. */
fun distanceMeters(
    fromLatitude: Double,
    fromLongitude: Double,
    toLatitude: Double,
    toLongitude: Double,
): Double {
    val latitudeDelta = Math.toRadians(toLatitude - fromLatitude)
    val longitudeDelta = Math.toRadians(toLongitude - fromLongitude)
    val fromLatitudeRadians = Math.toRadians(fromLatitude)
    val toLatitudeRadians = Math.toRadians(toLatitude)

    val a = sin(latitudeDelta / 2) * sin(latitudeDelta / 2) +
        cos(fromLatitudeRadians) * cos(toLatitudeRadians) *
        sin(longitudeDelta / 2) * sin(longitudeDelta / 2)
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

private const val EARTH_RADIUS_METERS = 6_371_000.0
