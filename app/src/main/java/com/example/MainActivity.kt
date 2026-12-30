package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.codegenerator.CodePreviewScreen
import com.example.editor.AppScreen
import com.example.editor.EditorScreen
import com.example.editor.EditorViewModel
import com.example.projects.ProjectsHubScreen
import com.example.prototype.PrototypePlayerScreen
import com.example.ui.theme.PixelForgeTheme

class MainActivity : ComponentActivity() {

    private val viewModel: EditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelForgeTheme {
                val context = LocalContext.current
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val projects by viewModel.projects.collectAsStateWithLifecycle()
                val assets by viewModel.assets.collectAsStateWithLifecycle()
                val prefs by viewModel.preferences.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    viewModel.toast.collect { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }

                Crossfade(
                    targetState = uiState.screen,
                    animationSpec = tween(220),
                    label = "screen_transition"
                ) { screen ->
                    when (screen) {
                        AppScreen.PROJECTS -> ProjectsHubScreen(
                            projects = projects,
                            onOpenProject = viewModel::openProject,
                            onCreateFromTemplate = viewModel::createFromTemplate,
                            onDuplicateProject = viewModel::duplicateProject,
                            onRenameProject = viewModel::renameProject,
                            onDeleteProject = viewModel::deleteProject,
                            onExportProjectJson = { pid -> viewModel.exportProjectJson(context, pid) },
                            onImportProjectJson = viewModel::importProjectJson,
                            onToast = viewModel::emitToast
                        )

                        AppScreen.EDITOR -> EditorScreen(
                            uiState = uiState,
                            preferences = prefs,
                            assets = assets,
                            vm = viewModel
                        )

                        AppScreen.CODE_PREVIEW -> CodePreviewScreen(
                            document = uiState.document,
                            onBack = { viewModel.navigate(AppScreen.EDITOR) },
                            onExportZip = { fmt, files -> viewModel.exportCodeZip(context, fmt, files) },
                            onToast = viewModel::emitToast
                        )

                        AppScreen.PROTOTYPE -> PrototypePlayerScreen(
                            document = uiState.document,
                            initialFrameId = uiState.selectedIds.firstOrNull(),
                            onClose = { viewModel.navigate(AppScreen.EDITOR) }
                        )
                    }
                }
            }
        }
    }
}
