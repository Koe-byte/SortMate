package com.example.sortmate.ui.household

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sortmate.data.local.entity.HouseholdEntity
import com.example.sortmate.data.local.entity.MemberEntity
import com.example.sortmate.domain.QuietHours
import com.example.sortmate.domain.model.PresenceStatus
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
    var showReset by remember { mutableStateOf(false) }
    var pendingLocationTarget by remember { mutableStateOf(LocationTarget.HOME) }

    val household = state.household
    val fineLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            hasFineLocation(context)
        if (granted) viewModel.useCurrentLocation(pendingLocationTarget)
    }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        viewModel.dismissMessage()
        snackbarHostState.showSnackbar(text)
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
                    eyebrow = "05 // Home base",
                    subtitle = "Roommates, quiet hours, and home + campus geofences",
                )
            }

            if (!state.cloudAvailable) {
                item {
                    Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                        InfoBanner(
                            text = "Local demo mode. Create or join a Supabase household to sync with roommates.",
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
                            memberCount = state.members.size,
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
                            eyebrow = "${state.members.size} members",
                        )
                        Spacer(Modifier.height(12.dp))
                        state.members.forEachIndexed { index, member ->
                            MemberRow(
                                member = member,
                                isCurrent = member.id == state.currentMember?.id,
                            )
                            if (index != state.members.lastIndex) {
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
                        title = "Home geofence",
                        latitude = household?.homeLatitude,
                        longitude = household?.homeLongitude,
                        radiusMeters = household?.geofenceRadiusMeters ?: 100f,
                        emptyText = "No home boundary yet. Stand at home, then save your current location. " +
                            "Background location permission is required for automatic updates.",
                        statusText = "Entering marks you At home; leaving marks you Away unless you are on campus.",
                        isLocating = state.isLocating,
                        onUseCurrentLocation = {
                            if (hasFineLocation(context)) {
                                viewModel.useCurrentLocation(LocationTarget.HOME)
                            } else {
                                pendingLocationTarget = LocationTarget.HOME
                                fineLocationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            }
                        },
                        onRefreshGeofence = { viewModel.registerSavedGeofence(LocationTarget.HOME) },
                        onRemoveGeofence = { viewModel.removeGeofence(LocationTarget.HOME) },
                        onOpenSettings = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null),
                                ),
                            )
                        },
                        onSimulateHome = { viewModel.simulateBoundary(PresenceStatus.HOME) },
                        onSimulateCampus = { viewModel.simulateBoundary(PresenceStatus.CAMPUS) },
                        onSimulateAway = { viewModel.simulateBoundary(PresenceStatus.AWAY) },
                        showDemo = true,
                    )

                    Spacer(Modifier.height(BentoSpacing.GridGap))

                    LocationCard(
                        title = "Campus geofence",
                        latitude = household?.campusLatitude,
                        longitude = household?.campusLongitude,
                        radiusMeters = household?.campusRadiusMeters ?: 100f,
                        emptyText = "No campus boundary yet. Stand at your usual campus spot, then save it here. " +
                            "Entering marks you On campus; leaving marks you Away unless you are home.",
                        statusText = "Campus and home boundaries work together, so crossing one does not hide the other.",
                        isLocating = state.isLocating,
                        onUseCurrentLocation = {
                            if (hasFineLocation(context)) {
                                viewModel.useCurrentLocation(LocationTarget.CAMPUS)
                            } else {
                                pendingLocationTarget = LocationTarget.CAMPUS
                                fineLocationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            }
                        },
                        onRefreshGeofence = { viewModel.registerSavedGeofence(LocationTarget.CAMPUS) },
                        onRemoveGeofence = { viewModel.removeGeofence(LocationTarget.CAMPUS) },
                        onOpenSettings = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null),
                                ),
                            )
                        },
                        onSimulateHome = {},
                        onSimulateCampus = {},
                        onSimulateAway = {},
                        showDemo = false,
                    )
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
                            subtitle = "Geofence and presence changes",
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
                        SectionTitle(title = "Danger zone", eyebrow = "Local state")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Resetting removes the local household, bills, chores, and session. Supabase data is untouched.",
                            style = MaterialTheme.typography.bodyMedium,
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

            item {
                Text(
                    text = "SORTMATE · CS312 MOBILE COMPUTING · GROUP 4",
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    textAlign = TextAlign.Center,
                )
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

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            containerColor = tokens.card,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Reset everything?", color = tokens.ink) },
            text = {
                Text(
                    "This clears the local household and returns to onboarding. Cloud data stays in Supabase.",
                    color = tokens.inkMuted,
                )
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
                    text = "$memberCount roommate${if (memberCount == 1) "" else "s"} · " +
                        "${household.geofenceRadiusMeters.toInt()} m home · " +
                        "${household.campusRadiusMeters.toInt()} m campus",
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
    onUseCurrentLocation: () -> Unit,
    onRefreshGeofence: () -> Unit,
    onRemoveGeofence: () -> Unit,
    onOpenSettings: () -> Unit,
    onSimulateHome: () -> Unit,
    onSimulateCampus: () -> Unit,
    onSimulateAway: () -> Unit,
    showDemo: Boolean,
) {
    val tokens = LocalEditorialTokens.current
    SectionCard {
        SectionTitle(
            title = title,
            eyebrow = "Geofence",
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

        if (latitude != null && longitude != null) {
            Text(
                text = String.format(Locale.US, "%.5f, %.5f", latitude, longitude),
                style = MonoTabularStyle,
                color = tokens.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Radius ${radiusMeters.toInt()} m. $statusText",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkMuted,
            )
        } else {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkMuted,
            )
        }

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = onUseCurrentLocation,
            enabled = !isLocating,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.pillActiveBg,
                contentColor = tokens.pillActiveFg,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isLocating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = tokens.pillActiveFg,
                )
                Spacer(Modifier.width(8.dp))
                Text("Finding you…")
            } else {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(if (latitude == null) "Save current location" else "Update location")
            }
        }

        if (latitude != null) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRefreshGeofence,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, tokens.hairline),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Refresh", color = tokens.ink, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRemoveGeofence,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, tokens.hairline),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Remove", color = tokens.ink, maxLines = 1)
                }
            }
        }

        TextButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Open location permissions", color = tokens.ink)
        }
        Text(
            text = "Choose \"Allow all the time\" in Settings so the geofence can update presence while SortMate is closed.",
            style = MaterialTheme.typography.labelMedium,
            color = tokens.inkMuted,
        )

        if (showDemo) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = tokens.hairline)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = tokens.ink,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("DEMO THE PIPELINE", style = MonoMicroStyle, color = tokens.inkMuted)
                    Text(
                        "Simulate a boundary crossing without walking outside.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.ink,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorialPill(text = "Home", selected = false, onClick = onSimulateHome, modifier = Modifier.weight(1f))
                EditorialPill(text = "Campus", selected = false, onClick = onSimulateCampus, modifier = Modifier.weight(1f))
                EditorialPill(text = "Away", selected = false, onClick = onSimulateAway, modifier = Modifier.weight(1f))
            }
        }
    }
}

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
