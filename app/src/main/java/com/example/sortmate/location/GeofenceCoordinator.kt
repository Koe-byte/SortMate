package com.example.sortmate.location

import android.content.Context
import android.location.Location
import android.util.Log
import com.example.sortmate.data.local.entity.HouseholdEntity
import com.example.sortmate.data.prefs.UserPreferences
import com.example.sortmate.data.repository.HouseholdRepository
import com.example.sortmate.domain.GeofenceArea
import com.example.sortmate.domain.GeofenceCircle
import com.example.sortmate.domain.PresenceResolver
import com.example.sortmate.domain.model.PresenceStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GeofenceCoordinator(
    private val context: Context,
    private val preferences: UserPreferences,
    private val repository: HouseholdRepository,
    private val geofences: GeofenceManager,
    private val locations: LocationProvider,
) {
    private val lock = Mutex()
    private var local = LocalGeofences(install = geofences::install)
    private var householdId: String? = null
    private val _activeAreas = MutableStateFlow(emptySet<GeofenceArea>())
    val activeAreas = _activeAreas.asStateFlow()

    private suspend fun currentHousehold(): HouseholdEntity? {
        val session = preferences.session.first()
        val id = session.householdId
        if (householdId != id) {
            local = LocalGeofences(session.removedGeofences, geofences::install)
            _activeAreas.value = emptySet()
            householdId = id
        }
        return id?.let { repository.getHousehold(it) }
    }

    suspend fun watchSavedBoundaries() {
        preferences.session.map { it.householdId }.distinctUntilChanged().collectLatest { id ->
            if (id == null) {
                lock.withLock { currentHousehold() }
                return@collectLatest
            }
            repository.observeHousehold(id).filterNotNull().map { it.circles() }
                .distinctUntilChanged().collect {
                    try {
                        restoreSavedGeofences(force = false)
                            .onFailure { Log.d(TAG, "Could not restore boundaries: ${it.message}") }
                        reconcilePresence()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        Log.w(TAG, "Could not apply saved boundaries", error)
                    }
                }
        }
    }

    suspend fun restoreSavedGeofences(force: Boolean = true): Result<Unit> = lock.withLock {
        val circles = currentHousehold()?.circles() ?: return@withLock Result.success(Unit)
        val results = GeofenceArea.entries.map { area -> local.apply(area, circles[area], force) }
        _activeAreas.value = local.activeCircles().keys
        results.firstOrNull { it.isFailure } ?: Result.success(Unit)
    }

    suspend fun refresh(area: GeofenceArea): Result<Unit> = lock.withLock {
        val household = currentHousehold() ?: return@withLock Result.failure(IllegalStateException("No household."))
        val circle = household.circles()[area]
            ?: return@withLock Result.failure(IllegalStateException("No saved boundary."))
        preferences.setGeofenceEnabled(household.id, area, enabled = true)
        local.refresh(area, circle).also { _activeAreas.value = local.activeCircles().keys }
    }

    suspend fun remove(area: GeofenceArea): Result<Unit> = lock.withLock {
        val household = currentHousehold() ?: return@withLock Result.failure(IllegalStateException("No household."))
        preferences.setGeofenceEnabled(household.id, area, enabled = false)
        local.remove(area).also { _activeAreas.value = local.activeCircles().keys }
    }

    suspend fun applySavedArea(area: GeofenceArea): Result<Unit> = lock.withLock {
        val circle = currentHousehold()?.circles()?.get(area)
        local.apply(area, circle).also { _activeAreas.value = local.activeCircles().keys }
    }

    /** A transition can start the process before the Room observer has run. */
    suspend fun applyTransition(
        entered: Set<GeofenceArea>,
        exited: Set<GeofenceArea>,
    ): PresenceStatus? = lock.withLock {
        if (!currentLocationAccess(context).canGeofence) return@withLock null
        val household = currentHousehold() ?: return@withLock null
        val eligible = household.circles().keys.filter { local.acceptsTransitions(it) }
        val member = repository.getCurrentMember() ?: return@withLock null
        if (member.householdId != household.id) return@withLock null
        val next = PresenceResolver.resolve(member.status, entered.intersect(eligible), exited.intersect(eligible))
        if (next == member.status) return@withLock null
        repository.updatePresence(next)
        next
    }

    suspend fun reconcilePresence(location: Location? = null): PresenceStatus? {
        if (!currentLocationAccess(context).canGeofence) return null
        val (id, circles) = lock.withLock { householdId to local.activeCircles() }
        if (id == null || circles.isEmpty()) return null
        val fix = location ?: locations.currentLocation() ?: return null
        if (!fix.hasAccuracy() || fix.accuracy > MAX_RECONCILE_ACCURACY_METERS || !fix.isFresh()) return null

        return lock.withLock {
            val household = currentHousehold() ?: return@withLock null
            if (household.id != id || local.activeCircles() != circles) return@withLock null
            val member = repository.getCurrentMember() ?: return@withLock null
            if (member.householdId != id || member.updatedAt > fix.time) return@withLock null
            val next = PresenceResolver.resolveFromLocation(
                home = circles[GeofenceArea.HOME],
                campus = circles[GeofenceArea.CAMPUS],
                latitude = fix.latitude,
                longitude = fix.longitude,
            )
            if (next != member.status) repository.updatePresence(next)
            next
        }
    }

    private fun HouseholdEntity.circles(): Map<GeofenceArea, GeofenceCircle> = buildMap {
        if (homeLatitude != null && homeLongitude != null) {
            put(GeofenceArea.HOME, GeofenceCircle(homeLatitude, homeLongitude, geofenceRadiusMeters))
        }
        if (campusLatitude != null && campusLongitude != null) {
            put(GeofenceArea.CAMPUS, GeofenceCircle(campusLatitude, campusLongitude, campusRadiusMeters))
        }
    }

    private companion object {
        const val TAG = "GeofenceCoordinator"
    }
}
