package com.example.sortmate.ui.chores

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sortmate.data.local.entity.MemberEntity
import com.example.sortmate.ui.components.BentoCard
import com.example.sortmate.ui.components.ChoreCard
import com.example.sortmate.ui.components.EditorialPill
import com.example.sortmate.ui.components.EmptyState
import com.example.sortmate.ui.components.KineticStreakCard
import com.example.sortmate.ui.components.ScreenHeader
import com.example.sortmate.ui.theme.BentoSpacing
import com.example.sortmate.ui.theme.LocalEditorialTokens
import com.example.sortmate.ui.theme.MonoMicroStyle
import com.example.sortmate.ui.theme.MonoTabularStyle
import java.time.LocalDate
import com.example.sortmate.util.asLocalDate
import com.example.sortmate.util.daysFromNow

@Composable
fun ChoresScreen(viewModel: ChoresViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalEditorialTokens.current
    val focusManager = LocalFocusManager.current

    var showAddDialog by remember { mutableStateOf(false) }
    var quickTitle by remember { mutableStateOf("") }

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

    val totalChores = (state.openChores.size + state.doneChores.size).coerceAtLeast(1)
    val completionPct = ((state.doneChores.size.toFloat() / totalChores.toFloat()) * 100).toInt()
    val today = LocalDate.now()
    val completionDays = state.doneChores.mapNotNull { it.completedAt?.asLocalDate() }.toSet()
    val activeNodes = List(7) { index -> today.minusDays(6L - index) in completionDays }
    val streakEnd = if (today in completionDays) today else today.minusDays(1)
    val streakDays = generateSequence(streakEnd) { it.minusDays(1) }.takeWhile { it in completionDays }.count()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(BentoSpacing.GridGap),
    ) {
        item {
            ScreenHeader(
                title = "Chores",
                eyebrow = "03 // Shared rhythm",
                subtitle = "${state.openChores.size} open · ${state.doneChores.size} done",
                actions = {
                    Surface(
                        shape = CircleShape,
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.hairline),
                    ) {
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(
                                Icons.Rounded.AddTask,
                                contentDescription = "Add chore",
                                tint = tokens.ink,
                            )
                        }
                    }
                },
            )
        }

        // Screenshot 3: Goals / Checklist Bento Card with Magnetic Progress Ribbons + quick-add bar
        item {
            Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                BentoCard(radius = BentoSpacing.HeroRadius) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("03 // CHAPTERS", style = MonoMicroStyle, color = tokens.inkMuted)
                            Spacer(Modifier.height(2.dp))
                            Text("House Chores", style = MaterialTheme.typography.headlineSmall, color = tokens.ink)
                        }
                        Surface(
                            shape = CircleShape,
                            color = tokens.canvas,
                            border = BorderStroke(1.dp, tokens.hairline),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Canvas(modifier = Modifier.size(16.dp)) {
                                    val stroke = 2.5.dp.toPx()
                                    val inset = stroke / 2f
                                    drawArc(
                                        color = tokens.hairline,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - stroke, size.height - stroke),
                                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                                    )
                                    drawArc(
                                        color = tokens.ink,
                                        startAngle = -90f,
                                        sweepAngle = 360f * (completionPct / 100f),
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - stroke, size.height - stroke),
                                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                                    )
                                }
                                Text(
                                    text = "$completionPct%",
                                    style = MonoTabularStyle,
                                    color = tokens.ink,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    val orderedChores = state.doneChores + state.openChores
                    if (orderedChores.isEmpty()) {
                        EmptyState(
                            title = "No chores yet",
                            body = "Add the trash, the dishes, or the weekly sweep. Everyone sees the same board.",
                            icon = Icons.Rounded.Checklist,
                            action = {
                                EditorialPill(
                                    text = "Add the first chore",
                                    selected = true,
                                    onClick = { showAddDialog = true },
                                )
                            },
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            orderedChores.forEachIndexed { index, chore ->
                                ChoreCard(
                                    chore = chore,
                                    assigneeName = state.memberName(chore.assignedMemberId),
                                    index = index,
                                    onToggle = { viewModel.toggle(chore) },
                                    onDelete = { viewModel.delete(chore) },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = tokens.hairline)
                    Spacer(Modifier.height(12.dp))

                    // Inline quick-add bar matching Screenshot 3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = quickTitle,
                            onValueChange = { quickTitle = it },
                            placeholder = {
                                Text(
                                    "Add chore objective...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.inkMuted,
                                )
                            },
                            singleLine = true,
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tokens.ink,
                                unfocusedBorderColor = tokens.hairline,
                                focusedContainerColor = tokens.canvas,
                                unfocusedContainerColor = tokens.canvas,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (quickTitle.isNotBlank()) {
                                        viewModel.addChore(quickTitle.trim(), state.currentMemberId, daysFromNow(1))
                                        quickTitle = ""
                                        focusManager.clearFocus()
                                    }
                                },
                            ),
                            modifier = Modifier.weight(1f),
                        )

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (quickTitle.isNotBlank()) tokens.pillActiveBg else tokens.cardMuted,
                                )
                                .clickable {
                                    if (quickTitle.isNotBlank()) {
                                        viewModel.addChore(quickTitle.trim(), state.currentMemberId, daysFromNow(1))
                                        quickTitle = ""
                                        focusManager.clearFocus()
                                    } else {
                                        showAddDialog = true
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Add chore",
                                tint = if (quickTitle.isNotBlank()) tokens.pillActiveFg else tokens.inkMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Screenshot 3: #111111 Kinetic Streak Monolith Card with Connected Kinetic Node Chain (01-07)
        item {
            Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                KineticStreakCard(
                    eyebrow = "04 // Streak",
                    title = "Household streak",
                    statusBadge = if (activeNodes.last()) "Done today" else "Today",
                    streakDays = streakDays,
                    subtitle = "Consecutive days with a completed chore",
                    completedNodes = activeNodes,
                )
            }
        }
    }

    if (showAddDialog) {
        AddChoreDialog(
            members = state.members.filter { it.leftAt == null },
            onDismiss = { showAddDialog = false },
            onAdd = { title, assignee, dueAt ->
                viewModel.addChore(title, assignee, dueAt)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddChoreDialog(
    members: List<MemberEntity>,
    onDismiss: () -> Unit,
    onAdd: (title: String, assigneeId: String?, dueAt: Long?) -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    var title by remember { mutableStateOf("") }
    var assigneeId by remember { mutableStateOf<String?>(null) }
    var dueChoice by remember { mutableIntStateOf(1) }

    val dueOptions = listOf(
        "Today" to daysFromNow(0),
        "Tomorrow" to daysFromNow(1),
        "In 3 days" to daysFromNow(3),
        "No date" to null,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.card,
        shape = RoundedCornerShape(26.dp),
        title = { Text("New chore", color = tokens.ink) },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What needs doing?") },
                    placeholder = { Text("e.g. Clean the kitchen") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "ASSIGN TO",
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EditorialPill(
                        text = "Anyone",
                        selected = assigneeId == null,
                        onClick = { assigneeId = null },
                    )
                    members.forEach { member ->
                        EditorialPill(
                            text = member.name.substringBefore(' '),
                            selected = assigneeId == member.id,
                            onClick = { assigneeId = member.id },
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "DUE",
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    dueOptions.forEachIndexed { index, option ->
                        EditorialPill(
                            text = option.first,
                            selected = dueChoice == index,
                            onClick = { dueChoice = index },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(title.trim(), assigneeId, dueOptions[dueChoice].second) },
                enabled = title.isNotBlank(),
            ) {
                Text("Add chore", color = tokens.ink)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = tokens.inkMuted) }
        },
    )
}
