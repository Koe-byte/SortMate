package com.example.sortmate.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

const val FINE_LOCATION_REQUIRED_MESSAGE =
    "Allow precise location first, then try again."

const val BACKGROUND_LOCATION_REQUIRED_MESSAGE =
    "Choose \"Allow all the time\" in Location settings so SortMate can detect home and campus while the app is closed."

const val BACKGROUND_LOCATION_SAVED_MESSAGE =
    "Automatic detection is off until location access is set to \"Allow all the time\"."

/** Runtime state of the two grants geofencing needs. */
data class LocationAccess(
    val fine: Boolean,
    val background: Boolean,
) {
    val canGeofence: Boolean get() = fine && background
}

fun hasFineLocation(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/**
 * On Android 10+ background access is a separate grant; on older versions the
 * foreground grant also covers background use.
 */
fun hasBackgroundLocation(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

fun currentLocationAccess(context: Context): LocationAccess =
    LocationAccess(
        fine = hasFineLocation(context),
        background = hasBackgroundLocation(context),
    )
