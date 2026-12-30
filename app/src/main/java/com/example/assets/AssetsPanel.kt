package com.example.assets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Polyline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.model.newId
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassDivider
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.IconRegistry
import com.example.core_ui.SectionHeader
import com.example.database.AssetEntity
import com.example.filemanager.BitmapMemoryCache
import com.example.filemanager.StudioFileManager
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.StudioBuiltInFonts
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.resolveFontFamily
import kotlinx.coroutines.launch

@Composable
fun AssetsPanel(
    assets: List<AssetEntity>,
    hasSelectedImageNode: Boolean,
    onAddAssetRecord: (AssetEntity) -> Unit,
    onDeleteAssetRecord: (String) -> Unit,
    onInsertImageAsset: (AssetEntity) -> Unit,
    onReplaceSelectedImage: (AssetEntity) -> Unit,
    onInsertSvgAsset: (AssetEntity) -> Unit,
    onInsertIcon: (String) -> Unit,
    onToast: (String) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StudioFileManager.importImageFromUri(context, uri)
                if (res != null) {
                    val entity = AssetEntity(
                        id = newId("img"),
                        name = res.name,
                        kind = "IMAGE",
                        filePath = res.filePath,
                        mimeType = "image/png",
                        widthPx = res.widthPx,
                        heightPx = res.heightPx,
                        sizeBytes = res.sizeBytes
                    )
                    onAddAssetRecord(entity)
                    onToast("Imported ${res.name}")
                } else {
                    onToast("Could not import image")
                }
            }
        }
    }

    val svgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StudioFileManager.importSvgFromUri(context, uri)
                if (res != null) {
                    onAddAssetRecord(
                        AssetEntity(
                            id = newId("svg"),
                            name = res.name,
                            kind = "SVG",
                            filePath = res.pathData,
                            mimeType = "image/svg+xml",
                            widthPx = 24,
                            heightPx = 24,
                            sizeBytes = res.sizeBytes
                        )
                    )
                    onToast("Imported SVG: ${res.name}")
                }
            }
        }
    }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StudioFileManager.importFontFromUri(context, uri)
                if (res != null) {
                    onAddAssetRecord(
                        AssetEntity(
                            id = newId("fnt"),
                            name = res.name,
                            kind = "FONT",
                            filePath = res.filePath,
                            mimeType = "font/ttf",
                            sizeBytes = res.sizeBytes
                        )
                    )
                    onToast("Loaded font: ${res.name}")
                } else {
                    onToast("Invalid font file. Please choose a .ttf or .otf file.")
                }
            }
        }
    }
    val fontVersion by StudioFileManager.fontVersion
    val liveCustomFontNames = remember(fontVersion) { StudioFileManager.listCustomFontNames() }

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Asset Manager", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            if (onClose != null) GlassIconButton(Icons.Default.Close, "Close assets", onClose)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Images", "Icons", "SVG", "Fonts").forEachIndexed { idx, lbl ->
                GlassChip(lbl, tab == idx, { tab = idx }, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        GlassTextField(search, { search = it }, "Search assets...")
        Spacer(Modifier.height(8.dp))
        GlassDivider()

        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Spacer(Modifier.height(2.dp)) }

            when (tab) {
                0 -> {
                    item {
                        GlassChip(
                            label = "Import Image (Photo Picker)",
                            selected = true,
                            leadingIcon = Icons.Default.AddPhotoAlternate,
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val images = assets.filter { it.kind == "IMAGE" && it.name.contains(search, ignoreCase = true) }
                    items(images.chunked(2)) { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { asset ->
                                val bmp = remember(asset.filePath) {
                                    BitmapMemoryCache.loadOptimized(context, asset.filePath, maxDim = 420)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SurfaceChip.copy(alpha = 0.65f))
                                        .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (hasSelectedImageNode) onReplaceSelectedImage(asset)
                                            else onInsertImageAsset(asset)
                                        }
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = asset.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(8.dp)).background(SurfaceChip))
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(asset.name, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1)
                                            Text(
                                                if (hasSelectedImageNode) "Tap to replace" else "${asset.widthPx}×${asset.heightPx}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (hasSelectedImageNode) AccentCyan else TextMuted
                                            )
                                        }
                                        if (!asset.isBundled) {
                                            IconButton(onClick = { onDeleteAssetRecord(asset.id) }) {
                                                Icon(Icons.Default.Delete, "Delete asset", tint = AccentRose, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                1 -> {
                    val filtered = IconRegistry.names.filter { it.contains(search, ignoreCase = true) }
                    item { SectionHeader("Material Symbol Icons (${filtered.size})") }
                    items(filtered.chunked(4)) { rowIcons ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowIcons.forEach { name ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SurfaceChip.copy(alpha = 0.65f))
                                        .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                        .clickable { onInsertIcon(name) }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(IconRegistry.get(name), contentDescription = name, tint = TextPrimary, modifier = Modifier.size(20.dp))
                                    Text(name.take(7), style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
                                }
                            }
                            repeat(4 - rowIcons.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }

                2 -> {
                    item {
                        GlassChip(
                            label = "Import SVG File",
                            selected = true,
                            leadingIcon = Icons.Default.Polyline,
                            onClick = { svgPicker.launch(arrayOf("image/svg+xml", "text/xml", "*/*")) },
                            modifier = Modifier.fillMaxWidth(),
                            accent = AccentCyan
                        )
                    }
                    val svgs = assets.filter { it.kind == "SVG" && it.name.contains(search, ignoreCase = true) }
                    items(svgs, key = { it.id }) { svg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceChip.copy(alpha = 0.65f))
                                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                .clickable { onInsertSvgAsset(svg) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(svg.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("Tap to insert SVG path", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
                            }
                            if (!svg.isBundled) {
                                IconButton(onClick = { onDeleteAssetRecord(svg.id) }) {
                                    Icon(Icons.Default.Delete, "Delete SVG", tint = AccentRose, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        GlassChip(
                            label = "Import Custom Font (.TTF / .OTF)",
                            selected = true,
                            leadingIcon = Icons.Default.FontDownload,
                            onClick = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (liveCustomFontNames.isNotEmpty()) {
                        item { SectionHeader("Imported Custom Fonts (${liveCustomFontNames.size})") }
                        items(liveCustomFontNames, key = { "cf_$it" }) { fontName ->
                            val matchingEntity = assets.firstOrNull { it.kind == "FONT" && it.name.equals(fontName, ignoreCase = true) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AccentEmerald.copy(alpha = 0.1f))
                                    .border(1.dp, AccentEmerald.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        fontName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = resolveFontFamily(fontName) { StudioFileManager.getCustomFontFamily(it) },
                                        color = TextPrimary
                                    )
                                    Text(
                                        "Aa Bb 123 · Custom",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = resolveFontFamily(fontName) { StudioFileManager.getCustomFontFamily(it) },
                                        color = TextMuted
                                    )
                                }
                                IconButton(onClick = {
                                    StudioFileManager.deleteCustomFont(context, fontName)
                                    matchingEntity?.let { onDeleteAssetRecord(it.id) }
                                    onToast("Deleted font: $fontName")
                                }) {
                                    Icon(Icons.Default.Delete, "Delete font", tint = AccentRose, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    item { SectionHeader("Bundled Studio Fonts (${StudioBuiltInFonts.size})") }
                    items(StudioBuiltInFonts) { f ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SurfaceChip.copy(alpha = 0.55f)).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                f,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = resolveFontFamily(f),
                                color = TextPrimary
                            )
                            Text("Bundled", style = MaterialTheme.typography.labelSmall, color = AccentVioletBright)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
