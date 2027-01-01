package com.eslainter.bluva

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
import com.eslainter.bluva.editor.AnimationEditor
import com.eslainter.bluva.ui.ProjectHome
import com.eslainter.bluva.ui.bg
import com.eslainter.bluva.ui.bluvaTypography
import com.eslainter.bluva.ui.applyBluvaAppearance
import com.eslainter.bluva.ui.accent
import com.eslainter.bluva.ui.bg
import com.eslainter.bluva.ui.panel
import com.eslainter.bluva.ui.textMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

@Composable
fun BluvaApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saveMutex = remember { Mutex() }
    val projects = remember {
        mutableStateListOf<AnimationProject>().apply {
            addAll(ProjectStorage.loadAll(context))
        }
    }
    var active by remember { mutableStateOf<AnimationProject?>(null) }
    val preferences = remember { context.getSharedPreferences("bluva_preferences", android.content.Context.MODE_PRIVATE) }
    var desktopMode by remember { mutableStateOf(preferences.getBoolean("desktop_mode", false)) }
    var appearanceMode by remember { mutableStateOf(preferences.getString("appearance_mode", "Oscuro") ?: "Oscuro") }
    var accentName by remember { mutableStateOf(preferences.getString("accent_name", "Azul") ?: "Azul") }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()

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
            if (active == null) {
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
