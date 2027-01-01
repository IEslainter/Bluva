package com.eslainter.bluva.data

import com.eslainter.bluva.*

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

object ProjectStorage {

    private fun folder(context: android.content.Context) =
        File(context.filesDir, "bluva_projects").apply {
            mkdirs()
        }

    fun save(
        context: android.content.Context,
        project: AnimationProject
    ) {
        val json = JSONObject().apply {
            put("id", project.id)
            put("name", project.name)
            put("fps", project.fps)
            put("updatedAt", project.updatedAt)

            put("frames", JSONArray().apply {
                project.frames.forEach { frame ->
                    put(JSONObject().apply {
                        put("strokes", JSONArray().apply {
                            frame.strokes.forEach { stroke ->
                                put(JSONObject().apply {
                                    put("color", stroke.color)
                                    put("width", stroke.width)
                                    put("type", stroke.type)

                                    put("points", JSONArray().apply {
                                        stroke.points.forEach { point ->
                                            put(JSONObject().apply {
                                                put("x", point.x)
                                                put("y", point.y)
                                            })
                                        }
                                    })
                                })
                            }
                        })
                    })
                }
            })
        }

        File(folder(context), "${project.id}.json")
            .writeText(json.toString())
    }

    fun loadAll(
        context: android.content.Context
    ): List<AnimationProject> {

        return folder(context).listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    val json = JSONObject(file.readText())
                    val frameArray =
                        json.optJSONArray("frames") ?: JSONArray()

                    val frames = mutableListOf<AnimationFrame>()

                    for (i in 0 until frameArray.length()) {
                        val frameJson = frameArray.getJSONObject(i)
                        val strokeArray =
                            frameJson.optJSONArray("strokes") ?: JSONArray()

                        val strokes = mutableListOf<DrawingStroke>()

                        for (j in 0 until strokeArray.length()) {
                            val strokeJson = strokeArray.getJSONObject(j)
                            val pointArray =
                                strokeJson.optJSONArray("points") ?: JSONArray()

                            val points = mutableListOf<DrawingPoint>()

                            for (k in 0 until pointArray.length()) {
                                val point = pointArray.getJSONObject(k)

                                points.add(
                                    DrawingPoint(
                                        point.optDouble("x").toFloat(),
                                        point.optDouble("y").toFloat()
                                    )
                                )
                            }

                            strokes.add(
                                DrawingStroke(
                                    points = points,
                                    color = strokeJson.optInt(
                                        "color",
                                        0xFF2585D1.toInt()
                                    ),
                                    width = strokeJson.optDouble(
                                        "width",
                                        5.0
                                    ).toFloat(),
                                    type = strokeJson.optString(
                                        "type",
                                        "freehand"
                                    )
                                )
                            )
                        }

                        frames.add(AnimationFrame(strokes))
                    }

                    AnimationProject(
                        id = json.getString("id"),
                        name = json.optString("name", "Proyecto"),
                        fps = json.optInt("fps", 12),
                        frames = frames.ifEmpty {
                            listOf(AnimationFrame())
                        },
                        updatedAt = json.optLong("updatedAt")
                    )

                } catch (_: Exception) {
                    null
                }
            } ?: emptyList()
    }

    fun delete(
        context: android.content.Context,
        project: AnimationProject
    ) {
        File(folder(context), "${project.id}.json").delete()
    }
}
