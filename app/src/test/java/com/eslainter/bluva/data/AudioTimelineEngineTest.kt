package com.eslainter.bluva.data

import org.junit.Assert.*
import org.junit.Test

class AudioTimelineEngineTest {
    private fun clip() = AudioClip(
        id = "a", name = "Diálogo", uri = "content://audio/1",
        timelineStartMs = 1000L, sourceStartMs = 200L, sourceEndMs = 2200L
    )

    @Test fun durationAndEndUseTrimmedSourceRange() {
        assertEquals(2000L, AudioTimelineEngine.durationMs(clip()))
        assertEquals(3000L, AudioTimelineEngine.timelineEndMs(clip()))
    }

    @Test fun movingDoesNotChangeSourceRange() {
        val moved = AudioTimelineEngine.move(clip(), 500L)
        assertEquals(500L, moved.timelineStartMs)
        assertEquals(200L, moved.sourceStartMs)
        assertEquals(2200L, moved.sourceEndMs)
    }

    @Test fun trimStartKeepsOriginalTimelineEnd() {
        val trimmed = AudioTimelineEngine.trimStart(clip(), 700L)!!
        assertEquals(1500L, trimmed.timelineStartMs)
        assertEquals(700L, trimmed.sourceStartMs)
        assertEquals(3000L, AudioTimelineEngine.timelineEndMs(trimmed))
    }

    @Test fun trimEndShortensClip() {
        val trimmed = AudioTimelineEngine.trimEnd(clip(), 1200L)!!
        assertEquals(1000L, trimmed.timelineStartMs)
        assertEquals(1000L, AudioTimelineEngine.durationMs(trimmed))
    }

    @Test fun splitCreatesAdjacentClipsWithoutChangingTimelineDuration() {
        val (left, right) = AudioTimelineEngine.split(clip(), 900L)!!
        assertEquals(1000L, left.timelineStartMs)
        assertEquals(1700L, AudioTimelineEngine.timelineEndMs(left))
        assertEquals(1700L, right.timelineStartMs)
        assertEquals(3000L, AudioTimelineEngine.timelineEndMs(right))
        assertNotEquals(left.id, right.id)
    }

    @Test fun splitRejectsBoundary() {
        assertNull(AudioTimelineEngine.split(clip(), 200L))
        assertNull(AudioTimelineEngine.split(clip(), 2200L))
    }

    @Test fun normalizeRemovesInvalidAndSortsClips() {
        val normalized = AudioTimelineEngine.normalize(listOf(
            clip().copy(id = "late", timelineStartMs = 5000L),
            clip().copy(id = "bad", uri = ""),
            clip().copy(id = "early", timelineStartMs = -50L, volume = 2f)
        ))
        assertEquals(listOf("early", "late"), normalized.map { it.id })
        assertEquals(0L, normalized.first().timelineStartMs)
        assertEquals(1f, normalized.first().volume)
    }
}
