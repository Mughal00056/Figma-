package com.example.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.core.model.CommentPin
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.FillType
import com.example.core.model.VersionSnapshot
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassDivider
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.SectionHeader
import com.example.core_ui.StatusPill
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PanelObsidian
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.SurfaceInput
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Figma-grade Comments, Version History & Dev Mode CSS/Spec drawer.
 */
@Composable
fun StudioCollaborationPanel(
    document: DesignDocument,
    selectedNode: DesignNode?,
    devModeEnabled: Boolean,
    onToggleDevMode: () -> Unit,
    onAddComment: (String) -> Unit,
    onReplyComment: (String, String) -> Unit,
    onToggleResolveComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onSaveSnapshot: (String) -> Unit,
    onRestoreSnapshot: (VersionSnapshot) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    onToast: (String) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var tab by remember { mutableIntStateOf(0) } // 0=Comments, 1=History, 2=Dev Spec
    var commentDraft by remember { mutableStateOf("") }
    var replyDraft by remember { mutableStateOf("") }
    var activeReplyId by remember { mutableStateOf<String?>(null) }
    var snapshotLabel by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    val comments = document.activePage.comments
    val versions = document.versions

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Review & Dev", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            if (onClose != null) GlassIconButton(Icons.Default.Close, "Close panel", onClose)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            GlassChip("Comments (${comments.count { !it.resolved }})", tab == 0, { tab = 0 }, Modifier.weight(1.2f))
            GlassChip("History", tab == 1, { tab = 1 }, Modifier.weight(0.9f))
            GlassChip("Dev", tab == 2, { tab = 2 }, Modifier.weight(0.8f), accent = AccentCyan)
        }
        Spacer(Modifier.height(8.dp))
        GlassDivider()

        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Spacer(Modifier.height(2.dp)) }

            when (tab) {
                0 -> {
                    item {
                        SectionHeader("Drop Annotation on Canvas")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            GlassTextField(commentDraft, { commentDraft = it }, "Add note or feedback...", Modifier.weight(1f))
                            GlassIconButton(Icons.Default.Add, "Post comment", {
                                if (commentDraft.isNotBlank()) {
                                    onAddComment(commentDraft.trim())
                                    commentDraft = ""
                                }
                            }, selected = true)
                        }
                    }
                    if (comments.isEmpty()) {
                        item {
                            Text("No comments yet. Pick the Comment tool or post above to leave feedback pins.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    } else {
                        itemsIndexed(comments, key = { _, c -> c.id }) { idx, c: CommentPin ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceChip.copy(alpha = if (c.resolved) 0.35f else 0.72f))
                                    .border(1.dp, if (c.resolved) AccentEmerald.copy(alpha = 0.35f) else HairlineBorder, RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier.size(22.dp).clip(CircleShape).background(if (c.resolved) AccentEmerald else AccentViolet),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                        }
                                        Text(c.author, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        if (c.resolved) StatusPill("RESOLVED", AccentEmerald)
                                    }
                                    Row {
                                        IconButton(onClick = { onToggleResolveComment(c.id) }) {
                                            Icon(Icons.Default.CheckCircle, "Resolve", tint = if (c.resolved) AccentEmerald else TextMuted, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { onDeleteComment(c.id) }) {
                                            Icon(Icons.Default.Delete, "Delete comment", tint = AccentRose, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Text(c.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                c.replies.forEach { r ->
                                    Text("↳ $r", style = MaterialTheme.typography.bodySmall, color = AccentCyan, modifier = Modifier.padding(start = 12.dp))
                                }
                                if (activeReplyId == c.id) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        GlassTextField(replyDraft, { replyDraft = it }, "Reply...", Modifier.weight(1f))
                                        GlassChip("Send", true, {
                                            if (replyDraft.isNotBlank()) {
                                                onReplyComment(c.id, replyDraft.trim())
                                                replyDraft = ""
                                                activeReplyId = null
                                            }
                                        })
                                    }
                                } else {
                                    Text(
                                        "Reply",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AccentVioletBright,
                                        modifier = Modifier.clickable { activeReplyId = c.id }.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        SectionHeader("Save Milestone Snapshot")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            GlassTextField(snapshotLabel, { snapshotLabel = it }, "e.g. v1.2 Hero Layout", Modifier.weight(1f))
                            GlassIconButton(Icons.Default.History, "Save snapshot", {
                                val lbl = snapshotLabel.trim().ifBlank { "Snapshot #${versions.size + 1}" }
                                onSaveSnapshot(lbl)
                                snapshotLabel = ""
                            }, selected = true)
                        }
                    }
                    if (versions.isEmpty()) {
                        item {
                            Text("Save checkpoints of your design and restore any earlier version instantly.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    } else {
                        items(versions.reversed(), key = { it.id }) { v ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceChip.copy(alpha = 0.65f))
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${v.frameCount}f · ${v.nodeCount} layers · ${dateFmt.format(Date(v.createdAt))}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                IconButton(onClick = { onRestoreSnapshot(v) }) {
                                    Icon(Icons.Default.Restore, "Restore version", tint = AccentCyan, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteSnapshot(v.id) }) {
                                    Icon(Icons.Default.Delete, "Delete version", tint = AccentRose, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        GlassChip(
                            label = if (devModeEnabled) "Dev Mode Redlines: ON" else "Dev Mode Redlines: OFF",
                            selected = devModeEnabled,
                            leadingIcon = Icons.Default.Code,
                            onClick = onToggleDevMode,
                            accent = AccentCyan,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (selectedNode == null) {
                        item {
                            Text("Select any layer to inspect box-model specs and copy ready CSS.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    } else {
                        val cssSnippet = buildCssSnippet(selectedNode)
                        item {
                            SectionHeader("CSS Spec · ${selectedNode.name}")
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceInput)
                                    .border(1.dp, AccentCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = cssSnippet,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            GlassChip(
                                label = "Copy CSS Snippet",
                                selected = true,
                                leadingIcon = Icons.Default.ContentCopy,
                                onClick = {
                                    clipboard.setText(AnnotatedString(cssSnippet))
                                    onToast("Copied CSS spec")
                                },
                                accent = AccentCyan,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

private fun buildCssSnippet(n: DesignNode): String = buildString {
    appendLine("width: ${n.width.roundToInt()}px;")
    appendLine("height: ${n.height.roundToInt()}px;")
    appendLine("left: ${n.x.roundToInt()}px; top: ${n.y.roundToInt()}px;")
    if (n.rotation != 0f) appendLine("transform: rotate(${n.rotation.roundToInt()}deg);")
    if (n.opacity < 0.99f) appendLine("opacity: ${String.format("%.2f", n.opacity)};")
    if (n.cornerRadius.uniform > 0f) appendLine("border-radius: ${n.cornerRadius.uniform.roundToInt()}px;")
    if (n.fill.type == FillType.SOLID) appendLine("background: ${n.fill.colorHex};")
    else if (n.fill.type == FillType.LINEAR_GRADIENT) appendLine("background: linear-gradient(${n.fill.gradientAngleDeg.roundToInt()}deg, ${n.fill.gradientStartHex}, ${n.fill.gradientEndHex});")
    if (n.stroke.enabled) appendLine("border: ${n.stroke.width.roundToInt()}px solid ${n.stroke.colorHex};")
    if (n.blendMode.name != "NORMAL") appendLine("mix-blend-mode: ${n.blendMode.name.lowercase().replace('_', '-')};")
    n.textStyle?.let { ts ->
        appendLine("font-family: '${ts.fontFamily}';")
        appendLine("font-size: ${ts.fontSize.roundToInt()}px;")
        appendLine("font-weight: ${ts.fontWeight};")
        appendLine("line-height: ${ts.lineHeight.roundToInt()}px;")
        appendLine("color: ${ts.colorHex};")
    }
}

@Composable
fun KeyboardShortcutsDialog(onDismiss: () -> Unit) {
    val shortcuts = listOf(
        "Ctrl / Cmd + Z" to "Undo",
        "Ctrl / Cmd + Shift + Z" to "Redo",
        "Ctrl / Cmd + C / V" to "Copy / Paste Layer",
        "Ctrl / Cmd + D" to "Duplicate Layer",
        "Ctrl / Cmd + G" to "Group Selected Layers",
        "Ctrl / Cmd + S" to "Save Now",
        "Ctrl / Cmd + 0" to "Fit Canvas to Screen",
        "Arrows" to "Nudge 1dp",
        "Shift + Arrows" to "Nudge 10dp",
        "Delete / Backspace" to "Delete Selected"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelObsidian,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.Comment, null, tint = AccentVioletBright, modifier = Modifier.size(18.dp))
                Text("Keyboard Shortcuts", color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shortcuts.forEach { (k, v) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(v, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        StatusPill(k, AccentCyan)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = AccentVioletBright) }
        }
    )
}
