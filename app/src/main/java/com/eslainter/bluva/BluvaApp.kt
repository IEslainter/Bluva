package com.eslainter.bluva

import com.eslainter.bluva.data.*
import com.eslainter.bluva.ui.*
import com.eslainter.bluva.editor.*

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sqrt

@Composable
fun BluvaApp() {

    val context = LocalContext.current

    val projects = remember {
        mutableStateListOf<AnimationProject>().apply {
            addAll(ProjectStorage.loadAll(context))
        }
    }

    var activeProject by remember {
        mutableStateOf<AnimationProject?>(null)
    }

    fun saveProject(project: AnimationProject) {
        val updated = project.copy(
            updatedAt = System.currentTimeMillis()
        )

        ProjectStorage.save(context, updated)

        val index = projects.indexOfFirst {
            it.id == updated.id
        }

        if (index >= 0) {
            projects[index] = updated
        } else {
            projects.add(updated)
        }

        activeProject = updated
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bg
        ) {
            if (activeProject == null) {

                ProjectHome(
                    projects = projects,
                    onCreate = { name ->
                        saveProject(
                            AnimationProject(
                                id = UUID.randomUUID().toString(),
                                name = name
                            )
                        )
                    },
                    onOpen = {
                        activeProject = it
                    },
                    onDelete = {
                        ProjectStorage.delete(context, it)
                        projects.remove(it)
                    }
                )

            } else {

                AnimationEditor(
                    project = activeProject!!,
                    onChange = { saveProject(it) },
                    onBack = {
                        activeProject?.let {
                            ProjectStorage.save(context, it)
                        }
                        activeProject = null
                    }
                )
            }
        }
    }
}

// --------------------------------------------------
// PROYECTOS
// --------------------------------------------------
