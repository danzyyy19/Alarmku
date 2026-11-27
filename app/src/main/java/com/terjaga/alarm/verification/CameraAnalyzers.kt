package com.terjaga.alarm.verification

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlin.math.abs

data class FaceVerificationStatus(
    val faceDetected: Boolean = false,
    val eyesOpen: Boolean = false,
    val turnedHead: Boolean = false
)

class FaceVerificationAnalyzer(
    private val onStatus: (FaceVerificationStatus) -> Unit
) : ImageAnalysis.Analyzer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.18f)
            .enableTracking()
            .build()
    )

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        detector.process(image)
            .addOnSuccessListener { faces ->
                val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                val nextStatus = if (face == null) {
                    FaceVerificationStatus()
                } else {
                    val leftOpen = (face.leftEyeOpenProbability ?: 0f) >= 0.45f
                    val rightOpen = (face.rightEyeOpenProbability ?: 0f) >= 0.45f
                    val yaw = abs(face.headEulerAngleY)
                    val upright = abs(face.headEulerAngleZ) < 35f
                    FaceVerificationStatus(
                        faceDetected = upright,
                        eyesOpen = upright && leftOpen && rightOpen,
                        turnedHead = upright && yaw >= 8f
                    )
                }
                mainHandler.post { onStatus(nextStatus) }
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() {
        runCatching { detector.close() }
    }
}

data class PoseMotionStatus(
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 5,
    val activeChallenge: PoseChallenge = PoseChallenge.RAISE_BOTH_HANDS,
    val bodyVisible: Boolean = false,
    val poseMatched: Boolean = false,
    val holdProgress: Float = 0f,
    val isStable: Boolean = true,
    val completed: Boolean = false,
    val skeleton: PoseSkeletonPoints = PoseSkeletonPoints()
)

/**
 * Camera-based randomized full-body pose detector (arms + legs).
 * Requires holding each randomized pose steadily for ~450ms while anti-shake keeps phone shaking blocked.
 */
class PoseMotionAnalyzer(
    private val challenges: List<PoseChallenge>,
    private val mirrorHorizontal: Boolean = true,
    private val onStatus: (PoseMotionStatus) -> Unit
) : ImageAnalysis.Analyzer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
    )

    private var currentIndex = 0
    private var holdStartMs = 0L
    private var cooldownUntilMs = 0L
    private var prevShoulderCenter: NormalizedPoint? = null
    private val requiredHoldMs = 450L

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val rotation = imageProxy.imageInfo.rotationDegrees
        val uprightWidth = (if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width).toFloat().coerceAtLeast(1f)
        val uprightHeight = (if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height).toFloat().coerceAtLeast(1f)

        val image = InputImage.fromMediaImage(mediaImage, rotation)
        detector.process(image)
            .addOnSuccessListener { pose ->
                fun pt(type: Int, minConfidence: Float = 0.45f): NormalizedPoint? {
                    val lm = pose.getPoseLandmark(type) ?: return null
                    if (lm.inFrameLikelihood < minConfidence) return null
                    val rawX = (lm.position.x / uprightWidth).coerceIn(0f, 1f)
                    val normX = if (mirrorHorizontal) 1f - rawX else rawX
                    val normY = (lm.position.y / uprightHeight).coerceIn(0f, 1f)
                    return NormalizedPoint(normX, normY)
                }

                val skeleton = PoseSkeletonPoints(
                    nose = pt(PoseLandmark.NOSE, 0.45f),
                    leftShoulder = pt(PoseLandmark.LEFT_SHOULDER, 0.45f),
                    rightShoulder = pt(PoseLandmark.RIGHT_SHOULDER, 0.45f),
                    leftElbow = pt(PoseLandmark.LEFT_ELBOW, 0.35f),
                    rightElbow = pt(PoseLandmark.RIGHT_ELBOW, 0.35f),
                    leftWrist = pt(PoseLandmark.LEFT_WRIST, 0.35f),
                    rightWrist = pt(PoseLandmark.RIGHT_WRIST, 0.35f),
                    leftHip = pt(PoseLandmark.LEFT_HIP, 0.40f),
                    rightHip = pt(PoseLandmark.RIGHT_HIP, 0.40f),
                    leftKnee = pt(PoseLandmark.LEFT_KNEE, 0.40f),
                    rightKnee = pt(PoseLandmark.RIGHT_KNEE, 0.40f),
                    leftAnkle = pt(PoseLandmark.LEFT_ANKLE, 0.35f),
                    rightAnkle = pt(PoseLandmark.RIGHT_ANKLE, 0.35f)
                )

                if (currentIndex >= challenges.size) {
                    val done = PoseMotionStatus(
                        currentStepIndex = challenges.size,
                        totalSteps = challenges.size,
                        activeChallenge = challenges.last(),
                        bodyVisible = true,
                        poseMatched = true,
                        holdProgress = 1f,
                        isStable = true,
                        completed = true,
                        skeleton = skeleton
                    )
                    mainHandler.post { onStatus(done) }
                    return@addOnSuccessListener
                }

                val activeChallenge = challenges[currentIndex]
                val bodyVisible = PoseChallengeEngine.hasRequiredLandmarks(activeChallenge, skeleton)

                val shoulderCenter = if (skeleton.leftShoulder != null && skeleton.rightShoulder != null) {
                    NormalizedPoint(
                        (skeleton.leftShoulder.x + skeleton.rightShoulder.x) / 2f,
                        (skeleton.leftShoulder.y + skeleton.rightShoulder.y) / 2f
                    )
                } else null

                val jump = PoseChallengeEngine.computeFrameJump(prevShoulderCenter, shoulderCenter)
                prevShoulderCenter = shoulderCenter
                val isStable = jump < 0.14f

                val now = System.currentTimeMillis()
                val inCooldown = now < cooldownUntilMs
                val matched = !inCooldown && bodyVisible && PoseChallengeEngine.matchesChallenge(
                    challenge = activeChallenge,
                    sk = skeleton,
                    isStable = isStable
                )

                var holdProgress = 0f
                if (matched) {
                    if (holdStartMs == 0L) holdStartMs = now
                    val elapsed = now - holdStartMs
                    holdProgress = (elapsed.toFloat() / requiredHoldMs.toFloat()).coerceIn(0f, 1f)
                    if (elapsed >= requiredHoldMs) {
                        currentIndex += 1
                        holdStartMs = 0L
                        cooldownUntilMs = now + 450L
                    }
                } else {
                    holdStartMs = 0L
                }

                val isCompleted = currentIndex >= challenges.size
                val snap = PoseMotionStatus(
                    currentStepIndex = currentIndex.coerceAtMost(challenges.size),
                    totalSteps = challenges.size,
                    activeChallenge = challenges.getOrElse(currentIndex) { activeChallenge },
                    bodyVisible = bodyVisible,
                    poseMatched = matched,
                    holdProgress = if (isCompleted) 1f else holdProgress,
                    isStable = isStable,
                    completed = isCompleted,
                    skeleton = skeleton
                )
                mainHandler.post { onStatus(snap) }
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() {
        runCatching { detector.close() }
    }
}

class QrBarcodeAnalyzer(
    private val expectedCode: String,
    private val onMatched: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scanner = BarcodeScanning.getClient()

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val match = barcodes.firstOrNull { barcode ->
                    val raw = barcode.rawValue?.trim().orEmpty()
                    raw.isNotEmpty() && (expectedCode.isBlank() || raw == expectedCode)
                }
                match?.rawValue?.let { value ->
                    mainHandler.post { onMatched(value) }
                }
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() {
        runCatching { scanner.close() }
    }
}
