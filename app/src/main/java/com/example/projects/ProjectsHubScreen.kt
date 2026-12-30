package com.example.projects

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.templates.ProjectTemplates
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassContainer
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.SectionHeader
import com.example.core_ui.StatusPill
import com.example.database.ProjectEntity
import com.example.filemanager.BitmapMemoryCache
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentRose
import com.example.ui.theme.LocalStudioPalette
import com.example.ui.theme.parseHexColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsHubScreen(
    projects: List<ProjectEntity>,
    aiStatusLabel: String = "PREVIEW AI",
    aiIsLive: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onOpenProject: (String) -> Unit,
    onCreateFromTemplate: (String, String?) -> Unit,
    onCreateCustomCanvas: (name: String, width: Float, height: Float, cornerRadius: Float, bgHex: String) -> Unit = { n, w, h, r, bg ->
        onCreateFromTemplate("blank_mobile", n)
    },
    onDuplicateProject: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onExportProjectJson: (String) -> Unit,
    onImportProjectJson: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showNewCanvasDialog by remember { mutableStateOf(false) }

    val jsonImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { raw ->
                onImportProjectJson(raw)
            } ?: onToast("Could not read JSON file")
        }
    }

    val filtered = remember(projects, search) {
        if (search.isBlank()) projects else projects.filter { it.name.contains(search, ignoreCase = true) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.backgroundTop, palette.background, palette.backgroundBottom)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Studio Hero Banner with Glass Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 208.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.dp, palette.border, RoundedCornerShape(26.dp))
                ) {
                    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_studio_hero) else null
                    AsyncImage(
                        model = R.drawable.img_studio_hero,
                        contentDescription = "PixelForge Studio artwork",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE60B0B12), Color(0x990D0D18), Color(0x330D0D18))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill("STUDIO v1.2", palette.primaryBright)
                                StatusPill(aiStatusLabel, if (aiIsLive) AccentCyan else Color(0xFFF59E0B))
                            }
                            GlassIconButton(
                                icon = Icons.Default.Settings,
                                contentDescription = "Open settings",
                                onClick = onOpenSettings,
                                tint = Color.White,
                                testTag = "home_settings_btn"
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "PixelForge Studio",
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White
                            )
                            Text(
                                "Design · Custom AI · Fonts · Themes · 8 code targets",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                GlassChip(
                                    label = "New Canvas",
                                    selected = true,
                                    leadingIcon = Icons.Default.Add,
                                    accent = palette.primary,
                                    onClick = { showNewCanvasDialog = true },
                                    testTag = "new_canvas_btn"
                                )
                            }
                            item {
                                GlassChip(
                                    label = "Settings & AI",
                                    selected = false,
                                    leadingIcon = Icons.Default.Settings,
                                    onClick = onOpenSettings,
                                    accent = palette.primaryBright,
                                    testTag = "home_settings_chip"
                                )
                            }
                            item {
                                GlassChip(
                                    label = "Import JSON",
                                    selected = false,
                                    leadingIcon = Icons.Default.FileOpen,
                                    onClick = { jsonImporter.launch(arrayOf("application/json", "*/*")) },
                                    accent = palette.secondary
                                )
                            }
                        }
                    }
                }
            }

            // Search bar
            item {
                GlassTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Search recent projects..."
                )
            }

            // Starter Templates Carousel
            item {
                SectionHeader("Starter Templates")
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ProjectTemplates.catalog, key = { it.id }) { tpl ->
                        val accent = parseHexColor(tpl.accentHex, palette.primary)
                        GlassContainer(
                            shape = RoundedCornerShape(20.dp),
                            tint = palette.panelGlass,
                            borderColor = accent.copy(alpha = 0.35f),
                            modifier = Modifier
                                .size(width = 212.dp, height = 112.dp)
                                .clickable { onCreateFromTemplate(tpl.id, null) }
                                .testTag("template_${tpl.id}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(tpl.category, accent)
                                    Text("${tpl.frameCount}f", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                }
                                Column {
                                    Text(tpl.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Recent Projects Grid
            item {
                SectionHeader("Recent Projects (${filtered.size})")
            }

            if (filtered.isEmpty()) {
                item {
                    GlassContainer(
                        shape = RoundedCornerShape(20.dp),
                        tint = palette.panelGlass,
                        borderColor = palette.border,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No projects found", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("Tap a template or + to create your first UI design.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                    }
                }
            } else {
                items(filtered.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { proj ->
                            ProjectCard(
                                project = proj,
                                onOpen = { onOpenProject(proj.id) },
                                onDuplicate = { onDuplicateProject(proj.id) },
                                onRename = {
                                    renameTarget = proj
                                    renameText = proj.name
                                },
                                onExport = { onExportProjectJson(proj.id) },
                                onDelete = { onDeleteProject(proj.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }

        FloatingActionButton(
            onClick = { showNewCanvasDialog = true },
            containerColor = palette.primary,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("fab_new_project")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Create new canvas")
        }
    }

    if (showNewCanvasDialog) {
        NewCanvasDialog(
            onDismiss = { showNewCanvasDialog = false },
            onCreateCustom = { name, w, h, r, bg ->
                showNewCanvasDialog = false
                onCreateCustomCanvas(name, w, h, r, bg)
            },
            onCreateFromTemplate = { tplId, customName ->
                showNewCanvasDialog = false
                onCreateFromTemplate(tplId, customName)
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = palette.panel,
            title = { Text("Rename Project", color = palette.textPrimary) },
            text = {
                GlassTextField(renameText, { renameText = it }, "Project name")
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameProject(target.id, renameText)
                    renameTarget = null
                }) { Text("Save", color = palette.primaryBright) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = palette.textMuted) }
            }
        )
    }
}

@Composable
private fun ProjectCard(
    project: ProjectEntity,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val thumbBmp = remember(project.thumbnailPath, project.updatedAt) {
        project.thumbnailPath?.let { BitmapMemoryCache.loadOptimized(context, it, maxDim = 420) }
    }

    GlassContainer(
        shape = RoundedCornerShape(18.dp),
        tint = palette.panelGlass,
        borderColor = palette.border,
        modifier = modifier
            .clickable(onClick = onOpen)
            .testTag("project_card_${project.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            if (palette.isDark) listOf(Color(0xFF1E1A30), Color(0xFF11111A))
                            else listOf(Color(0xFFE2E8F0), Color(0xFFF1F5F9))
                        )
                    )
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbBmp != null) {
                    Image(
                        bitmap = thumbBmp.asImageBitmap(),
                        contentDescription = project.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(38.dp, 68.dp).clip(RoundedCornerShape(7.dp))
                                .background(palette.panel).border(1.dp, palette.primary.copy(alpha = 0.6f), RoundedCornerShape(7.dp))
                        ) {
                            Box(modifier = Modifier.padding(5.dp).fillMaxWidth().height(20.dp).clip(RoundedCornerShape(4.dp)).background(palette.primary.copy(alpha = 0.7f)))
                        }
                        if (project.frameCount > 1) {
                            Box(
                                modifier = Modifier.size(34.dp, 60.dp).clip(RoundedCornerShape(7.dp))
                                    .background(palette.input).border(1.dp, palette.secondary.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(project.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${project.frameCount} frames · ${dateFmt.format(Date(project.updatedAt))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, "Project options", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = palette.panel
                    ) {
                        DropdownMenuItem(text = { Text("Rename", color = palette.textPrimary) }, leadingIcon = { Icon(Icons.Default.Edit, null, tint = palette.textSecondary) }, onClick = { menuOpen = false; onRename() })
                        DropdownMenuItem(text = { Text("Duplicate", color = palette.textPrimary) }, leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = palette.textSecondary) }, onClick = { menuOpen = false; onDuplicate() })
                        DropdownMenuItem(text = { Text("Export JSON", color = palette.textPrimary) }, leadingIcon = { Icon(Icons.Default.Share, null, tint = palette.secondary) }, onClick = { menuOpen = false; onExport() })
                        DropdownMenuItem(text = { Text("Delete", color = AccentRose) }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = AccentRose) }, onClick = { menuOpen = false; onDelete() })
                    }
                }
            }
        }
    }
}
