package com.eslainter.bluva

import android.widget.Toast
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.WindowInsets
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.eslainter.bluva.data.AnimationLayer
import com.eslainter.bluva.data.AnimationProject
import com.eslainter.bluva.data.ProjectStorage
import com.eslainter.bluva.data.RigCharacter
import com.eslainter.bluva.data.RigStorage
import com.eslainter.bluva.editor.AnimationEditor
import com.eslainter.bluva.ui.ProjectHome
import com.eslainter.bluva.ui.RigLibraryScreen
import com.eslainter.bluva.ui.bg
import com.eslainter.bluva.ui.bluvaTypography
import com.eslainter.bluva.ui.applyBluvaAppearance
import com.eslainter.bluva.ui.accent
import com.eslainter.bluva.ui.panel
import com.eslainter.bluva.ui.textMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

@Composable
fun BluvaApp() {
    val context = LocalContext.current
    val activity = remember(context) { context.findBluvaActivity() }
    val scope = rememberCoroutineScope()
    val saveMutex = remember { Mutex() }
    val projects = remember {
        mutableStateListOf<AnimationProject>().apply {
            addAll(ProjectStorage.loadAll(context))
        }
    }
    var active by remember { mutableStateOf<AnimationProject?>(null) }
    var showRigLibrary by remember { mutableStateOf(false) }
    val rigs = remember { mutableStateListOf<RigCharacter>().apply { addAll(RigStorage.loadAll(context)) } }
    var pendingExport by remember { mutableStateOf<AnimationProject?>(null) }
    val preferences = remember { context.getSharedPreferences("bluva_preferences", android.content.Context.MODE_PRIVATE) }
    var desktopMode by remember { mutableStateOf(preferences.getBoolean("desktop_mode", false)) }
    var appearanceMode by remember { mutableStateOf(preferences.getString("appearance_mode", "Oscuro") ?: "Oscuro") }
    var accentName by remember { mutableStateOf(preferences.getString("accent_name", "Azul") ?: "Azul") }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()

    DisposableEffect(active != null, activity) {
        val window = activity?.window
        if (window != null) {
            if (active != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.insetsController?.let { controller ->
                        controller.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    }
                } else {
                    @Suppress("DEPRECATION")
                    window.decorView.systemUiVisibility = (
                        View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    )
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.insetsController?.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                } else {
                    @Suppress("DEPRECATION")
                    window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
                }
            }
        }
        onDispose {
            if (window != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.insetsController?.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                } else {
                    @Suppress("DEPRECATION")
                    window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val project = pendingExport
        if (uri != null && project != null) {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        saveMutex.withLock { ProjectStorage.exportProject(context, project, uri) }
                    }
                }
                result.onSuccess {
                    Toast.makeText(context, "Proyecto exportado", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "No se pudo exportar el proyecto", Toast.LENGTH_LONG).show()
                }
            }
        }
        pendingExport = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ProjectStorage.importProject(context, uri)
                    }
                }
                result.onSuccess { imported ->
                    projects.add(imported)
                    Toast.makeText(context, "Proyecto importado", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, it.message ?: "Archivo Bluva no válido", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LaunchedEffect(appearanceMode, accentName, systemDark) {
        val resolvedMode = if (appearanceMode == "Sistema") {
            if (systemDark) "Oscuro" else "Claro"
        } else appearanceMode
        applyBluvaAppearance(resolvedMode, accentName)
    }

    fun save(project: AnimationProject) {
        val updated = project.copy(updatedAt = System.currentTimeMillis())
        val index = projects.indexOfFirst { it.id == updated.id }
        if (index >= 0) projects[index] = updated else projects.add(updated)
        active = updated
        scope.launch(Dispatchers.IO) {
            runCatching {
                saveMutex.withLock { ProjectStorage.save(context, updated) }
            }
        }
    }

    val colors = if (appearanceMode == "Claro" || (appearanceMode == "Sistema" && !systemDark)) {
        lightColorScheme(primary = accent, secondary = accent, background = bg, surface = panel, onSurface = textMain, onPrimary = bg)
    } else {
        darkColorScheme(primary = accent, secondary = accent, background = bg, surface = panel, onSurface = textMain, onPrimary = bg)
    }

    MaterialTheme(colorScheme = colors, typography = bluvaTypography) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            if (showRigLibrary) {
                RigLibraryScreen(
                    rigs = rigs,
                    onCreate = { rig ->
                        scope.launch(Dispatchers.IO) {
                            runCatching { RigStorage.save(context, rig, false) }.onSuccess {
                                withContext(Dispatchers.Main) { rigs.removeAll { it.id == rig.id }; rigs.add(0, rig) }
                            }.onFailure { error -> withContext(Dispatchers.Main) { Toast.makeText(context, error.message ?: "No se pudo crear el rig", Toast.LENGTH_LONG).show() } }
                        }
                    },
                    onSave = { rig ->
                        scope.launch(Dispatchers.IO) {
                            runCatching { RigStorage.save(context, rig) }.onSuccess {
                                val saved = RigStorage.load(context, rig.id) ?: rig
                                withContext(Dispatchers.Main) { val index = rigs.indexOfFirst { it.id == rig.id }; if (index >= 0) rigs[index] = saved else rigs.add(0, saved) }
                            }.onFailure { error -> withContext(Dispatchers.Main) { Toast.makeText(context, error.message ?: "No se pudo guardar el rig", Toast.LENGTH_LONG).show() } }
                        }
                    },
                    onDelete = { rig ->
                        scope.launch(Dispatchers.IO) {
                            runCatching { RigStorage.delete(context, rig.id) }
                            withContext(Dispatchers.Main) { rigs.removeAll { it.id == rig.id } }
                        }
                    },
                    onBack = { showRigLibrary = false }
                )
            } else if (active == null) {
                ProjectHome(
                    projects = projects,
                    onCreate = { name, fps, canvasWidth, canvasHeight ->
                        save(
                            AnimationProject(
                                id = UUID.randomUUID().toString(),
                                name = name,
                                fps = fps,
                                canvasWidth = canvasWidth,
                                canvasHeight = canvasHeight,
                                layers = listOf(
                                    AnimationLayer(
                                        id = UUID.randomUUID().toString(),
                                        name = "Dibujo",
                                        strokesByFrame = listOf(emptyList())
                                    )
                                )
                            )
                        )
                    },
                    onOpen = { active = it },
                    onDelete = {
                        projects.remove(it)
                        scope.launch(Dispatchers.IO) {
                            runCatching { ProjectStorage.delete(context, it) }
                        }
                    },
                    onImport = {
                        importLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                    },
                    onExport = { project ->
                        pendingExport = project
                        exportLauncher.launch(project.name + ".bluva")
                    },
                    onOpenRigs = { showRigLibrary = true },
                    desktopMode = desktopMode,
                    onDesktopMode = {
                        desktopMode = it
                        preferences.edit().putBoolean("desktop_mode", it).apply()
                    },
                    appearanceMode = appearanceMode,
                    onAppearanceMode = {
                        appearanceMode = it
                        preferences.edit().putString("appearance_mode", it).apply()
                    },
                    accentName = accentName,
                    onAccentName = {
                        accentName = it
                        preferences.edit().putString("accent_name", it).apply()
                    }
                )
            } else {
                AnimationEditor(
                    project = active!!,
                    onChange = { save(it) },
                    onBack = { active = null },
                    desktopMode = desktopMode
                )
            }
        }
    }
}

private tailrec fun Context.findBluvaActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findBluvaActivity()
    else -> null
}
