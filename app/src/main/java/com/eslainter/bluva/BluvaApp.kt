package com.eslainter.bluva

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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

    fun save(project: AnimationProject) {
        val updated = project.copy(updatedAt = System.currentTimeMillis())
        val index = projects.indexOfFirst { it.id == updated.id }
        if (index >= 0) projects[index] = updated else projects.add(updated)
        active = updated

        // Disk I/O is kept off the UI thread. A mutex preserves save order so
        // a slower previous write cannot overwrite a newer drawing.
        scope.launch(Dispatchers.IO) {
            runCatching {
                saveMutex.withLock { ProjectStorage.save(context, updated) }
            }
        }
    }

    MaterialTheme(typography = bluvaTypography) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            if (active == null) {
                ProjectHome(
                    projects = projects,
                    onCreate = { name, fps ->
                        save(
                            AnimationProject(
                                id = UUID.randomUUID().toString(),
                                name = name,
                                fps = fps,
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
                    }
                )
            } else {
                AnimationEditor(
                    project = active!!,
                    onChange = { save(it) },
                    onBack = { active = null }
                )
            }
        }
    }
}
