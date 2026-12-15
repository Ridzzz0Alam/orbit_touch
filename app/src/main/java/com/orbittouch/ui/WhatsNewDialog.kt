package com.orbittouch.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Installed version label read from PackageInfo (no BuildConfig needed). */
internal data class AppVersionInfo(val name: String, val code: Long)

internal fun readAppVersion(context: Context): AppVersionInfo = runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    AppVersionInfo(name = info.versionName ?: "?", code = info.longVersionCode)
}.getOrDefault(AppVersionInfo(name = "?", code = 0L))

private data class ReleaseItem(
    val tag: String?,
    val title: String?,
    val body: String,
    val indented: Boolean = false,
)

private data class ReleaseSection(
    val title: String,
    val date: String?,
    val isLatestDraft: Boolean,
    val items: List<ReleaseItem>,
)

/**
 * Subtle version chip shown at the bottom of the Orb tab. Tapping it opens [WhatsNewDialog]
 * populated from the bundled CHANGELOG.md asset.
 */
@Composable
internal fun VersionFooterButton(onClick: () -> Unit) {
    val context = LocalContext.current
    val version = remember { readAppVersion(context) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "v${version.name} (build ${version.code}) · What's new",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                UiIcon(
                    UiGlyphs.CHEVRON_RIGHT,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * Human-friendly "What's new" sheet parsed from assets/CHANGELOG.md.
 * Shows only the latest release highlights up front; older releases stay tucked behind an
 * expandable "Earlier versions" toggle so new users aren't hit with a wall of text.
 */
@Composable
internal fun WhatsNewDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val version = remember { readAppVersion(context) }
    val sections by produceState<List<ReleaseSection>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("CHANGELOG.md").bufferedReader().use { parseChangelog(it.readText()) }
            }.getOrDefault(emptyList())
        }
    }
    var showEarlier by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp),
        ) {
            Column(Modifier.padding(top = 20.dp, bottom = 16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            UiIcon(
                                UiGlyphs.SPARKLE,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "What's new",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            "Orbit Touch v${version.name} · Build ${version.code}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 14.dp),
                )

                val loaded = sections
                when {
                    loaded == null -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                    loaded.isEmpty() -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "No release notes yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        val latest = loaded.first()
                        val earlier = loaded.drop(1)

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item(key = "latest_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        latest.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (latest.date != null) {
                                        Text(
                                            latest.date,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            items(latest.items.filterNot { it.indented }) { item ->
                                LatestHighlightRow(item)
                            }

                            if (earlier.isNotEmpty()) {
                                item(key = "earlier_toggle") {
                                    Surface(
                                        onClick = { showEarlier = !showEarlier },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                "Earlier versions (${earlier.size})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f),
                                            )
                                            UiIcon(
                                                if (showEarlier) UiGlyphs.CHEVRON_DOWN else UiGlyphs.CHEVRON_RIGHT,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            if (showEarlier) {
                                items(earlier, key = { it.title }) { section ->
                                    EarlierVersionRow(section)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(bottom = 12.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                    ) {
                        Text("Got it")
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestHighlightRow(item: ReleaseItem) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (item.tag != null) {
                TagBadge(item.tag)
            }
            if (item.title != null) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Text(
            item.body,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TagBadge(tag: String) {
    val (bg, fg) = tagColors(tag)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Text(
            tag,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun tagColors(tag: String): Pair<Color, Color> = when (tag.lowercase()) {
    "new" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    "improved", "faster" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    "fixed" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    else -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun EarlierVersionRow(section: ReleaseSection) {
    var expanded by remember { mutableStateOf(false) }
    val previewLine = remember(section) {
        section.items.firstOrNull()?.let { first ->
            first.title ?: first.body
        } ?: ""
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { expanded = !expanded },
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    section.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (section.date != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        section.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                UiIcon(
                    if (expanded) UiGlyphs.CHEVRON_DOWN else UiGlyphs.CHEVRON_RIGHT,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }

            if (!expanded && previewLine.isNotEmpty()) {
                Text(
                    previewLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    section.items.filterNot { it.indented }.forEach { item ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                buildString {
                                    if (item.title != null) {
                                        append(item.title)
                                        append(" — ")
                                    }
                                    append(item.body)
                                },
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

private val VERSION_CODE_SUFFIX = Regex("""\s*\(versionCode\s+\d+\)""", RegexOption.IGNORE_CASE)
private val ISO_DATE = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
private val TAG_PREFIX = Regex("""^(New|Improved|Fixed|Changed back|Changed|Faster):\s*""", RegexOption.IGNORE_CASE)
private val BOLD_TITLE_LEAD = Regex("""^\*\*(.+?)\*\*\s*(?:[—–-]\s*|\.\s*|\s+)?(.*)$""")
private val MONTHS = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** Splits CHANGELOG.md into clean user-facing [ReleaseSection]s starting after the first `---`. */
private fun parseChangelog(raw: String): List<ReleaseSection> {
    val body = raw.substringAfter("\n---", raw)
    val sections = mutableListOf<ReleaseSection>()
    var rawHeading: String? = null
    val rawBullets = mutableListOf<Pair<String, Boolean>>()

    fun flush() {
        val h = rawHeading ?: return
        val items = rawBullets.map { (text, indented) -> parseBullet(text, indented) }
        if (items.isNotEmpty()) {
            val (title, date, isDraft) = parseHeading(h)
            sections += ReleaseSection(title = title, date = date, isLatestDraft = isDraft, items = items)
        }
        rawBullets.clear()
    }

    for (line in body.lines()) {
        val trimmed = line.trim()
        when {
            trimmed.startsWith("## ") -> {
                flush()
                rawHeading = trimmed.removePrefix("## ").trim()
            }
            rawHeading == null || trimmed.isEmpty() || trimmed == "---" -> Unit
            line.startsWith("  - ") -> {
                rawBullets += trimmed.removePrefix("- ").trim() to true
            }
            line.startsWith("- ") -> {
                rawBullets += trimmed.removePrefix("- ").trim() to false
            }
            rawBullets.isNotEmpty() -> {
                val (prev, ind) = rawBullets.removeAt(rawBullets.lastIndex)
                rawBullets += "$prev $trimmed" to ind
            }
            // Drop standalone dev notes ("Commit ...", "These changes are already on the phone...")
            else -> Unit
        }
    }
    flush()
    return sections
}

private data class ParsedHeading(val title: String, val date: String?, val isDraft: Boolean)

private fun parseHeading(raw: String): ParsedHeading {
    if (raw.startsWith("Next version", ignoreCase = true)) {
        return ParsedHeading(title = "Latest updates", date = null, isDraft = true)
    }
    val cleaned = VERSION_CODE_SUFFIX.replace(raw, "").trim()
    val parts = cleaned.split("—", limit = 2).map { it.trim() }
    val versionPart = parts[0]
    val title = if (versionPart.firstOrNull()?.isDigit() == true) "v$versionPart" else versionPart
    val date = parts.getOrNull(1)?.let(::formatFriendlyDate)
    return ParsedHeading(title = title, date = date, isDraft = false)
}

private fun formatFriendlyDate(raw: String): String {
    val match = ISO_DATE.matchEntire(raw) ?: return raw
    val year = match.groupValues[1]
    val monthIdx = match.groupValues[2].toIntOrNull()?.minus(1) ?: return raw
    val day = match.groupValues[3].toIntOrNull() ?: return raw
    val month = MONTHS.getOrNull(monthIdx) ?: return raw
    return "$month $day, $year"
}

private fun parseBullet(raw: String, indented: Boolean): ReleaseItem {
    var text = raw.replace("`", "").trim()
    var tag: String? = null
    val tagMatch = TAG_PREFIX.find(text)
    if (tagMatch != null) {
        val matched = tagMatch.groupValues[1]
        tag = when {
            matched.equals("Changed back", ignoreCase = true) -> "Changed"
            else -> matched.replaceFirstChar { it.uppercase() }
        }
        text = text.substring(tagMatch.range.last + 1).trim()
    }

    var title: String? = null
    val boldMatch = BOLD_TITLE_LEAD.matchEntire(text)
    if (boldMatch != null && boldMatch.groupValues[2].isNotBlank()) {
        title = boldMatch.groupValues[1].trim().trimEnd('.')
        text = boldMatch.groupValues[2].trim()
    } else {
        text = text.replace("**", "")
    }

    val body = text.replaceFirstChar { it.uppercase() }
    return ReleaseItem(tag = tag, title = title, body = body, indented = indented)
}
