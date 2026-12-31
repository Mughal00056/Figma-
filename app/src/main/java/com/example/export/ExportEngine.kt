package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import androidx.core.content.FileProvider
import com.example.codegenerator.CodeGeneratorEngine
import com.example.codegenerator.GeneratedFile
import com.example.core.model.CodeFormat
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.ExportImageFormat
import com.example.core.model.FillType
import com.example.core.model.NodeType
import com.example.core.serialization.DocumentJsonCodec
import com.example.filemanager.BitmapMemoryCache
import com.example.filemanager.StudioFileManager
import com.example.ui.theme.parseAndroidColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object ExportEngine {

    /**
     * Renders a frame (or thumbnail) into an Android Bitmap using native Canvas APIs.
     */
    fun renderFrameBitmap(
        context: Context,
        page: DesignPage,
        frame: DesignNode,
        scale: Float = 1f,
        transparentBg: Boolean = false
    ): Bitmap {
        val safeScale = scale.coerceIn(0.25f, 3f)
        val w = (frame.width * safeScale).roundToInt().coerceIn(32, 3200)
        val h = (frame.height * safeScale).roundToInt().coerceIn(32, 4800)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (!transparentBg) {
            canvas.drawColor(Color.TRANSPARENT)
        }
        canvas.scale(safeScale, safeScale)
        drawNode(context, canvas, frame, page, isRoot = true, transparentBg = transparentBg)
        return bitmap
    }

    private fun drawNode(
        context: Context,
        canvas: Canvas,
        node: DesignNode,
        page: DesignPage,
        isRoot: Boolean = false,
        transparentBg: Boolean = false
    ) {
        if (!node.visible) return
        canvas.save()
        if (!isRoot) {
            canvas.translate(node.x, node.y)
        }
        if (node.rotation != 0f) {
            canvas.rotate(node.rotation, node.width / 2f, node.height / 2f)
        }

        val rect = RectF(0f, 0f, node.width, node.height)
        val r = if (node.type == NodeType.CIRCLE) minOf(node.width, node.height) / 2f else node.cornerRadius.uniform

        val clipPath = Path().apply { addRoundRect(rect, r, r, Path.Direction.CW) }

        // Background Fill (skip root bg if transparent requested)
        val skipBg = isRoot && transparentBg
        if (!skipBg && node.fill.type != FillType.NONE && node.type !in listOf(NodeType.LINE, NodeType.TEXT, NodeType.CHECKBOX, NodeType.RADIO, NodeType.SLIDER)) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                alpha = (node.opacity * node.fill.opacity * 255).roundToInt().coerceIn(0, 255)
                when (node.fill.type) {
                    FillType.SOLID -> color = parseAndroidColor(node.fill.colorHex, Color.DKGRAY)
                    FillType.LINEAR_GRADIENT -> {
                        val rad = Math.toRadians(node.fill.gradientAngleDeg.toDouble())
                        val dx = (cos(rad) * node.width / 2f).toFloat()
                        val dy = (sin(rad) * node.height / 2f).toFloat()
                        shader = LinearGradient(
                            node.width / 2f - dx, node.height / 2f - dy,
                            node.width / 2f + dx, node.height / 2f + dy,
                            parseAndroidColor(node.fill.gradientStartHex, Color.MAGENTA),
                            parseAndroidColor(node.fill.gradientEndHex, Color.CYAN),
                            Shader.TileMode.CLAMP
                        )
                    }
                    FillType.RADIAL_GRADIENT -> {
                        shader = RadialGradient(
                            node.width / 2f, node.height / 2f,
                            maxOf(node.width, node.height) * 0.65f,
                            parseAndroidColor(node.fill.gradientStartHex, Color.MAGENTA),
                            parseAndroidColor(node.fill.gradientEndHex, Color.DKGRAY),
                            Shader.TileMode.CLAMP
                        )
                    }
                    FillType.ANGULAR_GRADIENT -> {
                        val c1 = parseAndroidColor(node.fill.gradientStartHex, Color.MAGENTA)
                        val c2 = parseAndroidColor(node.fill.gradientEndHex, Color.CYAN)
                        shader = SweepGradient(
                            node.width / 2f, node.height / 2f,
                            intArrayOf(c1, c2, c1),
                            null
                        )
                    }
                    else -> color = parseAndroidColor(node.fill.gradientStartHex, Color.MAGENTA)
                }
            }
            if (node.shadow.enabled) {
                fillPaint.setShadowLayer(
                    node.shadow.blurRadius.coerceAtLeast(1f),
                    node.shadow.offsetX,
                    node.shadow.offsetY,
                    parseAndroidColor(node.shadow.colorHex, Color.BLACK)
                )
            }
            if (node.type != NodeType.SVG) {
                canvas.drawRoundRect(rect, r, r, fillPaint)
            }
        }

        when (node.type) {
            NodeType.IMAGE -> {
                val img = BitmapMemoryCache.loadOptimized(context, node.imageAssetKey, maxDim = 900)
                if (img != null) {
                    canvas.save()
                    canvas.clipPath(clipPath)
                    val dst = RectF(0f, 0f, node.width, node.height)
                    canvas.drawBitmap(img, null, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                    canvas.restore()
                }
            }
            NodeType.LINE -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = parseAndroidColor(if (node.stroke.enabled) node.stroke.colorHex else node.fill.colorHex, Color.WHITE)
                    strokeWidth = node.stroke.width.coerceAtLeast(1.5f)
                }
                canvas.drawLine(0f, node.height / 2f, node.width, node.height / 2f, p)
            }
            NodeType.TEXT, NodeType.BUTTON, NodeType.NAV_BAR -> {
                val ts = node.textStyle
                if (ts != null) {
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = parseAndroidColor(ts.colorHex, Color.WHITE)
                        textSize = ts.fontSize
                        typeface = Typeface.create(
                            Typeface.DEFAULT,
                            if (ts.fontWeight >= 600) Typeface.BOLD else Typeface.NORMAL
                        )
                        textAlign = if (node.type == NodeType.BUTTON) Paint.Align.CENTER else Paint.Align.LEFT
                    }
                    val x = when (node.type) {
                        NodeType.BUTTON -> node.width / 2f
                        NodeType.NAV_BAR -> 18f
                        else -> 0f
                    }
                    val y = when (node.type) {
                        NodeType.BUTTON, NodeType.NAV_BAR -> node.height / 2f - (tp.ascent() + tp.descent()) / 2f
                        else -> -tp.ascent()
                    }
                    canvas.drawText(ts.content, x, y, tp)
                }
            }
            NodeType.SVG -> {
                if (node.svgPathData.isNotBlank()) {
                    val parsed = runCatching {
                        PathParser().parsePathString(node.svgPathData).toPath().asAndroidPath()
                    }.getOrNull()
                    if (parsed != null) {
                        val b = RectF()
                        parsed.computeBounds(b, true)
                        val sx = if (b.width() > 0.1f) node.width / b.width() else 1f
                        val sy = if (b.height() > 0.1f) node.height / b.height() else 1f
                        val m = Matrix().apply {
                            postTranslate(-b.left, -b.top)
                            postScale(sx, sy)
                        }
                        parsed.transform(m)
                        if (node.fill.type != FillType.NONE) {
                            val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.FILL
                                alpha = (node.opacity * node.fill.opacity * 255).roundToInt().coerceIn(0, 255)
                                color = parseAndroidColor(node.fill.colorHex, Color.CYAN)
                            }
                            canvas.drawPath(parsed, vp)
                        }
                        if (node.stroke.enabled) {
                            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                strokeWidth = node.stroke.width.coerceAtLeast(1f)
                                color = parseAndroidColor(node.stroke.colorHex, Color.WHITE)
                            }
                            canvas.drawPath(parsed, sp)
                        }
                    }
                }
            }
            else -> Unit
        }

        // Stroke
        if (node.stroke.enabled && node.type != NodeType.LINE && node.type != NodeType.SVG) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = node.stroke.width
                color = parseAndroidColor(node.stroke.colorHex, Color.GRAY)
            }
            canvas.drawRoundRect(rect, r, r, sp)
        }

        // Children
        if (node.childrenIds.isNotEmpty()) {
            canvas.save()
            if (node.clipContent) canvas.clipPath(clipPath)
            node.childrenIds.forEach { cid ->
                page.nodes[cid]?.let { child ->
                    drawNode(context, canvas, child, page)
                }
            }
            canvas.restore()
        }

        canvas.restore()
    }

    /**
     * Generates a clean scalable vector SVG string from the live DesignPage frame.
     */
    fun generateSvg(page: DesignPage, frame: DesignNode, transparentBg: Boolean = false): String = buildString {
        appendLine("""<svg xmlns="http://www.w3.org/2000/svg" width="${frame.width.roundToInt()}" height="${frame.height.roundToInt()}" viewBox="0 0 ${frame.width.roundToInt()} ${frame.height.roundToInt()}">""")
        emitSvgNode(this, frame, page, 0f, 0f, isRoot = true, transparentBg = transparentBg)
        appendLine("</svg>")
    }

    private fun emitSvgNode(
        sb: StringBuilder,
        node: DesignNode,
        page: DesignPage,
        offX: Float,
        offY: Float,
        isRoot: Boolean = false,
        transparentBg: Boolean = false
    ) {
        if (!node.visible) return
        val x = if (isRoot) 0f else offX + node.x
        val y = if (isRoot) 0f else offY + node.y
        val r = node.cornerRadius.uniform.roundToInt()
        val fill = if ((isRoot && transparentBg) || node.fill.type == FillType.NONE) "none" else node.fill.colorHex
        val stroke = if (node.stroke.enabled) """stroke="${node.stroke.colorHex}" stroke-width="${node.stroke.width}"""" else ""

        when (node.type) {
            NodeType.CIRCLE -> sb.appendLine("""  <ellipse cx="${x + node.width / 2}" cy="${y + node.height / 2}" rx="${node.width / 2}" ry="${node.height / 2}" fill="$fill" $stroke opacity="${node.opacity}" />""")
            NodeType.LINE -> sb.appendLine("""  <line x1="$x" y1="${y + node.height / 2}" x2="${x + node.width}" y2="${y + node.height / 2}" stroke="${node.stroke.colorHex}" stroke-width="${node.stroke.width.coerceAtLeast(1f)}" />""")
            NodeType.TEXT -> {
                val ts = node.textStyle
                sb.appendLine("""  <text x="$x" y="${y + (ts?.fontSize ?: 16f)}" fill="${ts?.colorHex ?: "#F8FAFC"}" font-family="${ts?.fontFamily ?: "Inter"}" font-size="${(ts?.fontSize ?: 16f).roundToInt()}" font-weight="${ts?.fontWeight ?: 400}">${escapeSvg(ts?.content ?: node.name)}</text>""")
            }
            NodeType.SVG -> sb.appendLine("""  <path transform="translate($x,$y)" d="${node.svgPathData}" fill="$fill" $stroke />""")
            else -> {
                sb.appendLine("""  <rect x="$x" y="$y" width="${node.width}" height="${node.height}" rx="$r" fill="$fill" $stroke opacity="${node.opacity}" />""")
                if (node.type == NodeType.BUTTON && node.textStyle != null) {
                    sb.appendLine("""  <text x="${x + node.width / 2}" y="${y + node.height / 2 + 5}" text-anchor="middle" fill="${node.textStyle.colorHex}" font-family="Inter" font-size="${node.textStyle.fontSize.roundToInt()}" font-weight="600">${escapeSvg(node.textStyle.content)}</text>""")
                }
            }
        }
        node.childrenIds.forEach { cid ->
            page.nodes[cid]?.let { emitSvgNode(sb, it, page, x, y) }
        }
    }

    suspend fun exportFrameToFile(
        context: Context,
        document: DesignDocument,
        frame: DesignNode,
        format: ExportImageFormat,
        scale: Int,
        transparentBg: Boolean
    ): File = withContext(Dispatchers.IO) {
        val dir = StudioFileManager.exportsDir(context)
        val safeName = document.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "design" }
        val file = File(dir, "${safeName}_${frame.name.replace(Regex("[^A-Za-z0-9_-]"), "_")}_${scale}x.${format.extension}")

        when (format) {
            ExportImageFormat.PNG, ExportImageFormat.JPG, ExportImageFormat.WEBP -> {
                val bmp = renderFrameBitmap(context, document.activePage, frame, scale.toFloat(), transparentBg)
                val compressFmt = when (format) {
                    ExportImageFormat.PNG -> Bitmap.CompressFormat.PNG
                    ExportImageFormat.JPG -> Bitmap.CompressFormat.JPEG
                    ExportImageFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                    }
                    else -> Bitmap.CompressFormat.PNG
                }
                FileOutputStream(file).use { bmp.compress(compressFmt, 92, it) }
                bmp.recycle()
            }
            ExportImageFormat.SVG -> {
                file.writeText(generateSvg(document.activePage, frame, transparentBg))
            }
            ExportImageFormat.PDF -> {
                exportPdfToFile(context, document.activePage, listOf(frame), transparentBg, file)
            }
            ExportImageFormat.JSON -> {
                file.writeText(DocumentJsonCodec.encode(document, pretty = true))
            }
            ExportImageFormat.ZIP -> {
                writeProjectZip(context, document, file, CodeFormat.JETPACK_COMPOSE, CodeGeneratorEngine.generateProject(document, CodeFormat.JETPACK_COMPOSE))
            }
        }
        file
    }

    suspend fun exportAllFramesPdf(
        context: Context,
        document: DesignDocument,
        transparentBg: Boolean
    ): File = withContext(Dispatchers.IO) {
        val dir = StudioFileManager.exportsDir(context)
        val safeName = document.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "design" }
        val file = File(dir, "${safeName}_all_frames.pdf")
        val frames = document.activePage.rootIds.mapNotNull { document.activePage.nodes[it] }
        exportPdfToFile(context, document.activePage, frames, transparentBg, file)
        file
    }

    private fun exportPdfToFile(
        context: Context,
        page: DesignPage,
        frames: List<DesignNode>,
        transparentBg: Boolean,
        target: File
    ) {
        val pdf = PdfDocument()
        try {
            frames.forEachIndexed { idx, frame ->
                val pw = frame.width.roundToInt().coerceIn(72, 4096)
                val ph = frame.height.roundToInt().coerceIn(72, 4096)
                val info = PdfDocument.PageInfo.Builder(pw, ph, idx + 1).create()
                val pdfPage = pdf.startPage(info)
                drawNode(context, pdfPage.canvas, frame, page, isRoot = true, transparentBg = transparentBg)
                pdf.finishPage(pdfPage)
            }
            FileOutputStream(target).use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
    }

    suspend fun exportCodeZip(
        context: Context,
        document: DesignDocument,
        format: CodeFormat,
        files: List<GeneratedFile>
    ): File = withContext(Dispatchers.IO) {
        val dir = StudioFileManager.exportsDir(context)
        val safeName = document.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "pixelforge" }
        val zipFile = File(dir, "${safeName}_${format.name.lowercase()}.zip")
        writeProjectZip(context, document, zipFile, format, files)
        zipFile
    }

    private fun writeProjectZip(
        context: Context,
        document: DesignDocument,
        target: File,
        format: CodeFormat,
        codeFiles: List<GeneratedFile>
    ) {
        ZipOutputStream(FileOutputStream(target)).use { zos ->
            // 1. Native PixelForge project JSON
            zos.putNextEntry(ZipEntry("${document.name.replace(" ", "_")}.pfs.json"))
            zos.write(DocumentJsonCodec.encode(document, pretty = true).toByteArray())
            zos.closeEntry()

            // 2. README
            zos.putNextEntry(ZipEntry("README.md"))
            zos.write("# ${document.name}\nGenerated by PixelForge Studio.\nCode Format: ${format.label}\n".toByteArray())
            zos.closeEntry()

            // 3. Generated source files
            codeFiles.forEach { gf ->
                zos.putNextEntry(ZipEntry("code/${gf.path}"))
                zos.write(gf.content.toByteArray())
                zos.closeEntry()
            }

            // 4. Rendered frame previews (PNG 1x)
            val page = document.activePage
            page.rootIds.mapNotNull { page.nodes[it] }.forEach { frame ->
                val bmp = renderFrameBitmap(context, page, frame, 1f, false)
                val safe = frame.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
                zos.putNextEntry(ZipEntry("previews/$safe.png"))
                bmp.compress(Bitmap.CompressFormat.PNG, 90, zos)
                zos.closeEntry()
                bmp.recycle()
            }
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String = "Share from PixelForge Studio") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    private fun escapeSvg(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
