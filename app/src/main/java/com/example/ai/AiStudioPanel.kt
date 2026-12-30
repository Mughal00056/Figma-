package com.example.ai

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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.core.model.ColorToken
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassDivider
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.SectionHeader
import com.example.core_ui.StatusPill
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch

@Composable
fun AiStudioPanel(
    document: DesignDocument,
    selectedNode: DesignNode?,
    aiRepo: AiStudioRepository,
    onInsertGeneratedFrame: (DesignNode, List<DesignNode>) -> Unit,
    onApplyCopyToSelected: (String) -> Unit,
    onApplyPaletteTokens: (List<ColorToken>) -> Unit,
    onFixContrast: (nodeId: String, hex: String) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) } // 0=Generate, 1=Copy, 2=Audit, 3=Palette, 4=Chat
    var busy by remember { mutableStateOf(false) }

    var uiPrompt by remember { mutableStateOf("Modern login screen") }
    var palettePrompt by remember { mutableStateOf("Ocean cyan glass") }
    var generatedPalette by remember { mutableStateOf<AiPaletteSuggestion?>(null) }
    var auditResults by remember { mutableStateOf<List<AiCritiqueItem>>(emptyList()) }
    var copyOutput by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    val chatMessages = remember { mutableStateListOf<AiChatMessage>() }

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentVioletBright, modifier = Modifier.size(18.dp))
                Text("AI Design Studio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                StatusPill(aiRepo.activeBadgeLabel, if (aiRepo.isLiveCloudAi) AccentCyan else AccentAmber)
            }
            if (onClose != null) GlassIconButton(Icons.Default.Close, "Close AI Studio", onClose)
        }

        // Transparent notice when using local preview mode (configure custom AI in Home Settings)
        if (!aiRepo.isLiveCloudAi) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AccentAmber.copy(alpha = 0.12f))
                    .border(1.dp, AccentAmber.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(15.dp))
                Text(
                    "Preview mode + real local WCAG audit. Configure a custom AI model & fetch models in Home → Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val labels = listOf("UI Gen", "Copy", "Audit", "Palette", "Chat")
            items(labels.indices.toList()) { i ->
                GlassChip(labels[i], tab == i, { tab = i })
            }
        }
        Spacer(Modifier.height(8.dp))
        GlassDivider()

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(Modifier.height(2.dp)) }

                when (tab) {
                    // 1. Prompt -> UI Screen Generator
                    0 -> {
                        item {
                            SectionHeader("Prompt to Editable Frame")
                            GlassTextField(uiPrompt, { uiPrompt = it }, "Describe a screen (login, music, pricing, dashboard...)")
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Modern login screen", "Music player UI", "Pricing plans", "Analytics dashboard").forEach { preset ->
                                    item {
                                        GlassChip(preset, uiPrompt == preset, { uiPrompt = preset })
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            GlassChip(
                                label = if (busy) "Generating..." else "Generate Frame on Canvas",
                                selected = true,
                                leadingIcon = Icons.Default.AutoAwesome,
                                onClick = {
                                    if (!busy) {
                                        scope.launch {
                                            busy = true
                                            val xOff = 60f + document.activePage.rootIds.size * 440f
                                            val (frame, kids) = aiRepo.generateScreenLayout(uiPrompt, xOff)
                                            onInsertGeneratedFrame(frame, kids)
                                            busy = false
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // 2. UX Copywriter
                    1 -> {
                        item {
                            SectionHeader("UX Copy Rewriter")
                            Text(
                                text = selectedNode?.textStyle?.content?.let { "Selected: \"$it\"" }
                                    ?: "Select a Text or Button layer on canvas first.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedNode?.textStyle != null) AccentCyan else TextMuted
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("Punchy", "Friendly", "Minimal", "Pro").forEach { tone ->
                                    GlassChip(tone, false, {
                                        scope.launch {
                                            busy = true
                                            copyOutput = aiRepo.rewriteUxCopy(selectedNode?.textStyle?.content ?: "Continue", tone)
                                            busy = false
                                        }
                                    }, Modifier.weight(1f))
                                }
                            }
                            if (copyOutput.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SurfaceChip.copy(alpha = 0.7f)).border(1.dp, HairlineBorder, RoundedCornerShape(12.dp)).padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(copyOutput, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    GlassChip("Apply to Layer", true, { onApplyCopyToSelected(copyOutput) }, Modifier.fillMaxWidth(), accent = AccentEmerald)
                                }
                            }
                        }
                    }

                    // 3. Real WCAG Accessibility & Design Audit
                    2 -> {
                        item {
                            GlassChip(
                                label = "Run Live WCAG & Touch Audit",
                                selected = true,
                                leadingIcon = Icons.Default.CheckCircle,
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        auditResults = aiRepo.auditDesign(document)
                                        busy = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                accent = AccentCyan
                            )
                        }
                        items(auditResults) { item ->
                            val badgeColor = when (item.severity) {
                                "PASS" -> AccentEmerald
                                "WARN" -> AccentAmber
                                else -> AccentVioletBright
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SurfaceChip.copy(alpha = 0.6f)).border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(if (item.severity == "WARN") Icons.Default.Warning else Icons.Default.CheckCircle, null, tint = badgeColor, modifier = Modifier.size(16.dp))
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                }
                                Text(item.detail, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                if (item.nodeId != null && item.suggestedTextHex != null) {
                                    Spacer(Modifier.height(4.dp))
                                    GlassChip("Auto-Fix Contrast (${item.suggestedTextHex})", false, {
                                        onFixContrast(item.nodeId, item.suggestedTextHex)
                                    }, accent = AccentEmerald)
                                }
                            }
                        }
                    }

                    // 4. Palette Generator
                    3 -> {
                        item {
                            SectionHeader("Color Palette Generator")
                            GlassTextField(palettePrompt, { palettePrompt = it }, "e.g. ocean cyan, sunset warm, emerald...")
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Hyper Violet", "Ocean Cyan", "Sunset Warm", "Emerald Jade").forEach { p ->
                                    item { GlassChip(p, palettePrompt == p, { palettePrompt = p }) }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            GlassChip("Generate Tokens Palette", true, {
                                scope.launch {
                                    busy = true
                                    generatedPalette = aiRepo.generatePalette(palettePrompt)
                                    busy = false
                                }
                            }, Modifier.fillMaxWidth())
                        }
                        generatedPalette?.let { pal ->
                            item {
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(SurfaceChip.copy(alpha = 0.65f)).border(1.dp, HairlineBorder, RoundedCornerShape(14.dp)).padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(pal.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        pal.colors.forEach { c ->
                                            Box(modifier = Modifier.weight(1f).height(34.dp).clip(CircleShape).background(parseHexColor(c.hex)).border(1.dp, HairlineBorder, CircleShape))
                                        }
                                    }
                                    GlassChip("Apply to Design Tokens", true, { onApplyPaletteTokens(pal.colors) }, Modifier.fillMaxWidth(), accent = AccentCyan)
                                }
                            }
                        }
                    }

                    // 5. Design Chat
                    4 -> {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                GlassTextField(chatInput, { chatInput = it }, "Ask design question...", Modifier.weight(1f))
                                GlassIconButton(Icons.AutoMirrored.Filled.Send, "Send message", {
                                    val q = chatInput.trim()
                                    if (q.isNotEmpty() && !busy) {
                                        chatMessages.add(AiChatMessage(isUser = true, text = q))
                                        chatInput = ""
                                        scope.launch {
                                            busy = true
                                            val reply = aiRepo.chat(q, document)
                                            chatMessages.add(AiChatMessage(isUser = false, text = reply, isSampleNotice = !aiRepo.isLiveCloudAi))
                                            busy = false
                                        }
                                    }
                                }, selected = true)
                            }
                        }
                        items(chatMessages, key = { it.id }) { m ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (m.isUser) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (m.isUser) AccentViolet.copy(alpha = 0.3f) else SurfaceChip.copy(alpha = 0.8f))
                                        .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(m.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }

            if (busy) {
                Box(modifier = Modifier.align(Alignment.Center).clip(CircleShape).background(SurfaceChip).padding(12.dp)) {
                    CircularProgressIndicator(color = AccentVioletBright, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}
