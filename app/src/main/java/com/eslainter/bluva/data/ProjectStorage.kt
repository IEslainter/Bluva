package com.eslainter.bluva.data

import com.eslainter.bluva.*

import com.eslainter.bluva.data.AnimationFrame
import com.eslainter.bluva.data.AnimationProject
import com.eslainter.bluva.data.DrawingPoint
import com.eslainter.bluva.data.DrawingStroke

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object ProjectStorage {
    private fun folder(context: Context) =
        File(context.filesDir, "bluva_projects").apply { mkdirs() }

    fun save(context: Context, project: AnimationProject) {
        val json = JSONObject().apply {
            put("id", project.id)
            put("name", project.name)
            put("fps", project.fps.coerceIn(1, 60))
            put("brushSize", project.brushSize.coerceIn(1f, 35f))
            put("selectedColor", project.selectedColor)
            put("selectedTool", project.selectedTool)
            put("onionSkin", project.onionSkin)
            put("updatedAt", project.updatedAt)
            put("frames", JSONArray().apply {
                project.frames.forEach { frame ->
                    put(JSONObject().apply {
                        put("strokes", JSONArray().apply {
                            frame.strokes.forEach { stroke ->
                                put(JSONObject().apply {
                                    put("color", stroke.color)
                                    put("width", stroke.width)
                                    put("isEraser", stroke.isEraser)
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
        val destination = File(folder(context), "${project.id}.json")
        val temporary = File(folder(context), "${project.id}.tmp")
        temporary.writeText(json.toString())
        if (!temporary.renameTo(destination)) {
            destination.writeText(temporary.readText())
            temporary.delete()
        }
    }

    fun loadAll(context: Context): List<AnimationProject> {
        return folder(context).listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    val json = JSONObject(file.readText())
                    val framesJson = json.optJSONArray("frames") ?: JSONArray()
                    val frames = mutableListOf<AnimationFrame>()

                    for (i in 0 until framesJson.length()) {
                        val strokesJson = framesJson.getJSONObject(i)
                            .optJSONArray("strokes") ?: JSONArray()
                        val strokes = mutableListOf<DrawingStroke>()

                        for (j in 0 until strokesJson.length()) {
                            val strokeJson = strokesJson.getJSONObject(j)
                            val pointsJson = strokeJson.optJSONArray("points")
                                ?: JSONArray()
                            val points = mutableListOf<DrawingPoint>()

                            for (k in 0 until pointsJson.length()) {
                                val p = pointsJson.getJSONObject(k)
                                points.add(
                                    DrawingPoint(
                                        p.optDouble("x").toFloat(),
                                        p.optDouble("y").toFloat()
                                    )
                                )
                            }

                            strokes.add(
                                DrawingStroke(
                                    points,
                                    strokeJson.optInt("color", 0xFF2585D1.toInt()),
                                    strokeJson.optDouble("width", 5.0).toFloat(),
                                    strokeJson.optBoolean("isEraser", false)
                                )
                            )
                        }
                        frames.add(AnimationFrame(strokes))
                    }

                    AnimationProject(
                        id = json.getString("id"),
                        name = json.optString("name", "Proyecto"),
                        fps = json.optInt("fps", 12).coerceIn(1, 60),
                        frames = frames.ifEmpty { listOf(AnimationFrame()) },
                        brushSize = json.optDouble("brushSize", 5.0).toFloat().coerceIn(1f, 35f),
                        selectedColor = json.optInt("selectedColor", 0xFF2585D1.toInt()),
                        selectedTool = json.optString("selectedTool", "Lápiz")
                            .takeIf { it in listOf("Lápiz", "Pincel", "Marcador", "Borrador", "Línea") } ?: "Lápiz",
                        onionSkin = json.optBoolean("onionSkin", true),
                        updatedAt = json.optLong("updatedAt")
                    )
                } catch (_: Exception) {
                    null
                }
            } ?: emptyList()
    }

    fun delete(context: Context, project: AnimationProject) {
        File(folder(context), "${project.id}.json").delete()
    }
}
