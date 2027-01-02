package com.eslainter.bluva.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Picture
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID
import java.nio.ByteBuffer
import java.nio.ByteOrder
import com.caverock.androidsvg.SVG

data class CharacterAsset(
    val id: String = UUID.randomUUID().toString(),
    val characterId: String,
    val name: String,
    val folderPath: String = "",
    val originalName: String,
    val mimeType: String,
    val localPath: String,
    val sha256: String,
    val importedAt: Long = System.currentTimeMillis(),
    val strokes: List<DrawingStroke> = emptyList()
)

data class LibraryCharacter(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class CharacterLibrarySnapshot(
    val characters: List<LibraryCharacter> = emptyList(),
    val assets: List<CharacterAsset> = emptyList(),
    val folders: Map<String, List<String>> = emptyMap()
)

/** Global character and drawing-file library. Files live outside individual projects. */
object CharacterLibraryStorage {
    private fun strokesToJson(strokes: List<DrawingStroke>) = JSONArray().apply {
        strokes.forEach { stroke -> put(JSONObject().apply {
            put("color", stroke.color); put("width", stroke.width); put("isEraser", stroke.isEraser)
            put("normalized", stroke.normalized); put("shape", stroke.shape); put("brushPreset", stroke.brushPreset)
            put("widthNormalized", stroke.widthNormalized)
            put("points", JSONArray().apply { stroke.points.forEach { put(JSONObject().put("x", it.x).put("y", it.y)) } })
        }) }
    }

    private fun jsonToStrokes(array: JSONArray?): List<DrawingStroke> = buildList {
        if (array == null) return@buildList
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val points = item.optJSONArray("points") ?: JSONArray()
            add(DrawingStroke(
                points = buildList { for (j in 0 until points.length()) { val point = points.optJSONObject(j) ?: continue; add(DrawingPoint(point.optDouble("x").toFloat(), point.optDouble("y").toFloat())) } },
                color = item.optInt("color", 0xFF2585D1.toInt()),
                width = item.optDouble("width", 5.0).toFloat().coerceIn(0.25f, 160f),
                isEraser = item.optBoolean("isEraser", false),
                normalized = item.optBoolean("normalized", false),
                shape = item.optString("shape", "path"),
                brushPreset = item.optString("brushPreset", "Lápiz"),
                widthNormalized = item.optBoolean("widthNormalized", item.optBoolean("normalized", false))
            ))
        }
    }

    fun displayName(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull() ?: "archivo"

    private const val MAX_ASSET_BYTES = 128L * 1024L * 1024L
    private val supported = setOf("png", "jpg", "jpeg", "psd", "svg", "bluva")

    private fun root(context: Context) = File(context.filesDir, "bluva_character_library").apply { mkdirs() }
    private fun metadata(context: Context) = File(root(context), "library.json")
    private fun safeSegment(value: String): String = value.trim().replace(Regex("[/\\\\\\u0000-\\u001F]"), "_").take(80)

    @Synchronized
    fun load(context: Context): CharacterLibrarySnapshot {
        val file = metadata(context)
        if (!file.exists()) return CharacterLibrarySnapshot()
        return runCatching {
            val json = JSONObject(file.readText(Charsets.UTF_8))
            val chars = json.optJSONArray("characters") ?: JSONArray()
            val assets = json.optJSONArray("assets") ?: JSONArray()
            val folders = json.optJSONObject("folders") ?: JSONObject()
            CharacterLibrarySnapshot(
                characters = buildList {
                    for (i in 0 until chars.length()) {
                        val item = chars.optJSONObject(i) ?: continue
                        val name = item.optString("name").trim()
                        if (name.isNotBlank()) add(LibraryCharacter(item.optString("id").ifBlank { UUID.randomUUID().toString() }, name, item.optLong("createdAt", System.currentTimeMillis())))
                    }
                },
                assets = buildList {
                    for (i in 0 until assets.length()) {
                        val item = assets.optJSONObject(i) ?: continue
                        val path = item.optString("localPath")
                        if (path.isNotBlank() && File(path).isFile) add(CharacterAsset(
                            id = item.optString("id"), characterId = item.optString("characterId"),
                            name = item.optString("name"), folderPath = item.optString("folderPath"),
                            originalName = item.optString("originalName"), mimeType = item.optString("mimeType"),
                            localPath = path, sha256 = item.optString("sha256"),
                            importedAt = item.optLong("importedAt", System.currentTimeMillis()),
                            strokes = jsonToStrokes(item.optJSONArray("strokes"))
                        ))
                    }
                },
                folders = buildMap {
                    val keys = folders.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val values = folders.optJSONArray(key) ?: JSONArray()
                        put(key, buildList { for (i in 0 until values.length()) add(values.optString(i)) })
                    }
                }
            )
        }.getOrDefault(CharacterLibrarySnapshot())
    }

    @Synchronized
    fun save(context: Context, snapshot: CharacterLibrarySnapshot) {
        val json = JSONObject().apply {
            put("version", 1)
            put("characters", JSONArray().apply { snapshot.characters.forEach { c -> put(JSONObject().put("id", c.id).put("name", c.name).put("createdAt", c.createdAt)) } })
            put("assets", JSONArray().apply { snapshot.assets.forEach { a -> put(JSONObject().apply {
                put("id", a.id); put("characterId", a.characterId); put("name", a.name)
                put("folderPath", a.folderPath); put("originalName", a.originalName)
                put("mimeType", a.mimeType); put("localPath", a.localPath)
                put("sha256", a.sha256); put("importedAt", a.importedAt); put("strokes", strokesToJson(a.strokes))
            }) } })
            put("folders", JSONObject().apply { snapshot.folders.forEach { (key, values) -> put(key, JSONArray(values)) } })
        }
        val target = metadata(context)
        val temp = File(target.parentFile, "library.json.tmp")
        FileOutputStream(temp).use { it.write(json.toString().toByteArray(Charsets.UTF_8)); it.fd.sync() }
        if (!temp.renameTo(target)) { temp.delete(); throw IOException("No se pudo guardar la biblioteca global") }
    }

    @Synchronized
    fun createCharacter(context: Context, name: String): CharacterLibrarySnapshot {
        require(name.isNotBlank()) { "Escribe un nombre para el personaje" }
        val current = load(context)
        require(current.characters.none { it.name.equals(name.trim(), true) }) { "Ya existe un personaje con ese nombre" }
        return current.copy(characters = current.characters + LibraryCharacter(name = name.trim().take(80))).also { save(context, it) }
    }

    @Synchronized
    fun createFolder(context: Context, characterId: String, path: String, name: String): CharacterLibrarySnapshot {
        val segment = safeSegment(name)
        require(segment.isNotBlank()) { "Escribe un nombre para la carpeta" }
        val current = load(context)
        require(current.characters.any { it.id == characterId }) { "Personaje no encontrado" }
        val parent = path.trim('/').split('/').filter { it.isNotBlank() }.joinToString("/")
        val nextPath = listOf(parent, segment).filter { it.isNotBlank() }.joinToString("/")
        val key = "$characterId"
        val existing = current.folders[key].orEmpty()
        require(existing.none { it.equals(nextPath, true) }) { "Esa carpeta ya existe" }
        return current.copy(folders = current.folders + (key to (existing + nextPath))).also { save(context, it) }
    }

    @Synchronized
    fun importAsset(context: Context, characterId: String, folderPath: String, uri: Uri, duplicateMode: String = "skip"): Pair<CharacterLibrarySnapshot, CharacterAsset?> {
        val current = load(context)
        require(current.characters.any { it.id == characterId }) { "Personaje no encontrado" }
        val displayName = displayName(context, uri)
        val extension = displayName.substringAfterLast('.', "").lowercase()
        require(extension in supported) { "Formato no admitido. Usa PNG, JPG, PSD, SVG o BLUVA." }
        val targetDir = File(root(context), "assets/$characterId").apply { mkdirs() }
        val temp = File(targetDir, "${UUID.randomUUID()}.tmp")
        val digest = MessageDigest.getInstance("SHA-256")
        var total = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_ASSET_BYTES) throw IOException("El archivo supera 128 MB")
                    digest.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                }
                output.fd.sync()
            }
        } ?: throw IOException("No se pudo abrir el archivo seleccionado")
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        val duplicate = current.assets.firstOrNull { it.characterId == characterId && it.sha256 == hash }
        if (duplicate != null && duplicateMode == "skip") { temp.delete(); return current to null }
        val id = if (duplicate != null && duplicateMode == "replace") duplicate.id else UUID.randomUUID().toString()
        val safeName = safeSegment(displayName).ifBlank { "dibujo.$extension" }
        val destination = if (duplicate != null && duplicateMode == "replace") File(duplicate.localPath) else File(targetDir, "$id.$extension")
        if (destination.exists() && duplicateMode == "replace") destination.delete()
        if (!temp.renameTo(destination)) { temp.delete(); throw IOException("No se pudo guardar el archivo importado") }
        val mime = context.contentResolver.getType(uri) ?: when (extension) {
            "png" -> "image/png"; "jpg", "jpeg" -> "image/jpeg"; "svg" -> "image/svg+xml"
            "psd" -> "image/vnd.adobe.photoshop"; else -> "application/octet-stream"
        }
        val asset = CharacterAsset(id, characterId, safeName.substringBeforeLast('.', safeName), folderPath.trim('/'), displayName, mime, destination.absolutePath, hash)
        val updatedAssets = if (duplicate != null && duplicateMode == "replace") current.assets.map { if (it.id == duplicate.id) asset else it } else current.assets + asset
        val updated = current.copy(assets = updatedAssets).also { save(context, it) }
        return updated to asset
    }

    @Synchronized
    fun extractProjectDrawings(context: Context, characterId: String, folderPath: String, uri: Uri): Pair<CharacterLibrarySnapshot, Int> {
        val current = load(context)
        require(current.characters.any { it.id == characterId }) { "Personaje no encontrado" }
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > 64 * 1024 * 1024) throw IOException("El proyecto supera 64 MB")
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: throw IOException("No se pudo abrir el proyecto")
        val projectJson = JSONObject(String(bytes, Charsets.UTF_8))
        require(projectJson.optString("format") == "BLUVA" && projectJson.optInt("fileVersion", -1) == 1) { "El archivo no es un proyecto BLUVA compatible" }
        val layers = projectJson.optJSONArray("layers") ?: JSONArray()
        val projectName = projectJson.optString("name", "Proyecto")
        val directory = File(root(context), "assets/$characterId/drawings").apply { mkdirs() }
        val added = mutableListOf<CharacterAsset>()
        for (i in 0 until layers.length()) {
            val layer = layers.optJSONObject(i) ?: continue
            val cels = layer.optJSONArray("cels") ?: continue
            val layerName = layer.optString("name", "Capa ${i + 1}")
            for (frame in 0 until cels.length()) {
                val strokes = jsonToStrokes(cels.optJSONArray(frame))
                if (strokes.isEmpty()) continue
                val id = UUID.randomUUID().toString()
                val drawingBytes = strokesToJson(strokes).toString().toByteArray(Charsets.UTF_8)
                val file = File(directory, "$id.json")
                file.writeBytes(drawingBytes)
                val hash = MessageDigest.getInstance("SHA-256").digest(drawingBytes).joinToString("") { "%02x".format(it) }
                added.add(CharacterAsset(
                    id = id, characterId = characterId,
                    name = "$projectName · $layerName · F${frame + 1}",
                    folderPath = folderPath.trim('/'),
                    originalName = "$projectName.bluva",
                    mimeType = "application/vnd.bluva.drawing",
                    localPath = file.absolutePath,
                    sha256 = hash,
                    strokes = strokes
                ))
            }
        }
        val updated = current.copy(assets = current.assets + added).also { save(context, it) }
        return updated to added.size
    }

    private fun renderSvgToPng(source: File, destination: File) {
        val svg = source.inputStream().use { input -> SVG.getFromInputStream(input) }
        val naturalWidth = svg.documentWidth.takeIf { it.isFinite() && it > 0f } ?: 1024f
        val naturalHeight = svg.documentHeight.takeIf { it.isFinite() && it > 0f } ?: 1024f
        val scale = minOf(1f, 4096f / maxOf(naturalWidth, naturalHeight))
        val width = (naturalWidth * scale).toInt().coerceIn(1, 4096)
        val height = (naturalHeight * scale).toInt().coerceIn(1, 4096)
        val picture: Picture = svg.renderToPicture(width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            Canvas(bitmap).apply {
                drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
                picture.draw(this)
            }
            FileOutputStream(destination).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw IOException("No se pudo convertir el SVG a PNG")
                }
                output.fd.sync()
            }
        } finally {
            bitmap.recycle()
        }
    }

    /** Reads Photoshop's standard JPEG thumbnail resource (1036) without altering the source PSD. */
    private fun extractPsdCompositeThumbnail(source: File, destination: File) {
        val bytes = source.readBytes()
        require(bytes.size >= 30 && String(bytes, 0, 4, Charsets.US_ASCII) == "8BPS") {
            "El archivo PSD no tiene una cabecera válida"
        }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        var offset = 26L
        fun readLength(): Long {
            require(offset + 4 <= bytes.size) { "PSD incompleto" }
            val value = buffer.getInt(offset.toInt()).toLong() and 0xffffffffL
            offset += 4
            return value
        }
        val colorModeLength = readLength()
        offset += colorModeLength
        require(offset + 4 <= bytes.size) { "PSD incompleto" }
        val resourcesLength = readLength()
        val resourcesEnd = offset + resourcesLength
        require(resourcesEnd <= bytes.size) { "Recursos PSD incompletos" }
        var jpeg: ByteArray? = null
        while (offset + 7 <= resourcesEnd) {
            val signature = String(bytes, offset.toInt(), 4, Charsets.US_ASCII)
            if (signature != "8BIM" && signature != "MeSa") break
            offset += 4
            val resourceId = buffer.getShort(offset.toInt()).toInt() and 0xffff
            offset += 2
            val nameLength = bytes[offset.toInt()].toInt() and 0xff
            offset += 1 + nameLength
            if ((1 + nameLength) % 2 != 0) offset += 1
            require(offset + 4 <= resourcesEnd) { "Recurso PSD incompleto" }
            val dataLength = readLength()
            require(offset + dataLength <= resourcesEnd) { "Datos PSD incompletos" }
            if (resourceId == 1036 && dataLength > 28) {
                val dataOffset = offset.toInt()
                val format = buffer.getInt(dataOffset)
                if (format == 1) {
                    val compressedLength = buffer.getInt(dataOffset + 20).toLong() and 0xffffffffL
                    if (compressedLength > 0 && compressedLength <= dataLength - 28) {
                        jpeg = bytes.copyOfRange(dataOffset + 28, dataOffset + 28 + compressedLength.toInt())
                    }
                }
            }
            offset += dataLength
            if (dataLength % 2L != 0L) offset += 1
        }
        val image = jpeg?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            ?: throw IOException("Este PSD no contiene una miniatura JPEG compatible. Exporta una copia con vista previa y vuelve a importarla.")
        try {
            FileOutputStream(destination).use { output ->
                if (!image.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw IOException("No se pudo convertir la vista compuesta del PSD")
                }
                output.fd.sync()
            }
        } finally {
            image.recycle()
        }
    }

    fun copyAssetToProject(context: Context, asset: CharacterAsset, projectId: String): String {
        val source = File(asset.localPath)
        require(source.isFile) { "El archivo original ya no existe" }
        val destinationDir = File(context.filesDir, "bluva_projects/assets/$projectId").apply { mkdirs() }
        val extension = source.extension.lowercase()
        val destination = when (extension) {
            "png", "jpg", "jpeg" -> File(destinationDir, "${asset.id}.$extension")
            "svg", "psd" -> File(destinationDir, "${asset.id}.png")
            else -> throw IOException("Este formato todavía no se puede colocar en el lienzo")
        }
        if (!destination.exists()) {
            when (extension) {
                "svg" -> renderSvgToPng(source, destination)
                "psd" -> extractPsdCompositeThumbnail(source, destination)
                else -> source.copyTo(destination, overwrite = true)
            }
        }
        return destination.absolutePath
    }

    fun deleteAsset(context: Context, assetId: String): CharacterLibrarySnapshot {
        val current = load(context)
        val asset = current.assets.firstOrNull { it.id == assetId } ?: return current
        File(asset.localPath).delete()
        return current.copy(assets = current.assets.filterNot { it.id == assetId }).also { save(context, it) }
    }
}
