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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.eslainter.bluva.data.AnimationLayer
import com.eslainter.bluva.data.AnimationProject
import com.eslainter.bluva.data.ProjectStorage
import com.eslainter.bluva.data.CharacterLibraryStorage
import com.eslainter.bluva.data.CharacterLibrarySnapshot
import com.eslainter.bluva.data.BluvaRelease
import com.eslainter.bluva.data.UpdateManager
import com.eslainter.bluva.editor.AnimationEditor
import com.eslainter.bluva.ui.ProjectHome
import com.eslainter.bluva.ui.CharacterLibraryScreen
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
    var showCharacterLibrary by remember { mutableStateOf(false) }
    var characterLibrary by remember { mutableStateOf(CharacterLibraryStorage.load(context)) }
    var assetImportTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingDuplicateUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var showDuplicateDialog by remember { mutableStateOf(false) }
    var pendingProjectUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var showProjectImportDialog by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<AnimationProject?>(null) }
    val preferences = remember { context.getSharedPreferences("bluva_preferences", android.content.Context.MODE_PRIVATE) }
    var desktopMode by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { preferences.edit().putBoolean("desktop_mode", true).apply() }
    var appearanceMode by remember { mutableStateOf(preferences.getString("appearance_mode", "Oscuro") ?: "Oscuro") }
    var canvasBackground by remember { mutableStateOf(preferences.getString("canvas_background", "Blanco") ?: "Blanco") }
    var accentName by remember { mutableStateOf(preferences.getString("accent_name", "Azul") ?: "Azul") }
    var updateChannel by remember { mutableStateOf(preferences.getString("update_channel", "estable") ?: "estable") }
    var availableUpdate by remember { mutableStateOf<BluvaRelease?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateChecking by remember { mutableStateOf(false) }
    var updateDownloading by remember { mutableStateOf(false) }
    var updateError by remember { mutableStateOf<String?>(null) }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()

    LaunchedEffect(updateChannel) {
        val lastCheck = preferences.getLong("last_update_check_$updateChannel", 0L)
        if (System.currentTimeMillis() - lastCheck < 6 * 60 * 60 * 1000L) return@LaunchedEffect
        updateChecking = true
        val result = runCatching {
            withContext(Dispatchers.IO) { UpdateManager.findUpdate(context, updateChannel) }
        }
        result.onSuccess { release ->
            preferences.edit().putLong("last_update_check_$updateChannel", System.currentTimeMillis()).apply()
            availableUpdate = release
            if (release != null) showUpdateDialog = true
        }
        updateChecking = false
    }

    fun checkForUpdates() {
        scope.launch {
            updateChecking = true
            updateError = null
            val result = runCatching {
                withContext(Dispatchers.IO) { UpdateManager.findUpdate(context, updateChannel) }
            }
            result.onSuccess { release ->
                preferences.edit().putLong("last_update_check", System.currentTimeMillis()).apply()
                availableUpdate = release
                if (release != null) showUpdateDialog = true
                else Toast.makeText(context, "Bluva ya está actualizada", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, it.message ?: "No se pudo buscar actualizaciones", Toast.LENGTH_LONG).show()
            }
            updateChecking = false
        }
    }

    fun installUpdate() {
        val release = availableUpdate ?: return
        scope.launch {
            updateDownloading = true
            updateError = null
            val result = runCatching {
                withContext(Dispatchers.IO) { UpdateManager.downloadAndVerify(context, release) }
            }
            updateDownloading = false
            result.onSuccess { apk ->
                showUpdateDialog = false
                runCatching { UpdateManager.install(context, apk) }
                    .onFailure { Toast.makeText(context, it.message ?: "No se pudo abrir el instalador", Toast.LENGTH_LONG).show() }
            }.onFailure {
                updateError = it.message ?: "No se pudo descargar la actualización."
            }
        }
    }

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

    val characterAssetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = assetImportTarget
        if (uri != null && target != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            if (CharacterLibraryStorage.displayName(context, uri).endsWith(".bluva", true)) {
                pendingProjectUri = uri
                showProjectImportDialog = true
            } else {
                runCatching { CharacterLibraryStorage.importAsset(context, target.first, target.second, uri) }
                    .onSuccess { (updated, asset) ->
                        if (asset == null) {
                            pendingDuplicateUri = uri
                            showDuplicateDialog = true
                        } else {
                            characterLibrary = updated
                            Toast.makeText(context, "Archivo agregado a la biblioteca global", Toast.LENGTH_SHORT).show()
                        }
                    }.onFailure {
                        Toast.makeText(context, it.message ?: "No se pudo importar el archivo", Toast.LENGTH_LONG).show()
                    }
                if (pendingDuplicateUri == null) assetImportTarget = null
            }
        }
    }

    fun resolveProjectImport(extractDrawings: Boolean) {
        val uri = pendingProjectUri ?: return
        val target = assetImportTarget
        if (target != null) {
            runCatching {
                if (extractDrawings) {
                    val (updated, count) = CharacterLibraryStorage.extractProjectDrawings(context, target.first, target.second, uri)
                    updated to count
                } else {
                    val (updated, asset) = CharacterLibraryStorage.importAsset(context, target.first, target.second, uri, "duplicate")
                    updated to if (asset != null) 1 else 0
                }
            }.onSuccess { (updated, count) ->
                characterLibrary = updated
                Toast.makeText(context, if (extractDrawings) "$count dibujos extraídos" else "Proyecto guardado en la biblioteca", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, it.message ?: "No se pudo importar el proyecto", Toast.LENGTH_LONG).show()
            }
        }
        pendingProjectUri = null
        assetImportTarget = null
        showProjectImportDialog = false
    }

    fun resolveDuplicate(mode: String) {
        val uri = pendingDuplicateUri ?: return
        val target = assetImportTarget
        if (target != null) {
            runCatching { CharacterLibraryStorage.importAsset(context, target.first, target.second, uri, mode) }
                .onSuccess { (updated, asset) ->
                    if (asset != null) characterLibrary = updated
                    Toast.makeText(context, if (asset == null) "Importación omitida" else "Archivo actualizado", Toast.LENGTH_SHORT).show()
                }
                .onFailure { Toast.makeText(context, it.message ?: "No se pudo resolver el duplicado", Toast.LENGTH_LONG).show() }
        }
        pendingDuplicateUri = null
        assetImportTarget = null
        showDuplicateDialog = false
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
            if (showCharacterLibrary) {
                CharacterLibraryScreen(
                    snapshot = characterLibrary,
                    onSnapshotChange = { updated ->
                        characterLibrary = updated
                        scope.launch(Dispatchers.IO) { runCatching { CharacterLibraryStorage.save(context, updated) } }
                    },
                    onImport = { characterId, folder ->
                        assetImportTarget = characterId to folder
                        characterAssetLauncher.launch(arrayOf("*/*"))
                    },
                    onBack = { showCharacterLibrary = false }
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
                    onOpenCharacterLibrary = { showCharacterLibrary = true },
                    desktopMode = desktopMode,
                    onDesktopMode = {
                        desktopMode = true
                        preferences.edit().putBoolean("desktop_mode", true).apply()
                    },
                    appearanceMode = appearanceMode,
                    onAppearanceMode = {
                        appearanceMode = it
                        preferences.edit().putString("appearance_mode", it).apply()
                    },
                    canvasBackground = canvasBackground,
                    onCanvasBackground = {
                        canvasBackground = it
                        preferences.edit().putString("canvas_background", it).apply()
                    },
                    accentName = accentName,
                    onAccentName = {
                        accentName = it
                        preferences.edit().putString("accent_name", it).apply()
                    },
                    updateChannel = updateChannel,
                    onUpdateChannel = {
                        updateChannel = it
                        preferences.edit().putString("update_channel", it).apply()
                    },
                    onCheckUpdates = { checkForUpdates() }
                )
            } else {
                AnimationEditor(
                    project = active!!,
                    onChange = { save(it) },
                    onBack = { active = null },
                    desktopMode = desktopMode,
                    characterLibrary = characterLibrary,
                    canvasBackground = canvasBackground
                )
            }
        }
    }
    if (showUpdateDialog && availableUpdate != null) {
        val release = availableUpdate!!
        AlertDialog(
            onDismissRequest = { if (!updateDownloading) showUpdateDialog = false },
            title = { Text("Actualización disponible") },
            text = {
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    Text("Bluva ${release.version}", style = MaterialTheme.typography.titleMedium)
                    Text(release.notes, style = MaterialTheme.typography.bodySmall)
                    if (updateDownloading) {
                        androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text("Descargando y verificando el archivo…", style = MaterialTheme.typography.bodySmall)
                    }
                    updateError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Text(
                        "Android solicitará tu autorización para instalar. La actualización solo funcionará si está firmada con la misma clave que esta instalación.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { installUpdate() }, enabled = !updateDownloading) {
                    Text(if (updateDownloading) "Descargando…" else "Descargar e instalar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }, enabled = !updateDownloading) {
                    Text("Más tarde")
                }
            }
        )
    }
    if (showProjectImportDialog) {
        AlertDialog(
            onDismissRequest = { pendingProjectUri = null; assetImportTarget = null; showProjectImportDialog = false },
            title = { Text("Importar proyecto BLUVA") },
            text = { Text("¿Qué quieres guardar en la carpeta seleccionada?") },
            confirmButton = { TextButton(onClick = { resolveProjectImport(false) }) { Text("Proyecto completo") } },
            dismissButton = {
                Column {
                    TextButton(onClick = { resolveProjectImport(true) }) { Text("Extraer dibujos") }
                    TextButton(onClick = { pendingProjectUri = null; assetImportTarget = null; showProjectImportDialog = false }) { Text("Cancelar") }
                }
            }
        )
    }

    if (showDuplicateDialog) {
        AlertDialog(
            onDismissRequest = { resolveDuplicate("skip") },
            title = { Text("Archivo duplicado") },
            text = {
                Column {
                    Text("Este archivo ya existe en la biblioteca de este personaje.")
                    TextButton(onClick = { resolveDuplicate("duplicate") }) { Text("Guardar también como copia") }
                }
            },
            confirmButton = { TextButton(onClick = { resolveDuplicate("replace") }) { Text("Reemplazar original") } },
            dismissButton = { TextButton(onClick = { resolveDuplicate("skip") }) { Text("Omitir") } }
        )
    }

}

private tailrec fun Context.findBluvaActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findBluvaActivity()
    else -> null
}
