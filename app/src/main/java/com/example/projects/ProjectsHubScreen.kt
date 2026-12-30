package com.example.projects

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.example.core_ui.GlassTextField
import com.example.core_ui.SectionHeader
import com.example.core_ui.StatusPill
import com.example.database.ProjectEntity
import com.example.filemanager.BitmapMemoryCache
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PanelObsidian
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.parseHexColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsHubScreen(
    projects: List<ProjectEntity>,
    onOpenProject: (String) -> Unit,
    onCreateFromTemplate: (String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onExportProjectJson: (String) -> Unit,
    onImportProjectJson: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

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
                    listOf(Color(0xFF110F1D), VoidBlack, Color(0xFF0A0B12))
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
                        .height(178.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(26.dp))
                ) {
                    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_studio_hero) else null
                    AsyncImage(
                        model = R.drawable.img_studio_hero,
                        contentDescription = "PixelForge Studio artwork",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE60B0B12), Color(0x990D0D18), Color(0x330D0D18))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill("STUDIO v1.0", AccentVioletBright)
                            StatusPill("${projects.size} PROJECTS", AccentCyan)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "PixelForge Studio",
                                style = MaterialTheme.typography.displayLarge,
                                color = TextPrimary
                            )
                            Text(
                                "Design · Prototype · Export 8 code targets",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassChip(
                                label = "New Canvas",
                                selected = true,
                                leadingIcon = Icons.Default.Add,
                                onClick = { onCreateFromTemplate("blank_mobile") },
                                testTag = "new_canvas_btn"
                            )
                            GlassChip(
                                label = "Import JSON",
                                selected = false,
                                leadingIcon = Icons.Default.FileOpen,
                                onClick = { jsonImporter.launch(arrayOf("application/json", "*/*")) },
                                accent = AccentCyan
                            )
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
                        val accent = parseHexColor(tpl.accentHex, AccentViolet)
                        GlassContainer(
                            shape = RoundedCornerShape(20.dp),
                            borderColor = accent.copy(alpha = 0.35f),
                            modifier = Modifier
                                .size(width = 212.dp, height = 112.dp)
                                .clickable { onCreateFromTemplate(tpl.id) }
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
                                    Text("${tpl.frameCount}f", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Column {
                                    Text(tpl.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No projects found", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Tap a template or + to create your first UI design.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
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
            onClick = { onCreateFromTemplate("blank_mobile") },
            containerColor = AccentViolet,
            contentColor = TextPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("fab_new_project")
        ) {
            Icon(Icons.Default.Add, contentDescription = "New Project")
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = PanelObsidian,
            title = { Text("Rename Project", color = TextPrimary) },
            text = {
                GlassTextField(renameText, { renameText = it }, "Project name")
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameProject(target.id, renameText)
                    renameTarget = null
                }) { Text("Save", color = AccentVioletBright) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = TextMuted) }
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
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val thumbBmp = remember(project.thumbnailPath, project.updatedAt) {
        project.thumbnailPath?.let { BitmapMemoryCache.loadOptimized(context, it, maxDim = 420) }
    }

    GlassContainer(
        shape = RoundedCornerShape(18.dp),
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
                            listOf(Color(0xFF1E1A30), Color(0xFF11111A))
                        )
                    )
                    .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp)),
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
                    // Clean geometric mini-artboard preview when thumbnail hasn't rendered yet
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(38.dp, 68.dp).clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF1A1A2C)).border(1.dp, AccentViolet.copy(alpha = 0.6f), RoundedCornerShape(7.dp))
                        ) {
                            Box(modifier = Modifier.padding(5.dp).fillMaxWidth().height(20.dp).clip(RoundedCornerShape(4.dp)).background(AccentViolet.copy(alpha = 0.7f)))
                        }
                        if (project.frameCount > 1) {
                            Box(
                                modifier = Modifier.size(34.dp, 60.dp).clip(RoundedCornerShape(7.dp))
                                    .background(Color(0xFF141422)).border(1.dp, AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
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
                    Text(project.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${project.frameCount} frames · ${dateFmt.format(Date(project.updatedAt))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, "Project options", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = PanelObsidian
                    ) {
                        DropdownMenuItem(text = { Text("Rename", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.Edit, null, tint = TextSecondary) }, onClick = { menuOpen = false; onRename() })
                        DropdownMenuItem(text = { Text("Duplicate", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = TextSecondary) }, onClick = { menuOpen = false; onDuplicate() })
                        DropdownMenuItem(text = { Text("Export JSON", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.Share, null, tint = AccentCyan) }, onClick = { menuOpen = false; onExport() })
                        DropdownMenuItem(text = { Text("Delete", color = AccentRose) }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = AccentRose) }, onClick = { menuOpen = false; onDelete() })
                    }
                }
            }
        }
    }
}
