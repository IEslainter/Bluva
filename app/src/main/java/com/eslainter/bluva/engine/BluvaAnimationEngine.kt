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
 * Independent playback clock for Bluva.
 *
 * Uses a monotonic clock, owns one playback job, supports a frame range and
 * three playback modes, and skips overdue frames instead of producing bursts
 * of UI updates after the app has been paused by the operating system.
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
        onFrame: (Int) -> Unit,
        onFinished: () -> Unit = {}
    ) {
        stop()

        if (frameCount <= 0) {
            onFinished()
            return
        }

        val firstFrame = minOf(startFrame, endFrame).coerceIn(0, frameCount - 1)
        val lastFrame = maxOf(startFrame, endFrame).coerceIn(0, frameCount - 1)
        if (firstFrame == lastFrame) {
            onFrame(firstFrame)
            if (mode == AnimationPlaybackMode.ONCE) onFinished()
            return
        }

        val safeFps = fps.coerceIn(1, 60)
        val frameDurationNanos = 1_000_000_000L / safeFps
        playbackJob = scope.launch {
            val rangeSize = (lastFrame - firstFrame + 1).toLong()
            var currentFrame = startFrame.coerceIn(firstFrame, lastFrame)
            var direction = if (currentFrame == lastFrame) -1 else 1
            var nextDeadline = System.nanoTime() + frameDurationNanos

            while (isActive) {
                val remainingNanos = nextDeadline - System.nanoTime()
                if (remainingNanos > 0L) {
                    delay((remainingNanos / 1_000_000L).coerceAtLeast(1L))
                }

                val now = System.nanoTime()
                val overdueNanos = (now - nextDeadline).coerceAtLeast(0L)
                val steps = 1L + overdueNanos / frameDurationNanos

                when (mode) {
                    AnimationPlaybackMode.LOOP -> {
                        currentFrame = (
                            firstFrame.toLong() +
                                (currentFrame - firstFrame + steps) % rangeSize
                            ).toInt()
                    }

                    AnimationPlaybackMode.ONCE -> {
                        val target = currentFrame.toLong() + steps
                        if (target >= lastFrame) {
                            currentFrame = lastFrame
                            onFrame(currentFrame)
                            onFinished()
                            break
                        }
                        currentFrame = target.toInt()
                    }

                    AnimationPlaybackMode.PING_PONG -> {
                        val span = (lastFrame - firstFrame).toLong()
                        val cycle = span * 2L
                        val position = if (direction > 0) {
                            (currentFrame - firstFrame).toLong()
                        } else {
                            cycle - (currentFrame - firstFrame).toLong()
                        }
                        val nextPosition = (position + steps) % cycle
                        if (nextPosition <= span) {
                            currentFrame = firstFrame + nextPosition.toInt()
                            direction = if (nextPosition == span) -1 else 1
                        } else {
                            currentFrame = lastFrame - (nextPosition - span).toInt()
                            direction = -1
                        }
                    }
                }

                onFrame(currentFrame)
                nextDeadline += steps * frameDurationNanos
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
