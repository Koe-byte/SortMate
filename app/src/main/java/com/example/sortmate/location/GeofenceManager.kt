package com.example.sortmate.location

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.sortmate.domain.GeofenceArea
import com.example.sortmate.domain.GeofenceCircle
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class GeofenceManager(private val context: Context) {

    private val client: GeofencingClient = LocationServices.getGeofencingClient(context)

    internal suspend fun install(area: GeofenceArea, circle: GeofenceCircle?): Result<Unit> {
        val id = when (area) {
            GeofenceArea.HOME -> HOME_GEOFENCE_ID
            GeofenceArea.CAMPUS -> CAMPUS_GEOFENCE_ID
        }
        return if (circle == null) remove(id) else register(id, circle.latitude, circle.longitude, circle.radiusMeters)
    }

    private suspend fun register(
        requestId: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Float,
    ): Result<Unit> = try {
        check(hasFineLocation(context)) { FINE_LOCATION_REQUIRED_MESSAGE }
        check(hasBackgroundLocation(context)) { BACKGROUND_LOCATION_REQUIRED_MESSAGE }

        val geofence = Geofence.Builder()
            .setRequestId(requestId)
            .setCircularRegion(latitude, longitude, radiusMeters)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
            .setNotificationResponsiveness(NOTIFICATION_RESPONSIVENESS_MS)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        // addGeofences replaces any geofence with the same request ID, so saving
        // the same area again is safe and updates the circle in place.
        client.addGeofences(request, geofencePendingIntent()).await()
        Result.success(Unit)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    suspend fun remove(requestId: String): Result<Unit> = try {
        client.removeGeofences(listOf(requestId)).await()
        Result.success(Unit)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    suspend fun removeAllGeofences(): Result<Unit> = try {
        client.removeGeofences(geofencePendingIntent()).await()
        Result.success(Unit)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    private fun geofencePendingIntent(): PendingIntent {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
            .setAction(ACTION_GEOFENCE)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(context, 0, intent, flags)
    }

    companion object {
        const val HOME_GEOFENCE_ID = "sortmate-home"
        const val CAMPUS_GEOFENCE_ID = "sortmate-campus"
        const val ACTION_GEOFENCE = "com.example.sortmate.action.GEOFENCE"
        private const val NOTIFICATION_RESPONSIVENESS_MS = 30_000
    }
}
