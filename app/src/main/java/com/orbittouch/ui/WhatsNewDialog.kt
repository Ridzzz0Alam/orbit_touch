package com.orbittouch.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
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

private data class ChangelogLine(val text: String, val indented: Boolean)

private data class ChangelogSection(
    val heading: String,
    val note: String?,
    val items: List<ChangelogLine>,
)

/**
 * Subtle version chip shown at the bottom of the Orb tab. Tapping it opens [WhatsNewDialog]
 * populated directly from the bundled CHANGELOG.md asset.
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

/** Shows the app's version history parsed from assets/CHANGELOG.md. */
@Composable
internal fun WhatsNewDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val version = remember { readAppVersion(context) }
    val sections by produceState<List<ChangelogSection>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("CHANGELOG.md").bufferedReader().use { parseChangelog(it.readText()) }
            }.getOrDefault(emptyList())
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.84f),
        ) {
            Column(Modifier.padding(top = 20.dp, bottom = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "What's new",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            "v${version.name} · #${version.code}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(top = 14.dp),
                )

                Box(Modifier.weight(1f)) {
                    val loaded = sections
                    when {
                        loaded == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                        loaded.isEmpty() -> Text(
                            "No version notes found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        else -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(loaded) { section ->
                                ChangelogSectionCard(section)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}

@Composable
private fun ChangelogSectionCard(section: ChangelogSection) {
    val isNext = section.heading.startsWith("Next version", ignoreCase = true)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                section.heading,
                style = MaterialTheme.typography.titleSmall,
                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            if (section.note != null) {
                Text(
                    section.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            section.items.forEach { item ->
                Row(
                    modifier = Modifier.padding(start = if (item.indented) 14.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        if (item.indented) "◦" else "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        formatBoldMarkdown(item.text),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** Splits CHANGELOG.md into version sections starting after the first `---` divider. */
private fun parseChangelog(raw: String): List<ChangelogSection> {
    val body = raw.substringAfter("\n---", raw)
    val sections = mutableListOf<ChangelogSection>()
    var heading: String? = null
    val noteLines = mutableListOf<String>()
    val items = mutableListOf<ChangelogLine>()

    fun flush() {
        val h = heading ?: return
        sections += ChangelogSection(
            heading = h,
            note = noteLines.joinToString(" ").replace("`", "").takeIf { it.isNotBlank() },
            items = items.toList(),
        )
        noteLines.clear()
        items.clear()
    }

    for (line in body.lines()) {
        val trimmed = line.trim()
        when {
            trimmed.startsWith("## ") -> {
                flush()
                heading = trimmed.removePrefix("## ").trim()
            }
            heading == null || trimmed.isEmpty() || trimmed == "---" -> Unit
            line.startsWith("  - ") -> {
                items += ChangelogLine(trimmed.removePrefix("- ").trim(), indented = true)
            }
            line.startsWith("- ") -> {
                items += ChangelogLine(trimmed.removePrefix("- ").trim(), indented = false)
            }
            items.isNotEmpty() -> {
                val last = items.removeAt(items.lastIndex)
                items += last.copy(text = "${last.text} $trimmed")
            }
            else -> noteLines += trimmed
        }
    }
    flush()
    return sections
}

/** Renders `**bold**` inline markdown spans cleanly as an [AnnotatedString]; `code` marks are dropped. */
private fun formatBoldMarkdown(raw: String): AnnotatedString = buildAnnotatedString {
    val text = raw.replace("`", "")
    var i = 0
    while (i < text.length) {
        val start = text.indexOf("**", i)
        if (start < 0) {
            append(text.substring(i))
            break
        }
        val end = text.indexOf("**", start + 2)
        if (end < 0) {
            append(text.substring(i))
            break
        }
        append(text.substring(i, start))
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
            append(text.substring(start + 2, end))
        }
        i = end + 2
    }
}
