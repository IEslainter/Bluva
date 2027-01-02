package com.eslainter.bluva.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AnimationPlaybackMode {
    LOOP,
    ONCE,
    PING_PONG
}

/**
 * Playback clock independent from Compose.
 *
 * Exposure is measured in base-frame ticks: at 12 FPS, an exposure of 2
 * keeps the same cel visible for 2/12 of a second.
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
        endFrame: Int = frameCount - 1,
        mode: AnimationPlaybackMode = AnimationPlaybackMode.LOOP,
        frameExposures: List<Int> = emptyList(),
        onFrame: (Int) -> Unit,
        onFinished: () -> Unit = {}
    ) {
        stop()
        if (frameCount <= 0) {
            onFinished()
            return
        }

        val first = minOf(startFrame, endFrame).coerceIn(0, frameCount - 1)
        val last = maxOf(startFrame, endFrame).coerceIn(0, frameCount - 1)
        if (first == last) {
            onFrame(first)
            if (mode == AnimationPlaybackMode.ONCE) onFinished()
            return
        }

        val baseDuration = 1_000_000_000L / fps.coerceIn(1, 60)
        fun durationFor(frame: Int): Long {
            val exposure = frameExposures.getOrNull(frame)?.coerceIn(1, 24) ?: 1
            return baseDuration * exposure
        }

        playbackJob = scope.launch {
            var frame = startFrame.coerceIn(first, last)
            var direction = if (frame == last) -1 else 1
            var deadline = System.nanoTime() + durationFor(frame)

            while (isActive) {
                val remaining = deadline - System.nanoTime()
                if (remaining > 0L) {
                    delay((remaining / 1_000_000L).coerceAtLeast(1L))
                }

                val now = System.nanoTime()
                var changed = false
                var guard = 0
                while (now >= deadline && isActive && guard < frameCount * 3 + 100) {
                    when (mode) {
                        AnimationPlaybackMode.LOOP -> {
                            frame = if (frame >= last) first else frame + 1
                        }
                        AnimationPlaybackMode.ONCE -> {
                            if (frame >= last) {
                                onFrame(last)
                                onFinished()
                                return@launch
                            }
                            frame++
                        }
                        AnimationPlaybackMode.PING_PONG -> {
                            if (direction > 0 && frame >= last) {
                                direction = -1
                                frame = (last - 1).coerceAtLeast(first)
                            } else if (direction < 0 && frame <= first) {
                                direction = 1
                                frame = (first + 1).coerceAtMost(last)
                            } else {
                                frame += direction
                            }
                        }
                    }
                    deadline += durationFor(frame)
                    changed = true
                    guard++
                }

                if (changed) onFrame(frame)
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
