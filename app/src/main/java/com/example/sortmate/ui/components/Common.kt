package com.example.sortmate.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.sortmate.domain.model.PresenceStatus
import com.example.sortmate.ui.theme.BentoSpacing
import com.example.sortmate.ui.theme.LocalEditorialTokens
import com.example.sortmate.ui.theme.MonoMicroStyle
import com.example.sortmate.util.initials

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    eyebrow: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val tokens = LocalEditorialTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (onBack == null) 20.dp else 8.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = tokens.ink,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = tokens.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
    }
}

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    darkHero: Boolean = false,
    radius: Dp = BentoSpacing.CardRadius,
    contentPadding: PaddingValues = PaddingValues(BentoSpacing.CardPadding),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalEditorialTokens.current
    val bg = if (darkHero) tokens.hero else tokens.card
    val border = if (darkHero && tokens.isDark) {
        BorderStroke(1.dp, tokens.heroBorder)
    } else if (!darkHero && tokens.isDark) {
        BorderStroke(1.dp, tokens.hairline)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clip(RoundedCornerShape(radius)).clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(radius),
        color = bg,
        border = border,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(BentoSpacing.CardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    BentoCard(
        modifier = modifier,
        contentPadding = contentPadding,
        content = content,
    )
}

@Composable
fun SectionTitle(
    title: String,
    eyebrow: String? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val tokens = LocalEditorialTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MonoMicroStyle,
                    color = tokens.inkMuted,
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = tokens.ink,
            )
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun EditorialPill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = false,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val tokens = LocalEditorialTokens.current
    val bg = when {
        onDarkSurface && selected -> tokens.onHero
        onDarkSurface && !selected -> tokens.heroTile
        selected -> tokens.pillActiveBg
        else -> tokens.pillInactiveBg
    }
    val fg = when {
        onDarkSurface && selected -> tokens.hero
        onDarkSurface && !selected -> tokens.onHeroMuted
        selected -> tokens.pillActiveFg
        else -> tokens.pillInactiveFg
    }
    val border = if (onDarkSurface && !selected) BorderStroke(1.dp, tokens.heroBorder) else null

    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(CircleShape).clickable(onClick = onClick) else Modifier,
        ),
        shape = CircleShape,
        color = bg,
        border = border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Color = LocalEditorialTokens.current.ink,
) {
    val tokens = LocalEditorialTokens.current
    BentoCard(
        modifier = modifier,
        radius = 22.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(tokens.cardMuted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = tokens.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label.uppercase(),
            style = MonoMicroStyle,
            color = tokens.inkMuted,
            maxLines = 2,
        )
    }
}

@Composable
fun PresencePill(status: PresenceStatus) {
    val tokens = LocalEditorialTokens.current
    val active = status == PresenceStatus.HOME
    Surface(
        shape = CircleShape,
        color = if (active) tokens.pillActiveBg else tokens.cardMuted,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(
                        when (status) {
                            PresenceStatus.HOME -> tokens.pillActiveFg
                            PresenceStatus.CAMPUS -> tokens.ink
                            PresenceStatus.AWAY -> tokens.inkMuted
                        },
                        CircleShape,
                    ),
            )
            Text(
                text = status.label.uppercase(),
                style = MonoMicroStyle,
                color = if (active) tokens.pillActiveFg else tokens.ink,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun Avatar(
    name: String,
    status: PresenceStatus? = null,
    size: Int = 42,
) {
    val tokens = LocalEditorialTokens.current
    val isHome = status == PresenceStatus.HOME
    Box(modifier = Modifier.size(size.dp)) {
        Box(
            modifier = Modifier
                .size(size.dp)
                .background(
                    if (isHome) tokens.pillActiveBg else tokens.cardMuted,
                    CircleShape,
                )
                .border(1.dp, tokens.hairline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials(name),
                color = if (isHome) tokens.pillActiveFg else tokens.ink,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        if (status != null) {
            val dotColor = when (status) {
                PresenceStatus.HOME -> tokens.ink
                PresenceStatus.CAMPUS -> tokens.inkMuted
                PresenceStatus.AWAY -> tokens.hairline
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .background(tokens.card, CircleShape)
                    .padding(2.dp)
                    .background(dotColor, CircleShape),
            )
        }
    }
}

@Composable
fun SyncBadge(isSynced: Boolean) {
    val tokens = LocalEditorialTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = if (isSynced) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = if (isSynced) tokens.ink else tokens.inkMuted,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = if (isSynced) "SYNCED" else "LOCAL",
            style = MonoMicroStyle,
            color = if (isSynced) tokens.ink else tokens.inkMuted,
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    icon: ImageVector = Icons.Rounded.Inbox,
    action: (@Composable () -> Unit)? = null,
) {
    val tokens = LocalEditorialTokens.current
    BentoCard(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(tokens.cardMuted, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.ink,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = tokens.ink)
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkMuted,
                textAlign = TextAlign.Center,
            )
            if (action != null) {
                Spacer(Modifier.height(14.dp))
                action()
            }
        }
    }
}

@Composable
fun InfoBanner(
    text: String,
    icon: ImageVector? = null,
    tint: Color = LocalEditorialTokens.current.ink,
) {
    val tokens = LocalEditorialTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.card, RoundedCornerShape(20.dp))
            .border(1.dp, tokens.hairline, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.ink,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun LabelValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalEditorialTokens.current
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MonoMicroStyle,
            color = tokens.inkMuted,
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
    }
}
