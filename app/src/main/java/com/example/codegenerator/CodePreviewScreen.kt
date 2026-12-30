package com.example.codegenerator

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.CodeFormat
import com.example.core.model.DesignDocument
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassContainer
import com.example.core_ui.GlassIconButton
import com.example.core_ui.StatusPill
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceInput
import com.example.ui.theme.SyntaxComment
import com.example.ui.theme.SyntaxKeyword
import com.example.ui.theme.SyntaxNumber
import com.example.ui.theme.SyntaxString
import com.example.ui.theme.SyntaxType
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun CodePreviewScreen(
    document: DesignDocument,
    onBack: () -> Unit,
    onExportZip: (CodeFormat, List<GeneratedFile>) -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var selectedFormat by remember { mutableStateOf(CodeFormat.JETPACK_COMPOSE) }
    var files by remember { mutableStateOf<List<GeneratedFile>>(emptyList()) }
    var activeFileIdx by remember { mutableIntStateOf(0) }
    var editMode by remember { mutableStateOf(false) }
    var editableBuffer by remember { mutableStateOf("") }

    fun regenerate(fmt: CodeFormat) {
        val gen = CodeGeneratorEngine.generateProject(document, fmt)
        files = gen
        activeFileIdx = 0
        editableBuffer = gen.firstOrNull()?.content ?: ""
    }

    LaunchedEffect(selectedFormat, document.updatedAt) {
        regenerate(selectedFormat)
    }

    val activeFile = files.getOrNull(activeFileIdx)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Bar
        GlassContainer(
            shape = RoundedCornerShape(18.dp),
            elevated = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back to editor", onBack)
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text("UI to Code Engine", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Live AST · ${files.size} generated files", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
                }
                GlassIconButton(Icons.Default.Refresh, "Regenerate code", {
                    regenerate(selectedFormat)
                    onToast("Regenerated from live canvas")
                })
                GlassIconButton(Icons.Default.ContentCopy, "Copy file", {
                    clipboard.setText(AnnotatedString(editableBuffer))
                    onToast("Copied ${activeFile?.path ?: "code"}")
                })
                GlassIconButton(Icons.Default.FolderZip, "Export ZIP", {
                    onExportZip(selectedFormat, files)
                }, selected = true, tint = AccentVioletBright)
            }
        }

        // Format Selector Row (all 8 frameworks)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CodeFormat.entries) { fmt ->
                GlassChip(
                    label = fmt.shortTag,
                    selected = selectedFormat == fmt,
                    onClick = { selectedFormat = fmt },
                    leadingIcon = if (selectedFormat == fmt) Icons.Default.Code else null
                )
            }
        }

        // File Tabs + Mode Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(files.indices.toList()) { idx ->
                    val f = files[idx]
                    val sel = idx == activeFileIdx
                    GlassChip(
                        label = f.path.substringAfterLast('/'),
                        selected = sel,
                        onClick = {
                            activeFileIdx = idx
                            editableBuffer = f.content
                        },
                        accent = AccentCyan
                    )
                }
            }
            Spacer(Modifier.size(8.dp))
            GlassChip(
                label = if (editMode) "Highlight" else "Edit",
                selected = editMode,
                onClick = { editMode = !editMode }
            )
        }

        // Syntax-Highlighted Code Viewer / Editor
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SurfaceInput)
                .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        activeFile?.path ?: "No file",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    StatusPill(selectedFormat.label, AccentVioletBright)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    if (editMode) {
                        BasicTextField(
                            value = editableBuffer,
                            onValueChange = { editableBuffer = it },
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 19.sp,
                                color = TextSecondary
                            ),
                            cursorBrush = SolidColor(AccentVioletBright)
                        )
                    } else {
                        val highlighted = remember(editableBuffer) {
                            highlightSyntax(editableBuffer)
                        }
                        Text(
                            text = highlighted,
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 19.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

private val keywordRegex = Regex("""\b(package|import|fun|val|var|class|extends|return|export|const|object|remember|mutableStateOf|true|false|null|override|Widget|StatelessWidget|BuildContext|if|else|listOf|for|in)\b""")
private val typeRegex = Regex("""\b(Color|Modifier|Text|Box|Row|Column|Button|Switch|Checkbox|Slider|OutlinedTextField|Scaffold|Container|LinearGradient|BoxDecoration|TextStyle|FontWeight|TextAlign|RoundedCornerShape|CircleShape|Alignment|Arrangement|Brush|View|TouchableOpacity|StyleSheet|LinearLayout|FrameLayout|TextView|ImageView|EditText)\b""")
private val stringRegex = Regex(""""[^"\\]*(?:\\.[^"\\]*)*"|'[^'\\]*(?:\\.[^'\\]*)*'""")
private val commentRegex = Regex("""//.*|/\*[\s\S]*?\*/|<!--[\s\S]*?-->""")
private val numberRegex = Regex("""\b\d+(?:\.\d+)?(?:dp|sp|px|deg|f)?\b|0x[0-9A-Fa-f]+|#[0-9A-Fa-f]{6,8}""")

private fun highlightSyntax(code: String): AnnotatedString = buildAnnotatedString {
    append(code)
    addStyle(SpanStyle(color = TextSecondary), 0, code.length)

    numberRegex.findAll(code).forEach {
        addStyle(SpanStyle(color = SyntaxNumber), it.range.first, it.range.last + 1)
    }
    typeRegex.findAll(code).forEach {
        addStyle(SpanStyle(color = SyntaxType), it.range.first, it.range.last + 1)
    }
    keywordRegex.findAll(code).forEach {
        addStyle(SpanStyle(color = SyntaxKeyword), it.range.first, it.range.last + 1)
    }
    stringRegex.findAll(code).forEach {
        addStyle(SpanStyle(color = SyntaxString), it.range.first, it.range.last + 1)
    }
    commentRegex.findAll(code).forEach {
        addStyle(SpanStyle(color = SyntaxComment), it.range.first, it.range.last + 1)
    }
}
