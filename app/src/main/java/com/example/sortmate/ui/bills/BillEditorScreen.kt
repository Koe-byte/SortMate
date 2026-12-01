package com.example.sortmate.ui.bills

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.produceState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sortmate.ui.components.BentoCard
import com.example.sortmate.ui.components.EditorialPill
import com.example.sortmate.ui.components.InfoBanner
import com.example.sortmate.ui.components.ScreenHeader
import com.example.sortmate.ui.components.SectionCard
import com.example.sortmate.ui.components.SectionTitle
import com.example.sortmate.ui.theme.BentoSpacing
import com.example.sortmate.ui.theme.LocalEditorialTokens
import com.example.sortmate.ui.theme.MonoMicroStyle
import com.example.sortmate.ui.theme.MonoTabularStyle
import com.example.sortmate.util.formatPeso
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BillEditorScreen(
    viewModel: BillEditorViewModel,
    state: BillEditorUiState,
    onBack: () -> Unit,
) {
    var showScanner by remember { mutableStateOf(false) }
    val tokens = LocalEditorialTokens.current

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.ink,
        unfocusedBorderColor = tokens.hairline,
        focusedLabelColor = tokens.ink,
        unfocusedLabelColor = tokens.inkMuted,
        cursorColor = tokens.ink,
    )

    LaunchedEffect(state.saved) {
        if (state.saved) {
            delay(750)
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .verticalScroll(rememberScrollState())
            .imePadding(),
    ) {
        ScreenHeader(
            title = if (state.saved) "Bill saved" else "New bill",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = BentoSpacing.ScreenHorizontal, end = BentoSpacing.ScreenHorizontal, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(BentoSpacing.GridGap),
        ) {
            if (state.error != null) {
                InfoBanner(
                    text = state.error.orEmpty(),
                    icon = Icons.Rounded.ErrorOutline,
                    tint = tokens.danger,
                )
            }

            ReceiptScanCard(
                state = state,
                onScan = { showScanner = true },
                onRemove = viewModel::removePhoto,
            )

            SectionCard {
                SectionTitle(title = "Bill details")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.title,
                    onValueChange = viewModel::setTitle,
                    label = { Text("Title") },
                    placeholder = { Text("e.g. Weekly groceries") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.merchant,
                    onValueChange = viewModel::setMerchant,
                    label = { Text("Merchant (optional)") },
                    placeholder = { Text("e.g. Puregold") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.totalText,
                    onValueChange = viewModel::setTotal,
                    label = { Text("Total amount") },
                    placeholder = { Text("0.00") },
                    prefix = { Text("₱") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.ocrResult?.totalCents != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Check the amount against your receipt.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            SectionCard {
                SectionTitle(title = "Paid by")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.members.forEach { member ->
                        EditorialPill(
                            text = member.name.substringBefore(' '),
                            selected = state.paidByMemberId == member.id,
                            onClick = { viewModel.setPaidBy(member.id) },
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                SectionTitle(title = "Due")
                Spacer(Modifier.height(10.dp))
                var dueChoice by remember { mutableIntStateOf(2) }
                val dueOptions = listOf(
                    0L to "Today",
                    3L to "3 days",
                    7L to "1 week",
                    14L to "2 weeks",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    dueOptions.forEachIndexed { index, option ->
                        EditorialPill(
                            text = option.second,
                            selected = dueChoice == index,
                            onClick = {
                                dueChoice = index
                                viewModel.setDueInDays(option.first)
                            },
                        )
                    }
                }
            }

            BentoCard(darkHero = true, radius = BentoSpacing.HeroRadius) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("SPLIT PREVIEW", style = MonoMicroStyle, color = tokens.onHeroMuted)
                    Text("EQUAL", style = MonoMicroStyle, color = tokens.onHero)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.totalCents?.let(::formatPeso) ?: "₱0.00",
                    style = MaterialTheme.typography.displaySmall,
                    color = tokens.onHero,
                )
                Text(
                    text = if (state.splitCount > 1) {
                        "Divided across ${state.splitCount} roommates · " +
                            "${formatPeso(state.perPersonCents)} each"
                    } else {
                        "Add a roommate to split this bill."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.onHeroMuted,
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = tokens.heroBorder)
                Spacer(Modifier.height(10.dp))
                state.members.forEach { member ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.onHero,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatPeso(state.totalCents?.div(state.splitCount) ?: 0L),
                            style = MonoTabularStyle,
                            color = tokens.onHero,
                        )
                    }
                }
            }

            Button(
                onClick = viewModel::save,
                enabled = !state.isSaving && !state.isProcessing && !state.saved && state.household != null,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.pillActiveBg,
                    contentColor = tokens.pillActiveFg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                when {
                    state.saved -> {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Saved")
                    }
                    state.isSaving -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = tokens.pillActiveFg,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Saving…")
                    }
                    else -> {
                        Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save and split")
                    }
                }
            }

        }
    }

    if (showScanner) {
        ReceiptScannerDialog(
            onImageCaptured = { uri ->
                showScanner = false
                viewModel.processImage(uri)
            },
            onDismiss = { showScanner = false },
        )
    }
}

@Composable
private fun ReceiptScanCard(
    state: BillEditorUiState,
    onScan: () -> Unit,
    onRemove: () -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, state.receiptPath) {
        value = withContext(Dispatchers.IO) {
            state.receiptPath?.let { BitmapFactory.decodeFile(it, BitmapFactory.Options().apply { inSampleSize = 4 }) }
        }
    }

    SectionCard {
        SectionTitle(
            title = "Receipt",

            trailing = {
                Text(
                    text = when {
                        state.isProcessing -> "READING"
                        state.receiptPath != null -> "ATTACHED"
                        else -> "OPTIONAL"
                    },
                    style = MonoMicroStyle,
                    color = tokens.ink,
                )
            },
        )

        val preview = bitmap
        if (preview != null) {
            Spacer(Modifier.height(10.dp))
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = "Captured receipt",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )
        } else {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.canvas),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = tokens.ink,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "NO RECEIPT ATTACHED",
                        style = MonoMicroStyle,
                        color = tokens.inkMuted,
                    )
                }
            }
        }

        if (state.isProcessing) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = tokens.ink,
                trackColor = tokens.hairline,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Reading the receipt…",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkMuted,
            )
        }

        if (state.receiptPath != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (state.sharedHousehold) "Your housemates can view this photo once the bill is saved and synced."
                    else "This photo will stay with the bill on this phone.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onScan,
            enabled = !state.isProcessing && !state.isSaving && !state.saved,
            shape = CircleShape,
            border = BorderStroke(1.dp, tokens.hairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = tokens.ink,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(if (state.receiptPath == null) "Scan receipt" else "Retake photo")
        }
        if (state.receiptPath != null) {
            TextButton(onClick = onRemove, enabled = !state.isProcessing && !state.isSaving && !state.saved) {
                Text("Remove photo")
            }
        }
    }
}
