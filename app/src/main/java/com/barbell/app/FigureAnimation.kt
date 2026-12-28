package com.barbell.app

import android.content.Context
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

/** Distance between the stripes of a line that comes towards you. */
private const val STRIPE_SPACING = 15.0

/** How far a line is drawn below the top of the ground, so you can see it. */
private const val LINE_DEPTH = 4

/** The same for every exercise, so the figure always has the same size. */
private const val DP_PER_UNIT = 0.85

/** A moving figure that shows the exercise. Tapping it starts or stops it. */
@Composable
fun ExerciseFigure(exercise: Exercise, autoplay: Boolean) {
    val context = LocalContext.current.applicationContext
    val move = remember { Moves.get(context) }[exercise] ?: return
    // Zero if animations are turned off on the phone.
    val motion = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    var playing by rememberSaveable(exercise) { mutableStateOf(autoplay && motion > 0f) }
    var seconds by remember(exercise) { mutableDoubleStateOf(move.still) }
    LaunchedEffect(exercise, playing) {
        var last: Long? = null
        while (playing) {
            withInfiniteAnimationFrameNanos { now ->
                // Continues where it was after the app was in the background.
                seconds += (now - (last ?: now)).coerceIn(0, 100_000_000) / 1e9
                last = now
            }
        }
    }

    val colors = MaterialTheme.colorScheme
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(((move.height + move.below) * DP_PER_UNIT).dp)
            .clip(MaterialTheme.shapes.small)
            .background(colors.surface)
            .clickable { playing = !playing }
            .semantics { contentDescription = "${if (playing) "Pause" else "Play"} ${exercise.label} animation" },
    ) {
        val unit = DP_PER_UNIT.dp.toPx()
        val ground = move.height.toFloat() * unit
        val figure = move.figureAt(seconds)
        fun at(joint: Joint) = Offset(center.x + joint.x.toFloat() * unit, ground - joint.y.toFloat() * unit)
        fun limb(joints: List<Joint>, width: Int, color: Color) {
            val path = Path().apply {
                joints.map(::at).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
            }
            drawPath(path, color, style = Stroke(width * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        // From back to front. Seen from the front, neither side is further away.
        if (!move.front) limb(figure.farArm, 6, colors.outline)
        limb(figure.farLeg, 8, if (move.front) colors.onSurface else colors.outline)
        // With travel, the same boxes also stand one or more rounds ahead and behind.
        for (round in if (move.travel > 0) -3..3 else 0..0) {
            move.boxes.forEach {
                val corner = at(Joint(it.x + round * move.travel - figure.camera, it.height))
                val height = it.height.toFloat() + if (it.isLine) LINE_DEPTH else 0
                val size = Size(it.width.toFloat() * unit, height * unit)
                val rounding = CornerRadius(minOf(2f, it.width.toFloat() / 2) * unit)
                drawRoundRect(if (it.isLine) colors.primary else colors.primaryContainer, corner, size, rounding)
                if (!it.isLine) drawRoundRect(colors.primary, corner, size, rounding, Stroke(unit))
            }
        }
        move.lines.forEach { (from, to) ->
            if (from == to) {
                drawCircle(colors.primary, BAR_RADIUS.toFloat() * unit, at(from))
            } else {
                drawLine(colors.primary, at(from), at(to), 5 * unit, StrokeCap.Round)
            }
        }
        /** The hill or the stairs, filled down to the bottom. */
        fun earth(top: List<Joint>) {
            val path = Path().apply {
                moveTo(at(top.first()).x, size.height + 10 * unit)
                top.map(::at).forEach { (x, y) -> lineTo(x, y) }
                lineTo(at(top.last()).x, size.height + 10 * unit)
                close()
            }
            drawPath(path, colors.primaryContainer)
            drawPath(path, colors.primary, style = Stroke(unit))
        }
        // How far it is from the middle to the edges, and a bit more.
        val edge = (center.x / unit).toDouble() + MARK_SPACING
        if (move.rise > 0) {
            val steps = ceil(edge / move.travel).toInt()
            earth(
                (-steps..steps + 1).flatMap {
                    val x = it * move.travel - figure.camera
                    listOf(Joint(x, (it - 1) * move.rise - figure.cameraY), Joint(x, it * move.rise - figure.cameraY))
                },
            )
        } else if (move.slope > 0) {
            earth(listOf(Joint(-edge, -edge * move.slope), Joint(edge, edge * move.slope)))
        } else {
            drawLine(colors.outline, Offset(0f, ground), Offset(size.width, ground), 1.5f * unit)
        }
        if (move.travel > 0 && move.rise == 0.0) {
            var x = -ceil(edge / MARK_SPACING) * MARK_SPACING - figure.camera % MARK_SPACING
            while (x < edge) {
                val from = at(Joint(x, move.slope * x))
                drawLine(colors.outline, from, from + Offset(-6 * unit, 8 * unit), 1.5f * unit)
                x += MARK_SPACING
            }
        }
        if (move.approach > 0) {
            var down = figure.progress * move.approach % STRIPE_SPACING - STRIPE_SPACING
            while (down < move.below) {
                if (down + 8 > 0) {
                    drawLine(colors.primary, at(Joint(0.0, -down.coerceAtLeast(0.0))), at(Joint(0.0, -down - 8)), 4 * unit)
                }
                down += STRIPE_SPACING
            }
        }
        limb(figure.nearLeg, 8, colors.onSurface)
        limb(figure.torso, 11, colors.onSurface)
        drawCircle(colors.onSurface, HEAD_RADIUS.toFloat() * unit, at(figure.head))
        figure.band?.let { limb(it, 3, colors.primary) }
        limb(figure.nearArm, 6, colors.primary)
        if (move.front) limb(figure.farArm, 6, colors.primary)
        if (move.barbell) {
            val radius = PLATE_RADIUS.toFloat() * unit
            drawCircle(colors.primary, radius, at(figure.nearArm.last()), alpha = 0.25f)
            drawCircle(colors.primary, radius, at(figure.nearArm.last()), style = Stroke(3 * unit))
        }
        figure.rope?.map(::at)?.let { (left, pullLeft, pullRight, right) ->
            val path = Path().apply {
                moveTo(left.x, left.y)
                cubicTo(pullLeft.x, pullLeft.y, pullRight.x, pullRight.y, right.x, right.y)
            }
            drawPath(path, colors.primary, style = Stroke(2.5f * unit))
        }

        if (!playing) {
            val right = size.width - 14.dp.toPx()
            val middle = ground - 20.dp.toPx()
            val triangle = Path().apply {
                moveTo(right, middle)
                lineTo(right - 13.dp.toPx(), middle - 8.dp.toPx())
                lineTo(right - 13.dp.toPx(), middle + 8.dp.toPx())
                close()
            }
            drawPath(triangle, colors.primary)
        }
    }
}

/** Reads the movements only once. */
private object Moves {
    private var moves: Map<Exercise, Move>? = null

    fun get(context: Context): Map<Exercise, Move> =
        moves ?: loadMoves(context).also { moves = it }
}
