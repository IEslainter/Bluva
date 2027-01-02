package com.eslainter.bluva.data

/**
 * Pure timeline operations for non-destructive audio clips.
 * Source ranges are half-open [sourceStartMs, sourceEndMs).
 */
object AudioTimelineEngine {
    fun durationMs(clip: AudioClip): Long =
        (clip.sourceEndMs - clip.sourceStartMs).coerceAtLeast(0L)

    fun timelineEndMs(clip: AudioClip): Long =
        clip.timelineStartMs.coerceAtLeast(0L) + durationMs(clip)

    fun move(clip: AudioClip, newTimelineStartMs: Long): AudioClip =
        clip.copy(timelineStartMs = newTimelineStartMs.coerceAtLeast(0L))

    fun trimStart(clip: AudioClip, newSourceStartMs: Long): AudioClip? {
        val start = newSourceStartMs.coerceIn(clip.sourceStartMs, clip.sourceEndMs - 1L)
        val delta = start - clip.sourceStartMs
        return clip.copy(
            sourceStartMs = start,
            timelineStartMs = (clip.timelineStartMs + delta).coerceAtLeast(0L)
        ).takeIf { durationMs(it) > 0L }
    }

    fun trimEnd(clip: AudioClip, newSourceEndMs: Long): AudioClip? {
        val end = newSourceEndMs.coerceIn(clip.sourceStartMs + 1L, clip.sourceEndMs)
        return clip.copy(sourceEndMs = end).takeIf { durationMs(it) > 0L }
    }

    fun split(clip: AudioClip, sourceSplitMs: Long): Pair<AudioClip, AudioClip>? {
        if (sourceSplitMs <= clip.sourceStartMs || sourceSplitMs >= clip.sourceEndMs) return null
        val left = clip.copy(sourceEndMs = sourceSplitMs)
        val right = clip.copy(
            id = java.util.UUID.randomUUID().toString(),
            name = clip.name + " (2)",
            timelineStartMs = clip.timelineStartMs + (sourceSplitMs - clip.sourceStartMs),
            sourceStartMs = sourceSplitMs
        )
        return left to right
    }

    fun normalize(clips: List<AudioClip>): List<AudioClip> =
        clips.filter { it.uri.isNotBlank() && it.sourceStartMs >= 0L && it.sourceEndMs > it.sourceStartMs }
            .map { it.copy(timelineStartMs = it.timelineStartMs.coerceAtLeast(0L), volume = it.volume.coerceIn(0f, 1f)) }
            .sortedWith(compareBy<AudioClip> { it.timelineStartMs }.thenBy { it.id })
}
