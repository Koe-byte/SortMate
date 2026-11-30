package com.example.sortmate.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.SystemClock
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** Reject a cached fix that is older than this when saving or reconciling presence. */
const val FRESH_LOCATION_MAX_AGE_MS = 2 * 60_000L

/** A boundary saved from a fix worse than this is probably the wrong place. */
const val MAX_SAVE_ACCURACY_METERS = 250f

/** Only a reasonably precise fix may change presence without a geofence event. */
const val MAX_RECONCILE_ACCURACY_METERS = 150f

internal fun Location.isFresh(): Boolean =
    (SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) in 0L..(FRESH_LOCATION_MAX_AGE_MS * 1_000_000L)

class LocationProvider(private val context: Context) {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun currentLocation(): Location? {
        if (!hasFineLocation(context)) return null
        val cancellation = CancellationTokenSource()
        val fix = try {
            withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                client.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellation.token,
                ).await()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } finally {
            cancellation.cancel()
        } ?: return null
        return fix.takeIf { it.isFresh() }
    }

    private companion object {
        const val LOCATION_TIMEOUT_MS = 20_000L
    }
}
