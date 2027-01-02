package com.eslainter.bluva.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.IOException
import java.util.UUID
import android.util.Base64

object ProjectStorage {
    private fun folder(context: Context) =
        File(context.filesDir, "bluva_projects").apply { mkdirs() }

    private fun strokeToJson(stroke: DrawingStroke) = JSONObject().apply {
        put("color", stroke.color)
        put("width", stroke.width)
        put("isEraser", stroke.isEraser)
        put("normalized", stroke.normalized)
        put("shape", stroke.shape)
        put("brushPreset", stroke.brushPreset)
        put("points", JSONArray().apply {
            stroke.points.forEach { point ->
                put(JSONObject().apply {
                    put("x", point.x)
                    put("y", point.y)
                })
            }
        })
    }

    private fun strokesToJson(strokes: List<DrawingStroke>) =
        JSONArray().apply { strokes.forEach { put(strokeToJson(it)) } }

    private fun jsonToStrokes(array: JSONArray?): List<DrawingStroke> {
        if (array == null) return emptyList()
        val result = mutableListOf<DrawingStroke>()
        for (i in 0 until array.length()) {
            val stroke = array.optJSONObject(i) ?: continue
            val pointArray = stroke.optJSONArray("points") ?: JSONArray()
            val points = mutableListOf<DrawingPoint>()
            for (j in 0 until pointArray.length()) {
                val point = pointArray.optJSONObject(j) ?: continue
                points.add(DrawingPoint(point.optDouble("x").toFloat(), point.optDouble("y").toFloat()))
            }
            result.add(
                DrawingStroke(
                    points = points,
                    color = stroke.optInt("color", 0xFF2585D1.toInt()),
                    width = stroke.optDouble("width", 5.0).toFloat().coerceIn(0.25f, 160f),
                    isEraser = stroke.optBoolean("isEraser", false),
                    normalized = stroke.optBoolean("normalized", false),
                    shape = stroke.optString("shape", "path").takeIf {
                        it in setOf("path", "line", "rectangle", "ellipse")
                    } ?: "path",
                    brushPreset = stroke.optString("brushPreset", "Lápiz").takeIf {
                        it in setOf("Lápiz", "Suave", "Texturizado", "Tinta")
                    } ?: "Lápiz"
                )
            )
        }
        return result
    }

    fun save(context: Context, project: AnimationProject) {
        val json = JSONObject().apply {
            put("schemaVersion", 2)
            put("id", project.id)
            put("name", project.name)
            put("fps", project.fps.coerceIn(1, 60))
            put("brushSize", project.brushSize.coerceIn(0.5f, 160f))
            put("stabilizer", project.stabilizer.coerceIn(0, 100))
            put("selectedColor", project.selectedColor)
            put("selectedTool", project.selectedTool)
            put("onionSkin", project.onionSkin)
            put("onionPrevious", project.onionPrevious.coerceIn(0, 4))
            put("onionNext", project.onionNext.coerceIn(0, 4))
            put("onionOpacity", project.onionOpacity.coerceIn(0.05f, 0.8f))
            put("cameraZoom", project.cameraZoom.coerceIn(0.25f, 4f))
            put("cameraOffsetX", project.cameraOffsetX.coerceIn(-2000f, 2000f))
            put("cameraOffsetY", project.cameraOffsetY.coerceIn(-2000f, 2000f))
            put("playbackMode", project.playbackMode)
            put("playbackStartFrame", project.playbackStartFrame.coerceIn(0, project.frames.lastIndex.coerceAtLeast(0)))
            put("canvasWidth", project.canvasWidth.coerceIn(256, 4096))
            put("canvasHeight", project.canvasHeight.coerceIn(256, 4096))
            put("showGrid", project.showGrid)
            put("audioUri", project.audioUri)
            put("audioName", project.audioName)
            put("audioOffsetMs", project.audioOffsetMs.coerceIn(-600000, 600000))
            put("audioVolume", project.audioVolume.coerceIn(0f, 1f))
            put("audioClips", JSONArray().apply {
                project.audioClips.forEach { clip ->
                    put(JSONObject().apply {
                        put("id", clip.id)
                        put("name", clip.name)
                        put("uri", clip.uri)
                        put("timelineStartMs", clip.timelineStartMs.coerceAtLeast(0L))
                        put("sourceStartMs", clip.sourceStartMs.coerceAtLeast(0L))
                        put("sourceEndMs", clip.sourceEndMs.coerceAtLeast(clip.sourceStartMs + 1L))
                        put("volume", clip.volume.coerceIn(0f, 1f))
                        put("muted", clip.muted)
                    })
                }
            })
            put("brushPreset", project.brushPreset)
            put("drawingLibrary", JSONArray().apply {
                project.drawingLibrary.forEach { asset ->
                    put(JSONObject().apply {
                        put("id", asset.id)
                        put("name", asset.name)
                        put("category", asset.category)
                        put("createdAt", asset.createdAt)
                        put("strokes", strokesToJson(asset.strokes))
                    })
                }
            })
            put("lipSyncCues", JSONObject().apply {
                project.lipSyncCues.forEach { (frame, cue) ->
                    if (frame >= 0 && cue in setOf("A", "E", "I", "O", "U", "M-B-P", "F-V", "L", "Sonrisa", "Cerrada", "Abierta")) {
                        put(frame.toString(), cue)
                    }
                }
            })
            put("updatedAt", project.updatedAt)
            put("frames", JSONArray().apply {
                project.frames.forEach { frame ->
                    put(JSONObject().apply {
                        put("strokes", strokesToJson(frame.strokes))
                        put("exposure", frame.exposure.coerceIn(1, 24))
                    })
                }
            })
            put("layers", JSONArray().apply {
                project.layers.forEach { layer ->
                    put(JSONObject().apply {
                        put("id", layer.id)
                        put("name", layer.name)
                        put("visible", layer.visible)
                        put("locked", layer.locked)
                        put("opacity", layer.opacity.coerceIn(0f, 1f))
                        put("depth", layer.depth.coerceIn(0f, 100f))
                        put("cels", JSONArray().apply {
                            layer.strokesByFrame.forEach { put(strokesToJson(it)) }
                        })
                        put("images", JSONArray().apply {
                            layer.imagePathsByFrame.forEach { put(it ?: JSONObject.NULL) }
                        })
                    })
                }
            })
        }

        val directory = folder(context)
        val destination = File(directory, "${project.id}.json")
        val temporary = File(directory, "${project.id}.tmp")
        val backup = File(directory, "${project.id}.json.bak")
        FileOutputStream(temporary).use { stream ->
            stream.write(json.toString().toByteArray(Charsets.UTF_8))
            stream.fd.sync()
        }
        if (destination.exists()) {
            // Keep a bounded revision history before replacing the current project.
            val history = File(directory, "history/${project.id}").apply { mkdirs() }
            val revisionName = "${System.currentTimeMillis()}-${project.updatedAt}.json"
            val revision = File(history, revisionName)
            runCatching { destination.copyTo(revision, overwrite = true) }
            history.listFiles()?.filter { it.isFile && it.extension == "json" }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(10)?.forEach { it.delete() }
            if (backup.exists() && !backup.delete()) {
                temporary.delete()
                throw IOException("Could not replace project backup")
            }
            if (!destination.renameTo(backup)) {
                temporary.delete()
                throw IOException("Could not preserve previous project file")
            }
        }
        if (!temporary.renameTo(destination)) {
            if (backup.exists()) backup.renameTo(destination)
            temporary.delete()
            throw IOException("Could not commit project file")
        }
    }

    /** Returns newest automatic revisions first. */
    fun listHistory(context: Context, projectId: String): List<File> {
        val history = File(folder(context), "history/$projectId")
        return history.listFiles()
            ?.filter { it.isFile && it.extension == "json" }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    /** Restores a selected automatic revision as the current project file. */
    fun restoreHistory(context: Context, projectId: String, revision: File): Boolean {
        val history = File(folder(context), "history/$projectId").canonicalFile
        val candidate = revision.canonicalFile
        if (candidate.parentFile != history || !candidate.isFile || candidate.extension != "json") return false
        val parsed = runCatching { JSONObject(candidate.readText(Charsets.UTF_8)) }.getOrNull() ?: return false
        if (parsed.optString("id") != projectId || parsed.optInt("schemaVersion", -1) != 2) return false
        val destination = File(folder(context), "$projectId.json")
        val temporary = File(folder(context), "$projectId.restore.tmp")
        return runCatching {
            candidate.copyTo(temporary, overwrite = true)
            if (destination.exists()) {
                val safety = File(folder(context), "$projectId.pre-restore.json")
                destination.copyTo(safety, overwrite = true)
            }
            if (!temporary.renameTo(destination)) {
                temporary.delete()
                false
            } else true
        }.getOrDefault(false)
    }

    fun loadAll(context: Context): List<AnimationProject> {
        val directory = folder(context)
        directory.listFiles()
            ?.filter { it.name.endsWith(".json.bak") }
            ?.forEach { backup ->
                val destination = File(backup.parentFile, backup.name.removeSuffix(".bak"))
                val primaryValid = destination.exists() &&
                    runCatching { JSONObject(destination.readText()) }.isSuccess
                if (!primaryValid) {
                    runCatching { backup.copyTo(destination, overwrite = true) }
                }
            }
        return directory.listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    val json = JSONObject(file.readText())
                    val framesJson = json.optJSONArray("frames") ?: JSONArray()
                    val frames = mutableListOf<AnimationFrame>()
                    for (i in 0 until framesJson.length()) {
                        val frame = framesJson.optJSONObject(i) ?: JSONObject()
                        frames.add(
                            AnimationFrame(
                                strokes = jsonToStrokes(frame.optJSONArray("strokes")),
                                exposure = frame.optInt("exposure", 1).coerceIn(1, 24)
                            )
                        )
                    }
                    if (frames.isEmpty()) frames.add(AnimationFrame())

                    val layersJson = json.optJSONArray("layers")
                    val layers = mutableListOf<AnimationLayer>()
                    if (layersJson != null) {
                        for (i in 0 until layersJson.length()) {
                            val layer = layersJson.optJSONObject(i) ?: continue
                            val cels = layer.optJSONArray("cels") ?: JSONArray()
                            val imageCels = layer.optJSONArray("images") ?: JSONArray()
                            val imagePaths = mutableListOf<String?>()
                            for (j in 0 until imageCels.length()) imagePaths.add(imageCels.optString(j).takeIf { it.isNotBlank() && it != "null" })
                            val drawings = mutableListOf<List<DrawingStroke>>()
                            for (j in 0 until cels.length()) {
                                drawings.add(jsonToStrokes(cels.optJSONArray(j)))
                            }
                            while (drawings.size < frames.size) drawings.add(emptyList())
                            layers.add(
                                AnimationLayer(
                                    id = layer.optString("id").ifBlank { "layer_${i}" },
                                    name = layer.optString("name", "Capa ${i + 1}"),
                                    visible = layer.optBoolean("visible", true),
                                    locked = layer.optBoolean("locked", false),
                                    opacity = layer.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                                    depth = layer.optDouble("depth", 0.0).toFloat().coerceIn(0f, 100f),
                                    strokesByFrame = drawings,
                                    imagePathsByFrame = imagePaths
                                )
                            )
                        }
                    }

                    // Migrate projects from the old single-drawing-per-frame format.
                    if (layers.isEmpty()) {
                        layers.add(
                            AnimationLayer(
                                id = "layer_legacy",
                                name = "Dibujo",
                                strokesByFrame = frames.map { it.strokes }
                            )
                        )
                    }

                    AnimationProject(
                        id = json.optString("id", file.nameWithoutExtension),
                        name = json.optString("name", "Proyecto"),
                        fps = json.optInt("fps", 12).coerceIn(1, 60),
                        frames = frames,
                        brushSize = json.optDouble("brushSize", 5.0).toFloat().coerceIn(0.5f, 160f),
                        stabilizer = json.optInt("stabilizer", 0).coerceIn(0, 100),
                        selectedColor = json.optInt("selectedColor", 0xFF2585D1.toInt()),
                        selectedTool = json.optString("selectedTool", "Lápiz"),
                        onionSkin = json.optBoolean("onionSkin", true),
                        layers = layers,
                        onionPrevious = json.optInt("onionPrevious", 1).coerceIn(0, 4),
                        onionNext = json.optInt("onionNext", 1).coerceIn(0, 4),
                        onionOpacity = json.optDouble("onionOpacity", 0.28).toFloat().coerceIn(0.05f, 0.8f),
                        cameraZoom = json.optDouble("cameraZoom", 1.0).toFloat().coerceIn(0.25f, 4f),
                        cameraOffsetX = json.optDouble("cameraOffsetX", 0.0).toFloat().coerceIn(-2000f, 2000f),
                        cameraOffsetY = json.optDouble("cameraOffsetY", 0.0).toFloat().coerceIn(-2000f, 2000f),
                        playbackMode = json.optString("playbackMode", "LOOP")
                            .takeIf { it in setOf("LOOP", "ONCE", "PING_PONG") } ?: "LOOP",
                        playbackStartFrame = json.optInt("playbackStartFrame", 0).coerceIn(0, frames.lastIndex.coerceAtLeast(0)),
                        canvasWidth = json.optInt("canvasWidth", 1920).coerceIn(256, 4096),
                        canvasHeight = json.optInt("canvasHeight", 1080).coerceIn(256, 4096),
                        showGrid = json.optBoolean("showGrid", false),
                        audioUri = json.optString("audioUri", ""),
                        audioName = json.optString("audioName", ""),
                        audioOffsetMs = json.optInt("audioOffsetMs", 0).coerceIn(-600000, 600000),
                        audioVolume = json.optDouble("audioVolume", 1.0).toFloat().coerceIn(0f, 1f),
                        audioClips = json.optJSONArray("audioClips")?.let { clips ->
                            buildList {
                                for (i in 0 until clips.length()) {
                                    val item = clips.optJSONObject(i) ?: continue
                                    val start = item.optLong("sourceStartMs", 0L).coerceAtLeast(0L)
                                    val clip = AudioClip(
                                        id = item.optString("id").ifBlank { "audio_$i" },
                                        name = item.optString("name", "Audio"),
                                        uri = item.optString("uri"),
                                        timelineStartMs = item.optLong("timelineStartMs", 0L).coerceAtLeast(0L),
                                        sourceStartMs = start,
                                        sourceEndMs = item.optLong("sourceEndMs", start + 1L).coerceAtLeast(start + 1L),
                                        volume = item.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1f),
                                        muted = item.optBoolean("muted", false)
                                    )
                                    if (clip.uri.isNotBlank()) add(clip)
                                }
                            }
                        } ?: emptyList(),
                        brushPreset = json.optString("brushPreset", "Lápiz").takeIf {
                            it in setOf("Lápiz", "Suave", "Texturizado", "Tinta")
                        } ?: "Lápiz",
                        lipSyncCues = json.optJSONObject("lipSyncCues")?.let { cues ->
                            buildMap {
                                val keys = cues.keys()
                                while (keys.hasNext()) {
                                    val key = keys.next()
                                    val frameIndex = key.toIntOrNull()
                                    val cue = cues.optString(key)
                                    if (frameIndex != null && frameIndex >= 0 &&
                                        cue in setOf("A", "E", "I", "O", "U", "M-B-P", "F-V", "L", "Sonrisa", "Cerrada", "Abierta")
                                    ) put(frameIndex, cue)
                                }
                            }
                        } ?: emptyMap(),
                        updatedAt = json.optLong("updatedAt", System.currentTimeMillis()),
                        drawingLibrary = json.optJSONArray("drawingLibrary")?.let { assets ->
                            buildList {
                                for (i in 0 until assets.length()) {
                                    val item = assets.optJSONObject(i) ?: continue
                                    val name = item.optString("name").trim()
                                    val strokes = jsonToStrokes(item.optJSONArray("strokes"))
                                    if (name.isNotBlank() && strokes.isNotEmpty()) add(
                                        ReusableDrawing(
                                            id = item.optString("id").ifBlank { "drawing_$i" },
                                            name = name.take(80),
                                            category = item.optString("category", "General").take(40),
                                            strokes = strokes,
                                            createdAt = item.optLong("createdAt", System.currentTimeMillis())
                                        )
                                    )
                                }
                            }
                        } ?: emptyList()
                    )
                } catch (_: Exception) {
                    null
                }
            } ?: emptyList()
    }

    fun exportProject(context: Context, project: AnimationProject, uri: Uri) {
        save(context, project)
        val source = File(folder(context), "${project.id}.json")
        val root = JSONObject(source.readText(Charsets.UTF_8)).apply {
            put("format", "BLUVA")
            put("fileVersion", 1)
        }
        val imageAssets = JSONObject()
        var embeddedBytes = 0L
        val layers = root.optJSONArray("layers") ?: JSONArray()
        for (i in 0 until layers.length()) {
            val images = layers.optJSONObject(i)?.optJSONArray("images") ?: continue
            for (j in 0 until images.length()) {
                val path = images.optString(j).takeIf { it.isNotBlank() && it != "null" } ?: continue
                val imageFile = File(path)
                if (imageFile.isFile) {
                    val bytes = imageFile.readBytes()
                    embeddedBytes += bytes.size
                    if (embeddedBytes > 48L * 1024L * 1024L) throw IOException("Los dibujos importados superan el límite de 48 MB para exportar")
                    imageAssets.put(path, Base64.encodeToString(bytes, Base64.NO_WRAP))
                }
            }
        }
        root.put("imageAssets", imageAssets)
        context.contentResolver.openOutputStream(uri, "w")?.use { output ->
            output.write(root.toString().toByteArray(Charsets.UTF_8))
            output.flush()
        } ?: throw IOException("Could not open destination")
    }

    fun importProject(context: Context, uri: Uri): AnimationProject {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Could not open selected file")
        val bytes = input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                if (total > 64 * 1024 * 1024) {
                    throw IOException("Project file is larger than 64 MB")
                }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        val root = try {
            JSONObject(String(bytes, Charsets.UTF_8))
        } catch (_: Exception) {
            throw IOException("Invalid Bluva project file")
        }
        if (root.optString("format") != "BLUVA" || root.optInt("fileVersion", -1) != 1) {
            throw IOException("Unsupported Bluva file format")
        }
        if (root.optInt("schemaVersion", -1) != 2 ||
            root.optJSONArray("frames") == null ||
            root.optJSONArray("layers") == null
        ) {
            throw IOException("Incomplete or unsupported project data")
        }

        val newId = UUID.randomUUID().toString()
        root.put("id", newId)
        val imageAssets = root.optJSONObject("imageAssets")
        if (imageAssets != null) {
            val destinationDir = File(context.filesDir, "bluva_projects/assets/$newId").apply { mkdirs() }
            val layers = root.optJSONArray("layers") ?: JSONArray()
            for (i in 0 until layers.length()) {
                val images = layers.optJSONObject(i)?.optJSONArray("images") ?: continue
                for (j in 0 until images.length()) {
                    val oldPath = images.optString(j).takeIf { it.isNotBlank() && it != "null" } ?: continue
                    val encoded = imageAssets.optString(oldPath).takeIf { it.isNotBlank() } ?: continue
                    val bytes = try { Base64.decode(encoded, Base64.DEFAULT) } catch (_: Exception) { continue }
                    val extension = File(oldPath).extension.takeIf { it.matches(Regex("[A-Za-z0-9]{1,8}")) } ?: "png"
                    val destination = File(destinationDir, "${UUID.randomUUID()}.$extension")
                    destination.writeBytes(bytes)
                    images.put(j, destination.absolutePath)
                }
            }
            root.remove("imageAssets")
        }
        val directory = folder(context)
        val destination = File(directory, "${newId}.json")
        val temporary = File(directory, "${newId}.import.tmp")
        FileOutputStream(temporary).use { stream ->
            stream.write(root.toString().toByteArray(Charsets.UTF_8))
            stream.fd.sync()
        }
        if (!temporary.renameTo(destination)) {
            temporary.delete()
            throw IOException("Could not store imported project")
        }
        val imported = loadAll(context).firstOrNull { it.id == newId }
        if (imported == null) {
            destination.delete()
            throw IOException("Could not read imported project")
        }
        return imported
    }

    fun delete(context: Context, project: AnimationProject) {
        val directory = folder(context)
        File(directory, "${project.id}.json").delete()
        File(directory, "${project.id}.json.bak").delete()
        File(directory, "${project.id}.tmp").delete()
        File(directory, "${project.id}.import.tmp").delete()
        File(context.filesDir, "bluva_projects/assets/${project.id}").deleteRecursively()
    }
}
