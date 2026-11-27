package com.terjaga.alarm

import com.terjaga.alarm.verification.NormalizedPoint
import com.terjaga.alarm.verification.PoseChallenge
import com.terjaga.alarm.verification.PoseChallengeEngine
import com.terjaga.alarm.verification.PoseSkeletonPoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PoseChallengeEngineTest {

    private fun standingSkeleton(): PoseSkeletonPoints = PoseSkeletonPoints(
        nose = NormalizedPoint(0.50f, 0.20f),
        leftShoulder = NormalizedPoint(0.60f, 0.32f),
        rightShoulder = NormalizedPoint(0.40f, 0.32f), // shoulderSpan = 0.20f
        leftElbow = NormalizedPoint(0.64f, 0.44f),
        rightElbow = NormalizedPoint(0.36f, 0.44f),
        leftWrist = NormalizedPoint(0.64f, 0.54f),
        rightWrist = NormalizedPoint(0.36f, 0.54f),
        leftHip = NormalizedPoint(0.57f, 0.56f),
        rightHip = NormalizedPoint(0.43f, 0.56f),
        leftKnee = NormalizedPoint(0.57f, 0.74f),
        rightKnee = NormalizedPoint(0.43f, 0.74f),
        leftAnkle = NormalizedPoint(0.57f, 0.91f),
        rightAnkle = NormalizedPoint(0.43f, 0.91f)
    )

    @Test
    fun `generateSequence includes both arms and legs with no consecutive duplicates`() {
        val seq = PoseChallengeEngine.generateSequence(count = 5, random = Random(42))
        assertEquals(5, seq.size)
        assertTrue(seq.any { it.needsLegs })
        assertTrue(seq.any { !it.needsLegs })
        for (i in 1 until seq.size) {
            assertTrue("Consecutive duplicate at index $i", seq[i] != seq[i - 1])
        }
    }

    @Test
    fun `standing neutral pose fails all arm and leg challenges`() {
        val neutral = standingSkeleton()
        PoseChallenge.entries.forEach { challenge ->
            assertFalse("Expected $challenge to be false in neutral pose", PoseChallengeEngine.matchesChallenge(challenge, neutral, isStable = true))
        }
    }

    @Test
    fun `shaking phone instability blocks valid poses`() {
        val handsUp = standingSkeleton().copy(
            leftWrist = NormalizedPoint(0.62f, 0.16f),
            rightWrist = NormalizedPoint(0.38f, 0.16f)
        )
        assertTrue(PoseChallengeEngine.matchesChallenge(PoseChallenge.RAISE_BOTH_HANDS, handsUp, isStable = true))
        assertFalse(PoseChallengeEngine.matchesChallenge(PoseChallenge.RAISE_BOTH_HANDS, handsUp, isStable = false))
    }

    @Test
    fun `left and right knee lifts are detected accurately`() {
        val liftLeftKnee = standingSkeleton().copy(
            leftKnee = NormalizedPoint(0.57f, 0.62f),
            leftAnkle = NormalizedPoint(0.57f, 0.79f)
        )
        assertTrue(PoseChallengeEngine.matchesChallenge(PoseChallenge.LIFT_LEFT_KNEE, liftLeftKnee, isStable = true))
        assertFalse(PoseChallengeEngine.matchesChallenge(PoseChallenge.LIFT_RIGHT_KNEE, liftLeftKnee, isStable = true))

        val liftRightKnee = standingSkeleton().copy(
            rightKnee = NormalizedPoint(0.43f, 0.62f),
            rightAnkle = NormalizedPoint(0.43f, 0.79f)
        )
        assertTrue(PoseChallengeEngine.matchesChallenge(PoseChallenge.LIFT_RIGHT_KNEE, liftRightKnee, isStable = true))
        assertFalse(PoseChallengeEngine.matchesChallenge(PoseChallenge.LIFT_LEFT_KNEE, liftRightKnee, isStable = true))
    }

    @Test
    fun `camera squat detected via hip-knee-ankle bend`() {
        val squat = standingSkeleton().copy(
            leftHip = NormalizedPoint(0.57f, 0.68f),
            rightHip = NormalizedPoint(0.43f, 0.68f),
            leftKnee = NormalizedPoint(0.59f, 0.74f),
            rightKnee = NormalizedPoint(0.41f, 0.74f)
        )
        assertTrue(PoseChallengeEngine.matchesChallenge(PoseChallenge.SQUAT_BODY, squat, isStable = true))
    }
}
