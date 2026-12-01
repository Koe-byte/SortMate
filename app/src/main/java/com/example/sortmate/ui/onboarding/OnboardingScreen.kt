package com.example.sortmate.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sortmate.ui.components.BentoCard
import com.example.sortmate.ui.theme.BentoSpacing
import com.example.sortmate.ui.theme.LocalEditorialTokens
import com.example.sortmate.ui.theme.MonoMicroStyle

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val tokens = LocalEditorialTokens.current

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.ink,
        unfocusedBorderColor = tokens.hairline,
        focusedLabelColor = tokens.ink,
        unfocusedLabelColor = tokens.inkMuted,
        cursorColor = tokens.ink,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(tokens.hero, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warehouse,
                    contentDescription = null,
                    tint = tokens.onHero,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "00 // ONBOARDING",
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                )
                Text(
                    text = "SortMate",
                    style = MaterialTheme.typography.displaySmall,
                    color = tokens.ink,
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        BentoCard(darkHero = true, radius = BentoSpacing.HeroRadius) {
            Text(
                text = "HOUSEHOLD OPERATING SYSTEM",
                style = MonoMicroStyle,
                color = tokens.onHeroMuted,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "One household,\none shared rhythm.",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.onHero,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Split receipts, trade chores, and keep quiet hours in sync with the people you live with.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.onHeroMuted,
            )
        }

        Spacer(Modifier.height(14.dp))

        BentoCard(radius = BentoSpacing.HeroRadius) {
            ModeSwitcher(
                selected = state.mode,
                onSelect = viewModel::setMode,
            )

            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = state.displayName,
                onValueChange = viewModel::setDisplayName,
                label = { Text("Your name") },
                placeholder = { Text("e.g. Nash") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )

            Spacer(Modifier.height(12.dp))

            if (state.mode == OnboardingMode.CREATE) {
                OutlinedTextField(
                    value = state.householdName,
                    onValueChange = viewModel::setHouseholdName,
                    label = { Text("Household name") },
                    placeholder = { Text("e.g. Alangilan Room 4B") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            viewModel.createHousehold()
                        },
                    ),
                )
            } else {
                OutlinedTextField(
                    value = state.joinCode,
                    onValueChange = viewModel::setJoinCode,
                    label = { Text("6-character join code") },
                    placeholder = { Text("SORTME") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            viewModel.joinHousehold()
                        },
                    ),
                )
            }

            val error = state.error
            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.danger.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = tokens.danger,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.danger,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = {
                    focusManager.clearFocus()
                    if (state.mode == OnboardingMode.CREATE) {
                        viewModel.createHousehold()
                    } else {
                        viewModel.joinHousehold()
                    }
                },
                enabled = !state.loading,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.pillActiveBg,
                    contentColor = tokens.pillActiveFg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                if (state.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = tokens.pillActiveFg,
                    )
                } else {
                    Text(
                        text = if (state.mode == OnboardingMode.CREATE) {
                            "Create household"
                        } else {
                            "Join household"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            TextButton(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.loadDemo()
                },
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Explore the demo household", color = tokens.ink)
            }

            Text(
                text = if (state.mode == OnboardingMode.CREATE) {
                    "Create a household for your roommates, or explore the local demo."
                } else {
                    "Ask a housemate for the code shown on their Household tab."
                },
                style = MaterialTheme.typography.labelMedium,
                color = tokens.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FeatureChip("Receipt OCR", Modifier.weight(1f))
            FeatureChip("Geofenced presence", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FeatureChip("Bill splitting", Modifier.weight(1f))
            FeatureChip("Chore rotation", Modifier.weight(1f))
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = "CS312 · MOBILE COMPUTING · GROUP 4",
            style = MonoMicroStyle,
            color = tokens.inkMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ModeSwitcher(
    selected: OnboardingMode,
    onSelect: (OnboardingMode) -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.cardMuted, CircleShape)
            .padding(4.dp),
    ) {
        ModeTab(
            label = "Create",
            icon = Icons.Rounded.Groups,
            selected = selected == OnboardingMode.CREATE,
            onClick = { onSelect(OnboardingMode.CREATE) },
            modifier = Modifier.weight(1f),
        )
        ModeTab(
            label = "Join",
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            selected = selected == OnboardingMode.JOIN,
            onClick = { onSelect(OnboardingMode.JOIN) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ModeTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalEditorialTokens.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) tokens.pillActiveBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) tokens.pillActiveFg else tokens.inkMuted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) tokens.pillActiveFg else tokens.inkMuted,
        )
    }
}

@Composable
private fun FeatureChip(text: String, modifier: Modifier = Modifier) {
    val tokens = LocalEditorialTokens.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = tokens.card,
        border = BorderStroke(1.dp, tokens.hairline),
    ) {
        Text(
            text = text.uppercase(),
            style = MonoMicroStyle,
            fontWeight = FontWeight.Medium,
            color = tokens.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}
