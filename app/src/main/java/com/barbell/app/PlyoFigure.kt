package com.barbell.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

// Works out where the moving figure's joints are. The web version does the same, in plyo-figure.js,
// which also explains the file with the movements. Both versions use that same file.

private const val THIGH = 32.0
private const val SHIN = 32.0
private const val FOOT = 12.0
private const val TORSO = 46.0
private const val HEAD = 16.0
private const val UPPER_ARM = 21.0
private const val FOREARM = 20.0
const val HEAD_RADIUS = 9.0

/** How far the rope goes above the hands. */
private const val ROPE_UP = 88.0

/** Half the thickness of the foot, so how high its line is when it stands on the ground. */
const val SOLE = 4.0

/** Distance between the marks on the ground. [PlyoMove.travel] must be a multiple of it, except on stairs. */
const val MARK_SPACING = 40.0

/** A point, measured from the ground upwards. */
data class Joint(val x: Double, val y: Double)

data class PlyoBox(val x: Double, val width: Double, val height: Double) {
    /** A box this low is a line on the ground. */
    val isLine get() = height <= 3
}

/** How an exercise moves. */
class PlyoMove(
    val front: Boolean,
    private val time: Double,
    /** The moment to show while the figure stands still. */
    val still: Double,
    /** How much room it needs above the ground, and under it. */
    val height: Double,
    val below: Double,
    val travel: Double,
    mirror: Boolean,
    /** Starts over with a jump, instead of moving back to the first pose. */
    val cut: Boolean,
    val boxes: List<PlyoBox>,
    /** How steep the hill is. */
    val slope: Double,
    /** How high one stair is. */
    val rise: Double,
    private val rope: Boolean,
    /** How fast the line on the ground comes towards you. */
    val approach: Double,
    shortPoses: List<List<Double>>,
) {
    private val given = shortPoses.map(::bothSides)

    /** Seconds in one full round, with both sides. */
    val roundTime = if (mirror) time * 2 else time
    private val poses = if (mirror) given + given.map(::otherSide) else given

    /** Writes out a pose in which both sides do the same. The far side is a bit off, so you can see it. */
    private fun bothSides(pose: List<Double>): List<Double> {
        if (pose.size > 9) return pose
        val (x, y, pitch, upper, fore) = pose.subList(4, 9)
        return pose.subList(0, 4) +
            if (front) listOf(x + 6, y, pitch, x - 6, y, pitch, upper, fore, -upper, -fore)
            else listOf(x, y, pitch, x + 4, y, pitch, upper, fore, upper - 4, fore - 4)
    }

    private fun otherSide(pose: List<Double>): List<Double> {
        val (t, x, y, lean) = pose
        val (nx, ny, np) = pose.subList(4, 7)
        val (fx, fy, fp) = pose.subList(7, 10)
        val (nu, nf, fu, ff) = pose.subList(10, 14)
        if (front) return listOf(t + time, -x, y, -lean, -fx, fy, fp, -nx, ny, np, -fu, -ff, -nu, -nf)
        val d = travel / 2
        return listOf(t + time, x + d, y, lean, fx + d, fy, fp, nx + d, ny, np, fu, ff, nu, nf)
    }

    /** A value of a pose. Poses before the first and after the last are those of the round before and after. */
    private fun key(index: Int, channel: Int): Double {
        val rounds = Math.floorDiv(index, poses.size)
        if (cut && rounds != 0) {
            return if (channel == 0) rounds * roundTime else (if (rounds < 0) poses.first() else poses.last())[channel]
        }
        val shift = when (channel) {
            0 -> roundTime
            1, 4, 7 -> travel
            2, 5, 8 -> rise
            else -> 0.0
        }
        return poses[index - rounds * poses.size][channel] + rounds * shift
    }

    /** The pose at a moment, moving smoothly between the given poses without going past them. */
    private fun poseAt(time: Double): List<Double> {
        val i = poses.indexOfLast { it[0] <= time }
        val length = key(i + 1, 0) - key(i, 0)
        val u = (time - key(i, 0)) / length
        return poses[0].indices.map { channel ->
            fun slope(j: Int) = (key(j + 1, channel) - key(j, channel)) / (key(j + 1, 0) - key(j, 0))
            fun tangent(j: Int): Double {
                val a = slope(j - 1)
                val b = slope(j)
                return if (a * b > 0) 2 * a * b / (a + b) else 0.0
            }
            key(i, channel) * (1 + 2 * u) * (1 - u) * (1 - u) +
                key(i + 1, channel) * u * u * (3 - 2 * u) +
                length * (tangent(i) * u * (1 - u) * (1 - u) - tangent(i + 1) * u * u * (1 - u))
        }
    }

    /** The figure stays in place while the ground moves. */
    fun figureAt(seconds: Double): PlyoFigure {
        val time = seconds - floor(seconds / roundTime) * roundTime
        val pose = poseAt(time)
        val progress = time / roundTime
        val camera = travel * progress
        val cameraY = rise * progress

        /** From a place in the world to a place on the screen. */
        fun place(x: Double, y: Double) = Joint(x - camera, y - cameraY + slope * (x - camera))

        val lean = pose[3]
        val hip = place(pose[1], pose[2])
        val neck = hip.towards(180 - lean, TORSO)

        fun leg(from: Int, side: Int): List<Joint> {
            val pitch = rad(pose[from + 2])
            val start = if (front) Joint(hip.x + 6 * side, hip.y) else hip
            // Between two poses the toes could sink into the ground. The heel then goes up instead.
            val ankle = place(pose[from], max(pose[from + 1], SOLE + FOOT * sin(pitch)))
            val dx = ankle.x - start.x
            val dy = ankle.y - start.y
            val distance = hypot(dx, dy)
            // From the front, most of the bend points at you, so little of it shows.
            val bend = sqrt(max(0.0, THIGH * SHIN - distance * distance / 4)) * if (front) 0.35 * side else 1.0
            val knee = Joint(start.x + dx / 2 - dy / distance * bend, start.y + dy / 2 + dx / distance * bend)
            val angle = pitch - atan(slope)
            val forward = if (front) 5.0 * side else FOOT * cos(angle)
            return listOf(start, knee, ankle, Joint(ankle.x + forward, ankle.y - FOOT * sin(angle)))
        }

        fun arm(from: Int, side: Int): List<Joint> {
            val shoulder = if (front) Joint(neck.x + 9 * side, neck.y - 3) else neck
            val elbow = shoulder.towards(pose[from], UPPER_ARM)
            return listOf(shoulder, elbow, elbow.towards(pose[from + 1], FOREARM))
        }

        val nearArm = arm(10, 1)
        val farArm = arm(12, -1)
        return PlyoFigure(
            camera = camera,
            cameraY = cameraY,
            progress = progress,
            torso = listOf(hip, neck),
            head = neck.towards(180 - lean, HEAD),
            nearLeg = leg(4, 1),
            farLeg = leg(7, -1),
            nearArm = nearArm,
            farArm = farArm,
            rope = if (rope) ropeBetween(farArm.last(), nearArm.last(), progress) else null,
        )
    }
}

/** The rope as a curve: from hand to hand, with the two points in the middle that pull it into shape. */
private fun ropeBetween(left: Joint, right: Joint, progress: Double): List<Joint> {
    val turn = cos(2 * PI * progress)
    // A curve gets three quarters of the way to the points that pull it.
    val pull = turn * (if (turn > 0) ROPE_UP else left.y - 2) / 0.75
    return listOf(left, Joint(left.x - 12, left.y + pull), Joint(right.x + 12, right.y + pull), right)
}

/** Lines from joint to joint. */
data class PlyoFigure(
    val camera: Double,
    val cameraY: Double,
    /** From 0 to 1, how far this round is. */
    val progress: Double,
    val torso: List<Joint>,
    val head: Joint,
    val nearLeg: List<Joint>,
    val farLeg: List<Joint>,
    val nearArm: List<Joint>,
    val farArm: List<Joint>,
    val rope: List<Joint>?,
)

private fun rad(degrees: Double) = degrees * PI / 180

/** An [angle] of 0 is straight down, 90 is to the right. */
private fun Joint.towards(angle: Double, length: Double) =
    Joint(x + length * sin(rad(angle)), y - length * cos(rad(angle)))

/** The movements by exercise. */
fun loadPlyoMoves(context: Context): Map<PlyoExercise, PlyoMove> =
    decodePlyoMoves(context.assets.open("plyo-moves.json").bufferedReader().use { it.readText() })

fun decodePlyoMoves(text: String): Map<PlyoExercise, PlyoMove> {
    val json = JSONObject(text)
    return json.keys().asSequence().associate { name ->
        val move = json.getJSONObject(name)
        PlyoExercise.valueOf(name) to PlyoMove(
            front = move.getString("view") == "front",
            time = move.getDouble("time"),
            still = move.getDouble("still"),
            height = move.getDouble("height"),
            below = move.optDouble("below", 12.0),
            travel = move.optDouble("travel", 0.0),
            mirror = move.optBoolean("mirror"),
            cut = move.optBoolean("cut"),
            boxes = move.optJSONArray("boxes").let { boxes ->
                List(boxes?.length() ?: 0) {
                    val box = boxes!!.getJSONObject(it)
                    PlyoBox(box.getDouble("x"), box.getDouble("width"), box.getDouble("height"))
                }
            },
            slope = move.optDouble("slope", 0.0),
            rise = move.optDouble("rise", 0.0),
            rope = move.optBoolean("rope"),
            approach = move.optDouble("approach", 0.0),
            shortPoses = move.getJSONArray("poses").let { poses ->
                List(poses.length()) { poses.getJSONArray(it).toDoubles() }
            },
        )
    }
}

private fun JSONArray.toDoubles() = List(length()) { getDouble(it) }
