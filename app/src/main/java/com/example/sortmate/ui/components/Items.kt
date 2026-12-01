package com.example.sortmate.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sortmate.data.local.entity.BillEntity
import com.example.sortmate.data.local.entity.ChoreEntity
import com.example.sortmate.ui.bills.ReceiptViewer
import com.example.sortmate.ui.theme.LocalEditorialTokens
import com.example.sortmate.ui.theme.MonoMicroStyle
import com.example.sortmate.ui.theme.MonoTabularStyle
import com.example.sortmate.util.formatDueDate
import com.example.sortmate.util.formatPeso
import com.example.sortmate.util.formatPesoShort

@Composable
fun BillCard(
    bill: BillEntity,
    paidByName: String,
    modifier: Modifier = Modifier,
    myShareCents: Long? = null,
    onSettleToggle: (() -> Unit)? = null,
    settleLockReason: String? = null,
    onDelete: (() -> Unit)? = null,
    loadReceipt: suspend (BillEntity) -> Bitmap?,
) {
    val tokens = LocalEditorialTokens.current
    val overdue = !bill.isSettled && bill.dueAt != null && bill.dueAt < System.currentTimeMillis()
    val dueColor = if (overdue) tokens.danger else tokens.inkMuted

    BentoCard(
        modifier = modifier.markFirstDraw(
            "bill_draw id=${bill.id} version_ms=${bill.updatedAt} synced=${bill.isSynced}",
        ),
        radius = 22.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        if (bill.isSettled) tokens.cardMuted else tokens.pillActiveBg,
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = if (bill.isSettled) tokens.inkMuted else tokens.pillActiveFg,
                    modifier = Modifier.size(19.dp),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(paidByName.substringBefore(' '))
                        append(" paid · split ")
                        append(bill.splitAmongMemberIds.size.coerceAtLeast(1))
                        append(if (bill.splitAmongMemberIds.size == 1) " way" else " ways")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatPeso(bill.totalCents),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (bill.isSettled) tokens.inkMuted else tokens.ink,
                    textDecoration = if (bill.isSettled) TextDecoration.LineThrough else null,
                )
                Text(
                    text = when {
                        bill.isSettled -> "SETTLED"
                        myShareCents != null -> "YOU ${formatPesoShort(myShareCents)}"
                        else -> "${bill.splitAmongMemberIds.size.coerceAtLeast(1)}-WAY SPLIT"
                    },
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = tokens.hairline)
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = dueColor)) {
                        append(formatDueDate(bill.dueAt).uppercase())
                    }
                    if (!bill.isSynced) {
                        withStyle(SpanStyle(color = tokens.inkMuted)) {
                            append(" · Saved on this phone")
                        }
                    }
                },
                style = MonoTabularStyle.copy(fontSize = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            if (onSettleToggle != null) {
                Spacer(Modifier.width(8.dp))
                EditorialPill(
                    text = if (bill.isSettled) "Reopen" else "Settle",
                    selected = !bill.isSettled,
                    onClick = onSettleToggle,
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${bill.title}",
                        tint = tokens.inkMuted,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        if (onSettleToggle == null && settleLockReason != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = settleLockReason,
                style = MonoMicroStyle.copy(fontSize = 10.sp),
                color = tokens.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (bill.receiptUri != null || bill.receiptObjectPath != null) {
            var showReceipt by rememberSaveable(bill.id) { mutableStateOf(false) }
            TextButton(onClick = { showReceipt = true }) { Text("View receipt") }
            if (bill.receiptUploadPending) {
                Text("Receipt pending upload", style = MaterialTheme.typography.labelMedium)
            }
            if (showReceipt) ReceiptViewer(bill.title, { loadReceipt(bill) }, { showReceipt = false })
        }
    }
}

@Composable
fun ChoreCard(
    chore: ChoreEntity,
    assigneeName: String,
    modifier: Modifier = Modifier,
    index: Int = 0,
    onToggle: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    MagneticProgressRibbon(
        index = index,
        title = chore.title,
        subtitle = "${assigneeName.substringBefore(' ')} · ${formatDueDate(chore.dueAt)}",
        completed = chore.isCompleted,
        onToggle = { onToggle?.invoke() },
        onDelete = onDelete,
        modifier = modifier,
    )
}

@Composable
fun MemberChip(
    name: String,
    role: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalEditorialTokens.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = tokens.card,
        border = androidx.compose.foundation.BorderStroke(1.dp, tokens.hairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(name = name, size = 34)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = role,
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
