package com.example.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiConnectionTestResult
import com.example.ai.AiProviderPresets
import com.example.ai.CustomAiClient
import com.example.core_ui.ColorPaletteRow
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassContainer
import com.example.core_ui.GlassDivider
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.LabeledSlider
import com.example.core_ui.SectionHeader
import com.example.core_ui.StatusPill
import com.example.filemanager.BitmapMemoryCache
import com.example.filemanager.EditorPreferences
import com.example.filemanager.StudioFileManager
import com.example.memory_manager.AdaptiveMemoryManager
import com.example.memory_manager.RamTier
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.LocalStudioPalette
import com.example.ui.theme.StudioBuiltInFonts
import com.example.ui.theme.StudioThemePresets
import com.example.ui.theme.resolveFontFamily
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: EditorPreferences,
    projectCount: Int,
    assetCount: Int,
    onBack: () -> Unit,
    onSaveAiConfig: (
        mode: String,
        providerPreset: String,
        baseUrl: String,
        apiKey: String,
        model: String,
        useTemperature: Boolean,
        temperature: Float,
        useMaxTokens: Boolean,
        maxTokens: Int,
        systemPrompt: String
    ) -> Unit,
    onSaveFetchedModels: (List<String>) -> Unit,
    onSetAppTheme: (String) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleSnap: () -> Unit,
    onToggleRulers: () -> Unit,
    onToggleSmartGuides: () -> Unit,
    onToggleFrameLabels: () -> Unit,
    onToggleAutoSave: () -> Unit,
    onSetGridSize: (Int) -> Unit,
    onSetGridStyle: (String) -> Unit,
    onSetCanvasBg: (String) -> Unit,
    onSetDefaultExport: (String, Int) -> Unit,
    onSetRamProfile: (String) -> Unit = {},
    onClearCache: () -> Unit,
    onResetAll: () -> Unit,
    onToast: (String) -> Unit
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) } // 0=AI Models, 1=Theme & UX, 2=Fonts & Export, 3=Studio

    // Editable AI form buffers synced safely from persisted DataStore preferences
    var isDirty by remember { mutableStateOf(false) }
    var aiMode by remember { mutableStateOf(preferences.aiMode) }
    var providerPreset by remember { mutableStateOf(preferences.aiProviderPreset) }
    var baseUrl by remember { mutableStateOf(preferences.aiBaseUrl) }
    var apiKey by remember { mutableStateOf(preferences.aiApiKey) }
    var model by remember { mutableStateOf(preferences.aiModel) }
    var useTemperature by remember { mutableStateOf(preferences.aiUseTemperature) }
    var temperature by remember { mutableFloatStateOf(preferences.aiTemperature) }
    var useMaxTokens by remember { mutableStateOf(preferences.aiUseMaxTokens) }
    var maxTokens by remember { mutableFloatStateOf(preferences.aiMaxTokens.toFloat()) }
    var systemPrompt by remember { mutableStateOf(preferences.aiSystemPrompt) }
    var showApiKey by remember { mutableStateOf(false) }

    var fetchingModels by remember { mutableStateOf(false) }
    var testingConnection by remember { mutableStateOf(false) }
    var modelFilter by remember { mutableStateOf("") }
    var testResult by remember { mutableStateOf<AiConnectionTestResult?>(null) }
    var fetchError by remember { mutableStateOf<String?>(null) }
    var fetchedModels by remember { mutableStateOf(preferences.aiFetchedModels) }
    var showResetDialog by remember { mutableStateOf(false) }

    val fontVersion by StudioFileManager.fontVersion
    val customFonts = remember(fontVersion) { StudioFileManager.listCustomFontNames() }

    // Keep form synced whenever DataStore finishes loading saved values (unless user has unsaved edits)
    LaunchedEffect(
        preferences.aiMode,
        preferences.aiProviderPreset,
        preferences.aiBaseUrl,
        preferences.aiApiKey,
        preferences.aiModel,
        preferences.aiUseTemperature,
        preferences.aiTemperature,
        preferences.aiUseMaxTokens,
        preferences.aiMaxTokens,
        preferences.aiSystemPrompt
    ) {
        if (!isDirty) {
            aiMode = preferences.aiMode
            providerPreset = preferences.aiProviderPreset
            baseUrl = preferences.aiBaseUrl
            apiKey = preferences.aiApiKey
            model = preferences.aiModel
            useTemperature = preferences.aiUseTemperature
            temperature = preferences.aiTemperature
            useMaxTokens = preferences.aiUseMaxTokens
            maxTokens = preferences.aiMaxTokens.toFloat()
            systemPrompt = preferences.aiSystemPrompt
        }
    }

    LaunchedEffect(preferences.aiFetchedModels) {
        if (preferences.aiFetchedModels.isNotEmpty() && fetchedModels.isEmpty()) {
            fetchedModels = preferences.aiFetchedModels
        }
    }

    val fontImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StudioFileManager.importFontFromUri(context, uri)
                if (res != null) {
                    onToast("Imported font: ${res.name}")
                } else {
                    onToast("Invalid font file. Please pick a .ttf or .otf file.")
                }
            }
        }
    }

    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.background, palette.backgroundBottom)))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header
            GlassContainer(
                shape = RoundedCornerShape(20.dp),
                elevated = true,
                tint = palette.panelGlass,
                borderColor = palette.border
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        GlassIconButton(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "Back to home",
                            onBack,
                            tint = palette.textPrimary,
                            testTag = "settings_back_btn"
                        )
                        Icon(Icons.Default.Settings, null, tint = palette.primaryBright, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Studio Settings", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("AI Models · Themes · Fonts · UX", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    StatusPill(
                        if (aiMode == "CUSTOM_OPENAI" && model.isNotBlank()) "CUSTOM AI" else "PREVIEW AI",
                        if (aiMode == "CUSTOM_OPENAI") palette.secondary else AccentAmber
                    )
                }
            }

            // Tab Bar
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf("AI Models", "Theme & UX", "Fonts & Export", "Studio")
                items(tabs.indices.toList()) { i ->
                    GlassChip(
                        tabs[i],
                        activeTab == i,
                        { activeTab = i },
                        accent = palette.primary,
                        testTag = "settings_tab_$i"
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    // ===== 0. AI MODELS & CUSTOM FETCH =====
                    0 -> {
                        item {
                            GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Default.AutoAwesome, null, tint = palette.primaryBright, modifier = Modifier.size(18.dp))
                                            Text("AI Engine Mode", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                        }
                                        StatusPill(if (aiMode == "CUSTOM_OPENAI") "LIVE API" else "LOCAL", if (aiMode == "CUSTOM_OPENAI") AccentEmerald else AccentAmber)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        GlassChip("Preview (Built-in)", aiMode == "PREVIEW", { aiMode = "PREVIEW"; isDirty = true }, Modifier.weight(1f), accent = palette.primary)
                                        GlassChip("Custom AI Model", aiMode == "CUSTOM_OPENAI", { aiMode = "CUSTOM_OPENAI"; isDirty = true }, Modifier.weight(1f), accent = palette.primary)
                                    }
                                    Text(
                                        if (aiMode == "PREVIEW") {
                                            "Runs offline preview generators + real local WCAG 2.1 contrast audits. Switch to Custom AI Model to connect OpenRouter, OpenAI, Gemini, Groq, Ollama, LM Studio, or any OpenAI-compatible URL."
                                        } else {
                                            "Calls your own OpenAI-compatible endpoint directly from device. API keys are saved only in app-private DataStore on this device."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }

                        if (aiMode == "CUSTOM_OPENAI") {
                            item {
                                GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SectionHeader("Provider Preset")
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(AiProviderPresets.all) { preset ->
                                                GlassChip(
                                                    preset.name,
                                                    providerPreset == preset.name,
                                                    {
                                                        isDirty = true
                                                        providerPreset = preset.name
                                                        if (preset.baseUrl.isNotBlank()) baseUrl = preset.baseUrl
                                                        if (preset.defaultModel.isNotBlank()) model = preset.defaultModel
                                                        fetchError = null
                                                        testResult = null
                                                    },
                                                    accent = palette.primary
                                                )
                                            }
                                        }

                                        SectionHeader("API Base URL")
                                        GlassTextField(
                                            value = baseUrl,
                                            onValueChange = { baseUrl = it; isDirty = true },
                                            placeholder = "https://openrouter.ai/api/v1",
                                            monospace = true
                                        )

                                        SectionHeader("API Key (Optional for Ollama / Local)")
                                        OutlinedTextField(
                                            value = apiKey,
                                            onValueChange = { apiKey = it; isDirty = true },
                                            singleLine = true,
                                            placeholder = { Text("sk-...", color = palette.textMuted.copy(alpha = 0.6f)) },
                                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                            trailingIcon = {
                                                GlassIconButton(
                                                    icon = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = "Toggle key visibility",
                                                    onClick = { showApiKey = !showApiKey },
                                                    tint = palette.textMuted
                                                )
                                            },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = palette.primary,
                                                unfocusedBorderColor = palette.border,
                                                focusedContainerColor = palette.input,
                                                unfocusedContainerColor = palette.input,
                                                focusedTextColor = palette.textPrimary,
                                                unfocusedTextColor = palette.textPrimary
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        SectionHeader("Custom Model ID")
                                        GlassTextField(
                                            value = model,
                                            onValueChange = { model = it; isDirty = true },
                                            placeholder = "e.g. openai/gpt-4o-mini or llama3.2",
                                            monospace = true
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            GlassChip(
                                                label = if (fetchingModels) "Fetching..." else "Fetch Models",
                                                selected = true,
                                                leadingIcon = Icons.Default.CloudDownload,
                                                accent = palette.secondary,
                                                onClick = {
                                                    if (!fetchingModels) {
                                                        scope.launch {
                                                            fetchingModels = true
                                                            fetchError = null
                                                            val res = CustomAiClient.fetchAvailableModels(baseUrl, apiKey)
                                                            res.onSuccess { list ->
                                                                fetchedModels = list
                                                                onSaveFetchedModels(list)
                                                                if (model.isBlank() && list.isNotEmpty()) {
                                                                    model = list.first()
                                                                    isDirty = true
                                                                }
                                                                onToast("Fetched ${list.size} models!")
                                                            }.onFailure { err ->
                                                                fetchError = err.message ?: "Failed to fetch models"
                                                                onToast("Fetch failed")
                                                            }
                                                            fetchingModels = false
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                testTag = "fetch_models_btn"
                                            )
                                            GlassChip(
                                                label = if (testingConnection) "Testing..." else "Test Ping",
                                                selected = false,
                                                leadingIcon = Icons.Default.Refresh,
                                                accent = AccentEmerald,
                                                onClick = {
                                                    if (!testingConnection) {
                                                        scope.launch {
                                                            testingConnection = true
                                                            testResult = CustomAiClient.testConnection(baseUrl, apiKey, model)
                                                            testingConnection = false
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                testTag = "test_ai_btn"
                                            )
                                        }

                                        if (fetchingModels || testingConnection) {
                                            Box(modifier = Modifier.fillMaxWidth().padding(4.dp), contentAlignment = Alignment.Center) {
                                                CircularProgressIndicator(color = palette.secondary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            }
                                        }

                                        fetchError?.let { err ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AccentRose.copy(alpha = 0.14f))
                                                    .border(1.dp, AccentRose.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                                    .padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Warning, null, tint = AccentRose, modifier = Modifier.size(16.dp))
                                                Text(err, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                            }
                                        }

                                        testResult?.let { tr ->
                                            val col = if (tr.ok) AccentEmerald else AccentRose
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(col.copy(alpha = 0.14f))
                                                    .border(1.dp, col.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                                    .padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(if (tr.ok) Icons.Default.CheckCircle else Icons.Default.Warning, null, tint = col, modifier = Modifier.size(16.dp))
                                                Text("${tr.message} (${tr.latencyMs}ms)", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                            }
                                        }

                                        if (fetchedModels.isNotEmpty()) {
                                            GlassDivider()
                                            SectionHeader("Fetched Models (${fetchedModels.size})")
                                            GlassTextField(modelFilter, { modelFilter = it }, "Search fetched models...")
                                            val shown = fetchedModels
                                                .filter { modelFilter.isBlank() || it.contains(modelFilter, ignoreCase = true) }
                                                .take(40)
                                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                shown.forEach { mId ->
                                                    val isSel = mId == model
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(if (isSel) palette.primary.copy(alpha = 0.24f) else palette.chip.copy(alpha = 0.6f))
                                                            .border(1.dp, if (isSel) palette.primary else palette.border, RoundedCornerShape(10.dp))
                                                            .clickable { model = mId; isDirty = true }
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            mId,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (isSel) palette.textPrimary else palette.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (isSel) StatusPill("ACTIVE", palette.secondary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SectionHeader("Optional Model Parameters")
                                        Text(
                                            "Leave Temperature & Max Tokens OFF for reasoning models (o1, o3, gpt-5, custom endpoints) that reject those parameters.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                        SettingsToggleRow("Send Temperature", useTemperature) {
                                            useTemperature = it; isDirty = true
                                        }
                                        if (useTemperature) {
                                            LabeledSlider("Temperature", temperature, 0f..2f, { temperature = it; isDirty = true }, String.format("%.2f", temperature))
                                        }
                                        SettingsToggleRow("Send Max Tokens", useMaxTokens) {
                                            useMaxTokens = it; isDirty = true
                                        }
                                        if (useMaxTokens) {
                                            LabeledSlider("Max Tokens", maxTokens, 64f..4096f, { maxTokens = it; isDirty = true }, "${maxTokens.roundToInt()}")
                                        }
                                        GlassDivider()
                                        SectionHeader("System Prompt")
                                        GlassTextField(
                                            value = systemPrompt,
                                            onValueChange = { systemPrompt = it; isDirty = true },
                                            placeholder = "System instructions...",
                                            singleLine = false
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            GlassChip(
                                label = "Save AI Configuration",
                                selected = true,
                                leadingIcon = Icons.Default.Save,
                                accent = AccentEmerald,
                                onClick = {
                                    onSaveAiConfig(
                                        aiMode,
                                        providerPreset,
                                        baseUrl,
                                        apiKey,
                                        model,
                                        useTemperature,
                                        temperature,
                                        useMaxTokens,
                                        maxTokens.roundToInt(),
                                        systemPrompt
                                    )
                                    isDirty = false
                                    onToast(if (aiMode == "CUSTOM_OPENAI") "Saved custom model: $model" else "Switched to Preview AI")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "save_ai_config_btn"
                            )
                        }
                    }

                    // ===== 1. THEME & CANVAS UX =====
                    1 -> {
                        item {
                            GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Palette, null, tint = palette.primaryBright, modifier = Modifier.size(18.dp))
                                        SectionHeader("Studio App Theme")
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StudioThemePresets.all.chunked(2).forEach { pair ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                pair.forEach { t ->
                                                    val isSel = preferences.appTheme == t.id
                                                    Row(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(if (isSel) t.primary.copy(alpha = 0.22f) else palette.chip.copy(alpha = 0.55f))
                                                            .border(if (isSel) 1.5.dp else 1.dp, if (isSel) t.primary else palette.border, RoundedCornerShape(14.dp))
                                                            .clickable {
                                                                onSetAppTheme(t.id)
                                                                onToast("Theme: ${t.name}")
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .clip(CircleShape)
                                                                .background(Brush.linearGradient(listOf(t.primary, t.secondary)))
                                                                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (isSel) {
                                                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                            }
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(t.name, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text(if (t.isDark) "Dark" else "Light", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeader("Grid Style & Size")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        listOf("DOTS" to "Dots", "LINES" to "Lines", "CROSS" to "Cross").forEach { (id, lbl) ->
                                            GlassChip(lbl, preferences.gridStyle == id, { onSetGridStyle(id) }, Modifier.weight(1f), accent = palette.primary)
                                        }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf(4, 8, 12, 16, 24, 32)) { sz ->
                                            GlassChip("${sz}dp", preferences.gridSize == sz, { onSetGridSize(sz) }, accent = palette.primary)
                                        }
                                    }
                                    SectionHeader("Canvas Background Color")
                                    ColorPaletteRow(
                                        selectedHex = preferences.canvasBgHex,
                                        onSelectHex = { onSetCanvasBg(it) },
                                        extraHexes = listOf("#101018", "#0A0A0F", "#151722", "#1B1829", "#0D161A", "#F1F5F9", "#FFFFFF")
                                    )
                                }
                            }
                        }

                        item {
                            GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    SectionHeader("Editor UX & Guides")
                                    SettingsToggleRow("Show Grid", preferences.showGrid) { onToggleGrid() }
                                    SettingsToggleRow("Snap to Grid", preferences.snapToGrid) { onToggleSnap() }
                                    SettingsToggleRow("Show Rulers", preferences.showRulers) { onToggleRulers() }
                                    SettingsToggleRow("Smart Alignment Guides", preferences.showSmartGuides) { onToggleSmartGuides() }
                                    SettingsToggleRow("Show Frame Labels", preferences.showFrameLabels) { onToggleFrameLabels() }
                                    SettingsToggleRow("Auto-Save Changes", preferences.autoSaveEnabled) { onToggleAutoSave() }
                                }
                            }
                        }
                    }

                    // ===== 2. FONTS & EXPORT =====
                    2 -> {
                        item {
                            GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Font Library (${StudioBuiltInFonts.size + customFonts.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary
                                        )
                                        GlassChip(
                                            label = "Add .TTF/.OTF",
                                            selected = true,
                                            leadingIcon = Icons.Default.FontDownload,
                                            onClick = { fontImporter.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*")) },
                                            accent = palette.secondary,
                                            testTag = "import_font_settings_btn"
                                        )
                                    }
                                    if (customFonts.isNotEmpty()) {
                                        SectionHeader("Imported Custom Fonts (${customFonts.size})")
                                        customFonts.forEach { fam ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(AccentEmerald.copy(alpha = 0.1f))
                                                    .border(1.dp, AccentEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = fam,
                                                        fontFamily = resolveFontFamily(fam) { StudioFileManager.getCustomFontFamily(it) },
                                                        fontSize = 15.sp,
                                                        color = palette.textPrimary
                                                    )
                                                    Text(
                                                        text = "Aa Bb Cc 123 · Custom font ready on canvas",
                                                        fontFamily = resolveFontFamily(fam) { StudioFileManager.getCustomFontFamily(it) },
                                                        fontSize = 11.sp,
                                                        color = palette.textMuted
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    if (StudioFileManager.deleteCustomFont(context, fam)) {
                                                        onToast("Deleted font: $fam")
                                                    }
                                                }) {
                                                    Icon(Icons.Default.Delete, "Delete font $fam", tint = AccentRose, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                        GlassDivider()
                                    }
                                    SectionHeader("Bundled Studio Fonts")
                                    StudioBuiltInFonts.forEach { fam ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.chip.copy(alpha = 0.55f))
                                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = fam,
                                                    fontFamily = resolveFontFamily(fam),
                                                    fontSize = 15.sp,
                                                    color = palette.textPrimary
                                                )
                                                Text(
                                                    text = "Aa Bb Cc 123 · The quick glass fox",
                                                    fontFamily = resolveFontFamily(fam),
                                                    fontSize = 11.sp,
                                                    color = palette.textMuted
                                                )
                                            }
                                            StatusPill("BUNDLED", palette.primaryBright)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeader("Default Export Format")
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf("PNG", "JPG", "WEBP", "SVG", "PDF", "JSON", "ZIP")) { fmt ->
                                            GlassChip(fmt, preferences.defaultExportFormat == fmt, { onSetDefaultExport(fmt, preferences.defaultExportScale) }, accent = palette.primary)
                                        }
                                    }
                                    SectionHeader("Default Resolution Scale")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(1, 2, 3).forEach { s ->
                                            GlassChip("${s}x", preferences.defaultExportScale == s, { onSetDefaultExport(preferences.defaultExportFormat, s) }, Modifier.weight(1f), accent = palette.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ===== 3. STUDIO & DATA =====
                    3 -> {
                        item {
                            GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeader("Workspace Summary")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        StatBox("Projects", "$projectCount", palette.primaryBright, Modifier.weight(1f))
                                        StatBox("Assets", "$assetCount", palette.secondary, Modifier.weight(1f))
                                        StatBox("Fonts", "${StudioBuiltInFonts.size + customFonts.size}", AccentEmerald, Modifier.weight(1f))
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("PixelForge Studio v1.2 · Multi-Theme Glass Engine · 8 Code Targets", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                }
                            }
                        }

                        item {
                            val memSnap = remember(preferences.ramProfile) {
                                AdaptiveMemoryManager.refresh(context, BitmapMemoryCache.usedKb())
                            }
                            GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SectionHeader("Adaptive RAM Engine")
                                        StatusPill(memSnap.activeTier.shortTag, AccentCyan)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        StatBox("Total RAM", "${String.format("%.1f", memSnap.totalRamMb / 1024f)}G", palette.primaryBright, Modifier.weight(1f))
                                        StatBox("Free RAM", "${String.format("%.1f", memSnap.availableRamMb / 1024f)}G", AccentEmerald, Modifier.weight(1f))
                                        StatBox("Cache", "${memSnap.cacheUsagePercent}%", AccentAmber, Modifier.weight(1f))
                                    }
                                    Text(
                                        "${memSnap.activeTier.description} Preview cap: ${memSnap.activeTier.previewMaxDim}px · Cache limit: ${memSnap.cacheLimitKb / 1024}MB.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item {
                                            GlassChip("Auto", preferences.ramProfile == "auto", { onSetRamProfile("auto") }, accent = palette.primary)
                                        }
                                        items(RamTier.entries) { tier ->
                                            GlassChip(
                                                tier.shortTag,
                                                preferences.ramProfile == tier.id,
                                                { onSetRamProfile(tier.id) },
                                                accent = palette.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            GlassContainer(shape = RoundedCornerShape(20.dp), tint = palette.panelGlass, borderColor = palette.border) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeader("Maintenance")
                                    GlassChip(
                                        label = "Clear Image Memory Cache",
                                        selected = false,
                                        leadingIcon = Icons.Default.DeleteSweep,
                                        accent = palette.secondary,
                                        onClick = onClearCache,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    GlassChip(
                                        label = "Reset All Settings to Default",
                                        selected = false,
                                        leadingIcon = Icons.Default.Refresh,
                                        accent = AccentRose,
                                        onClick = { showResetDialog = true },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = palette.panel,
            title = { Text("Reset Settings?", color = palette.textPrimary) },
            text = { Text("This clears AI config and resets theme, grid, rulers, and export defaults. Your saved projects will NOT be deleted.", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    onResetAll()
                    isDirty = false
                    aiMode = "PREVIEW"
                    providerPreset = "OpenRouter"
                    baseUrl = "https://openrouter.ai/api/v1"
                    apiKey = ""
                    model = "openai/gpt-4o-mini"
                    useTemperature = false
                    useMaxTokens = false
                    fetchedModels = emptyList()
                }) { Text("Reset", color = AccentRose) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel", color = palette.textMuted) }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalStudioPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.primary,
                uncheckedTrackColor = palette.chip
            )
        )
    }
}

@Composable
private fun StatBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.chip.copy(alpha = 0.6f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
    }
}
