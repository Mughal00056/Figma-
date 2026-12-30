package com.example.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TabletMac
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.templates.ProjectTemplates
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassContainer
import com.example.core_ui.GlassDivider
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.NumberInputBox
import com.example.core_ui.SectionHeader
import com.example.ui.theme.LocalStudioPalette
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

data class CanvasDevicePreset(
    val id: String,
    val name: String,
    val category: String,
    val width: Float,
    val height: Float,
    val cornerRadius: Float,
    val icon: ImageVector,
    val subtitle: String
)

private val canvasDevicePresets = listOf(
    // Mobile
    CanvasDevicePreset("android_phone", "Android Phone", "Mobile", 412f, 915f, 32f, Icons.Default.PhoneAndroid, "Modern Android app screen"),
    CanvasDevicePreset("android_compact", "Android Compact", "Mobile", 360f, 800f, 28f, Icons.Default.PhoneAndroid, "Small phone & low-res layout"),
    CanvasDevicePreset("iphone_16", "iPhone 16 Pro", "Mobile", 393f, 852f, 44f, Icons.Default.PhoneIphone, "iOS flagship screen"),
    CanvasDevicePreset("iphone_se", "iPhone SE", "Mobile", 375f, 667f, 20f, Icons.Default.PhoneIphone, "Classic compact iOS"),
    CanvasDevicePreset("watch_round", "Wear OS Watch", "Mobile", 227f, 227f, 113f, Icons.Default.Watch, "Round smartwatch UI"),
    // Tablet & Web
    CanvasDevicePreset("android_tablet", "Android Tablet", "Tablet & Web", 800f, 1280f, 24f, Icons.Default.TabletMac, "Portrait tablet interface"),
    CanvasDevicePreset("ipad_pro", "iPad Pro", "Tablet & Web", 1024f, 1366f, 24f, Icons.Default.TabletMac, "Pro tablet canvas"),
    CanvasDevicePreset("desktop_web", "Desktop Web", "Tablet & Web", 1440f, 900f, 12f, Icons.Default.DesktopWindows, "Landing page or dashboard"),
    CanvasDevicePreset("laptop_hd", "Laptop HD", "Tablet & Web", 1280f, 720f, 12f, Icons.Default.DesktopWindows, "Widescreen web app"),
    // Social
    CanvasDevicePreset("ig_post", "Instagram Post", "Social", 1080f, 1080f, 0f, Icons.Default.Share, "Square feed graphic"),
    CanvasDevicePreset("ig_story", "Story / Reel", "Social", 1080f, 1920f, 0f, Icons.Default.Share, "9:16 vertical social"),
    CanvasDevicePreset("yt_thumb", "YouTube Thumb", "Social", 1280f, 720f, 0f, Icons.Default.Share, "16:9 video thumbnail"),
    CanvasDevicePreset("x_banner", "Header Banner", "Social", 1500f, 500f, 0f, Icons.Default.Share, "Wide profile cover")
)

private val canvasFrameBgSwatches = listOf(
    "#12121A" to "Obsidian",
    "#0A0A0F" to "Void",
    "#0F172A" to "Navy",
    "#181826" to "Slate",
    "#FFFFFF" to "White",
    "#F8FAFC" to "Paper"
)

@Composable
fun NewCanvasDialog(
    onDismiss: () -> Unit,
    onCreateCustom: (name: String, width: Float, height: Float, cornerRadius: Float, bgHex: String) -> Unit,
    onCreateFromTemplate: (templateId: String, customName: String?) -> Unit
) {
    val palette = LocalStudioPalette.current
    val categories = listOf("Mobile", "Tablet & Web", "Social", "Templates", "Custom")
    var selectedCategory by remember { mutableIntStateOf(0) }
    var projectName by remember { mutableStateOf("Untitled Design") }
    var selectedPreset by remember { mutableStateOf(canvasDevicePresets.first()) }
    var selectedTemplateId by remember { mutableStateOf(ProjectTemplates.catalog.first().id) }
    var customWidth by remember { mutableStateOf(390f) }
    var customHeight by remember { mutableStateOf(844f) }
    var customRadius by remember { mutableStateOf(28f) }
    var bgHex by remember { mutableStateOf(if (palette.isDark) "#12121A" else "#FFFFFF") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassContainer(
            shape = RoundedCornerShape(26.dp),
            elevated = true,
            tint = palette.panel,
            borderColor = palette.border,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Create New Canvas", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Choose what you're designing for", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                    GlassIconButton(Icons.Default.Close, "Close dialog", onDismiss, tint = palette.textMuted)
                }

                GlassTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    placeholder = "Project name..."
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories.indices.toList()) { idx ->
                        GlassChip(
                            label = categories[idx],
                            selected = selectedCategory == idx,
                            onClick = { selectedCategory = idx },
                            accent = palette.primary,
                            testTag = "canvas_cat_$idx"
                        )
                    }
                }

                GlassDivider()

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedCategory) {
                        0, 1, 2 -> {
                            val catName = categories[selectedCategory]
                            val presets = canvasDevicePresets.filter { it.category == catName }
                            items(presets, key = { it.id }) { preset ->
                                val isSel = selectedPreset.id == preset.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSel) palette.primary.copy(alpha = 0.2f) else palette.chip.copy(alpha = 0.55f))
                                        .border(if (isSel) 1.5.dp else 1.dp, if (isSel) palette.primary else palette.border, RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedPreset = preset
                                            customWidth = preset.width
                                            customHeight = preset.height
                                            customRadius = preset.cornerRadius
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSel) palette.primary.copy(alpha = 0.3f) else palette.input),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(preset.icon, null, tint = if (isSel) palette.primaryBright else palette.textSecondary, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preset.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                        Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        "${preset.width.roundToInt()}×${preset.height.roundToInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSel) palette.secondary else palette.textMuted
                                    )
                                }
                            }
                        }

                        3 -> {
                            items(ProjectTemplates.catalog.filter { it.id != "blank_mobile" }, key = { it.id }) { tpl ->
                                val isSel = selectedTemplateId == tpl.id
                                val accent = parseHexColor(tpl.accentHex, palette.primary)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSel) accent.copy(alpha = 0.2f) else palette.chip.copy(alpha = 0.55f))
                                        .border(if (isSel) 1.5.dp else 1.dp, if (isSel) accent else palette.border, RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedTemplateId = tpl.id
                                            if (projectName == "Untitled Design" || ProjectTemplates.catalog.any { it.name == projectName }) {
                                                projectName = tpl.name
                                            }
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Widgets, null, tint = accent, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                        Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("${tpl.frameCount}f", style = MaterialTheme.typography.labelSmall, color = accent)
                                }
                            }
                        }

                        4 -> {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeader("Custom Dimensions (dp / px)")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        NumberInputBox("W", customWidth, { customWidth = it.coerceIn(100f, 4096f) }, Modifier.weight(1f))
                                        NumberInputBox("H", customHeight, { customHeight = it.coerceIn(100f, 4096f) }, Modifier.weight(1f))
                                        GlassIconButton(
                                            icon = Icons.Default.ScreenRotation,
                                            contentDescription = "Swap portrait and landscape",
                                            onClick = {
                                                val tmp = customWidth
                                                customWidth = customHeight
                                                customHeight = tmp
                                            },
                                            tint = palette.secondary
                                        )
                                    }
                                    NumberInputBox("Radius", customRadius, { customRadius = it.coerceIn(0f, 300f) }, Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        listOf("Mobile" to (390f to 844f), "Square" to (1080f to 1080f), "16:9" to (1280f to 720f)).forEach { (lbl, sz) ->
                                            GlassChip(
                                                lbl,
                                                customWidth == sz.first && customHeight == sz.second,
                                                { customWidth = sz.first; customHeight = sz.second },
                                                Modifier.weight(1f),
                                                accent = palette.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedCategory != 3) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeader("Artboard Background")
                                if (selectedCategory in 0..2) {
                                    GlassChip(
                                        label = "Rotate",
                                        selected = false,
                                        leadingIcon = Icons.Default.ScreenRotation,
                                        accent = palette.secondary,
                                        onClick = {
                                            val tmp = customWidth
                                            customWidth = customHeight
                                            customHeight = tmp
                                        }
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(canvasFrameBgSwatches) { (hex, label) ->
                                    val c = parseHexColor(hex, Color.Black)
                                    val sel = bgHex.equals(hex, ignoreCase = true)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .border(if (sel) 2.5.dp else 1.dp, if (sel) palette.primary else palette.border, CircleShape)
                                                .clickable { bgHex = hex }
                                        )
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.textPrimary else palette.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val finalName = projectName.trim().ifBlank { "Untitled Design" }
                        if (selectedCategory == 3) {
                            onCreateFromTemplate(selectedTemplateId, finalName)
                        } else {
                            onCreateCustom(finalName, customWidth.coerceIn(100f, 4096f), customHeight.coerceIn(100f, 4096f), customRadius.coerceIn(0f, 300f), bgHex)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_create_canvas_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    val summary = if (selectedCategory == 3) {
                        "Create from Template"
                    } else {
                        "Create ${customWidth.roundToInt()} × ${customHeight.roundToInt()} Canvas"
                    }
                    Text(summary, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}
