package com.example.sortmate.ui.household

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sortmate.data.local.entity.HouseholdEntity
import com.example.sortmate.data.local.entity.MemberEntity
import com.example.sortmate.domain.GeofenceArea
import com.example.sortmate.domain.QuietHours
import com.example.sortmate.domain.model.PresenceStatus
import com.example.sortmate.location.LocationAccess
import com.example.sortmate.location.hasFineLocation
import com.example.sortmate.ui.components.Avatar
import com.example.sortmate.ui.components.BentoCard
import com.example.sortmate.ui.components.EditorialPill
import com.example.sortmate.ui.components.InfoBanner
import com.example.sortmate.ui.components.PresencePill
import com.example.sortmate.ui.components.ScreenHeader
import com.example.sortmate.ui.components.SectionCard
import com.example.sortmate.ui.components.SectionTitle
import com.example.sortmate.ui.theme.BentoSpacing
import com.example.sortmate.ui.theme.LocalEditorialTokens
import com.example.sortmate.ui.theme.MonoMicroStyle
import com.example.sortmate.ui.theme.MonoTabularStyle
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun HouseholdScreen(viewModel: HouseholdViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val tokens = LocalEditorialTokens.current

    var showRename by remember { mutableStateOf(false) }
    var showQuietHours by remember { mutableStateOf(false) }
    var showLeave by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var pendingLocationTarget by rememberSaveable { mutableStateOf(GeofenceArea.HOME) }
    var pendingClear by remember { mutableStateOf<GeofenceArea?>(null) }

    val household = state.household
    val fineLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            hasFineLocation(context)
        viewModel.refreshLocationPermissions()
        if (granted) viewModel.useCurrentLocation(pendingLocationTarget)
    }
    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshLocationPermissions()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshLocationPermissions()
    }

    val requestBackgroundLocation: () -> Unit = {
        if (state.locationAccess.fine && Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        }
    }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.dismissMessage()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(BentoSpacing.GridGap),
        ) {
            item {
                ScreenHeader(
                    title = "Household",
                )
            }

            if (!state.cloudAvailable) {
                item {
                    Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                        InfoBanner(
                            text = "Only on this phone. Create or join a shared household to see updates from your roommates.",
                            icon = Icons.Rounded.WifiOff,
                        )
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                    if (household != null) {
                        HouseholdCodeCard(
                            household = household,
                            memberCount = state.activeMembers.size,
                            onCopy = {
                                val clipboard = context.getSystemService(ClipboardManager::class.java)
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText("SortMate join code", household.joinCode),
                                )
                                scope.launch { snackbarHostState.showSnackbar("Join code copied") }
                            },
                            onRename = { showRename = true },
                        )
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                    SectionCard {
                        SectionTitle(
                            title = "Roommates",
                            eyebrow = "${state.activeMembers.size} members",
                        )
                        Spacer(Modifier.height(12.dp))
                        state.activeMembers.forEachIndexed { index, member ->
                            MemberRow(
                                member = member,
                                isCurrent = member.id == state.currentMember?.id,
                            )
                            if (index != state.activeMembers.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    color = tokens.hairline,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                    LocationCard(
                        title = "Home location",
                        latitude = household?.homeLatitude,
                        longitude = household?.homeLongitude,
                        radiusMeters = household?.geofenceRadiusMeters ?: 100f,
                        emptyText = "When you're at home, save this spot as home for your household.",
                        statusText = "Let housemates see “At home” when you're near this spot.",
                        isLocating = state.isLocating,
                        locationAccess = state.locationAccess,
                        registered = GeofenceArea.HOME in state.activeGeofences,
                        onRequestBackgroundLocation = requestBackgroundLocation,
                        onUseCurrentLocation = {
                            if (hasFineLocation(context)) {
                                viewModel.useCurrentLocation(GeofenceArea.HOME)
                            } else {
                                pendingLocationTarget = GeofenceArea.HOME
                                fineLocationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            }
                        },
                        onRefreshGeofence = { viewModel.registerSavedGeofence(GeofenceArea.HOME) },
                        onRemoveGeofence = { viewModel.removeGeofence(GeofenceArea.HOME) },
                        onClearSavedBoundary = { pendingClear = GeofenceArea.HOME },
                        onRadiusChange = { viewModel.setGeofenceRadius(GeofenceArea.HOME, it) },
                    )

                    Spacer(Modifier.height(BentoSpacing.GridGap))

                    LocationCard(
                        title = "Campus location",
                        latitude = household?.campusLatitude,
                        longitude = household?.campusLongitude,
                        radiusMeters = household?.campusRadiusMeters ?: 100f,
                        emptyText = "When you're on campus, save a spot you visit often. Your household will use it as campus.",
                        statusText = "Let housemates see “On campus” when you're near this spot.",
                        isLocating = state.isLocating,
                        locationAccess = state.locationAccess,
                        registered = GeofenceArea.CAMPUS in state.activeGeofences,
                        onRequestBackgroundLocation = requestBackgroundLocation,
                        onUseCurrentLocation = {
                            if (hasFineLocation(context)) {
                                viewModel.useCurrentLocation(GeofenceArea.CAMPUS)
                            } else {
                                pendingLocationTarget = GeofenceArea.CAMPUS
                                fineLocationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            }
                        },
                        onRefreshGeofence = { viewModel.registerSavedGeofence(GeofenceArea.CAMPUS) },
                        onRemoveGeofence = { viewModel.removeGeofence(GeofenceArea.CAMPUS) },
                        onClearSavedBoundary = { pendingClear = GeofenceArea.CAMPUS },
                        onRadiusChange = { viewModel.setGeofenceRadius(GeofenceArea.CAMPUS, it) },
                    )
                    Spacer(Modifier.height(14.dp))
                    SectionCard {
                        SectionTitle(title = "Set my status")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PresenceStatus.entries.forEach { status ->
                                TextButton(onClick = { viewModel.simulateBoundary(status) }) { Text(status.label) }
                            }
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                    QuietHoursCard(
                        household = household,
                        onEdit = { showQuietHours = true },
                    )
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                    SectionCard {
                        SectionTitle(title = "Notifications", eyebrow = "Channels")
                        Spacer(Modifier.height(6.dp))
                        NotificationRow(
                            title = "Bill reminders",
                            subtitle = "Daily check at 8:00 AM",
                            checked = state.billReminders,
                            onCheckedChange = {
                                viewModel.setNotificationSetting(NotificationSetting.BILLS, it)
                            },
                        )
                        NotificationRow(
                            title = "Chore reminders",
                            subtitle = "Daily check at 6:00 PM",
                            checked = state.choreReminders,
                            onCheckedChange = {
                                viewModel.setNotificationSetting(NotificationSetting.CHORES, it)
                            },
                        )
                        NotificationRow(
                            title = "Quiet hours",
                            subtitle = "Tell me when study hours begin",
                            checked = state.quietHoursAlerts,
                            onCheckedChange = {
                                viewModel.setNotificationSetting(NotificationSetting.QUIET_HOURS, it)
                            },
                        )
                        NotificationRow(
                            title = "Household activity",
                            subtitle = "When someone arrives or leaves",
                            checked = state.activityAlerts,
                            onCheckedChange = {
                                viewModel.setNotificationSetting(NotificationSetting.ACTIVITY, it)
                            },
                        )
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                    SectionCard {
                        SectionTitle(title = "This phone")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Leaving removes you from the shared household. Resetting only clears this phone and keeps you signed in.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.inkMuted,
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showLeave = true },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.5f)),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = tokens.danger,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Leave household",
                                color = tokens.danger,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Bills and chores you already shared stay with your roommates. You'll need the household code to rejoin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkMuted,
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showReset = true },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.5f)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = tokens.danger,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Reset local data",
                                color = tokens.danger,
                            )
                        }
                    }
                }
            }

        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (showRename && household != null) {
        RenameHouseholdDialog(
            initialName = household.name,
            onDismiss = { showRename = false },
            onConfirm = {
                viewModel.updateHouseholdName(it)
                showRename = false
            },
        )
    }

    if (showQuietHours && household != null) {
        QuietHoursDialog(
            household = household,
            onDismiss = { showQuietHours = false },
            onConfirm = { start, end ->
                viewModel.setQuietHours(start, end)
                showQuietHours = false
            },
        )
    }

    if (showLeave) {
        AlertDialog(
            onDismissRequest = { showLeave = false },
            containerColor = tokens.card,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Leave this household?") },
            text = {
                Text(
                    "You'll be removed for every roommate and this phone will go back to setup. " +
                        "Bills and chores already shared stay with the household. " +
                        "You can rejoin later with the household code.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeave = false
                        viewModel.leaveHousehold()
                    },
                ) {
                    Text("Leave", color = tokens.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeave = false }) { Text("Cancel", color = tokens.inkMuted) }
            },
        )
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            containerColor = tokens.card,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Reset this phone?") },
            text = {
                Text("This removes household data on this phone and takes you back to setup. Anything that hasn't been shared yet will be lost.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReset = false
                        viewModel.resetLocalData()
                    },
                ) {
                    Text("Reset", color = tokens.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) { Text("Cancel", color = tokens.inkMuted) }
            },
        )
    }

    val clearTarget = pendingClear
    if (clearTarget != null) {
        val label = if (clearTarget == GeofenceArea.HOME) "home" else "campus"
        AlertDialog(
            onDismissRequest = { pendingClear = null },
            title = { Text("Remove the $label location for everyone?") },
            text = {
                Text(
                    "Your household will need to save a new $label location before anyone can use it for automatic status updates.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingClear = null
                        viewModel.clearSavedBoundary(clearTarget)
                    },
                ) {
                    Text("Remove location", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClear = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun HouseholdCodeCard(
    household: HouseholdEntity,
    memberCount: Int,
    onCopy: () -> Unit,
    onRename: () -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    BentoCard(darkHero = true, radius = BentoSpacing.HeroRadius) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "HOUSEHOLD",
                    style = MonoMicroStyle,
                    color = tokens.onHeroMuted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = household.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.onHero,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$memberCount roommate${if (memberCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.onHeroMuted,
                )
            }
            IconButton(onClick = onRename) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Rename household",
                    tint = tokens.onHero,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.heroTile)
                .clickable(onClick = onCopy)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "JOIN CODE",
                    style = MonoMicroStyle,
                    color = tokens.onHeroMuted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = household.joinCode,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 4.sp,
                    ),
                    color = tokens.onHero,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy join code",
                tint = tokens.onHeroMuted,
            )
        }
    }
}

@Composable
private fun MemberRow(member: MemberEntity, isCurrent: Boolean) {
    val tokens = LocalEditorialTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name = member.name, status = member.status, size = 42)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isCurrent) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = tokens.pillActiveBg,
                    ) {
                        Text(
                            text = "YOU",
                            style = MonoMicroStyle.copy(fontSize = 9.sp),
                            color = tokens.pillActiveFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = member.role,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkMuted,
            )
        }
        PresencePill(member.status)
    }
}

@Composable
private fun LocationCard(
    title: String,
    latitude: Double?,
    longitude: Double?,
    radiusMeters: Float,
    emptyText: String,
    statusText: String,
    isLocating: Boolean,
    locationAccess: LocationAccess,
    registered: Boolean,
    onRequestBackgroundLocation: () -> Unit,
    onUseCurrentLocation: () -> Unit,
    onRefreshGeofence: () -> Unit,
    onRemoveGeofence: () -> Unit,
    onClearSavedBoundary: () -> Unit,
    onRadiusChange: (Float) -> Unit,
) {
    val saved = latitude != null && longitude != null
    var editing by rememberSaveable(title) { mutableStateOf(false) }
    val tokens = LocalEditorialTokens.current
    SectionCard {
        SectionTitle(
            title = title,
            trailing = {
                Icon(
                    imageVector = if (latitude != null) {
                        Icons.Rounded.LocationOn
                    } else {
                        Icons.Rounded.LocationOff
                    },
                    contentDescription = null,
                    tint = tokens.ink,
                )
            },
        )
        Spacer(Modifier.height(6.dp))

        Text(
            text = if (saved) statusText else emptyText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (saved) {
            if (locationAccess.canGeofence) {
                NotificationRow(
                    title = "Automatic status on this phone",
                    subtitle = if (registered) "On · within ${presetLabel(radiusMeters)}" else "Off",
                    checked = registered,
                    onCheckedChange = { if (it) onRefreshGeofence() else onRemoveGeofence() },
                )
            } else {
                Spacer(Modifier.height(8.dp))
                Text("For automatic updates, allow precise location and choose “Allow all the time” in Location settings.")
                TextButton(onClick = onRequestBackgroundLocation) { Text("Set up location access") }
            }
            TextButton(onClick = { editing = !editing }) {
                Text(if (editing) "Done editing" else "Edit shared location")
            }
            if (editing) {
                Text("Count me as here within", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RADIUS_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = radiusMeters == preset,
                            onClick = { onRadiusChange(preset) },
                            label = { Text(presetLabel(preset)) },
                        )
                    }
                }
                Text("Changes to this place apply to all housemates.", style = MaterialTheme.typography.bodySmall)
            }
        }

        if (!saved || editing) {
            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onUseCurrentLocation,
                enabled = !isLocating,
                shape = RoundedCornerShape(12.dp),
            ) {
                if (isLocating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(when {
                    isLocating -> "Finding your location…"
                    saved -> "Use my current location instead"
                    else -> "Save my current location"
                })
            }

            if (!saved && !locationAccess.fine) {
                TextButton(onClick = onRequestBackgroundLocation) { Text("Location settings") }
            }
        }
        if (saved && editing) {
            TextButton(
                onClick = onClearSavedBoundary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Remove location for everyone",
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

    }
}

/** Circles a user can pick for home or campus detection. */
private val RADIUS_PRESETS = listOf(100f, 300f, 1_000f)

private fun presetLabel(radiusMeters: Float): String =
    if (radiusMeters >= 1_000f) "${(radiusMeters / 1_000f).toInt()} km"
    else "${radiusMeters.toInt()} m"

@Composable
private fun QuietHoursCard(
    household: HouseholdEntity?,
    onEdit: () -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    SectionCard {
        SectionTitle(
            title = "Quiet hours",
            eyebrow = "Schedule",
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = tokens.ink,
                    modifier = Modifier.size(19.dp),
                )
            },
        )
        Spacer(Modifier.height(8.dp))
        if (household == null) {
            Text(
                text = "Set a household first.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkMuted,
            )
        } else {
            Text(
                text = "${QuietHours.format(household.quietStartMinutes)} – " +
                    QuietHours.format(household.quietEndMinutes),
                style = MaterialTheme.typography.headlineSmall,
                color = tokens.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Lights out for noisy chores and calls. Crossing midnight is supported.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkMuted,
            )
            Spacer(Modifier.height(12.dp))
            EditorialPill(text = "Edit quiet hours", selected = false, onClick = onEdit)
        }
    }
}

@Composable
private fun NotificationRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkMuted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.pillActiveFg,
                checkedTrackColor = tokens.pillActiveBg,
                uncheckedThumbColor = tokens.inkMuted,
                uncheckedTrackColor = tokens.cardMuted,
                uncheckedBorderColor = tokens.hairline,
            ),
        )
    }
}

@Composable
private fun RenameHouseholdDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.card,
        shape = RoundedCornerShape(26.dp),
        title = { Text("Rename household", color = tokens.ink) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Household name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank(),
            ) { Text("Save", color = tokens.ink) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = tokens.inkMuted) }
        },
    )
}

@Composable
private fun QuietHoursDialog(
    household: HouseholdEntity,
    onDismiss: () -> Unit,
    onConfirm: (startMinutes: Int, endMinutes: Int) -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    var startText by remember { mutableStateOf(formatForInput(household.quietStartMinutes)) }
    var endText by remember { mutableStateOf(formatForInput(household.quietEndMinutes)) }
    val start = parseTime(startText)
    val end = parseTime(endText)
    val valid = start != null && end != null && start != end

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.card,
        shape = RoundedCornerShape(26.dp),
        title = { Text("Quiet hours", color = tokens.ink) },
        text = {
            Column {
                Text(
                    text = "Use 24-hour time, for example 22:00 and 06:00.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkMuted,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it.take(5) },
                        label = { Text("Starts") },
                        singleLine = true,
                        isError = parseTime(startText) == null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it.take(5) },
                        label = { Text("Ends") },
                        singleLine = true,
                        isError = parseTime(endText) == null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (!valid) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Enter two different times in HH:mm format.",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.danger,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (start != null && end != null && start != end) onConfirm(start, end)
                },
                enabled = valid,
            ) { Text("Save", color = tokens.ink) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = tokens.inkMuted) }
        },
    )
}

private fun formatForInput(minutes: Int): String =
    String.format(Locale.US, "%02d:%02d", (minutes / 60) % 24, minutes % 60)

private fun parseTime(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}
