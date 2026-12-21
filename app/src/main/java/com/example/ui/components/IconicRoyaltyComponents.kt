package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.PaymentRail
import com.example.data.RoyaltyEntry
import com.example.data.RoyaltyWorkType
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun workTypeAccentColor(workType: RoyaltyWorkType): Color {
    val ops = GhostLineTheme.opsColors
    return when (workType) {
        RoyaltyWorkType.MUSIC -> MaterialTheme.colorScheme.primary
        RoyaltyWorkType.VIDEO -> ops.pending
        RoyaltyWorkType.VISUAL_ART -> MaterialTheme.colorScheme.tertiary
        RoyaltyWorkType.PODCAST -> ops.completed
        RoyaltyWorkType.BEAT_SAMPLE -> ops.inProgress
        RoyaltyWorkType.WRITING -> MaterialTheme.colorScheme.secondary
    }
}

/**
 * Layered artistic emblem representing the creative medium of a royalty work.
 * Uses subtle Canvas geometric motifs (vinyl grooves, film frame dots, waveform bars,
 * palette arc, broadcast arcs, or manuscript lines) tinted with the app's semantic palette.
 */
@Composable
fun ArtisticWorkEmblem(
    workType: RoyaltyWorkType,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    accentOverride: Color? = null,
) {
    val accent = accentOverride ?: workTypeAccentColor(workType)
    val base = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = base,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier.size(size),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.24f),
                            accent.copy(alpha = 0.06f),
                        )
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f
                val strokeColor = accent.copy(alpha = 0.30f)

                when (workType) {
                    RoyaltyWorkType.MUSIC -> {
                        // Concentric vinyl grooves
                        drawCircle(strokeColor, radius = w * 0.42f, style = Stroke(width = 1.4f))
                        drawCircle(strokeColor.copy(alpha = 0.20f), radius = w * 0.33f, style = Stroke(width = 1.1f))
                    }
                    RoyaltyWorkType.VIDEO -> {
                        // Subtle film sprocket corners
                        val dotR = w * 0.036f
                        val padX = w * 0.14f
                        listOf(0.22f, 0.50f, 0.78f).forEach { yFrac ->
                            drawCircle(strokeColor, radius = dotR, center = Offset(padX, h * yFrac))
                            drawCircle(strokeColor, radius = dotR, center = Offset(w - padX, h * yFrac))
                        }
                    }
                    RoyaltyWorkType.VISUAL_ART -> {
                        // Artistic swept arc
                        drawArc(
                            color = strokeColor,
                            startAngle = -35f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(w * 0.12f, h * 0.12f),
                            size = Size(w * 0.76f, h * 0.76f),
                            style = Stroke(width = 2.4f, cap = StrokeCap.Round),
                        )
                    }
                    RoyaltyWorkType.PODCAST -> {
                        // Broadcast signal arcs
                        drawArc(
                            color = strokeColor,
                            startAngle = -55f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(w * 0.10f, h * 0.10f),
                            size = Size(w * 0.80f, h * 0.80f),
                            style = Stroke(width = 1.8f, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = strokeColor,
                            startAngle = 125f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(w * 0.10f, h * 0.10f),
                            size = Size(w * 0.80f, h * 0.80f),
                            style = Stroke(width = 1.8f, cap = StrokeCap.Round),
                        )
                    }
                    RoyaltyWorkType.BEAT_SAMPLE -> {
                        // Subtle bottom equalizer ticks
                        val heights = listOf(0.16f, 0.28f, 0.18f, 0.30f, 0.14f)
                        val barW = w * 0.06f
                        val gap = (w - heights.size * barW) / (heights.size + 1)
                        heights.forEachIndexed { idx, hf ->
                            val x = gap + idx * (barW + gap)
                            val bh = h * hf
                            drawRoundRect(
                                color = strokeColor,
                                topLeft = Offset(x, h - bh - h * 0.08f),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(4f, 4f),
                            )
                        }
                    }
                    RoyaltyWorkType.WRITING -> {
                        // Ruled manuscript lines
                        listOf(0.22f, 0.78f).forEach { yFrac ->
                            drawLine(
                                color = strokeColor,
                                start = Offset(w * 0.16f, h * yFrac),
                                end = Offset(w * 0.84f, h * yFrac),
                                strokeWidth = 1.6f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                // Soft inner glow dot off-center
                drawCircle(
                    color = accent.copy(alpha = 0.09f),
                    radius = w * 0.26f,
                    center = Offset(cx, cy),
                )
            }
            Icon(
                imageVector = workType.icon(),
                contentDescription = workType.label,
                tint = accent,
                modifier = Modifier.size(size * 0.48f),
            )
        }
    }
}

/**
 * Computes how many of the 6 core artistic royalty tracking elements are complete.
 */
data class ArtisticReadiness(
    val hasArtist: Boolean,
    val hasIsrc: Boolean,
    val hasSplit: Boolean,
    val hasPlays: Boolean,
    val hasLink: Boolean,
    val hasPayout: Boolean,
) {
    val filledCount: Int
        get() = listOf(hasArtist, hasIsrc, hasSplit, hasPlays, hasLink, hasPayout).count { it }
    val totalCount: Int = 6
    val fraction: Float get() = filledCount.toFloat() / totalCount.toFloat()
}

fun RoyaltyEntry.artisticReadiness(): ArtisticReadiness = ArtisticReadiness(
    hasArtist = artistName.isNotBlank(),
    hasIsrc = isrcCode.isNotBlank(),
    hasSplit = royaltySplitPct in 1..100,
    hasPlays = streamsCount > 0L,
    hasLink = distributionUrl.isNotBlank(),
    hasPayout = payoutProvider.isNotBlank(),
)

/**
 * Compact circular ring showing royalty tracking completeness (e.g., 4/6 ready).
 */
@Composable
fun IconicReadinessRing(
    filled: Int,
    total: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val sweep = (filled.toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) * 360f
    Box(modifier = modifier.size(42.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = stroke,
            )
        }
        Text(
            text = "$filled/$total",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
        )
    }
}

/**
 * Compact iconic tile for a single piece of artistic royalty metadata (Artist, ISRC, Split, Plays, Link, Payout).
 */
@Composable
fun IconicArtMetaTile(
    icon: ImageVector,
    label: String,
    value: String,
    present: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val ops = GhostLineTheme.opsColors
    val tint = if (present) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val bg = if (present) accent.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceContainerLow
    val border = if (present) accent.copy(alpha = 0.30f) else ops.cardBorder.copy(alpha = 0.65f)

    val clickMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    } else {
        Modifier
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier.then(clickMod),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(15.dp),
            )
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (present) 0.85f else 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (present) FontWeight.SemiBold else FontWeight.Normal,
                        fontFamily = if (present) JetBrainsMonoFontFamily else MaterialTheme.typography.labelMedium.fontFamily,
                    ),
                    color = if (present) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Iconic horizontal summary strip showing how complete the user's catalog is
 * across every artistic element required for royalty tracking.
 */
@Composable
fun IconicCatalogKitStrip(
    entries: List<RoyaltyEntry>,
    modifier: Modifier = Modifier,
) {
    val total = entries.size
    val items = listOf(
        Triple(RoyaltyWorkType.MUSIC.icon(), "Media", entries.map { it.parsedWorkType }.distinct().size.toString()),
        Triple(com.example.data.MediaKind.AUDIO.icon(), "Uploads", "${entries.count { it.mediaAttachments.isNotEmpty() }}/$total"),
        Triple(RoyaltyFieldIcons.Artist, "Artist", "${entries.count { it.artistName.isNotBlank() }}/$total"),
        Triple(RoyaltyFieldIcons.Isrc, "ISRC / ID", "${entries.count { it.isrcCode.isNotBlank() }}/$total"),
        Triple(RoyaltyFieldIcons.Split, "Split %", "${entries.count { it.royaltySplitPct in 1..100 }}/$total"),
        Triple(RoyaltyFieldIcons.Plays, "Plays", "${entries.count { it.streamsCount > 0L }}/$total"),
        Triple(RoyaltyFieldIcons.Link, "Proof Link", "${entries.count { it.distributionUrl.isNotBlank() }}/$total"),
        Triple(RoyaltyFieldIcons.Payout, "Payout", "${entries.count { it.payoutProvider.isNotBlank() }}/$total"),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (icon, label, countText) ->
            val accent = if (countText == "$total/$total" && total > 0) {
                GhostLineTheme.opsColors.completed
            } else {
                MaterialTheme.colorScheme.primary
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = accent,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Iconic grid explaining all artistic content tracked for royalties (shown in Empty State).
 */
@Composable
fun IconicTrackingBlueprintGrid(
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf(
            Triple(RoyaltyWorkType.MUSIC.icon(), "Music & Beats", MaterialTheme.colorScheme.primary),
            Triple(RoyaltyWorkType.VIDEO.icon(), "Video & Reels", GhostLineTheme.opsColors.pending),
            Triple(RoyaltyWorkType.VISUAL_ART.icon(), "Art & Writing", MaterialTheme.colorScheme.tertiary),
        ),
        listOf(
            Triple(RoyaltyFieldIcons.Isrc, "ISRC / ID", MaterialTheme.colorScheme.primary),
            Triple(RoyaltyFieldIcons.Split, "Rights Split", GhostLineTheme.opsColors.inProgress),
            Triple(RoyaltyFieldIcons.Link, "Proof Link", GhostLineTheme.opsColors.completed),
        ),
        listOf(
            Triple(Icons.Rounded.Public, "64+ Sources", MaterialTheme.colorScheme.primary),
            Triple(RoyaltyFieldIcons.Plays, "Plays & Views", GhostLineTheme.opsColors.pending),
            Triple(RoyaltyFieldIcons.Payout, "Bank / MoMo", GhostLineTheme.opsColors.completed),
        ),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { (icon, label, accent) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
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

/**
 * Interactive iconic selector strip for choosing the artistic medium (Music, Video, Art, Podcast, Beat, Writing).
 */
@Composable
fun IconicWorkTypePicker(
    selected: RoyaltyWorkType,
    onSelect: (RoyaltyWorkType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RoyaltyWorkType.entries.forEach { type ->
            val isSelected = type == selected
            val accent = workTypeAccentColor(type)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) accent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) accent else GhostLineTheme.opsColors.cardBorder,
                ),
                onClick = { onSelect(type) },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Column(
                    modifier = Modifier
                        .width(72.dp)
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    ArtisticWorkEmblem(
                        workType = type,
                        size = 38.dp,
                        accentOverride = if (isSelected) accent else accent.copy(alpha = 0.72f),
                    )
                    Text(
                        text = type.shortLabel(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Live iconic checklist inside the Royalty Editor showing which artistic tracking details are filled.
 */
@Composable
fun IconicEditorChecklistBar(
    hasTitle: Boolean,
    hasSource: Boolean,
    hasArtist: Boolean,
    hasIsrc: Boolean,
    hasLink: Boolean,
    hasPayout: Boolean,
    modifier: Modifier = Modifier,
) {
    val ops = GhostLineTheme.opsColors
    val checks = listOf(
        Triple(Icons.Rounded.Title, "Title", hasTitle),
        Triple(Icons.Rounded.Public, "Source", hasSource),
        Triple(Icons.Rounded.RecordVoiceOver, "Artist", hasArtist),
        Triple(Icons.Rounded.QrCode2, "ISRC", hasIsrc),
        Triple(Icons.Rounded.Link, "Link", hasLink),
        Triple(Icons.Rounded.AccountBalanceWallet, "Payout", hasPayout),
    )
    val done = checks.count { it.third }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, ops.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconicSectionLabel(
                    icon = Icons.Rounded.GraphicEq,
                    text = "ARTISTIC TRACKING CHECKLIST",
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "$done/6 READY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (done == 6) ops.completed else MaterialTheme.colorScheme.primary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                checks.forEach { (icon, label, ok) ->
                    val color = if (ok) ops.completed else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (ok) ops.completed.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = color,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            if (ok) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ops.completed,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = color,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact iconic row rendered inside the Royalty card for the 6 essential artistic fields.
 */
@Composable
fun RoyaltyArtisticMetaGrid(
    entry: RoyaltyEntry,
    onOpenLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val readiness = entry.artisticReadiness()
    val ops = GhostLineTheme.opsColors

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconicArtMetaTile(
                icon = RoyaltyFieldIcons.Artist,
                label = "Artist",
                value = entry.artistName.ifBlank { "Add artist" },
                present = readiness.hasArtist,
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            IconicArtMetaTile(
                icon = RoyaltyFieldIcons.Isrc,
                label = "ISRC / ID",
                value = entry.isrcCode.ifBlank { "Add code" },
                present = readiness.hasIsrc,
                accent = ops.inProgress,
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconicArtMetaTile(
                icon = RoyaltyFieldIcons.Split,
                label = "Split",
                value = "${entry.royaltySplitPct}%",
                present = readiness.hasSplit,
                accent = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
            )
            IconicArtMetaTile(
                icon = RoyaltyFieldIcons.Plays,
                label = "Plays",
                value = formatCompactPlayCount(entry.streamsCount),
                present = readiness.hasPlays,
                accent = ops.pending,
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconicArtMetaTile(
                icon = if (readiness.hasLink) Icons.Rounded.OpenInNew else Icons.Rounded.Link,
                label = "Proof",
                value = if (readiness.hasLink) "Open link" else "Add link",
                present = readiness.hasLink,
                accent = MaterialTheme.colorScheme.primary,
                onClick = if (readiness.hasLink) onOpenLink else null,
                modifier = Modifier.weight(1f),
            )
            IconicArtMetaTile(
                icon = PaymentRail.fromKey(entry.payoutRail).icon(),
                label = "Payout",
                value = entry.payoutProvider.ifBlank { "Set rail" },
                present = readiness.hasPayout,
                accent = ops.completed,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

fun formatCompactPlayCount(value: Long): String = when {
    value >= 1_000_000L -> "%.1fM".format(value / 1_000_000.0)
    value >= 1_000L -> "%.1fK".format(value / 1_000.0)
    else -> value.toString()
}
