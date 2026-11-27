package com.terjaga.alarm.verification

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

enum class PoseChallenge(val title: String, val needsLegs: Boolean) {
    RAISE_BOTH_HANDS("Angkat Kedua Tangan", needsLegs = false),
    RAISE_LEFT_HAND("Angkat Tangan Kiri", needsLegs = false),
    RAISE_RIGHT_HAND("Angkat Tangan Kanan", needsLegs = false),
    LIFT_LEFT_KNEE("Angkat Lutut Kiri", needsLegs = true),
    LIFT_RIGHT_KNEE("Angkat Lutut Kanan", needsLegs = true),
    SQUAT_BODY("Jongkok (Squat)", needsLegs = true)
}

data class NormalizedPoint(val x: Float, val y: Float)

data class PoseSkeletonPoints(
    val nose: NormalizedPoint? = null,
    val leftShoulder: NormalizedPoint? = null,
    val rightShoulder: NormalizedPoint? = null,
    val leftElbow: NormalizedPoint? = null,
    val rightElbow: NormalizedPoint? = null,
    val leftWrist: NormalizedPoint? = null,
    val rightWrist: NormalizedPoint? = null,
    val leftHip: NormalizedPoint? = null,
    val rightHip: NormalizedPoint? = null,
    val leftKnee: NormalizedPoint? = null,
    val rightKnee: NormalizedPoint? = null,
    val leftAnkle: NormalizedPoint? = null,
    val rightAnkle: NormalizedPoint? = null
)

object PoseChallengeEngine {

    /**
     * Generates a randomized sequence of arm + leg challenges without consecutive duplicates.
     */
    fun generateSequence(count: Int = 5, random: Random = Random.Default): List<PoseChallenge> {
        val armPool = listOf(
            PoseChallenge.RAISE_BOTH_HANDS,
            PoseChallenge.RAISE_LEFT_HAND,
            PoseChallenge.RAISE_RIGHT_HAND
        )
        val legPool = listOf(
            PoseChallenge.LIFT_LEFT_KNEE,
            PoseChallenge.LIFT_RIGHT_KNEE,
            PoseChallenge.SQUAT_BODY
        )

        val mandatory = mutableListOf<PoseChallenge>()
        mandatory += legPool.shuffled(random).take(2)
        mandatory += armPool.shuffled(random).take(2)
        while (mandatory.size < count) {
            val pool = if (mandatory.size % 2 == 0) legPool else armPool
            mandatory += pool.random(random)
        }

        val result = mandatory.shuffled(random).toMutableList()
        // Ensure no consecutive identical moves
        for (i in 1 until result.size) {
            if (result[i] == result[i - 1]) {
                val alternatives = PoseChallenge.entries.filter {
                    it != result[i - 1] && (i == result.lastIndex || it != result[i + 1])
                }
                result[i] = alternatives.random(random)
            }
        }
        return result.take(count)
    }

    fun hasRequiredLandmarks(challenge: PoseChallenge, sk: PoseSkeletonPoints): Boolean {
        val hasShoulders = sk.leftShoulder != null && sk.rightShoulder != null
        if (!hasShoulders) return false

        return if (challenge.needsLegs) {
            sk.leftHip != null && sk.rightHip != null && sk.leftKnee != null && sk.rightKnee != null
        } else {
            sk.leftWrist != null && sk.rightWrist != null
        }
    }

    fun matchesChallenge(
        challenge: PoseChallenge,
        sk: PoseSkeletonPoints,
        isStable: Boolean
    ): Boolean {
        if (!isStable) return false
        val ls = sk.leftShoulder ?: return false
        val rs = sk.rightShoulder ?: return false
        val shoulderSpan = abs(ls.x - rs.x).coerceAtLeast(0.08f)

        return when (challenge) {
            PoseChallenge.RAISE_BOTH_HANDS -> {
                val lw = sk.leftWrist ?: return false
                val rw = sk.rightWrist ?: return false
                lw.y < ls.y - shoulderSpan * 0.16f && rw.y < rs.y - shoulderSpan * 0.16f
            }

            PoseChallenge.RAISE_LEFT_HAND -> {
                val lw = sk.leftWrist ?: return false
                val rw = sk.rightWrist ?: return false
                lw.y < ls.y - shoulderSpan * 0.15f && rw.y > rs.y - shoulderSpan * 0.02f
            }

            PoseChallenge.RAISE_RIGHT_HAND -> {
                val lw = sk.leftWrist ?: return false
                val rw = sk.rightWrist ?: return false
                rw.y < rs.y - shoulderSpan * 0.15f && lw.y > ls.y - shoulderSpan * 0.02f
            }

            PoseChallenge.LIFT_LEFT_KNEE -> {
                val lk = sk.leftKnee ?: return false
                val rk = sk.rightKnee ?: return false
                val lh = sk.leftHip ?: return false
                val rh = sk.rightHip ?: return false
                val avgHipY = (lh.y + rh.y) / 2f
                val kneeSeparation = rk.y - lk.y
                kneeSeparation >= shoulderSpan * 0.28f || (lk.y - avgHipY) <= shoulderSpan * 0.45f && rk.y - lk.y >= shoulderSpan * 0.18f
            }

            PoseChallenge.LIFT_RIGHT_KNEE -> {
                val lk = sk.leftKnee ?: return false
                val rk = sk.rightKnee ?: return false
                val lh = sk.leftHip ?: return false
                val rh = sk.rightHip ?: return false
                val avgHipY = (lh.y + rh.y) / 2f
                val kneeSeparation = lk.y - rk.y
                kneeSeparation >= shoulderSpan * 0.28f || (rk.y - avgHipY) <= shoulderSpan * 0.45f && lk.y - rk.y >= shoulderSpan * 0.18f
            }

            PoseChallenge.SQUAT_BODY -> {
                val lh = sk.leftHip ?: return false
                val rh = sk.rightHip ?: return false
                val lk = sk.leftKnee ?: return false
                val rk = sk.rightKnee ?: return false

                val avgHipY = (lh.y + rh.y) / 2f
                val avgKneeY = (lk.y + rk.y) / 2f
                val thighVerticalDrop = avgKneeY - avgHipY

                val leftAngle = angleDeg(lh, lk, sk.leftAnkle)
                val rightAngle = angleDeg(rh, rk, sk.rightAnkle)
                val bentBothKnees = leftAngle != null && rightAngle != null && leftAngle <= 132f && rightAngle <= 132f
                val compressedThighs = thighVerticalDrop <= shoulderSpan * 0.48f

                bentBothKnees || compressedThighs
            }
        }
    }

    fun angleDeg(a: NormalizedPoint?, b: NormalizedPoint?, c: NormalizedPoint?): Float? {
        if (a == null || b == null || c == null) return null
        val bax = a.x - b.x
        val bay = a.y - b.y
        val bcx = c.x - b.x
        val bcy = c.y - b.y
        val magBA = sqrt(bax * bax + bay * bay)
        val magBC = sqrt(bcx * bcx + bcy * bcy)
        if (magBA < 1e-4f || magBC < 1e-4f) return null
        val cosVal = ((bax * bcx + bay * bcy) / (magBA * magBC)).coerceIn(-1f, 1f)
        return Math.toDegrees(acos(cosVal.toDouble())).toFloat()
    }

    fun computeFrameJump(prev: NormalizedPoint?, curr: NormalizedPoint?): Float {
        if (prev == null || curr == null) return 0f
        return hypot(curr.x - prev.x, curr.y - prev.y)
    }
}
