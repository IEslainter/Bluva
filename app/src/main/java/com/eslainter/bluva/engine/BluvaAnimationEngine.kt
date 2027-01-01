package com.eslainter.bluva.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Playback clock for Bluva.
 *
 * It is independent from Compose and the editor UI. It schedules frames against
 * a monotonic clock, skips overdue frames instead of running a burst of updates,
 * and owns exactly one playback job at a time.
 */
class BluvaAnimationEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var playbackJob: Job? = null

    val isPlaying: Boolean
        get() = playbackJob?.isActive == true

    fun play(
        fps: Int,
        frameCount: Int,
        startFrame: Int,
        onFrame: (Int) -> Unit
    ) {
        stop()
        if (frameCount <= 1) {
            onFrame(0)
            return
        }

        val safeFps = fps.coerceIn(1, 60)
        val frameDurationNanos = 1_000_000_000L / safeFps
        playbackJob = scope.launch {
            var currentFrame = startFrame.coerceIn(0, frameCount - 1)
            var nextDeadline = System.nanoTime() + frameDurationNanos

            while (isActive) {
                val remainingNanos = nextDeadline - System.nanoTime()
                if (remainingNanos > 0L) {
                    delay((remainingNanos / 1_000_000L).coerceAtLeast(1L))
                }

                val now = System.nanoTime()
                val overdueNanos = (now - nextDeadline).coerceAtLeast(0L)
                val framesToAdvance = 1L + overdueNanos / frameDurationNanos
                currentFrame = ((currentFrame.toLong() + framesToAdvance) % frameCount).toInt()
                onFrame(currentFrame)
                nextDeadline += framesToAdvance * frameDurationNanos
            }
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
