package com.example.variables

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.DesignDocument
import com.example.core.model.DesignVariable
import com.example.core.model.VariableCollection
import com.example.core.model.VariableType
import com.example.core.model.newId
import com.example.core_ui.ColorPaletteRow
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.SectionHeader
import com.example.core_ui.StatusPill
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStudioPalette
import com.example.ui.theme.parseHexColor

@Composable
fun VariablesPanel(
    document: DesignDocument,
    hasSelection: Boolean,
    onUpdateCollections: (List<VariableCollection>) -> Unit,
    onApplyVariableToSelected: (DesignVariable, String) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val collections = document.designSystem.variableCollections
    var selectedColId by remember(collections.size) { mutableStateOf(collections.firstOrNull()?.id.orEmpty()) }
    val activeCollection = collections.firstOrNull { it.id == selectedColId } ?: collections.firstOrNull()
    var typeFilter by remember { mutableStateOf<VariableType?>(null) }

    var showNewVarDialog by remember { mutableStateOf(false) }
    var editingVar by remember { mutableStateOf<DesignVariable?>(null) }
    var showNewModeDialog by remember { mutableStateOf(false) }
    var showNewCollectionDialog by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = palette.primaryBright, modifier = Modifier.size(18.dp))
                Column {
                    Text("Variables", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(
                        "${activeCollection?.variables?.size ?: 0} vars · ${activeCollection?.activeMode ?: "Default"} mode",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Default.Add, "New variable", { showNewVarDialog = true }, testTag = "add_variable_btn")
                if (onClose != null) GlassIconButton(Icons.Default.Close, "Close variables", onClose)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Collections row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            items(collections, key = { it.id }) { col ->
                GlassChip(
                    label = col.name,
                    selected = col.id == activeCollection?.id,
                    onClick = { selectedColId = col.id },
                    accent = palette.primary
                )
            }
            item {
                GlassChip("+ Collection", false, {
                    textInput = ""
                    showNewCollectionDialog = true
                }, accent = palette.secondary)
            }
        }

        // Modes row
        if (activeCollection != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionHeader("Mode")
                Text(
                    "Active: ${activeCollection.activeMode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondary
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(activeCollection.modes) { mode ->
                    GlassChip(
                        label = mode,
                        selected = activeCollection.activeMode == mode,
                        onClick = {
                            onUpdateCollections(
                                collections.map { c ->
                                    if (c.id == activeCollection.id) c.copy(activeMode = mode) else c
                                }
                            )
                        },
                        accent = AccentCyan
                    )
                }
                item {
                    GlassChip("+ Mode", false, {
                        textInput = ""
                        showNewModeDialog = true
                    })
                }
            }

            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { GlassChip("All", typeFilter == null, { typeFilter = null }) }
                items(VariableType.entries) { vt ->
                    GlassChip(vt.label, typeFilter == vt, { typeFilter = vt })
                }
            }
            Spacer(Modifier.height(8.dp))

            val filtered = activeCollection.variables.filter { typeFilter == null || it.type == typeFilter }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { variable ->
                    val modeVal = variable.valueForMode(activeCollection.activeMode)
                    VariableRowCard(
                        variable = variable,
                        modeValue = modeVal,
                        hasSelection = hasSelection,
                        onApply = { onApplyVariableToSelected(variable, modeVal) },
                        onEdit = { editingVar = variable },
                        onDelete = {
                            onUpdateCollections(
                                collections.map { c ->
                                    if (c.id == activeCollection.id) {
                                        c.copy(variables = c.variables.filterNot { it.id == variable.id })
                                    } else c
                                }
                            )
                        }
                    )
                }
                if (filtered.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No variables in this filter. Tap + to create one.", color = palette.textMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showNewVarDialog && activeCollection != null) {
        VariableEditorDialog(
            initial = null,
            modes = activeCollection.modes,
            activeMode = activeCollection.activeMode,
            onDismiss = { showNewVarDialog = false },
            onSave = { newVar ->
                onUpdateCollections(
                    collections.map { c ->
                        if (c.id == activeCollection.id) c.copy(variables = c.variables + newVar) else c
                    }
                )
                showNewVarDialog = false
            }
        )
    }

    editingVar?.let { target ->
        if (activeCollection != null) {
            VariableEditorDialog(
                initial = target,
                modes = activeCollection.modes,
                activeMode = activeCollection.activeMode,
                onDismiss = { editingVar = null },
                onSave = { updated ->
                    onUpdateCollections(
                        collections.map { c ->
                            if (c.id == activeCollection.id) {
                                c.copy(variables = c.variables.map { if (it.id == updated.id) updated else it })
                            } else c
                        }
                    )
                    editingVar = null
                }
            )
        }
    }

    if (showNewModeDialog && activeCollection != null) {
        AlertDialog(
            onDismissRequest = { showNewModeDialog = false },
            containerColor = palette.panel,
            title = { Text("Add Variable Mode", color = palette.textPrimary) },
            text = { GlassTextField(textInput, { textInput = it }, "e.g., High Contrast") },
            confirmButton = {
                TextButton(onClick = {
                    val m = textInput.trim()
                    if (m.isNotBlank() && m !in activeCollection.modes) {
                        onUpdateCollections(
                            collections.map { c ->
                                if (c.id == activeCollection.id) {
                                    c.copy(
                                        modes = c.modes + m,
                                        activeMode = m,
                                        variables = c.variables.map { v ->
                                            v.copy(valuesByMode = v.valuesByMode + (m to v.valueForMode(c.activeMode)))
                                        }
                                    )
                                } else c
                            }
                        )
                    }
                    showNewModeDialog = false
                }) { Text("Add", color = palette.primaryBright) }
            },
            dismissButton = {
                TextButton(onClick = { showNewModeDialog = false }) { Text("Cancel", color = palette.textMuted) }
            }
        )
    }

    if (showNewCollectionDialog) {
        AlertDialog(
            onDismissRequest = { showNewCollectionDialog = false },
            containerColor = palette.panel,
            title = { Text("New Collection", color = palette.textPrimary) },
            text = { GlassTextField(textInput, { textInput = it }, "e.g., Spacing / Mobile") },
            confirmButton = {
                TextButton(onClick = {
                    val name = textInput.trim().ifBlank { "Collection ${collections.size + 1}" }
                    val col = VariableCollection(name = name, modes = listOf("Dark", "Light"), activeMode = "Dark")
                    onUpdateCollections(collections + col)
                    selectedColId = col.id
                    showNewCollectionDialog = false
                }) { Text("Create", color = palette.primaryBright) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCollectionDialog = false }) { Text("Cancel", color = palette.textMuted) }
            }
        )
    }
}

@Composable
private fun VariableRowCard(
    variable: DesignVariable,
    modeValue: String,
    hasSelection: Boolean,
    onApply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalStudioPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.chip.copy(alpha = 0.65f))
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onEdit)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Leading swatch / type glyph
        when (variable.type) {
            VariableType.COLOR -> Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(parseHexColor(modeValue, palette.primary))
                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            )
            VariableType.NUMBER -> Box(
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(AccentCyan.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) { Text("#", color = AccentCyan, fontWeight = FontWeight.Bold) }
            VariableType.STRING -> Box(
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(palette.primary.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) { Text("T", color = palette.primaryBright, fontWeight = FontWeight.Bold) }
            VariableType.BOOLEAN -> Box(
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(AccentEmerald.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) { Text(if (modeValue.equals("true", true)) "✓" else "✕", color = AccentEmerald, fontWeight = FontWeight.Bold) }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                variable.name,
                color = palette.textPrimary,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                modeValue,
                color = palette.textMuted,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (hasSelection) {
            IconButton(onClick = onApply, modifier = Modifier.testTag("apply_var_${variable.id}")) {
                Icon(Icons.Default.Link, contentDescription = "Apply variable to selected layer", tint = AccentCyan, modifier = Modifier.size(18.dp))
            }
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = "Edit variable", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete variable", tint = AccentRose, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun VariableEditorDialog(
    initial: DesignVariable?,
    modes: List<String>,
    activeMode: String,
    onDismiss: () -> Unit,
    onSave: (DesignVariable) -> Unit
) {
    val palette = LocalStudioPalette.current
    var name by remember { mutableStateOf(initial?.name ?: "brand/new_token") }
    var type by remember { mutableStateOf(initial?.type ?: VariableType.COLOR) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var value by remember {
        mutableStateOf(
            initial?.valueForMode(activeMode) ?: when (type) {
                VariableType.COLOR -> "#8B5CF6"
                VariableType.NUMBER -> "16"
                VariableType.STRING -> "Label"
                VariableType.BOOLEAN -> "true"
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (initial == null) "Create Variable" else "Edit Variable", color = palette.textPrimary)
                StatusPill(activeMode.uppercase(), palette.secondary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(name, { name = it }, "Variable name (e.g., color/accent)")
                if (initial == null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(VariableType.entries) { vt ->
                            GlassChip(vt.label, type == vt, {
                                type = vt
                                value = when (vt) {
                                    VariableType.COLOR -> "#8B5CF6"
                                    VariableType.NUMBER -> "16"
                                    VariableType.STRING -> "Label"
                                    VariableType.BOOLEAN -> "true"
                                }
                            })
                        }
                    }
                }
                when (type) {
                    VariableType.COLOR -> {
                        GlassTextField(value, { value = it }, "#RRGGBB")
                        ColorPaletteRow(selectedHex = value, onSelectHex = { value = it })
                    }
                    VariableType.BOOLEAN -> {
                        val isTrue = value.equals("true", true)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Value for $activeMode", color = palette.textSecondary)
                            Switch(
                                checked = isTrue,
                                onCheckedChange = { value = it.toString() },
                                colors = SwitchDefaults.colors(checkedTrackColor = palette.primary)
                            )
                        }
                    }
                    else -> GlassTextField(value, { value = it }, if (type == VariableType.NUMBER) "Numeric value" else "Text value")
                }
                GlassTextField(desc, { desc = it }, "Description (optional)")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val baseMap = initial?.valuesByMode?.toMutableMap() ?: modes.associateWith { value }.toMutableMap()
                baseMap[activeMode] = value.trim()
                onSave(
                    DesignVariable(
                        id = initial?.id ?: newId("var"),
                        name = name.trim().ifBlank { "token" },
                        type = type,
                        valuesByMode = baseMap,
                        description = desc.trim()
                    )
                )
            }) { Text("Save", color = palette.primaryBright) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textMuted) }
        }
    )
}
