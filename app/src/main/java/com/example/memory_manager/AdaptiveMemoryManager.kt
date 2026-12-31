package com.example.memory_manager

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

enum class RamTier(
    val id: String,
    val label: String,
    val shortTag: String,
    val cacheCapMb: Int,
    val previewMaxDim: Int,
    val maxConcurrentOps: Int,
    val layerVirtualizeThreshold: Int,
    val description: String
) {
    LOW(
        id = "low",
        label = "Low Memory (2GB)",
        shortTag = "2GB ECO",
        cacheCapMb = 4,
        previewMaxDim = 512,
        maxConcurrentOps = 1,
        layerVirtualizeThreshold = 24,
        description = "Reduced bitmap cache, compact previews, strict culling."
    ),
    BALANCED(
        id = "balanced",
        label = "Balanced (3–4GB)",
        shortTag = "4GB BAL",
        cacheCapMb = 12,
        previewMaxDim = 1024,
        maxConcurrentOps = 2,
        layerVirtualizeThreshold = 60,
        description = "Balanced cache, smooth canvas rendering, optimized autosave."
    ),
    ADVANCED(
        id = "advanced",
        label = "Advanced (6–8GB)",
        shortTag = "8GB ADV",
        cacheCapMb = 32,
        previewMaxDim = 1600,
        maxConcurrentOps = 4,
        layerVirtualizeThreshold = 140,
        description = "Large texture cache, sharper previews, fast parallel work."
    ),
    HIGH_PERFORMANCE(
        id = "high",
        label = "High Performance (12GB+)",
        shortTag = "16GB PRO",
        cacheCapMb = 64,
        previewMaxDim = 2400,
        maxConcurrentOps = 6,
        layerVirtualizeThreshold = 300,
        description = "Max cache headroom, hi-res rendering, full parallelism."
    );

    companion object {
        fun fromTotalRamMb(totalMb: Long): RamTier = when {
            totalMb <= 2600L -> LOW
            totalMb <= 4800L -> BALANCED
            totalMb <= 9200L -> ADVANCED
            else -> HIGH_PERFORMANCE
        }

        fun fromId(id: String?): RamTier? = entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

@Immutable
data class MemorySnapshot(
    val detectedTier: RamTier = RamTier.BALANCED,
    val activeTier: RamTier = RamTier.BALANCED,
    val manualOverrideId: String = "auto",
    val totalRamMb: Long = 4096L,
    val availableRamMb: Long = 2048L,
    val isLowMemory: Boolean = false,
    val heapUsedMb: Long = 0L,
    val heapMaxMb: Long = 256L,
    val cacheUsedKb: Int = 0,
    val cacheLimitKb: Int = 12288,
    val lastTrimLevel: Int = 0
) {
    val cacheUsagePercent: Int
        get() = if (cacheLimitKb <= 0) 0 else ((cacheUsedKb * 100f) / cacheLimitKb).roundToInt().coerceIn(0, 100)
}

/**
 * Adaptive RAM engine supporting 2GB to 16GB+ devices.
 * Reads real ActivityManager memory telemetry and reacts to Android onTrimMemory pressure.
 */
object AdaptiveMemoryManager {

    private var onCacheResizeCallback: ((Int) -> Unit)? = null
    private var onCacheTrimCallback: ((Float) -> Unit)? = null
    private var manualOverrideId: String = "auto"
    private var lastTrimLevel: Int = 0

    private val _snapshot = MutableStateFlow(MemorySnapshot())
    val snapshot: StateFlow<MemorySnapshot> = _snapshot.asStateFlow()

    fun attachCacheHooks(
        onResizeKb: (Int) -> Unit,
        onTrimFraction: (Float) -> Unit
    ) {
        onCacheResizeCallback = onResizeKb
        onCacheTrimCallback = onTrimFraction
    }

    fun initialize(context: Context, overrideId: String = "auto") {
        manualOverrideId = overrideId
        val snap = computeSnapshot(context)
        _snapshot.value = snap
        onCacheResizeCallback?.invoke(snap.cacheLimitKb)
    }

    fun setOverride(context: Context, overrideId: String) {
        manualOverrideId = overrideId
        val snap = computeSnapshot(context)
        _snapshot.value = snap
        onCacheResizeCallback?.invoke(snap.cacheLimitKb)
    }

    fun refresh(context: Context, cacheUsedKb: Int = _snapshot.value.cacheUsedKb): MemorySnapshot {
        val snap = computeSnapshot(context, cacheUsedKb)
        _snapshot.value = snap
        return snap
    }

    fun currentTier(): RamTier = _snapshot.value.activeTier
    fun recommendedPreviewDim(): Int = _snapshot.value.activeTier.previewMaxDim
    fun maxConcurrentOps(): Int = _snapshot.value.activeTier.maxConcurrentOps

    fun onTrimMemory(context: Context, level: Int) {
        lastTrimLevel = level
        val trimFraction = when {
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> 1.0f
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> 0.5f
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> 0.25f
            else -> 0f
        }
        if (trimFraction > 0f) {
            onCacheTrimCallback?.invoke(trimFraction)
        }
        _snapshot.value = computeSnapshot(context)
    }

    private fun computeSnapshot(context: Context, cacheUsedKb: Int = 0): MemorySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)

        val totalMb = (info.totalMem / (1024L * 1024L)).coerceAtLeast(1024L)
        val availMb = (info.availMem / (1024L * 1024L)).coerceAtLeast(128L)
        val rt = Runtime.getRuntime()
        val heapMaxMb = (rt.maxMemory() / (1024L * 1024L)).coerceAtLeast(64L)
        val heapUsedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).coerceAtLeast(0L)

        val detected = RamTier.fromTotalRamMb(totalMb)
        val overrideTier = if (manualOverrideId == "auto") null else RamTier.fromId(manualOverrideId)
        val effective = when {
            info.lowMemory && overrideTier == null -> RamTier.LOW
            overrideTier != null -> overrideTier
            else -> detected
        }

        // Never reserve all available heap: cap bitmap LRU at min(tier cap, 1/8th heap)
        val safeHeapShareKb = ((heapMaxMb * 1024L) / 8L).toInt().coerceAtLeast(2048)
        val cacheLimitKb = minOf(effective.cacheCapMb * 1024, safeHeapShareKb).coerceAtLeast(2048)

        return MemorySnapshot(
            detectedTier = detected,
            activeTier = effective,
            manualOverrideId = manualOverrideId,
            totalRamMb = totalMb,
            availableRamMb = availMb,
            isLowMemory = info.lowMemory,
            heapUsedMb = heapUsedMb,
            heapMaxMb = heapMaxMb,
            cacheUsedKb = cacheUsedKb,
            cacheLimitKb = cacheLimitKb,
            lastTrimLevel = lastTrimLevel
        )
    }
}
