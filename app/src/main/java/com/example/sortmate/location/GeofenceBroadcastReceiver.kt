package com.example.sortmate.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.sortmate.SortMateApplication
import com.example.sortmate.domain.GeofenceArea
import com.example.sortmate.util.evaluationMark
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent)
        if (event == null) {
            Log.w(TAG, "Geofence broadcast without an event")
            return
        }

        val app = context.applicationContext as? SortMateApplication

        if (event.hasError()) {
            Log.w(TAG, "Geofence event failed: ${event.errorCode}")
            // GEOFENCE_NOT_AVAILABLE is sent when the location provider was
            // reset (for example after location was turned off and on again).
            // Play Services has dropped the fences by then, so put them back.
            if (event.errorCode == GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE && app != null) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app.container.geofenceCoordinator.restoreSavedGeofences()
                            .onFailure { Log.w(TAG, "Could not re-register geofences", it) }
                    } catch (error: Exception) {
                        Log.w(TAG, "Could not restore saved boundaries", error)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            return
        }

        val entered = mutableSetOf<GeofenceArea>()
        val exited = mutableSetOf<GeofenceArea>()
        event.triggeringGeofences.orEmpty().forEach { geofence ->
            val area = when (geofence.requestId) {
                GeofenceManager.HOME_GEOFENCE_ID -> GeofenceArea.HOME
                GeofenceManager.CAMPUS_GEOFENCE_ID -> GeofenceArea.CAMPUS
                else -> null
            } ?: return@forEach

            when (event.geofenceTransition) {
                Geofence.GEOFENCE_TRANSITION_ENTER -> entered += area
                Geofence.GEOFENCE_TRANSITION_EXIT -> exited += area
            }
        }

        if (entered.isEmpty() && exited.isEmpty()) return

        evaluationMark("geofence_event entered=$entered exited=$exited")

        val pendingResult = goAsync()
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                val container = app.container
                val next = container.geofenceCoordinator.applyTransition(entered, exited) ?: return@launch
                val session = container.userPreferences.session.first()
                if (session.activityAlerts) {
                    container.notificationHelper.showPresenceUpdate(next)
                }
            } catch (error: Exception) {
                Log.e(TAG, "Could not persist geofence transition", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "GeofenceReceiver"
    }
}
