package com.example.sortmate.ui.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sortmate.ui.components.BillCard
import com.example.sortmate.ui.components.EmptyState
import com.example.sortmate.ui.components.OverallVelocityCard
import com.example.sortmate.ui.components.ScreenHeader
import com.example.sortmate.ui.components.VelocitySubTile
import com.example.sortmate.ui.theme.BentoSpacing
import com.example.sortmate.ui.theme.LocalEditorialTokens
import com.example.sortmate.ui.theme.MonoMicroStyle
import com.example.sortmate.util.formatPeso
import com.example.sortmate.util.formatPesoShort

@Composable
fun BillsScreen(viewModel: BillsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val tokens = LocalEditorialTokens.current

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.dismissMessage()
    }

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

    val settled = state.bills.filter { it.isSettled }
    val totalCount = (state.outstandingBills.size + settled.size).coerceAtLeast(1)
    val settledFraction = settled.size.toFloat() / totalCount.toFloat()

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
                    title = "Bills",
                    eyebrow = "01 // Shared ledger",
                    subtitle = state.household?.name ?: "Track receipts and split totals",
                )
            }

            item {
                Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                    OverallVelocityCard(
                        eyebrow = "02 // Outstanding",
                        title = "Household Balance",
                        badgeText = "${state.outstandingBills.size} Open",
                        kpiValue = formatPeso(state.totalOutstandingCents),
                        kpiUnit = "total",
                        kpiSubtitle = "Your equal share across open bills is ${formatPeso(state.myShareCents)}",
                        ringProgress = settledFraction,
                        ringValueText = "${(settledFraction * 100).toInt()}%",
                        ringSubLabel = "settled",
                        subTiles = listOf(
                            VelocitySubTile(
                                microLabel = "Open",
                                value = state.outstandingBills.size.toString(),
                                subtitle = "Active bills",
                            ),
                            VelocitySubTile(
                                microLabel = "Your share",
                                value = formatPesoShort(state.myShareCents),
                                subtitle = "Owed",
                            ),
                            VelocitySubTile(
                                microLabel = "Cleared",
                                value = settled.size.toString(),
                                subtitle = "Settled",
                                inverted = true,
                            ),
                        ),
                    )
                }
            }

            if (state.outstandingBills.isEmpty() && settled.isEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal)) {
                        EmptyState(
                            title = "No bills yet",
                            body = "Tap Scan bill, photograph a receipt, and SortMate fills in the total automatically.",
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        )
                    }
                }
            } else {
                if (state.outstandingBills.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "OPEN · ${state.outstandingBills.size.toString().padStart(2, '0')}",
                                style = MonoMicroStyle,
                                color = tokens.inkMuted,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            state.outstandingBills.forEach { bill ->
                                val creatorName = state.members
                                    .firstOrNull { it.id == bill.creatorMemberId }
                                    ?.name
                                BillCard(
                                    bill = bill,
                                    paidByName = state.memberName(bill.paidByMemberId),
                                    myShareCents = state.currentMemberId?.let(bill::shareCents),
                                    onSettleToggle = if (bill.canBeSettledBy(state.currentMemberId)) {
                                        { viewModel.setSettled(bill, true) }
                                    } else {
                                        null
                                    },
                                    settleLockReason = if (bill.canBeSettledBy(state.currentMemberId)) {
                                        null
                                    } else {
                                        creatorName?.let { "Only $it can settle" }
                                            ?: "Only the bill's creator can settle"
                                    },
                                    loadReceipt = viewModel::openReceipt,
                                    onDelete = { viewModel.delete(bill) },
                                )
                            }
                        }
                    }
                }

                if (settled.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = BentoSpacing.ScreenHorizontal),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "SETTLED · ${settled.size.toString().padStart(2, '0')}",
                                style = MonoMicroStyle,
                                color = tokens.inkMuted,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            settled.forEach { bill ->
                                val creatorName = state.members
                                    .firstOrNull { it.id == bill.creatorMemberId }
                                    ?.name
                                BillCard(
                                    bill = bill,
                                    paidByName = state.memberName(bill.paidByMemberId),
                                    onSettleToggle = if (bill.canBeSettledBy(state.currentMemberId)) {
                                        { viewModel.setSettled(bill, false) }
                                    } else {
                                        null
                                    },
                                    settleLockReason = if (bill.canBeSettledBy(state.currentMemberId)) {
                                        null
                                    } else {
                                        creatorName?.let { "Only $it can reopen" }
                                            ?: "Only the bill's creator can reopen"
                                    },
                                    loadReceipt = viewModel::openReceipt,
                                    onDelete = { viewModel.delete(bill) },
                                )
                            }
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
}
