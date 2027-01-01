package com.eslainter.bluva.data

import kotlin.math.abs

/**
 * Evaluates rig keyframes without mutating the stored character.
 * The renderer can request a pose for any timeline frame.
 */
enum class RigInterpolation {
    LINEAR,
    HOLD,
    EASE_IN_OUT,
    BEZIER
}

data class RigEvaluatedPart(
    val partId: String,
    val transform: RigTransform,
    val depth: Float,
    val visible: Boolean,
    val variantId: String?
)

object RigAnimationEngine {

    fun evaluate(
        rig: RigCharacter,
        frame: Int,
        interpolation: RigInterpolation = RigInterpolation.LINEAR,
        bezierX1: Float = 0.25f,
        bezierY1: Float = 0.1f,
        bezierX2: Float = 0.25f,
        bezierY2: Float = 1f
    ): List<RigEvaluatedPart> {
        val safeFrame = frame.coerceAtLeast(0)
        return rig.parts.map { part ->
            val keys = part.keyframes.sortedBy { it.frame }
            if (keys.isEmpty()) {
                RigEvaluatedPart(part.id, part.transform, part.depth, part.visible, null)
            } else {
                val previous = keys.lastOrNull { it.frame <= safeFrame }
                val next = keys.firstOrNull { it.frame > safeFrame }
                when {
                    previous == null -> RigEvaluatedPart(part.id, part.transform, part.depth, part.visible, null)
                    next == null -> previous.toEvaluated(part.id)
                    interpolation == RigInterpolation.HOLD -> previous.toEvaluated(part.id)
                    else -> {
                        val span = (next.frame - previous.frame).coerceAtLeast(1)
                        val rawT = ((safeFrame - previous.frame).toFloat() / span).coerceIn(0f, 1f)
                        val t = when (interpolation) {
                            RigInterpolation.LINEAR -> rawT
                            RigInterpolation.HOLD -> 0f
                            RigInterpolation.EASE_IN_OUT -> rawT * rawT * (3f - 2f * rawT)
                            RigInterpolation.BEZIER -> cubicBezierProgress(
                                rawT, bezierX1, bezierY1, bezierX2, bezierY2
                            )
                        }
                        RigEvaluatedPart(
                            partId = part.id,
                            transform = interpolateTransform(previous.transform, next.transform, t),
                            depth = lerp(previous.depth, next.depth, t),
                            // Visibility and drawing variants are discrete states.
                            visible = if (rawT < 1f) previous.visible else next.visible,
                            variantId = if (rawT < 1f) previous.variantId else next.variantId
                        )
                    }
                }
            }
        }
    }

    /**
     * Returns a render-ready copy with evaluated local transforms and discrete states.
     * Stored keyframes and the source rig remain unchanged.
     */
    fun evaluateCharacter(
        rig: RigCharacter,
        frame: Int,
        interpolation: RigInterpolation = RigInterpolation.LINEAR
    ): RigCharacter {
        val evaluated = evaluate(rig, frame, interpolation).associateBy { it.partId }
        return rig.copy(parts = rig.parts.map { part ->
            val state = evaluated[part.id] ?: return@map part
            part.copy(
                transform = state.transform,
                depth = state.depth,
                visible = state.visible,
                strokes = state.variantId?.let { id -> part.variants.firstOrNull { it.id == id }?.strokes } ?: part.strokes
            )
        })
    }

    fun applyPose(rig: RigCharacter, pose: RigPose, frame: Int = 0): RigCharacter {
        val safeFrame = frame.coerceAtLeast(0)
        return rig.copy(parts = rig.parts.map { part ->
            val transform = pose.transforms[part.id] ?: part.transform
            val requestedVariant = pose.variants[part.id]
            val variantId = requestedVariant?.takeIf { id -> part.variants.any { it.id == id } }
            val existingKey = part.keyframes.firstOrNull { it.frame == safeFrame }
            val key = RigPartKeyframe(
                frame = safeFrame,
                transform = transform,
                depth = existingKey?.depth ?: part.depth,
                visible = existingKey?.visible ?: part.visible,
                variantId = variantId ?: existingKey?.variantId
            )
            part.copy(
                transform = transform,
                keyframes = (part.keyframes.filterNot { it.frame == safeFrame } + key).sortedBy { it.frame }
            )
        })
    }

    private fun RigPartKeyframe.toEvaluated(partId: String) = RigEvaluatedPart(
        partId = partId,
        transform = transform,
        depth = depth,
        visible = visible,
        variantId = variantId
    )

    private fun interpolateTransform(a: RigTransform, b: RigTransform, t: Float): RigTransform =
        RigTransform(
            position = RigVector(
                lerp(a.position.x, b.position.x, t),
                lerp(a.position.y, b.position.y, t)
            ),
            rotation = lerpAngle(a.rotation, b.rotation, t),
            scaleX = lerp(a.scaleX, b.scaleX, t),
            scaleY = lerp(a.scaleY, b.scaleY, t)
        )

    private fun lerp(start: Float, end: Float, t: Float): Float = start + (end - start) * t

    private fun lerpAngle(start: Float, end: Float, t: Float): Float {
        val delta = ((end - start + 540f) % 360f) - 180f
        return start + delta * t
    }

    /** Solves the cubic Bezier x-coordinate, then samples its y-coordinate. */
    private fun cubicBezierProgress(
        x: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): Float {
        val cx1 = x1.coerceIn(0f, 1f)
        val cx2 = x2.coerceIn(0f, 1f)
        val cy1 = y1.coerceIn(-2f, 2f)
        val cy2 = y2.coerceIn(-2f, 2f)
        fun component(t: Float, p1: Float, p2: Float): Float {
            val inverse = 1f - t
            return 3f * inverse * inverse * t * p1 +
                3f * inverse * t * t * p2 + t * t * t
        }
        var low = 0f
        var high = 1f
        var parameter = x.coerceIn(0f, 1f)
        repeat(18) {
            val estimate = component(parameter, cx1, cx2)
            if (abs(estimate - x) < 0.0001f) return component(parameter, cy1, cy2)
            if (estimate < x) low = parameter else high = parameter
            parameter = (low + high) * 0.5f
        }
        return component(parameter, cy1, cy2)
    }
}
