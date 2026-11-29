package com.example.sortmate.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sortmate.ui.theme.BentoSpacing
import com.example.sortmate.ui.theme.LocalEditorialTokens
import com.example.sortmate.ui.theme.MonoMicroStyle
import com.example.sortmate.ui.theme.MonoTabularStyle

/**
 * Organic fluid S-curve top silhouette used where a crisp white top strip
 * transitions into a solid #111111 dark timeline sheet.
 */
class OrganicSCurveTopShape(
    private val curveDepthDp: Dp = 20.dp,
    private val cornerRadiusDp: Dp = 26.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val curveDepth = with(density) { curveDepthDp.toPx() }.coerceAtMost(size.height * 0.22f)
        val radius = with(density) { cornerRadiusDp.toPx() }.coerceAtMost(size.width * 0.16f)
        val w = size.width
        val h = size.height

        val path = Path().apply {
            moveTo(0f, curveDepth + radius)
            quadraticTo(0f, curveDepth, radius, curveDepth)
            cubicTo(
                w * 0.42f, curveDepth,
                w * 0.58f, 0f,
                w - radius, 0f,
            )
            quadraticTo(w, 0f, w, radius)
            lineTo(w, h - radius)
            quadraticTo(w, h, w - radius, h)
            lineTo(radius, h)
            quadraticTo(0f, h, 0f, h - radius)
            close()
        }
        return Outline.Generic(path)
    }
}

data class VelocitySubTile(
    val microLabel: String,
    val value: String,
    val subtitle: String,
    val inverted: Boolean = false,
)

/**
 * Screenshot 1 Hero Widget ("02 // TELEMETRY · Overall Velocity"):
 * #111111 monolith card with oversized KPI counter, monochrome circular ring,
 * horizontal hairline, and 3 bento sub-tiles (with optional inverted pure-white 3rd tile).
 */
@Composable
fun OverallVelocityCard(
    eyebrow: String,
    title: String,
    badgeText: String,
    kpiValue: String,
    kpiUnit: String,
    kpiSubtitle: String,
    ringProgress: Float,
    ringValueText: String,
    ringSubLabel: String,
    subTiles: List<VelocitySubTile>,
    modifier: Modifier = Modifier,
    kpiModifier: Modifier = Modifier,
    footer: (@Composable () -> Unit)? = null,
) {
    val tokens = LocalEditorialTokens.current
    BentoCard(
        modifier = modifier,
        darkHero = true,
        radius = BentoSpacing.HeroRadius,
        contentPadding = PaddingValuesLike(22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MonoMicroStyle,
                    color = tokens.onHeroMuted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.onHero,
                )
            }
            Surface(
                shape = CircleShape,
                color = tokens.heroTile,
                border = BorderStroke(1.dp, tokens.heroBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = null,
                        tint = tokens.onHeroMuted,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = badgeText.uppercase(),
                        style = MonoMicroStyle,
                        color = tokens.onHero,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = kpiValue,
                        style = MaterialTheme.typography.displayLarge,
                        color = tokens.onHero,
                        modifier = kpiModifier,
                    )
                    Text(
                        text = kpiUnit.uppercase(),
                        style = MonoMicroStyle,
                        color = tokens.onHeroMuted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = kpiSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.onHeroMuted,
                    maxLines = 2,
                )
            }

            Spacer(Modifier.width(12.dp))

            MonochromeRing(
                progress = ringProgress,
                centerValue = ringValueText,
                centerLabel = ringSubLabel.uppercase(),
                sizeDp = 88.dp,
            )
        }

        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = tokens.heroBorder)
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            subTiles.take(3).forEach { tile ->
                val tileBg = if (tile.inverted) tokens.onHero else tokens.heroTile
                val tileFg = if (tile.inverted) tokens.hero else tokens.onHero
                val tileMuted = if (tile.inverted) Color(0xFF71717A) else tokens.onHeroMuted
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(BentoSpacing.SubTileRadius),
                    color = tileBg,
                    border = if (tile.inverted) null else BorderStroke(1.dp, tokens.heroBorder),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
                        Text(
                            text = tile.microLabel.uppercase(),
                            style = MonoMicroStyle,
                            color = tileMuted,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = tile.value,
                            style = MaterialTheme.typography.headlineSmall,
                            color = tileFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tile.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = tileMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (footer != null) {
            Spacer(Modifier.height(14.dp))
            footer()
        }
    }
}

@Composable
fun MonochromeRing(
    progress: Float,
    centerValue: String,
    centerLabel: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 88.dp,
    onDark: Boolean = true,
) {
    val tokens = LocalEditorialTokens.current
    val trackColor = if (onDark) tokens.heroBorder else tokens.hairline
    val activeColor = if (onDark) tokens.onHero else tokens.ink
    val textColor = if (onDark) tokens.onHero else tokens.ink
    val subColor = if (onDark) tokens.onHeroMuted else tokens.inkMuted

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 7.dp.toPx()
            val inset = stroke / 2f
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor,
            )
            Text(
                text = centerLabel,
                style = MonoMicroStyle.copy(fontSize = 9.sp),
                color = subColor,
            )
        }
    }
}

data class CapsuleBarDay(
    val dayLabel: String,
    val primaryFraction: Float,
    val secondaryFraction: Float,
)

/**
 * Weekly Activity / Analytics Widget:
 * Vertical segmented capsule bars with a dashed daily goal reference line and
 * monochrome stacked fills (solid ink vs neutral gray).
 */
@Composable
fun WeeklySegmentedBarCard(
    eyebrow: String,
    title: String,
    primaryLegend: String,
    secondaryLegend: String,
    days: List<CapsuleBarDay>,
    goalLineFraction: Float,
    goalLabel: String,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalEditorialTokens.current
    val primaryColor = tokens.ink
    val secondaryColor = if (tokens.isDark) Color(0xFF52525B) else Color(0xFFD4D4D8)
    val trackColor = tokens.cardMuted
    val goalColor = tokens.inkMuted

    BentoCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column {
                Text(eyebrow.uppercase(), style = MonoMicroStyle, color = tokens.inkMuted)
                Spacer(Modifier.height(2.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = tokens.ink)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BarLegendDot(primaryLegend, primaryColor, tokens.inkMuted)
                BarLegendDot(secondaryLegend, secondaryColor, tokens.inkMuted)
            }
        }

        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val barCount = days.size.coerceAtLeast(1)
                val slotWidth = size.width / barCount
                val barWidth = (slotWidth * 0.42f).coerceIn(14.dp.toPx(), 24.dp.toPx())
                val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
                val gapPx = 3.dp.toPx()

                // Draw background capsules and stacked monochrome fills
                days.forEachIndexed { idx, day ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = corner,
                    )

                    val pFrac = day.primaryFraction.coerceIn(0f, 1f)
                    val sFrac = day.secondaryFraction.coerceIn(0f, (1f - pFrac).coerceAtLeast(0f))
                    val primaryH = size.height * pFrac
                    val secondaryH = size.height * sFrac

                    if (primaryH > 2f) {
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(left, size.height - primaryH),
                            size = Size(barWidth, primaryH),
                            cornerRadius = corner,
                        )
                    }
                    if (secondaryH > 2f) {
                        val bottom = (size.height - primaryH - gapPx).coerceAtLeast(0f)
                        val drawH = secondaryH.coerceAtMost(bottom)
                        if (drawH > 2f) {
                            drawRoundRect(
                                color = secondaryColor,
                                topLeft = Offset(left, bottom - drawH),
                                size = Size(barWidth, drawH),
                                cornerRadius = corner,
                            )
                        }
                    }
                }

                // Horizontal dashed daily goal reference line
                val goalY = size.height * (1f - goalLineFraction.coerceIn(0.1f, 0.9f))
                drawLine(
                    color = goalColor.copy(alpha = 0.7f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )
            }

            Surface(
                shape = CircleShape,
                color = tokens.card,
                border = BorderStroke(1.dp, tokens.hairline),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp),
            ) {
                Text(
                    text = goalLabel.uppercase(),
                    style = MonoMicroStyle.copy(fontSize = 10.sp),
                    color = tokens.inkMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            days.forEachIndexed { idx, day ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (selected) tokens.pillActiveBg else Color.Transparent)
                        .clickable { onSelectDay(idx) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = day.dayLabel,
                        style = MonoTabularStyle.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) tokens.pillActiveFg else tokens.inkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun BarLegendDot(label: String, color: Color, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MonoMicroStyle, color = textColor)
    }
}

data class TimelineScheduleDay(
    val weekdayShort: String,
    val dayNumber: String,
)

data class TimelineEventItem(
    val id: String,
    val categoryEyebrow: String,
    val title: String,
    val subtitle: String,
    val timeLabel: String,
    val featured: Boolean = false,
)

/**
 * Screenshot 1 & 2 Schedule / Calendar Widget:
 * Two-tone card split with crisp white top date strip, vertical pill-shaped active
 * date selector (9999px), and an organic fluid S-curve transition into #111111 timeline sheet.
 */
@Composable
fun ScheduleTimelineCard(
    monthLabel: String,
    nextMonthLabel: String,
    weekBadge: String,
    days: List<TimelineScheduleDay>,
    selectedDayIndex: Int,
    onSelectDay: (Int) -> Unit,
    timelineLabel: String,
    events: List<TimelineEventItem>,
    modifier: Modifier = Modifier,
    onEventClick: ((TimelineEventItem) -> Unit)? = null,
) {
    val tokens = LocalEditorialTokens.current
    val topCardColor = tokens.card
    val sheetBg = tokens.hero

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BentoSpacing.HeroRadius),
        color = topCardColor,
        border = if (tokens.isDark) BorderStroke(1.dp, tokens.hairline) else null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.ink,
                        )
                        Text(
                            text = nextMonthLabel,
                            style = MaterialTheme.typography.headlineSmall,
                            color = tokens.inkMuted.copy(alpha = 0.55f),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = tokens.cardMuted,
                    ) {
                        Text(
                            text = weekBadge.uppercase(),
                            style = MonoMicroStyle,
                            color = tokens.inkMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    days.forEachIndexed { idx, day ->
                        val selected = idx == selectedDayIndex
                        Column(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) tokens.pillActiveBg else Color.Transparent)
                                .clickable { onSelectDay(idx) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = day.weekdayShort,
                                style = MonoMicroStyle,
                                color = if (selected) tokens.pillActiveFg.copy(alpha = 0.78f) else tokens.inkMuted,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = day.dayNumber,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) tokens.pillActiveFg else tokens.ink,
                            )
                        }
                    }
                }
            }

            // Organic S-Curve transition into #111111 dark timeline sheet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(OrganicSCurveTopShape(curveDepthDp = 18.dp, cornerRadiusDp = 26.dp))
                    .background(sheetBg)
                    .padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 22.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = timelineLabel.uppercase(),
                        style = MonoMicroStyle,
                        color = tokens.onHeroMuted,
                    )
                    Text(
                        text = "${events.size} ITEM${if (events.size == 1) "" else "S"}",
                        style = MonoMicroStyle,
                        color = tokens.onHeroMuted,
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (events.isEmpty()) {
                    Text(
                        text = "All clear for this day.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.onHeroMuted,
                    )
                } else {
                    events.forEachIndexed { index, event ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (onEventClick != null) Modifier.clickable { onEventClick(event) }
                                    else Modifier,
                                ),
                            verticalAlignment = Alignment.Top,
                        ) {
                            // Vertical timeline rail + node
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(18.dp),
                            ) {
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(if (event.featured) 9.dp else 7.dp)
                                        .clip(CircleShape)
                                        .background(if (event.featured) tokens.onHero else tokens.onHeroMuted),
                                )
                                if (index != events.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.5.dp)
                                            .height(if (event.featured) 78.dp else 44.dp)
                                            .background(tokens.heroBorder),
                                    )
                                }
                            }

                            Spacer(Modifier.width(10.dp))

                            if (event.featured) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = if (index != events.lastIndex) 12.dp else 0.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = tokens.onHero,
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = event.categoryEyebrow.uppercase(),
                                                style = MonoMicroStyle,
                                                color = Color(0xFF71717A),
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFFF4F4F2),
                                            ) {
                                                Text(
                                                    text = event.timeLabel,
                                                    style = MonoTabularStyle.copy(fontSize = 11.sp),
                                                    color = tokens.hero,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = event.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.hero,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = event.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFF71717A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = if (index != events.lastIndex) 12.dp else 0.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = event.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.onHero,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = event.timeLabel,
                                            style = MonoTabularStyle.copy(fontSize = 11.sp),
                                            color = tokens.onHeroMuted,
                                        )
                                    }
                                    Text(
                                        text = event.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.onHeroMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screenshot 2 & 3 Goals / Checklist Widget:
 * Full-width Magnetic Progress Ribbon indexed 01..04 that sweeps horizontally across
 * the card to indicate completion percentage. Solid black pill when completed.
 */
@Composable
fun MagneticProgressRibbon(
    index: Int,
    title: String,
    subtitle: String,
    completed: Boolean,
    progressFraction: Float,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    val tokens = LocalEditorialTokens.current
    val pct = if (completed) 1f else progressFraction.coerceIn(0.15f, 0.92f)
    val bg by animateColorAsState(
        if (completed) tokens.pillActiveBg else tokens.canvas,
        label = "ribbonBg",
    )
    val fg by animateColorAsState(
        if (completed) tokens.pillActiveFg else tokens.ink,
        label = "ribbonFg",
    )
    val subFg = if (completed) tokens.pillActiveFg.copy(alpha = 0.72f) else tokens.inkMuted
    val indexStr = (index + 1).toString().padStart(2, '0')

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(
                width = 1.dp,
                color = if (completed) Color.Transparent else tokens.hairline,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onToggle),
    ) {
        if (!completed) {
            Box(
                modifier = Modifier
                    .matchParentSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pct)
                        .fillMaxHeight()
                        .background(tokens.ribbonFill),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = if (completed) tokens.pillActiveFg.copy(alpha = 0.16f) else tokens.card,
            ) {
                Text(
                    text = indexStr,
                    style = MonoTabularStyle.copy(fontSize = 11.sp),
                    color = if (completed) tokens.pillActiveFg else tokens.inkMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (completed) TextDecoration.LineThrough else null,
                    ),
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = subFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))

            Text(
                text = if (completed) "DONE" else "${(pct * 100).toInt()}%",
                style = MonoMicroStyle,
                color = if (completed) tokens.pillActiveFg else tokens.inkMuted,
            )

            Spacer(Modifier.width(8.dp))

            // Mini status ring / checkmark circle
            Box(
                modifier = Modifier.size(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (completed) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .border(1.8.dp, tokens.pillActiveFg, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = tokens.pillActiveFg,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                } else {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val stroke = 2.2.dp.toPx()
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
                            sweepAngle = 360f * pct,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                }
            }

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete $title",
                        tint = subFg,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

/**
 * Screenshot 3 Streak / Momentum Widget ("04 // STREAK · Kinetic Streak"):
 * #111111 monolith card with oversized geometric counter (04 Days) paired with a
 * Connected Kinetic Node Chain (01–07) linked by a horizontal progress beam + optional toggle.
 */
@Composable
fun KineticStreakCard(
    eyebrow: String,
    title: String,
    statusBadge: String,
    streakDays: Int,
    subtitle: String,
    completedNodes: List<Boolean>,
    modifier: Modifier = Modifier,
    onToggleNode: ((Int) -> Unit)? = null,
    shieldLabel: String? = null,
    shieldChecked: Boolean = false,
    onShieldToggle: ((Boolean) -> Unit)? = null,
) {
    val tokens = LocalEditorialTokens.current
    val paddedDays = streakDays.coerceAtLeast(0).toString().padStart(2, '0')
    val nodeCount = 7

    BentoCard(
        modifier = modifier,
        darkHero = true,
        radius = BentoSpacing.HeroRadius,
        contentPadding = PaddingValuesLike(22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column {
                Text(eyebrow.uppercase(), style = MonoMicroStyle, color = tokens.onHeroMuted)
                Spacer(Modifier.height(2.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, color = tokens.onHero)
            }
            Surface(
                shape = CircleShape,
                color = tokens.heroTile,
                border = BorderStroke(1.dp, tokens.heroBorder),
            ) {
                Text(
                    text = statusBadge.uppercase(),
                    style = MonoMicroStyle,
                    color = tokens.onHero,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = paddedDays,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                color = tokens.onHero,
            )
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    text = if (streakDays == 1) "Day" else "Days",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.onHero,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.onHeroMuted,
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // Connected Kinetic Node Chain (01-07) inside dark sub-container
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = tokens.heroTile,
            border = BorderStroke(1.dp, tokens.heroBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    // Horizontal connecting beam behind nodes
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .padding(horizontal = 16.dp),
                    ) {
                        val y = size.height / 2f
                        val lastCompleted = (0 until nodeCount).lastOrNull {
                            completedNodes.getOrElse(it) { false }
                        } ?: -1
                        drawLine(
                            color = tokens.heroBorder,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                        )
                        if (lastCompleted > 0) {
                            val activeEnd = size.width * (lastCompleted.toFloat() / (nodeCount - 1).toFloat())
                            drawLine(
                                color = tokens.onHero,
                                start = Offset(0f, y),
                                end = Offset(activeEnd, y),
                                strokeWidth = 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (idx in 0 until nodeCount) {
                            val done = completedNodes.getOrElse(idx) { false }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (done) tokens.onHero else tokens.hero)
                                    .then(
                                        if (!done) Modifier.border(1.dp, tokens.heroBorder, CircleShape)
                                        else Modifier,
                                    )
                                    .then(
                                        if (onToggleNode != null) Modifier.clickable { onToggleNode(idx) }
                                        else Modifier,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (done) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = tokens.hero,
                                        modifier = Modifier.size(14.dp),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(tokens.onHeroMuted.copy(alpha = 0.6f)),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    for (idx in 0 until nodeCount) {
                        val done = completedNodes.getOrElse(idx) { false }
                        Text(
                            text = (idx + 1).toString().padStart(2, '0'),
                            style = MonoTabularStyle.copy(fontSize = 10.sp),
                            color = if (done) tokens.onHero else tokens.onHeroMuted,
                            modifier = Modifier.width(28.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        }

        if (shieldLabel != null && onShieldToggle != null) {
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = tokens.heroBorder)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (shieldChecked) tokens.onHero else tokens.onHeroMuted),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = shieldLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.onHero,
                    )
                }
                Switch(
                    checked = shieldChecked,
                    onCheckedChange = onShieldToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = tokens.hero,
                        checkedTrackColor = tokens.onHero,
                        uncheckedThumbColor = tokens.onHeroMuted,
                        uncheckedTrackColor = tokens.heroTile,
                        uncheckedBorderColor = tokens.heroBorder,
                    ),
                )
            }
        }
    }
}

private fun PaddingValuesLike(all: Dp) = androidx.compose.foundation.layout.PaddingValues(all)
