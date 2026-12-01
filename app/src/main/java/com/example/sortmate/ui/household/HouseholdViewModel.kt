package com.example.sortmate.ui.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sortmate.data.local.entity.HouseholdEntity
import com.example.sortmate.data.local.entity.MemberEntity
import com.example.sortmate.data.prefs.UserPreferences
import com.example.sortmate.di.AppContainer
import com.example.sortmate.domain.GeofenceArea
import com.example.sortmate.domain.model.PresenceStatus
import com.example.sortmate.location.BACKGROUND_LOCATION_SAVED_MESSAGE
import com.example.sortmate.location.FINE_LOCATION_REQUIRED_MESSAGE
import com.example.sortmate.location.LocationAccess
import com.example.sortmate.location.MAX_SAVE_ACCURACY_METERS
import com.example.sortmate.location.currentLocationAccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NotificationSetting {
    BILLS,
    CHORES,
    QUIET_HOURS,
    ACTIVITY,
}

data class HouseholdUiState(
    val loading: Boolean = true,
    val household: HouseholdEntity? = null,
    val members: List<MemberEntity> = emptyList(),
    val currentMember: MemberEntity? = null,
    val displayName: String = "",
    val cloudAvailable: Boolean = false,
    val isLocating: Boolean = false,
    val billReminders: Boolean = true,
    val choreReminders: Boolean = true,
    val quietHoursAlerts: Boolean = true,
    val activityAlerts: Boolean = true,
    val locationAccess: LocationAccess = LocationAccess(false, false),
    val activeGeofences: Set<GeofenceArea> = emptySet(),
) {
    val activeMembers: List<MemberEntity> get() = members.filter { it.leftAt == null }
    val isLeader: Boolean get() = currentMember?.role?.contains("Leader", ignoreCase = true) == true
}

@OptIn(ExperimentalCoroutinesApi::class)
class HouseholdViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val preferences: UserPreferences = container.userPreferences
    private val repository = container.householdRepository

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isLocating = MutableStateFlow(false)
    private val _locationAccess = MutableStateFlow(
        currentLocationAccess(container.appContext),
    )

    val uiState: StateFlow<HouseholdUiState> = preferences.session
        .flatMapLatest { session ->
            val householdId = session.householdId
            if (householdId == null) {
                flowOf(
                    HouseholdUiState(
                        loading = false,
                        locationAccess = _locationAccess.value,
                    ),
                )
            } else {
                combine(
                    repository.observeHousehold(householdId),
                    repository.observeMembers(householdId),
                    _isLocating,
                    _locationAccess,
                    container.geofenceCoordinator.activeAreas,
                ) { household, members, locating, access, active ->
                    HouseholdUiState(
                        loading = false,
                        household = household,
                        members = members,
                        currentMember = members.firstOrNull { it.id == session.memberId },
                        displayName = session.displayName.orEmpty(),
                        cloudAvailable = session.cloudBacked && container.supabaseAvailable,
                        isLocating = locating,
                        billReminders = session.billReminders,
                        choreReminders = session.choreReminders,
                        quietHoursAlerts = session.quietHoursAlerts,
                        activityAlerts = session.activityAlerts,
                        locationAccess = access,
                        activeGeofences = active,
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HouseholdUiState(
                cloudAvailable = container.supabaseAvailable,
                locationAccess = _locationAccess.value,
            ),
        )

    fun updatePresence(status: PresenceStatus) {
        viewModelScope.launch {
            repository.updatePresence(status)
            _message.value = "Status set to ${status.label}."
        }
    }

    fun simulateBoundary(status: PresenceStatus) {
        viewModelScope.launch {
            repository.updatePresence(status)
            val session = preferences.session.first()
            if (session.activityAlerts) container.notificationHelper.showPresenceUpdate(status)
            _message.value = "Your status is now ${status.label}."
        }
    }

    fun setQuietHours(startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            repository.setQuietHours(startMinutes, endMinutes)
            val session = preferences.session.first()
            container.scheduleQuietHours(startMinutes, session.quietHoursAlerts)
            _message.value = "Quiet hours updated."
        }
    }

    fun setNotificationSetting(setting: NotificationSetting, enabled: Boolean) {
        viewModelScope.launch {
            when (setting) {
                NotificationSetting.BILLS -> {
                    preferences.setBillReminders(enabled)
                    container.scheduleBillReminders(enabled)
                }
                NotificationSetting.CHORES -> {
                    preferences.setChoreReminders(enabled)
                    container.scheduleChoreReminders(enabled)
                }
                NotificationSetting.QUIET_HOURS -> {
                    preferences.setQuietHoursAlerts(enabled)
                    val start = uiState.value.household?.quietStartMinutes ?: (22 * 60)
                    container.scheduleQuietHours(start, enabled)
                }
                NotificationSetting.ACTIVITY -> preferences.setActivityAlerts(enabled)
            }
        }
    }

    /**
     * Called from the screen whenever it resumes so returning from Android
     * settings immediately updates the warning and registers any saved fence
     * after the user grants "Allow all the time".
     */
    fun refreshLocationPermissions() {
        val access = currentLocationAccess(container.appContext)
        val previous = _locationAccess.value
        _locationAccess.value = access

        if (access.canGeofence) {
            viewModelScope.launch {
                val restored = container.geofenceCoordinator.restoreSavedGeofences(force = !previous.canGeofence)
                if (restored.isFailure) {
                    _message.value = "Couldn't turn on automatic status. Check your location settings and try again."
                } else if (!previous.canGeofence) {
                    container.geofenceCoordinator.reconcilePresence()
                }
            }
        }
    }

    fun useCurrentLocation(target: GeofenceArea) {
        if (_isLocating.value) return
        viewModelScope.launch {
            val access = currentLocationAccess(container.appContext)
            _locationAccess.value = access
            if (!access.fine) {
                _message.value = FINE_LOCATION_REQUIRED_MESSAGE
                return@launch
            }

            _isLocating.value = true
            try {
                val location = container.locationProvider.currentLocation()
                if (location == null) {
                    _message.value = "Couldn't find your location. Move near a window and try again."
                    return@launch
                }
                val household = uiState.value.household ?: return@launch
                val radius = when (target) {
                    GeofenceArea.HOME -> household.geofenceRadiusMeters
                    GeofenceArea.CAMPUS -> household.campusRadiusMeters
                }
                if (!location.hasAccuracy() || location.accuracy > minOf(radius, MAX_SAVE_ACCURACY_METERS)) {
                    _message.value = "Your phone can't pinpoint this spot yet. Try again outdoors."
                    return@launch
                }
                when (target) {
                    GeofenceArea.HOME -> repository.saveHomeGeofence(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        radiusMeters = radius,
                    )
                    GeofenceArea.CAMPUS -> repository.saveCampusGeofence(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        radiusMeters = radius,
                    )
                }

                // A saved center is still useful without background access: the
                // user can keep it for later and the permission banner explains
                // why automatic detection is off.
                val registration = container.geofenceCoordinator.refresh(target)

                // Do not wait for the first transition: saving a boundary while
                // standing inside it should update the badge immediately.
                if (registration.isSuccess) container.geofenceCoordinator.reconcilePresence(location)

                val label = if (target == GeofenceArea.HOME) "Home" else "Campus"
                _message.value = when {
                    registration.isSuccess ->
                        "$label location saved. Automatic status is on."
                    !access.background ->
                        "$label location saved. $BACKGROUND_LOCATION_SAVED_MESSAGE"
                    else -> "$label location saved. Try turning on automatic status again."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _message.value = "Couldn't save this location. Please try again."
            } finally {
                _isLocating.value = false
                _locationAccess.value = currentLocationAccess(container.appContext)
            }
        }
    }

    fun registerSavedGeofence(target: GeofenceArea) {
        viewModelScope.launch {
            val result = container.geofenceCoordinator.refresh(target)
            if (result.isSuccess) {
                container.geofenceCoordinator.reconcilePresence()
            }
            _message.value = result.fold(
                { "Automatic status is on for this place." },
                { "Couldn't turn on automatic status. Check your location settings and try again." },
            )
        }
    }

    /**
     * A campus is much larger than a flat, so a saved point with a 100 m circle
     * may never fire. Resizing re-registers the fence immediately.
     */
    fun setGeofenceRadius(target: GeofenceArea, radiusMeters: Float) {
        viewModelScope.launch {
            try {
                when (target) {
                    GeofenceArea.HOME -> repository.setHomeRadius(radiusMeters)
                    GeofenceArea.CAMPUS -> repository.setCampusRadius(radiusMeters)
                }
                val label = if (target == GeofenceArea.HOME) "Home" else "Campus"
                val registration = container.geofenceCoordinator.applySavedArea(target)
                if (registration.isSuccess) container.geofenceCoordinator.reconcilePresence()
                _message.value = registration.fold(
                    { "$label now includes spots within ${radiusMeters.toInt()} m." },
                    { "Distance saved. Check location access to turn on automatic status." },
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _message.value = "Couldn't change the distance. Please try again."
            }
        }
    }

    fun removeGeofence(target: GeofenceArea) {
        viewModelScope.launch {
            _message.value = container.geofenceCoordinator.remove(target).fold(
                { "Automatic status is off for this place on your phone." },
                { "Couldn't turn off updates for this place. Check your location settings." },
            )
        }
    }

    fun clearSavedBoundary(target: GeofenceArea) {
        viewModelScope.launch {
            try {
                when (target) {
                    GeofenceArea.HOME -> repository.clearHomeGeofence()
                    GeofenceArea.CAMPUS -> repository.clearCampusGeofence()
                }
                container.geofenceCoordinator.applySavedArea(target).getOrThrow()
                container.geofenceCoordinator.reconcilePresence()
                val label = if (target == GeofenceArea.HOME) "Home" else "Campus"
                _message.value = "$label location removed for everyone."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _message.value = "Couldn't finish removing this place. Please try again."
            }
        }
    }

    fun updateHouseholdName(name: String) {
        viewModelScope.launch {
            repository.updateHouseholdName(name)
            _message.value = "Household name updated."
        }
    }

    fun leaveHousehold() {
        viewModelScope.launch {
            repository.leaveHousehold()
                .onSuccess { container.geofenceManager.removeAllGeofences() }
                .onFailure { error ->
                    _message.value = error.message
                        ?: "Couldn't leave the household. Check your connection and try again."
                }
        }
    }

    fun resetLocalData() {
        viewModelScope.launch {
            container.geofenceManager.removeAllGeofences()
            repository.resetLocalData()
            _message.value = null
        }
    }

    fun dismissMessage() {
        _message.value = null
    }

}
