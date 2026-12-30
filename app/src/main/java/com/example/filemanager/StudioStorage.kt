package com.example.filemanager

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.text.font.FontFamily
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private val Context.studioPrefsDataStore by preferencesDataStore(name = "pixelforge_prefs")

data class EditorPreferences(
    val snapToGrid: Boolean = true,
    val showGrid: Boolean = true,
    val showRulers: Boolean = true,
    val showSmartGuides: Boolean = true,
    val gridSize: Int = 8,
    val lastOpenedProjectId: String = "",
    val autoSaveEnabled: Boolean = true
)

class EditorPreferencesManager(private val context: Context) {
    private val keySnap = booleanPreferencesKey("snap_to_grid")
    private val keyGrid = booleanPreferencesKey("show_grid")
    private val keyRulers = booleanPreferencesKey("show_rulers")
    private val keyGuides = booleanPreferencesKey("show_smart_guides")
    private val keyGridSize = intPreferencesKey("grid_size")
    private val keyLastProj = stringPreferencesKey("last_project_id")
    private val keyAutoSave = booleanPreferencesKey("auto_save")

    val preferences: Flow<EditorPreferences> = context.studioPrefsDataStore.data.map { p ->
        EditorPreferences(
            snapToGrid = p[keySnap] ?: true,
            showGrid = p[keyGrid] ?: true,
            showRulers = p[keyRulers] ?: true,
            showSmartGuides = p[keyGuides] ?: true,
            gridSize = p[keyGridSize] ?: 8,
            lastOpenedProjectId = p[keyLastProj] ?: "",
            autoSaveEnabled = p[keyAutoSave] ?: true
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

    suspend fun setGridSize(size: Int) {
        context.studioPrefsDataStore.edit { it[keyGridSize] = size.coerceIn(4, 32) }
    }

    suspend fun setLastProjectId(id: String) {
        context.studioPrefsDataStore.edit { it[keyLastProj] = id }
    }
}

/**
 * Memory-safe LRU bitmap cache sized to 1/8th of available heap (optimized for 2GB-4GB RAM devices).
 */
object BitmapMemoryCache {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt().coerceAtLeast(8192)
    private val cacheSizeKb = (maxKb / 8).coerceIn(2048, 32768)

    private val lru = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int = bitmap.byteCount / 1024
    }

    fun get(key: String): Bitmap? = lru.get(key)
    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) lru.put(key, bitmap)
    }

    fun clear() = lru.evictAll()

    fun loadOptimized(context: Context, assetKey: String, maxDim: Int = 1024): Bitmap? {
        val cacheKey = "${assetKey}_$maxDim"
        lru.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }

        val bmp = when (assetKey) {
            "sample_gradient" -> decodeResourceSampled(context, R.drawable.img_asset_sample_gradient, maxDim)
            "sample_product" -> decodeResourceSampled(context, R.drawable.img_asset_sample_product, maxDim)
            "sample_hero" -> decodeResourceSampled(context, R.drawable.img_studio_hero, maxDim)
            else -> {
                val f = File(assetKey)
                if (f.exists()) decodeFileSampled(f.absolutePath, maxDim) else null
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

    private val customTypefaceCache = mutableMapOf<String, Typeface>()
    private val customComposeFonts = mutableMapOf<String, FontFamily>()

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
                val cleanName = rawName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9 _-]"), "").ifBlank { "Custom Font" }
                val ext = if (rawName.lowercase().endsWith(".otf")) "otf" else "ttf"
                val outFile = File(fontsDir(context), "${cleanName.replace(" ", "_")}_${System.currentTimeMillis() % 9999}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                } ?: return@withContext null
                val tf = Typeface.createFromFile(outFile)
                customTypefaceCache[cleanName] = tf
                customComposeFonts[cleanName] = FontFamily(tf)
                ImportedFontResult(cleanName, outFile.absolutePath, outFile.length())
            }.getOrNull()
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

    fun getCustomTypeface(name: String): Typeface? = customTypefaceCache[name]
    fun getCustomFontFamily(name: String): FontFamily? = customComposeFonts[name]
    fun listCustomFontNames(): List<String> = customTypefaceCache.keys.toList()

    fun preloadCustomFonts(context: Context) {
        fontsDir(context).listFiles()?.forEach { file ->
            if (file.extension.lowercase() in listOf("ttf", "otf")) {
                runCatching {
                    val label = file.nameWithoutExtension.substringBeforeLast('_').replace("_", " ")
                    val tf = Typeface.createFromFile(file)
                    customTypefaceCache[label] = tf
                    customComposeFonts[label] = FontFamily(tf)
                }
            }
        }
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
