package com.example.filemanager

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.font.FontFamily
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.memory_manager.AdaptiveMemoryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private val Context.studioPrefsDataStore by preferencesDataStore(name = "pixelforge_prefs")

data class EditorPreferences(
    val snapToGrid: Boolean = true,
    val showGrid: Boolean = true,
    val showRulers: Boolean = true,
    val showSmartGuides: Boolean = true,
    val showFrameLabels: Boolean = true,
    val gridSize: Int = 8,
    val gridStyle: String = "DOTS", // DOTS, LINES, CROSS
    val canvasBgHex: String = "#101018",
    val appTheme: String = "obsidian_violet",
    val lastOpenedProjectId: String = "",
    val autoSaveEnabled: Boolean = true,
    val defaultExportFormat: String = "PNG",
    val defaultExportScale: Int = 2,
    // Custom AI Model Configuration (user-supplied endpoint; never hardcoded)
    val aiMode: String = "PREVIEW", // PREVIEW or CUSTOM_OPENAI
    val aiProviderPreset: String = "OpenRouter",
    val aiBaseUrl: String = "https://openrouter.ai/api/v1",
    val aiApiKey: String = "",
    val aiModel: String = "openai/gpt-4o-mini",
    val aiUseTemperature: Boolean = false,
    val aiTemperature: Float = 0.7f,
    val aiUseMaxTokens: Boolean = false,
    val aiMaxTokens: Int = 1200,
    val aiSystemPrompt: String = "You are an expert mobile UI/UX designer. Keep answers concise, modern, and actionable.",
    val aiFetchedModels: List<String> = emptyList(),
    val lastSelectedFont: String = "Space Grotesk",
    val ramProfile: String = "auto" // auto, low, balanced, advanced, high
)

class EditorPreferencesManager(private val context: Context) {
    private val keySnap = booleanPreferencesKey("snap_to_grid")
    private val keyGrid = booleanPreferencesKey("show_grid")
    private val keyRulers = booleanPreferencesKey("show_rulers")
    private val keyGuides = booleanPreferencesKey("show_smart_guides")
    private val keyFrameLabels = booleanPreferencesKey("show_frame_labels")
    private val keyGridSize = intPreferencesKey("grid_size")
    private val keyGridStyle = stringPreferencesKey("grid_style")
    private val keyCanvasBg = stringPreferencesKey("canvas_bg_hex")
    private val keyAppTheme = stringPreferencesKey("app_theme")
    private val keyLastProj = stringPreferencesKey("last_project_id")
    private val keyAutoSave = booleanPreferencesKey("auto_save")
    private val keyDefExportFmt = stringPreferencesKey("def_export_fmt")
    private val keyDefExportScale = intPreferencesKey("def_export_scale")
    private val keyAiMode = stringPreferencesKey("ai_mode")
    private val keyAiProvider = stringPreferencesKey("ai_provider_preset")
    private val keyAiBaseUrl = stringPreferencesKey("ai_base_url")
    private val keyAiApiKey = stringPreferencesKey("ai_api_key")
    private val keyAiModel = stringPreferencesKey("ai_model")
    private val keyAiUseTemp = booleanPreferencesKey("ai_use_temp")
    private val keyAiTemp = floatPreferencesKey("ai_temp")
    private val keyAiUseMaxTokens = booleanPreferencesKey("ai_use_max_tokens")
    private val keyAiMaxTokens = intPreferencesKey("ai_max_tokens")
    private val keyAiSysPrompt = stringPreferencesKey("ai_sys_prompt")
    private val keyAiFetchedModels = stringPreferencesKey("ai_fetched_models")
    private val keyLastFont = stringPreferencesKey("last_selected_font")
    private val keyRamProfile = stringPreferencesKey("ram_profile")

    val preferences: Flow<EditorPreferences> = context.studioPrefsDataStore.data.map { p ->
        val rawModels = p[keyAiFetchedModels].orEmpty()
        EditorPreferences(
            snapToGrid = p[keySnap] ?: true,
            showGrid = p[keyGrid] ?: true,
            showRulers = p[keyRulers] ?: true,
            showSmartGuides = p[keyGuides] ?: true,
            showFrameLabels = p[keyFrameLabels] ?: true,
            gridSize = p[keyGridSize] ?: 8,
            gridStyle = p[keyGridStyle] ?: "DOTS",
            canvasBgHex = p[keyCanvasBg] ?: "#101018",
            appTheme = p[keyAppTheme] ?: "obsidian_violet",
            lastOpenedProjectId = p[keyLastProj] ?: "",
            autoSaveEnabled = p[keyAutoSave] ?: true,
            defaultExportFormat = p[keyDefExportFmt] ?: "PNG",
            defaultExportScale = p[keyDefExportScale] ?: 2,
            aiMode = p[keyAiMode] ?: "PREVIEW",
            aiProviderPreset = p[keyAiProvider] ?: "OpenRouter",
            aiBaseUrl = p[keyAiBaseUrl] ?: "https://openrouter.ai/api/v1",
            aiApiKey = p[keyAiApiKey] ?: "",
            aiModel = p[keyAiModel] ?: "openai/gpt-4o-mini",
            aiUseTemperature = p[keyAiUseTemp] ?: false,
            aiTemperature = p[keyAiTemp] ?: 0.7f,
            aiUseMaxTokens = p[keyAiUseMaxTokens] ?: false,
            aiMaxTokens = p[keyAiMaxTokens] ?: 1200,
            aiSystemPrompt = p[keyAiSysPrompt] ?: "You are an expert mobile UI/UX designer. Keep answers concise, modern, and actionable.",
            aiFetchedModels = if (rawModels.isBlank()) emptyList() else rawModels.split("\n").filter { it.isNotBlank() },
            lastSelectedFont = p[keyLastFont] ?: "Space Grotesk",
            ramProfile = p[keyRamProfile] ?: "auto"
        )
    }

    suspend fun setSnapToGrid(enabled: Boolean) {
        context.studioPrefsDataStore.edit { it[keySnap] = enabled }
    }

    suspend fun setShowGrid(enabled: Boolean) {
        context.studioPrefsDataStore.edit { it[keyGrid] = enabled }
    }

    suspend fun setShowRulers(enabled: Boolean) {
        context.studioPrefsDataStore.edit { it[keyRulers] = enabled }
    }

    suspend fun setShowSmartGuides(enabled: Boolean) {
        context.studioPrefsDataStore.edit { it[keyGuides] = enabled }
    }

    suspend fun setShowFrameLabels(enabled: Boolean) {
        context.studioPrefsDataStore.edit { it[keyFrameLabels] = enabled }
    }

    suspend fun setGridSize(size: Int) {
        context.studioPrefsDataStore.edit { it[keyGridSize] = size.coerceIn(4, 32) }
    }

    suspend fun setGridStyle(style: String) {
        context.studioPrefsDataStore.edit { it[keyGridStyle] = style }
    }

    suspend fun setCanvasBgHex(hex: String) {
        context.studioPrefsDataStore.edit { it[keyCanvasBg] = hex }
    }

    suspend fun setAppTheme(themeId: String) {
        context.studioPrefsDataStore.edit { it[keyAppTheme] = themeId }
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        context.studioPrefsDataStore.edit { it[keyAutoSave] = enabled }
    }

    suspend fun setDefaultExport(format: String, scale: Int) {
        context.studioPrefsDataStore.edit {
            it[keyDefExportFmt] = format
            it[keyDefExportScale] = scale.coerceIn(1, 3)
        }
    }

    suspend fun setLastProjectId(id: String) {
        context.studioPrefsDataStore.edit { it[keyLastProj] = id }
    }

    suspend fun setLastSelectedFont(font: String) {
        context.studioPrefsDataStore.edit { it[keyLastFont] = font }
    }

    suspend fun setRamProfile(profileId: String) {
        context.studioPrefsDataStore.edit { it[keyRamProfile] = profileId }
    }

    suspend fun saveAiConfig(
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
    ) {
        context.studioPrefsDataStore.edit {
            it[keyAiMode] = mode
            it[keyAiProvider] = providerPreset
            it[keyAiBaseUrl] = baseUrl.trim().trimEnd('/')
            it[keyAiApiKey] = apiKey.trim()
            it[keyAiModel] = model.trim()
            it[keyAiUseTemp] = useTemperature
            it[keyAiTemp] = temperature.coerceIn(0f, 2f)
            it[keyAiUseMaxTokens] = useMaxTokens
            it[keyAiMaxTokens] = maxTokens.coerceIn(64, 8192)
            it[keyAiSysPrompt] = systemPrompt.trim()
        }
    }

    suspend fun saveFetchedModels(models: List<String>) {
        context.studioPrefsDataStore.edit {
            it[keyAiFetchedModels] = models.distinct().joinToString("\n")
        }
    }

    suspend fun resetAllDefaults() {
        context.studioPrefsDataStore.edit { it.clear() }
    }
}

/**
 * Memory-safe LRU bitmap cache sized to 1/8th of available heap (optimized for 2GB-4GB RAM devices).
 */
object BitmapMemoryCache {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt().coerceAtLeast(8192)
    private val initialCacheSizeKb = (maxKb / 8).coerceIn(2048, 32768)

    private val lru = object : LruCache<String, Bitmap>(initialCacheSizeKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int = (bitmap.byteCount / 1024).coerceAtLeast(1)
    }

    init {
        AdaptiveMemoryManager.attachCacheHooks(
            onResizeKb = { newLimitKb ->
                runCatching { lru.resize(newLimitKb.coerceIn(2048, 65536)) }
            },
            onTrimFraction = { fraction ->
                when {
                    fraction >= 0.95f -> lru.evictAll()
                    fraction > 0f -> {
                        val target = (lru.size() * (1f - fraction)).toInt().coerceAtLeast(0)
                        runCatching { lru.trimToSize(target) }
                    }
                }
            }
        )
    }

    fun usedKb(): Int = lru.size()
    fun limitKb(): Int = lru.maxSize()
    fun get(key: String): Bitmap? = lru.get(key)
    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) lru.put(key, bitmap)
    }

    fun clear() = lru.evictAll()

    fun loadOptimized(context: Context, assetKey: String, maxDim: Int = AdaptiveMemoryManager.recommendedPreviewDim()): Bitmap? {
        val adaptiveDim = minOf(maxDim, AdaptiveMemoryManager.recommendedPreviewDim()).coerceAtLeast(128)
        val cacheKey = "${assetKey}_$adaptiveDim"
        lru.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }

        val bmp = when (assetKey) {
            "sample_gradient" -> decodeResourceSampled(context, R.drawable.img_asset_sample_gradient, adaptiveDim)
            "sample_product" -> decodeResourceSampled(context, R.drawable.img_asset_sample_product, adaptiveDim)
            "sample_hero" -> decodeResourceSampled(context, R.drawable.img_studio_hero, adaptiveDim)
            else -> {
                val f = File(assetKey)
                if (f.exists()) decodeFileSampled(f.absolutePath, adaptiveDim) else null
            }
        }
        if (bmp != null) lru.put(cacheKey, bmp)
        return bmp
    }

    private fun decodeResourceSampled(context: Context, resId: Int, maxDim: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeResource(context.resources, resId, opts)
    }.getOrNull()

    private fun decodeFileSampled(path: String, maxDim: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(path, opts)
    }.getOrNull()

    private fun computeSampleSize(w: Int, h: Int, maxDim: Int): Int {
        var sample = 1
        val largest = maxOf(w, h)
        while (largest / sample > maxDim) sample *= 2
        return sample
    }
}

/**
 * Handles importing images (downsampled safely), SVG vectors, custom TTF/OTF fonts,
 * and storing project thumbnails cleanly inside app-private storage.
 */
object StudioFileManager {

    private val customTypefaceCache = ConcurrentHashMap<String, Typeface>()
    private val customComposeFonts = ConcurrentHashMap<String, FontFamily>()
    private val customFontFiles = ConcurrentHashMap<String, File>()

    /**
     * Compose-observable counter incremented whenever custom fonts are imported, preloaded, or deleted.
     */
    val fontVersion = mutableIntStateOf(0)

    fun assetsDir(context: Context): File = File(context.filesDir, "assets").apply { mkdirs() }
    fun fontsDir(context: Context): File = File(context.filesDir, "assets/fonts").apply { mkdirs() }
    fun exportsDir(context: Context): File = File(context.cacheDir, "exports").apply { mkdirs() }
    fun thumbnailsDir(context: Context): File = File(context.filesDir, "projects/thumbs").apply { mkdirs() }

    suspend fun importImageFromUri(context: Context, uri: Uri, maxDim: Int = 1440): ImportedImageResult? =
        withContext(Dispatchers.IO) {
            runCatching {
                val id = UUID.randomUUID().toString().take(8)
                val outFile = File(assetsDir(context), "img_$id.png")
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts) ?: return@withContext null
                FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 92, it) }
                val w = bmp.width
                val h = bmp.height
                bmp.recycle()
                ImportedImageResult(
                    filePath = outFile.absolutePath,
                    widthPx = w,
                    heightPx = h,
                    sizeBytes = outFile.length(),
                    name = queryDisplayName(context, uri) ?: "Image $id"
                )
            }.getOrNull()
        }

    suspend fun importFontFromUri(context: Context, uri: Uri): ImportedFontResult? =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawName = queryDisplayName(context, uri) ?: "CustomFont.ttf"
                val cleanName = rawName.substringBeforeLast('.')
                    .replace(Regex("[^A-Za-z0-9 _-]"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .ifBlank { "Custom Font" }
                val ext = if (rawName.lowercase().endsWith(".otf")) "otf" else "ttf"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext null
                if (!isValidFontBytes(bytes)) return@withContext null

                val dir = fontsDir(context)
                // Replace any existing copy with the same cleaned name to avoid stale duplicates
                customFontFiles[cleanName]?.let { old -> if (old.exists()) old.delete() }
                val safeFile = cleanName.replace(" ", "_")
                val outFile = File(dir, "${safeFile}_${System.currentTimeMillis() % 99999}.$ext")
                FileOutputStream(outFile).use { it.write(bytes) }

                val tf = runCatching { Typeface.createFromFile(outFile) }.getOrNull()
                if (tf == null) {
                    outFile.delete()
                    return@withContext null
                }
                customTypefaceCache[cleanName] = tf
                customComposeFonts[cleanName] = FontFamily(tf)
                customFontFiles[cleanName] = outFile
                fontVersion.intValue++
                ImportedFontResult(cleanName, outFile.absolutePath, outFile.length())
            }.getOrNull()
        }

    fun deleteCustomFont(context: Context, name: String): Boolean {
        val clean = name.trim()
        val file = customFontFiles.remove(clean)
        val deletedFile = file?.exists() == true && file.delete()
        val fallbackDeleted = if (!deletedFile) {
            val prefix = clean.replace(" ", "_") + "_"
            fontsDir(context).listFiles()?.filter { it.name.startsWith(prefix) }?.onEach { it.delete() }?.isNotEmpty() == true
        } else false
        customTypefaceCache.remove(clean)
        customComposeFonts.remove(clean)
        fontVersion.intValue++
        return deletedFile || fallbackDeleted
    }

    private fun isValidFontBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        // TTF (00 01 00 00), OpenType CFF ("OTTO"), Apple TrueType ("true"), TTC ("ttcf")
        val isTtf = b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00
        val tag = String(byteArrayOf(bytes[0], bytes[1], bytes[2], bytes[3]), Charsets.US_ASCII)
        return isTtf || tag == "OTTO" || tag == "true" || tag == "ttcf"
    }

    suspend fun importSvgFromUri(context: Context, uri: Uri): ImportedSvgResult? =
        withContext(Dispatchers.IO) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: return@withContext null
                val pathMatch = Regex("""d\s*=\s*["']([^"']+)["']""").find(content)?.groupValues?.getOrNull(1)
                    ?: "M12,2 L22,20 L2,20 Z"
                val name = queryDisplayName(context, uri)?.substringBeforeLast('.') ?: "Vector SVG"
                val outFile = File(assetsDir(context), "svg_${System.currentTimeMillis() % 99999}.svg")
                outFile.writeText(content)
                ImportedSvgResult(name, pathMatch, outFile.absolutePath, outFile.length())
            }.getOrNull()
        }

    fun getCustomTypeface(name: String): Typeface? =
        customTypefaceCache[name] ?: customTypefaceCache.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value

    fun getCustomFontFamily(name: String): FontFamily? =
        customComposeFonts[name] ?: customComposeFonts.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value

    fun listCustomFontNames(): List<String> = customTypefaceCache.keys.sorted()

    fun preloadCustomFonts(context: Context) {
        var loadedAny = false
        fontsDir(context).listFiles()?.forEach { file ->
            if (file.extension.lowercase() in listOf("ttf", "otf")) {
                runCatching {
                    val base = file.nameWithoutExtension
                    val label = (if (base.contains('_')) base.substringBeforeLast('_') else base).replace("_", " ").trim()
                    if (label.isNotBlank()) {
                        val tf = Typeface.createFromFile(file)
                        customTypefaceCache[label] = tf
                        customComposeFonts[label] = FontFamily(tf)
                        customFontFiles[label] = file
                        loadedAny = true
                    }
                }
            }
        }
        if (loadedAny) fontVersion.intValue++
    }

    fun saveThumbnail(context: Context, projectId: String, bitmap: Bitmap): String? = runCatching {
        val file = File(thumbnailsDir(context), "$projectId.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        file.absolutePath
    }.getOrNull()

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()

    data class ImportedImageResult(val filePath: String, val widthPx: Int, val heightPx: Int, val sizeBytes: Long, val name: String)
    data class ImportedFontResult(val name: String, val filePath: String, val sizeBytes: Long)
    data class ImportedSvgResult(val name: String, val pathData: String, val filePath: String, val sizeBytes: Long)
}
