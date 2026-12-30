package com.example.database

import android.content.Context
import com.example.core.model.DesignDocument
import com.example.core.model.newId
import com.example.core.serialization.DocumentJsonCodec
import com.example.core.templates.ProjectTemplates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class StudioRepository(
    private val projectDao: ProjectDao,
    private val assetDao: AssetDao
) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.observeAllProjects()
    val allAssets: Flow<List<AssetEntity>> = assetDao.observeAllAssets()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (projectDao.count() == 0) {
            val fintech = ProjectTemplates.create("glass_fintech")
            val commerce = ProjectTemplates.create("sonic_commerce")
            saveDocument(fintech)
            saveDocument(commerce)
        }
        if (assetDao.count() == 0) {
            assetDao.upsert(
                AssetEntity(
                    id = "bundled_gradient",
                    name = "Aurora Mesh Gradient",
                    kind = "IMAGE",
                    filePath = "sample_gradient",
                    mimeType = "image/jpeg",
                    widthPx = 1200,
                    heightPx = 900,
                    isBundled = true
                )
            )
            assetDao.upsert(
                AssetEntity(
                    id = "bundled_product",
                    name = "Obsidian Headphones",
                    kind = "IMAGE",
                    filePath = "sample_product",
                    mimeType = "image/jpeg",
                    widthPx = 1200,
                    heightPx = 900,
                    isBundled = true
                )
            )
            assetDao.upsert(
                AssetEntity(
                    id = "bundled_hero",
                    name = "Studio Wireframe Art",
                    kind = "IMAGE",
                    filePath = "sample_hero",
                    mimeType = "image/jpeg",
                    widthPx = 1280,
                    heightPx = 720,
                    isBundled = true
                )
            )
            assetDao.upsert(
                AssetEntity(
                    id = "bundled_svg_spark",
                    name = "Diamond Prism SVG",
                    kind = "SVG",
                    filePath = "M12,2 L22,12 L12,22 L2,12 Z M12,6 L18,12 L12,18 L6,12 Z",
                    mimeType = "image/svg+xml",
                    widthPx = 24,
                    heightPx = 24,
                    isBundled = true
                )
            )
            assetDao.upsert(
                AssetEntity(
                    id = "bundled_svg_wave",
                    name = "Wave Curve SVG",
                    kind = "SVG",
                    filePath = "M2,12 C6,4 10,4 12,12 C14,20 18,20 22,12",
                    mimeType = "image/svg+xml",
                    widthPx = 24,
                    heightPx = 24,
                    isBundled = true
                )
            )
        }
    }

    suspend fun saveDocument(doc: DesignDocument, thumbnailPath: String? = null) =
        withContext(Dispatchers.IO) {
            val json = DocumentJsonCodec.encode(doc, pretty = false)
            val totalNodes = doc.pages.sumOf { it.nodes.size }
            val frameCount = doc.pages.sumOf { p -> p.rootIds.size }
            val existing = projectDao.getProjectById(doc.id)
            projectDao.upsert(
                ProjectEntity(
                    id = doc.id,
                    name = doc.name,
                    documentJson = json,
                    thumbnailPath = thumbnailPath ?: existing?.thumbnailPath,
                    frameCount = frameCount,
                    nodeCount = totalNodes,
                    updatedAt = doc.updatedAt,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
            )
        }

    suspend fun loadDocument(projectId: String): DesignDocument? = withContext(Dispatchers.IO) {
        val entity = projectDao.getProjectById(projectId) ?: return@withContext null
        runCatching { DocumentJsonCodec.decode(entity.documentJson) }.getOrNull()
    }

    suspend fun duplicateProject(projectId: String): DesignDocument? = withContext(Dispatchers.IO) {
        val original = loadDocument(projectId) ?: return@withContext null
        val copy = original.copy(
            id = newId("proj"),
            name = "${original.name} Copy",
            updatedAt = System.currentTimeMillis()
        )
        saveDocument(copy)
        copy
    }

    suspend fun renameProject(projectId: String, newName: String) = withContext(Dispatchers.IO) {
        val trimmed = newName.trim().ifEmpty { return@withContext }
        val doc = loadDocument(projectId)
        if (doc != null) {
            saveDocument(doc.copy(name = trimmed, updatedAt = System.currentTimeMillis()))
        } else {
            projectDao.rename(projectId, trimmed, System.currentTimeMillis())
        }
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        projectDao.deleteById(projectId)
    }

    suspend fun updateThumbnail(projectId: String, path: String) = withContext(Dispatchers.IO) {
        projectDao.updateThumbnail(projectId, path)
    }

    suspend fun upsertAsset(asset: AssetEntity) = withContext(Dispatchers.IO) {
        assetDao.upsert(asset)
    }

    suspend fun deleteAsset(assetId: String) = withContext(Dispatchers.IO) {
        assetDao.deleteById(assetId)
    }

    companion object {
        @Volatile private var INSTANCE: StudioRepository? = null

        fun getInstance(context: Context): StudioRepository =
            INSTANCE ?: synchronized(this) {
                val db = PixelForgeDatabase.getInstance(context)
                INSTANCE ?: StudioRepository(db.projectDao(), db.assetDao()).also { INSTANCE = it }
            }
    }
}
