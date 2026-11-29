package com.example.sortmate.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sortmate.domain.model.PresenceStatus
import com.example.sortmate.ui.components.Avatar
import com.example.sortmate.ui.components.BentoCard
import com.example.sortmate.ui.components.BillCard
import com.example.sortmate.ui.components.CapsuleBarDay
import com.example.sortmate.ui.components.ChoreCard
import com.example.sortmate.ui.components.EditorialPill
import com.example.sortmate.ui.components.EmptyState
import com.example.sortmate.ui.components.OverallVelocityCard
import com.example.sortmate.ui.components.PresencePill
import com.example.sortmate.ui.components.ScheduleTimelineCard
import com.example.sortmate.ui.components.SectionTitle
import com.example.sortmate.ui.components.TimelineEventItem
import com.example.sortmate.ui.components.TimelineScheduleDay
import com.example.sortmate.ui.components.VelocitySubTile
import com.example.sortmate.ui.components.WeeklySegmentedBarCard
import com.example.sortmate.ui.components.markFirstDraw
import com.example.sortmate.ui.theme.BentoSpacing
import com.example.sortmate.ui.theme.LocalEditorialTokens
import com.example.sortmate.ui.theme.MonoMicroStyle
import com.example.sortmate.util.formatDueDate
import com.example.sortmate.util.formatPesoShort
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenBills: () -> Unit,
    onOpenChores: () -> Unit,
    onScanBill: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalEditorialTokens.current

    if (state.loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.canvas),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = tokens.ink)
        }
        return
    }

    val firstName = state.displayName.substringBefore(' ').ifBlank { "roommate" }
    val today = remember { LocalDate.now() }
    val dateLabel = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))
    }
    val currentStatus = state.currentMember?.status ?: PresenceStatus.HOME
    val homeCount = state.members.count { it.status == PresenceStatus.HOME }

    val totalItems = (state.bills.size + state.chores.size).coerceAtLeast(1)
    val completedItems = state.bills.count { it.isSettled } + state.chores.count { it.isCompleted }
    val velocityProgress = completedItems.toFloat() / totalItems.toFloat()

    var selectedBarDay by remember { mutableIntStateOf((today.dayOfWeek.value - 1).coerceIn(0, 6)) }
    val weekDays = remember(today) {
        val start = today.minusDays(3)
        (0..6).map { offset ->
            val d = start.plusDays(offset.toLong())
            d to TimelineScheduleDay(
                weekdayShort = d.dayOfWeek.name.take(2).lowercase()
                    .replaceFirstChar { it.uppercase() },
                dayNumber = d.dayOfMonth.toString(),
            )
        }
    }
    var selectedScheduleDay by remember { mutableIntStateOf(3) }

    val capsuleDays = remember(state.bills, state.chores) {
        val labels = listOf("M", "T", "W", "T", "F", "S", "S")
        labels.mapIndexed { idx, label ->
            val isTodaySlot = idx == (today.dayOfWeek.value - 1)
            val baseChore = if (isTodaySlot) {
                (state.chores.count { it.isCompleted }.coerceAtLeast(1) * 0.16f).coerceIn(0.18f, 0.58f)
            } else {
                listOf(0.32f, 0.48f, 0.28f, 0.56f, 0.42f, 0.62f, 0.36f)[idx]
            }
            val baseBill = if (isTodaySlot) {
                (state.openBills.size * 0.09f).coerceIn(0.12f, 0.32f)
            } else {
                listOf(0.18f, 0.22f, 0.26f, 0.16f, 0.24f, 0.20f, 0.14f)[idx]
            }
            CapsuleBarDay(label, baseChore, baseBill)
        }
    }

    val scheduleEvents = remember(selectedScheduleDay, state.openBills, state.openChores, state.members) {
        val selectedDate = weekDays[selectedScheduleDay].first
        val billEvents = state.openBills
            .filter { bill ->
                val d = bill.dueAt?.let {
                    Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                }
                d == null || d == selectedDate || selectedScheduleDay == 3
            }
            .take(2)
            .mapIndexed { idx, bill ->
                TimelineEventItem(
                    id = bill.id,
                    categoryEyebrow = bill.merchant ?: "Shared Bill",
                    title = bill.title,
                    subtitle = "Your share ${formatPesoShort(state.currentMember?.let { bill.shareCents(it.id) } ?: 0L)}",
                    timeLabel = formatDueDate(bill.dueAt).removePrefix("Due "),
                    featured = idx == 0,
                )
            }
        val choreEvents = state.dueSoonChores
            .take(2)
            .map { chore ->
                val assignee = state.members.firstOrNull { it.id == chore.assignedMemberId }?.name
                    ?.substringBefore(' ') ?: "Anyone"
                TimelineEventItem(
                    id = chore.id,
                    categoryEyebrow = "Chore · $assignee",
                    title = chore.title,
                    subtitle = formatDueDate(chore.dueAt),
                    timeLabel = assignee,
                    featured = billEvents.isEmpty(),
                )
            }
        (billEvents + choreEvents).take(3)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(
            start = BentoSpacing.ScreenHorizontal,
            end = BentoSpacing.ScreenHorizontal,
            top = 12.dp,
            bottom = 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(BentoSpacing.GridGap),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = "01 // ${dateLabel.uppercase(Locale.US)}",
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Hello, $firstName",
                    style = MaterialTheme.typography.displaySmall,
                    color = tokens.ink,
                )
                Text(
                    text = state.household?.name ?: "Your household",
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.inkMuted,
                )
            }
        }

        // Presence Control Bento Card (preserves markFirstDraw evaluation hook)
        item {
            PresenceBentoCard(
                status = currentStatus,
                memberCount = state.members.size,
                homeCount = homeCount,
                onStatusChange = viewModel::setPresence,
            )
        }

        // Screenshot 1 Hero Widget: Overall Velocity Monolith (#111111 + Ring + 3 Sub-Tiles)
        item {
            OverallVelocityCard(
                eyebrow = "02 // Telemetry",
                title = "Household Velocity",
                badgeText = "Live",
                kpiValue = formatPesoShort(state.myShareCents),
                kpiUnit = "your share",
                kpiSubtitle = "${formatPesoShort(state.outstandingCents)} total open across ${state.openBills.size} bills",
                ringProgress = velocityProgress,
                ringValueText = "${(velocityProgress * 100).toInt()}%",
                ringSubLabel = "settled",
                subTiles = listOf(
                    VelocitySubTile(
                        microLabel = "Open",
                        value = state.openBills.size.toString(),
                        subtitle = "Bills",
                    ),
                    VelocitySubTile(
                        microLabel = "Queue",
                        value = state.openChores.size.toString(),
                        subtitle = "Chores",
                    ),
                    VelocitySubTile(
                        microLabel = "Present",
                        value = homeCount.toString().padStart(2, '0'),
                        subtitle = "At home",
                        inverted = true,
                    ),
                ),
            )
        }

        // Weekly Activity / Analytics Widget: Vertical segmented capsule bars + dashed daily goal line
        item {
            WeeklySegmentedBarCard(
                eyebrow = "03 // Weekly Pulse",
                title = "Household Activity",
                primaryLegend = "Chores",
                secondaryLegend = "Bills",
                days = capsuleDays,
                goalLineFraction = 0.65f,
                goalLabel = "Daily goal",
                selectedIndex = selectedBarDay,
                onSelectDay = { selectedBarDay = it },
            )
        }

        // Screenshot 1 & 2 Schedule / Calendar Widget: White date strip + pill selector + S-curve into #111111 sheet
        item {
            val monthName = today.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))
            val nextMonth = today.plusMonths(1).format(DateTimeFormatter.ofPattern("MMM", Locale.US))
            val weekNum = today.get(WeekFields.ISO.weekOfWeekBasedYear())
            ScheduleTimelineCard(
                monthLabel = monthName,
                nextMonthLabel = nextMonth,
                weekBadge = "WK $weekNum",
                days = weekDays.map { it.second },
                selectedDayIndex = selectedScheduleDay,
                onSelectDay = { selectedScheduleDay = it },
                timelineLabel = "Today's Rhythm",
                events = scheduleEvents,
                onEventClick = { event ->
                    if (state.openBills.any { it.id == event.id }) onOpenBills() else onOpenChores()
                },
            )
        }

        // Roommates Strip
        item {
            BentoCard {
                SectionTitle(
                    title = "Roommates",
                    eyebrow = "${state.members.size} active",
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    state.members.forEach { member ->
                        Column(
                            modifier = Modifier.width(64.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Avatar(name = member.name, status = member.status, size = 46)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = member.name.substringBefore(' '),
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = member.status.label.uppercase(),
                                style = MonoMicroStyle,
                                color = tokens.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }

        // Bills Due Soon
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(
                    title = "Bills due soon",
                    eyebrow = "Ledger",
                    trailing = {
                        EditorialPill(
                            text = "See all",
                            selected = false,
                            onClick = onOpenBills,
                        )
                    },
                )
                val upcoming = state.openBills.take(3)
                if (upcoming.isEmpty()) {
                    EmptyState(
                        title = "No open bills",
                        body = "Scan a grocery receipt and SortMate will split it for the house.",
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    )
                } else {
                    upcoming.forEach { bill ->
                        BillCard(
                            bill = bill,
                            paidByName = state.members
                                .firstOrNull { it.id == bill.paidByMemberId }?.name
                                ?: "Someone",
                            myShareCents = state.currentMember?.let { member ->
                                bill.shareCents(member.id)
                            },
                        )
                    }
                }
            }
        }

        // Chore Board (Magnetic Progress Ribbons)
        item {
            BentoCard {
                SectionTitle(
                    title = "Chore board",
                    eyebrow = "Due soon",
                    trailing = {
                        EditorialPill(
                            text = "See all",
                            selected = false,
                            onClick = onOpenChores,
                        )
                    },
                )
                Spacer(Modifier.height(12.dp))
                val chores = state.dueSoonChores
                if (chores.isEmpty()) {
                    EmptyState(
                        title = "No chores waiting",
                        body = "Assign a task so everyone knows what to do this week.",
                        icon = Icons.Rounded.Checklist,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        chores.forEachIndexed { idx, chore ->
                            ChoreCard(
                                chore = chore,
                                assigneeName = state.members
                                    .firstOrNull { it.id == chore.assignedMemberId }?.name
                                    ?: "Anyone",
                                index = idx,
                                onToggle = { viewModel.toggleChore(chore) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onScanBill,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, tokens.hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        tint = tokens.ink,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Scan a receipt now", color = tokens.ink)
                }
            }
        }
    }
}

@Composable
private fun PresenceBentoCard(
    status: PresenceStatus,
    memberCount: Int,
    homeCount: Int,
    onStatusChange: (PresenceStatus) -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    BentoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PRESENCE",
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = status.label,
                    modifier = Modifier.markFirstDraw("presence_draw status=$status"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.ink,
                )
                Text(
                    text = when (status) {
                        PresenceStatus.HOME -> "Inside your home geofence."
                        PresenceStatus.CAMPUS -> "Studying on campus."
                        PresenceStatus.AWAY -> "Outside the home boundary."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkMuted,
                )
            }
            PresencePill(status)
        }

        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PresenceStatus.entries.forEach { option ->
                EditorialPill(
                    text = option.label.removePrefix("At ").removePrefix("On "),
                    selected = status == option,
                    onClick = { onStatusChange(option) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Checklist,
                contentDescription = null,
                tint = tokens.ink,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "$homeCount of $memberCount roommates at home",
                style = MonoMicroStyle,
                color = tokens.inkMuted,
            )
        }
    }
}
