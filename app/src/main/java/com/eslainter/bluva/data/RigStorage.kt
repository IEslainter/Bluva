package com.eslainter.bluva.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

/** Local rig library with atomic saves, version snapshots and individual BLUVAR files. */
object RigStorage {
    private const val FORMAT = "BLUVAR"
    private const val FORMAT_VERSION = 1
    private const val MAX_FILE_SIZE = 64 * 1024 * 1024

    private fun root(context: Context) = File(context.filesDir, "bluva_rigs").apply { mkdirs() }
    private fun directory(context: Context, id: String) = File(root(context), id).apply { mkdirs() }
    private fun file(context: Context, id: String) = File(directory(context, id), "rig.json")

    private fun vector(v: RigVector) = JSONObject().put("x", v.x).put("y", v.y)
    private fun readVector(o: JSONObject?) = RigVector(o?.optDouble("x", 0.0)?.toFloat() ?: 0f, o?.optDouble("y", 0.0)?.toFloat() ?: 0f)
    private fun transform(t: RigTransform) = JSONObject().put("position", vector(t.position)).put("rotation", t.rotation).put("scaleX", t.scaleX).put("scaleY", t.scaleY)
    private fun readTransform(o: JSONObject?) = RigTransform(readVector(o?.optJSONObject("position")), o?.optDouble("rotation", 0.0)?.toFloat() ?: 0f, o?.optDouble("scaleX", 1.0)?.toFloat() ?: 1f, o?.optDouble("scaleY", 1.0)?.toFloat() ?: 1f)

    private fun strokes(items: List<DrawingStroke>) = JSONArray().apply {
        items.forEach { s -> put(JSONObject().apply {
            put("color", s.color); put("width", s.width); put("isEraser", s.isEraser)
            put("normalized", s.normalized); put("shape", s.shape); put("brushPreset", s.brushPreset)
            put("points", JSONArray().apply { s.points.forEach { p -> put(vector(RigVector(p.x, p.y))) } })
        }) }
    }

    private fun readStrokes(array: JSONArray?): List<DrawingStroke> = buildList {
        if (array == null) return@buildList
        for (i in 0 until array.length()) {
            val s = array.optJSONObject(i) ?: continue
            val points = s.optJSONArray("points") ?: JSONArray()
            add(DrawingStroke(
                points = buildList { for (j in 0 until points.length()) { val p = readVector(points.optJSONObject(j)); add(DrawingPoint(p.x, p.y)) } },
                color = s.optInt("color", 0xFF2585D1.toInt()),
                width = s.optDouble("width", 5.0).toFloat().coerceIn(0.25f, 160f),
                isEraser = s.optBoolean("isEraser", false), normalized = s.optBoolean("normalized", false),
                shape = s.optString("shape", "path"), brushPreset = s.optString("brushPreset", "Lápiz")
            ))
        }
    }

    private fun encode(r: RigCharacter) = JSONObject().apply {
        put("id", r.id); put("name", r.name); put("description", r.description); put("tags", JSONArray(r.tags))
        put("style", r.style); put("category", r.category); put("folderPath", r.folderPath); put("readOnly", r.readOnly); put("version", r.version); put("updatedAt", r.updatedAt)
        put("parts", JSONArray().apply { r.parts.forEach { p -> put(JSONObject().apply {
            put("id", p.id); put("name", p.name); put("parentId", p.parentId); put("visible", p.visible); put("locked", p.locked)
            put("depth", p.depth); put("pivot", vector(p.pivot)); put("transform", transform(p.transform)); put("strokes", strokes(p.strokes)); put("imageDataBase64", p.imageDataBase64); put("imageWidth", p.imageWidth); put("imageHeight", p.imageHeight)
            put("anchors", JSONArray().apply { p.anchors.forEach { a -> put(JSONObject().put("id", a.id).put("name", a.name).put("position", vector(a.position)).put("connectedAnchorId", a.connectedAnchorId)) } })
            put("mesh", JSONObject().apply { put("columns", p.mesh.columns); put("rows", p.mesh.rows); put("enabled", p.mesh.enabled); put("vertices", JSONArray().apply { p.mesh.vertices.forEach { v -> put(JSONObject().put("id", v.id).put("position", vector(v.position)).put("weight", v.weight)) } }) })
            put("mask", JSONObject().apply { put("enabled", p.mask.enabled); put("mode", p.mask.mode); put("combination", p.mask.combination); put("sharedMaskId", p.mask.sharedMaskId); put("points", JSONArray().apply { p.mask.points.forEach { put(vector(it.position)) } }) })
            put("variants", JSONArray().apply { p.variants.forEach { v -> put(JSONObject().put("id", v.id).put("name", v.name).put("category", v.category).put("strokes", strokes(v.strokes))) } })
            put("keyframes", JSONArray().apply { p.keyframes.forEach { k -> put(JSONObject().put("frame", k.frame).put("transform", transform(k.transform)).put("depth", k.depth).put("visible", k.visible).put("variantId", k.variantId)) } })
            put("motionBlurAmount", p.motionBlurAmount); put("motionBlurDirection", p.motionBlurDirection); put("motionBlurSamples", p.motionBlurSamples); put("motionBlurDuration", p.motionBlurDuration)
        }) } })
        put("joints", JSONArray().apply { r.joints.forEach { j -> put(JSONObject().put("id", j.id).put("name", j.name).put("partAId", j.partAId).put("partBId", j.partBId).put("type", j.type).put("minRotation", j.minRotation).put("maxRotation", j.maxRotation).put("restRotation", j.restRotation).put("enabled", j.enabled)) } })
        put("controllers", JSONArray().apply { r.controllers.forEach { c -> put(JSONObject().apply {
            put("id", c.id); put("name", c.name); put("affectedPartIds", JSONArray(c.affectedPartIds)); put("behavior", c.behavior); put("position", vector(c.position))
            put("parameters", JSONObject().apply { c.parameters.forEach { (k, v) -> put(k, v) } })
        }) } })
        put("poses", JSONArray().apply { r.poses.forEach { p -> put(JSONObject().apply {
            put("id", p.id); put("name", p.name); put("tags", JSONArray(p.tags))
            put("transforms", JSONObject().apply { p.transforms.forEach { (id, t) -> put(id, transform(t)) } })
            put("variants", JSONObject().apply { p.variants.forEach { (id, variant) -> put(id, variant) } })
        }) } })
        put("viewSettings", JSONObject().put("showJoints", r.viewSettings.showJoints).put("showPivots", r.viewSettings.showPivots).put("showOutlines", r.viewSettings.showOutlines).put("showMeshes", r.viewSettings.showMeshes).put("showControllers", r.viewSettings.showControllers))
    }

    private fun decode(o: JSONObject): RigCharacter {
        val parts = mutableListOf<RigPart>()
        val pa = o.optJSONArray("parts") ?: JSONArray()
        for (i in 0 until pa.length()) {
            val p = pa.optJSONObject(i) ?: continue
            val aa = p.optJSONArray("anchors") ?: JSONArray()
            val anchors = buildList { for (j in 0 until aa.length()) { val a = aa.optJSONObject(j) ?: continue; add(RigAnchor(a.optString("id", UUID.randomUUID().toString()), a.optString("name", "Anclaje"), readVector(a.optJSONObject("position")), a.optString("connectedAnchorId").takeIf { it.isNotBlank() })) } }
            val m = p.optJSONObject("mesh") ?: JSONObject()
            val va = m.optJSONArray("vertices") ?: JSONArray()
            val vertices = buildList { for (j in 0 until va.length()) { val v = va.optJSONObject(j) ?: continue; add(RigMeshVertex(v.optString("id", UUID.randomUUID().toString()), readVector(v.optJSONObject("position")), v.optDouble("weight", 1.0).toFloat().coerceIn(0f, 1f))) } }
            val mask = p.optJSONObject("mask") ?: JSONObject()
            val maskArray = mask.optJSONArray("points") ?: JSONArray()
            val maskPoints = buildList { for (j in 0 until maskArray.length()) add(RigMaskPoint(readVector(maskArray.optJSONObject(j)))) }
            val variantsArray = p.optJSONArray("variants") ?: JSONArray()
            val variants = buildList { for (j in 0 until variantsArray.length()) { val v = variantsArray.optJSONObject(j) ?: continue; add(RigVariant(v.optString("id", UUID.randomUUID().toString()), v.optString("name", "Variante"), v.optString("category", "Personalizada"), readStrokes(v.optJSONArray("strokes")))) } }
            val keys = p.optJSONArray("keyframes") ?: JSONArray()
            val keyframes = buildList { for (j in 0 until keys.length()) { val k = keys.optJSONObject(j) ?: continue; add(RigPartKeyframe(k.optInt("frame", 0).coerceAtLeast(0), readTransform(k.optJSONObject("transform")), k.optDouble("depth", 0.0).toFloat(), k.optBoolean("visible", true), k.optString("variantId").takeIf { it.isNotBlank() })) } }
            parts.add(RigPart(
                id = p.optString("id", UUID.randomUUID().toString()), name = p.optString("name", "Pieza"),
                parentId = p.optString("parentId").takeIf { it.isNotBlank() }, visible = p.optBoolean("visible", true),
                locked = p.optBoolean("locked", false), depth = p.optDouble("depth", 0.0).toFloat(),
                pivot = readVector(p.optJSONObject("pivot")), transform = readTransform(p.optJSONObject("transform")),
                strokes = readStrokes(p.optJSONArray("strokes")), imageDataBase64 = p.optString("imageDataBase64").takeIf { it.isNotBlank() && it != "null" }, imageWidth = p.optInt("imageWidth", 0).coerceIn(0, 8192), imageHeight = p.optInt("imageHeight", 0).coerceIn(0, 8192), anchors = anchors,
                mesh = RigMesh(m.optInt("columns", 2).coerceIn(2, 64), m.optInt("rows", 2).coerceIn(2, 64), vertices, m.optBoolean("enabled", false)),
                mask = RigMask(mask.optBoolean("enabled", false), mask.optString("mode", "PAINT"), mask.optString("combination", "UNION"), maskPoints, mask.optString("sharedMaskId").takeIf { it.isNotBlank() }),
                variants = variants, keyframes = keyframes,
                motionBlurAmount = p.optDouble("motionBlurAmount", 0.0).toFloat().coerceIn(0f, 1f),
                motionBlurDirection = p.optDouble("motionBlurDirection", 0.0).toFloat(),
                motionBlurSamples = p.optInt("motionBlurSamples", 4).coerceIn(1, 64),
                motionBlurDuration = p.optDouble("motionBlurDuration", 1.0).toFloat().coerceIn(0f, 10f)
            ))
        }
        val ja = o.optJSONArray("joints") ?: JSONArray()
        val joints = buildList { for (i in 0 until ja.length()) { val j = ja.optJSONObject(i) ?: continue; val a = j.optString("partAId"); val b = j.optString("partBId"); if (a.isNotBlank() && b.isNotBlank()) add(RigJoint(j.optString("id", UUID.randomUUID().toString()), j.optString("name", "Articulación"), a, b, j.optString("type", "ROTATION"), j.optDouble("minRotation", -180.0).toFloat(), j.optDouble("maxRotation", 180.0).toFloat(), j.optDouble("restRotation", 0.0).toFloat(), j.optBoolean("enabled", true))) } }
        val ca = o.optJSONArray("controllers") ?: JSONArray()
        val controllers = buildList { for (i in 0 until ca.length()) { val c = ca.optJSONObject(i) ?: continue; val ids = c.optJSONArray("affectedPartIds") ?: JSONArray(); val params = c.optJSONObject("parameters") ?: JSONObject(); add(RigController(c.optString("id", UUID.randomUUID().toString()), c.optString("name", "Controlador"), buildList { for (j in 0 until ids.length()) add(ids.optString(j)) }, c.optString("behavior", "TRANSFORM"), buildMap { val it = params.keys(); while (it.hasNext()) { val key = it.next(); put(key, params.optDouble(key).toFloat()) } }, readVector(c.optJSONObject("position")))) } }
        val poseArray = o.optJSONArray("poses") ?: JSONArray()
        val poses = buildList { for (i in 0 until poseArray.length()) { val p = poseArray.optJSONObject(i) ?: continue; val ts = p.optJSONObject("transforms") ?: JSONObject(); val vs = p.optJSONObject("variants") ?: JSONObject(); val tags = p.optJSONArray("tags") ?: JSONArray(); add(RigPose(p.optString("id", UUID.randomUUID().toString()), p.optString("name", "Pose"), buildList { for (j in 0 until tags.length()) add(tags.optString(j)) }, buildMap { val it = ts.keys(); while (it.hasNext()) { val key = it.next(); put(key, readTransform(ts.optJSONObject(key))) } }, buildMap { val it = vs.keys(); while (it.hasNext()) { val key = it.next(); put(key, vs.optString(key)) } })) } }
        val tags = o.optJSONArray("tags") ?: JSONArray()
        val settings = o.optJSONObject("viewSettings") ?: JSONObject()
        return RigCharacter(
            id = o.optString("id", UUID.randomUUID().toString()), name = o.optString("name", "Nuevo personaje"),
            description = o.optString("description", ""), tags = buildList { for (i in 0 until tags.length()) add(tags.optString(i)) },
            style = o.optString("style", ""), category = o.optString("category", ""), readOnly = o.optBoolean("readOnly", false), folderPath = o.optString("folderPath", ""),
            version = o.optInt("version", 1).coerceAtLeast(1), parts = parts, joints = joints, controllers = controllers, poses = poses,
            viewSettings = RigViewSettings(settings.optBoolean("showJoints", true), settings.optBoolean("showPivots", true), settings.optBoolean("showOutlines", true), settings.optBoolean("showMeshes", false), settings.optBoolean("showControllers", true)),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
        )
    }

    private fun atomicWrite(target: File, bytes: ByteArray) {
        val temp = File(target.parentFile, target.name + ".tmp")
        FileOutputStream(temp).use { it.write(bytes); it.fd.sync() }
        if (target.exists()) {
            val backup = File(target.parentFile, target.name + ".bak")
            if (backup.exists()) backup.delete()
            if (!target.renameTo(backup)) { temp.delete(); throw IOException("No se pudo respaldar el rig") }
        }
        if (!temp.renameTo(target)) {
            File(target.parentFile, target.name + ".bak").takeIf { it.exists() }?.renameTo(target)
            temp.delete()
            throw IOException("No se pudo guardar el rig")
        }
    }

    @Synchronized
    fun save(context: Context, rig: RigCharacter, createVersion: Boolean = true) {
        require(rig.name.isNotBlank()) { "El personaje necesita un nombre" }
        val dir = directory(context, rig.id)
        val target = File(dir, "rig.json")
        if (rig.readOnly && target.exists()) throw IOException("El rig está protegido contra modificaciones")
        if (target.exists() && createVersion) {
            val stamp = System.currentTimeMillis()
            File(dir, "versions").apply { mkdirs() }.let { target.copyTo(File(it, "v${rig.version}_$stamp.json"), false) }
            File(dir, "backups").apply { mkdirs() }.let { target.copyTo(File(it, "backup_$stamp.json"), false) }
        }
        val next = rig.copy(version = if (target.exists()) rig.version.coerceAtLeast(1) + 1 else rig.version.coerceAtLeast(1), updatedAt = System.currentTimeMillis())
        atomicWrite(target, encode(next).toString().toByteArray(Charsets.UTF_8))
    }

    fun load(context: Context, rigId: String): RigCharacter? {
        val current = file(context, rigId)
        val source = if (current.exists()) current else File(current.parentFile, "rig.json.bak")
        return if (source.exists()) runCatching { decode(JSONObject(source.readText(Charsets.UTF_8))) }.getOrNull() else null
    }

    fun loadAll(context: Context): List<RigCharacter> =
        root(context).listFiles()?.filter { it.isDirectory }?.mapNotNull { load(context, it.name) }?.sortedByDescending { it.updatedAt } ?: emptyList()

    fun listVersions(context: Context, rigId: String): List<String> =
        File(directory(context, rigId), "versions").listFiles()?.filter { it.extension == "json" }?.sortedByDescending { it.lastModified() }?.map { it.name } ?: emptyList()

    fun restoreVersion(context: Context, rigId: String, versionName: String): RigCharacter {
        require(Regex("v[0-9]+_[0-9]+\\.json").matches(versionName)) { "Nombre de versión no válido" }
        val dir = File(directory(context, rigId), "versions")
        val source = File(dir, versionName)
        require(source.canonicalFile.parentFile == dir.canonicalFile && source.isFile) { "La versión no existe" }
        val restored = decode(JSONObject(source.readText(Charsets.UTF_8))).copy(readOnly = false)
        save(context, restored, true)
        return load(context, rigId) ?: throw IOException("No se pudo restaurar la versión")
    }

    fun exportRig(context: Context, rig: RigCharacter, destination: Uri) {
        val current = load(context, rig.id) ?: rig
        val document = JSONObject().put("format", FORMAT).put("fileVersion", FORMAT_VERSION).put("rig", encode(current))
        context.contentResolver.openOutputStream(destination, "w")?.use { it.write(document.toString().toByteArray(Charsets.UTF_8)); it.flush() }
            ?: throw IOException("No se pudo abrir el destino")
    }

    fun importRig(context: Context, source: Uri): RigCharacter {
        val input = context.contentResolver.openInputStream(source) ?: throw IOException("No se pudo abrir el archivo")
        val bytes = input.use { stream ->
            val out = java.io.ByteArrayOutputStream(); val buffer = ByteArray(8192); var total = 0
            while (true) { val count = stream.read(buffer); if (count < 0) break; total += count; if (total > MAX_FILE_SIZE) throw IOException("El archivo supera 64 MB"); out.write(buffer, 0, count) }
            out.toByteArray()
        }
        val document = try { JSONObject(String(bytes, Charsets.UTF_8)) } catch (_: Exception) { throw IOException("Archivo BLUVAR inválido") }
        if (document.optString("format") != FORMAT || document.optInt("fileVersion", -1) != FORMAT_VERSION) throw IOException("Versión BLUVAR no compatible")
        val rigObject = document.optJSONObject("rig") ?: throw IOException("El archivo no contiene un rig")
        val imported = decode(rigObject).copy(id = UUID.randomUUID().toString(), readOnly = false, version = 1, updatedAt = System.currentTimeMillis())
        save(context, imported, false)
        return imported
    }

    fun delete(context: Context, rigId: String) { directory(context, rigId).deleteRecursively() }
}
