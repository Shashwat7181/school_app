/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.enterprise

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class OmrPoint(val x: Float, val y: Float)

data class OmrCornerSet(
    val topLeft: OmrPoint,
    val topRight: OmrPoint,
    val bottomLeft: OmrPoint,
    val bottomRight: OmrPoint,
)

data class OmrQuestionEvaluation(
    val questionNumber: Int,
    val optionDensities: List<Float>, // A, B, C, D normalized 0.0..1.0 fill darkness
    val selectedOption: Int?,         // 0=A, 1=B, 2=C, 3=D, null=Blank
    val correctOption: Int,
    val isUncertain: Boolean,
    val uncertainReason: String = "",
    val isCorrect: Boolean,
)

data class OmrScanResult(
    val questionCount: Int,
    val corners: OmrCornerSet,
    val evaluations: List<OmrQuestionEvaluation>,
    val correctCount: Int,
    val wrongCount: Int,
    val unattemptedCount: Int,
    val uncertainCount: Int,
    val totalScore: Double,
    val maxScore: Double,
    val percentage: Double,
)

/**
 * Pure-Kotlin Geometry & OMR Bubble Grader Core
 * Shared by both unit tests and Android Bitmap canvas processing.
 */
object OmrScannerEngine {

    val OPTION_LABELS = listOf("A", "B", "C", "D")
    const val DEFAULT_FILL_THRESHOLD = 0.28f
    const val AMBIGUOUS_LOW_THRESHOLD = 0.20f
    const val DOUBLE_MARK_MARGIN = 0.09f

    fun defaultAnswerKey(questionCount: Int): List<Int> =
        (0 until questionCount).map { idx -> (idx * 7 + 1) % 4 }

    /**
     * Bilinear perspective interpolation from normalized unit grid coordinates (u, v) in [0..1]
     * to image pixel space bounded by the 4 detected fiducial corners.
     */
    fun warpNormalizedToImage(corners: OmrCornerSet, u: Float, v: Float): OmrPoint {
        val topX = corners.topLeft.x + (corners.topRight.x - corners.topLeft.x) * u
        val topY = corners.topLeft.y + (corners.topRight.y - corners.topLeft.y) * u
        val botX = corners.bottomLeft.x + (corners.bottomRight.x - corners.bottomLeft.x) * u
        val botY = corners.bottomLeft.y + (corners.bottomRight.y - corners.bottomLeft.y) * u
        return OmrPoint(
            x = topX + (botX - topX) * v,
            y = topY + (botY - topY) * v,
        )
    }

    /**
     * Normalized (u, v) center coordinate in [0..1] for each bubble (questionIdx, optionIdx).
     * Uses 2 balanced columns for crisp readability at 20 / 30 / 50 questions.
     */
    fun normalizedBubbleCenter(questionIndex: Int, optionIndex: Int, questionCount: Int): OmrPoint {
        val rowsPerCol = (questionCount + 1) / 2
        val col = if (questionIndex < rowsPerCol) 0 else 1
        val row = if (col == 0) questionIndex else questionIndex - rowsPerCol

        val colBaseU = if (col == 0) 0.19f else 0.64f
        val uStep = 0.068f
        val u = colBaseU + optionIndex * uStep

        val vStart = 0.19f
        val vEnd = 0.89f
        val vStep = if (rowsPerCol <= 1) 0f else (vEnd - vStart) / (rowsPerCol - 1).coerceAtLeast(1)
        val v = vStart + row * vStep
        return OmrPoint(u, v)
    }

    fun evaluateBubbleDensities(
        densitiesPerQuestion: List<List<Float>>,
        answerKey: List<Int>,
        corners: OmrCornerSet,
    ): OmrScanResult {
        val qCount = densitiesPerQuestion.size
        val evals = densitiesPerQuestion.mapIndexed { idx, densities ->
            val padded = (0 until 4).map { densities.getOrElse(it) { 0f } }
            val sortedIdx = (0 until 4).sortedByDescending { padded[it] }
            val topIdx = sortedIdx[0]
            val secondIdx = sortedIdx[1]
            val topVal = padded[topIdx]
            val secondVal = padded[secondIdx]

            val expected = answerKey.getOrElse(idx) { 0 }.coerceIn(0, 3)

            var selected: Int? = null
            var uncertain = false
            var reason = ""

            when {
                topVal >= DEFAULT_FILL_THRESHOLD && secondVal >= DEFAULT_FILL_THRESHOLD -> {
                    selected = topIdx
                    uncertain = true
                    reason = "Double bubble fill (${OPTION_LABELS[topIdx]} & ${OPTION_LABELS[secondIdx]})"
                }
                topVal >= DEFAULT_FILL_THRESHOLD && (topVal - secondVal) < DOUBLE_MARK_MARGIN && secondVal >= AMBIGUOUS_LOW_THRESHOLD -> {
                    selected = topIdx
                    uncertain = true
                    reason = "Close fill margin (${(topVal * 100).roundToInt()}% vs ${(secondVal * 100).roundToInt()}%)"
                }
                topVal >= DEFAULT_FILL_THRESHOLD -> {
                    selected = topIdx
                }
                topVal >= AMBIGUOUS_LOW_THRESHOLD -> {
                    selected = topIdx
                    uncertain = true
                    reason = "Faint mark (${(topVal * 100).roundToInt()}% density)"
                }
                else -> {
                    selected = null
                }
            }

            OmrQuestionEvaluation(
                questionNumber = idx + 1,
                optionDensities = padded,
                selectedOption = selected,
                correctOption = expected,
                isUncertain = uncertain,
                uncertainReason = reason,
                isCorrect = selected == expected && !uncertain,
            )
        }

        val correctCount = evals.count { it.selectedOption == it.correctOption }
        val unattempted = evals.count { it.selectedOption == null }
        val wrong = qCount - correctCount - unattempted
        val uncertainCount = evals.count { it.isUncertain }
        val pct = if (qCount == 0) 0.0 else ((correctCount * 1000.0) / qCount).roundToInt() / 10.0

        return OmrScanResult(
            questionCount = qCount,
            corners = corners,
            evaluations = evals,
            correctCount = correctCount,
            wrongCount = wrong,
            unattemptedCount = unattempted,
            uncertainCount = uncertainCount,
            totalScore = correctCount.toDouble(),
            maxScore = qCount.toDouble(),
            percentage = pct,
        )
    }

    fun overrideQuestionSelection(
        current: OmrScanResult,
        questionNumber: Int,
        newSelection: Int?,
    ): OmrScanResult {
        val nextEvals = current.evaluations.map { ev ->
            if (ev.questionNumber == questionNumber) {
                ev.copy(
                    selectedOption = newSelection,
                    isUncertain = false,
                    uncertainReason = "",
                    isCorrect = newSelection == ev.correctOption,
                )
            } else ev
        }
        val correct = nextEvals.count { it.selectedOption == it.correctOption }
        val unattempted = nextEvals.count { it.selectedOption == null }
        val wrong = nextEvals.size - correct - unattempted
        val uncertain = nextEvals.count { it.isUncertain }
        val pct = if (nextEvals.isEmpty()) 0.0 else ((correct * 1000.0) / nextEvals.size).roundToInt() / 10.0
        return current.copy(
            evaluations = nextEvals,
            correctCount = correct,
            wrongCount = wrong,
            unattemptedCount = unattempted,
            uncertainCount = uncertain,
            totalScore = correct.toDouble(),
            percentage = pct,
        )
    }

    /**
     * Generates a synthetic test sheet with skewed/faint/double-marked cases for pure JVM tests & preview.
     */
    fun buildSyntheticDensities(
        questionCount: Int,
        answerKey: List<Int>,
        includeUncertainCases: Boolean = true,
    ): List<List<Float>> {
        return (0 until questionCount).map { qIdx ->
            val key = answerKey.getOrElse(qIdx) { 0 }.coerceIn(0, 3)
            val chosen = if (qIdx % 6 == 4) (key + 1) % 4 else key
            (0 until 4).map { opt ->
                when {
                    includeUncertainCases && qIdx == 2 && (opt == key || opt == (key + 1) % 4) -> 0.58f // double-mark
                    includeUncertainCases && qIdx == 5 && opt == key -> 0.24f // faint uncertain mark
                    opt == chosen -> 0.86f
                    else -> 0.04f
                }
            }
        }
    }
}

/**
 * Android Bitmap-level 4-Corner Fiducial Detector, Perspective Grid Sampler,
 * and Built-In Sample OMR Bubble-Sheet Generator.
 */
object OmrBitmapProcessor {

    fun generateSampleOmrBitmap(
        questionCount: Int,
        answerKey: List<Int>,
        skewDegrees: Float = 2.2f,
        includeUncertainBubbles: Boolean = true,
    ): Bitmap {
        val width = 800
        val height = 1120
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        canvas.save()
        canvas.rotate(skewDegrees, width / 2f, height / 2f)

        val black = Paint().apply { color = Color.rgb(18, 24, 38); isAntiAlias = true }
        val titlePaint = Paint().apply {
            color = Color.rgb(30, 27, 75)
            textSize = 24f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 14f
            isAntiAlias = true
        }
        val ringPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 12f
            isAntiAlias = true
        }

        // 4 Corner Fiducial Squares (centered around normalized (0,0), (1,0), (0,1), (1,1) margin box)
        val leftX = 48f
        val rightX = width - 48f
        val topY = 56f
        val botY = height - 56f
        val fidSize = 18f
        listOf(
            leftX to topY,
            rightX to topY,
            leftX to botY,
            rightX to botY,
        ).forEach { (cx, cy) ->
            canvas.drawRect(cx - fidSize, cy - fidSize, cx + fidSize, cy + fidSize, black)
        }

        val sampleCorners = OmrCornerSet(
            topLeft = OmrPoint(leftX, topY),
            topRight = OmrPoint(rightX, topY),
            bottomLeft = OmrPoint(leftX, botY),
            bottomRight = OmrPoint(rightX, botY),
        )

        canvas.drawText("SARASWATI VIDYA MANDIR · OMR ANSWER SHEET ($questionCount Q)", 92f, 92f, titlePaint)
        canvas.drawText("Fill bubbles completely with dark pen · Sample Test Sheet for Auto Grader", 92f, 114f, subPaint)

        // Option headers per column
        val headerOptPaint = Paint().apply {
            color = Color.rgb(30, 27, 75)
            textSize = 14f
            isFakeBoldText = true
            isAntiAlias = true
        }
        listOf(0, (questionCount + 1) / 2).forEach { startQ ->
            if (startQ < questionCount) {
                (0 until 4).forEach { opt ->
                    val pt = OmrScannerEngine.warpNormalizedToImage(
                        sampleCorners,
                        OmrScannerEngine.normalizedBubbleCenter(startQ, opt, questionCount).x,
                        0.155f,
                    )
                    canvas.drawText(OmrScannerEngine.OPTION_LABELS[opt], pt.x - 5f, pt.y, headerOptPaint)
                }
            }
        }

        val bubbleR = when {
            questionCount <= 20 -> 12f
            questionCount <= 30 -> 10.5f
            else -> 8.2f
        }

        for (qIdx in 0 until questionCount) {
            val firstPt = OmrScannerEngine.warpNormalizedToImage(
                sampleCorners,
                OmrScannerEngine.normalizedBubbleCenter(qIdx, 0, questionCount).x,
                OmrScannerEngine.normalizedBubbleCenter(qIdx, 0, questionCount).y,
            )
            canvas.drawText("Q${qIdx + 1}", firstPt.x - 52f, firstPt.y + 4f, labelPaint)

            val expected = answerKey.getOrElse(qIdx) { 0 }.coerceIn(0, 3)
            val chosen = if (qIdx % 5 == 3) (expected + 1) % 4 else expected

            for (opt in 0 until 4) {
                val nPt = OmrScannerEngine.normalizedBubbleCenter(qIdx, opt, questionCount)
                val pt = OmrScannerEngine.warpNormalizedToImage(sampleCorners, nPt.x, nPt.y)
                canvas.drawCircle(pt.x, pt.y, bubbleR, ringPaint)

                val shouldFillStrong = when {
                    includeUncertainBubbles && qIdx == 1 && (opt == expected || opt == (expected + 1) % 4) -> true
                    includeUncertainBubbles && qIdx == 4 -> false
                    else -> opt == chosen
                }
                if (shouldFillStrong) {
                    canvas.drawCircle(pt.x, pt.y, bubbleR - 1.5f, black)
                } else if (includeUncertainBubbles && qIdx == 4 && opt == expected) {
                    val faint = Paint().apply { color = Color.rgb(165, 170, 180); isAntiAlias = true }
                    canvas.drawCircle(pt.x, pt.y, bubbleR - 2.5f, faint)
                }
            }
        }

        canvas.restore()
        return bmp
    }

    /**
     * Detects 4 dark corner fiducial markers in each quadrant corner region of the Bitmap,
     * warps the bubble grid via bilinear homography, and grades bubble fill densities.
     */
    fun gradeBitmap(
        source: Bitmap,
        questionCount: Int,
        answerKey: List<Int>,
    ): OmrScanResult {
        // Scale down oversized gallery photos cleanly to ~800px width for fast, deterministic grading
        val targetW = 800
        val scale = if (source.width > 0) targetW.toFloat() / source.width.toFloat() else 1f
        val targetH = (source.height * scale).roundToInt().coerceIn(400, 1600)
        val bmp = if (source.width != targetW) {
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } else source

        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val corners = detectCornerFiducials(pixels, w, h)
        val sampleRadius = when {
            questionCount <= 20 -> 9
            questionCount <= 30 -> 8
            else -> 6
        }

        val densities = (0 until questionCount).map { qIdx ->
            (0 until 4).map { opt ->
                val norm = OmrScannerEngine.normalizedBubbleCenter(qIdx, opt, questionCount)
                val pt = OmrScannerEngine.warpNormalizedToImage(corners, norm.x, norm.y)
                measureDarkFillRatio(pixels, w, h, pt.x.roundToInt(), pt.y.roundToInt(), sampleRadius)
            }
        }

        return OmrScannerEngine.evaluateBubbleDensities(
            densitiesPerQuestion = densities,
            answerKey = answerKey,
            corners = corners,
        )
    }

    private fun detectCornerFiducials(pixels: IntArray, w: Int, h: Int): OmrCornerSet {
        val marginX = (w * 0.22f).roundToInt().coerceAtLeast(30)
        val marginY = (h * 0.18f).roundToInt().coerceAtLeast(30)

        fun findCentroid(x0: Int, y0: Int, x1: Int, y1: Int, fallback: OmrPoint): OmrPoint {
            var sumX = 0.0
            var sumY = 0.0
            var count = 0
            val sx0 = x0.coerceIn(4, w - 5)
            val sx1 = x1.coerceIn(sx0 + 1, w - 4)
            val sy0 = y0.coerceIn(4, h - 5)
            val sy1 = y1.coerceIn(sy0 + 1, h - 4)

            for (y in sy0 until sy1 step 2) {
                val rowOff = y * w
                for (x in sx0 until sx1 step 2) {
                    val luma = luminance(pixels[rowOff + x])
                    if (luma < 85) {
                        sumX += x
                        sumY += y
                        count++
                    }
                }
            }
            return if (count >= 12) {
                OmrPoint((sumX / count).toFloat(), (sumY / count).toFloat())
            } else {
                fallback
            }
        }

        val tl = findCentroid(0, 0, marginX, marginY, OmrPoint(w * 0.06f, h * 0.05f))
        val tr = findCentroid(w - marginX, 0, w, marginY, OmrPoint(w * 0.94f, h * 0.05f))
        val bl = findCentroid(0, h - marginY, marginX, h, OmrPoint(w * 0.06f, h * 0.95f))
        val br = findCentroid(w - marginX, h - marginY, w, h, OmrPoint(w * 0.94f, h * 0.95f))

        return OmrCornerSet(topLeft = tl, topRight = tr, bottomLeft = bl, bottomRight = br)
    }

    private fun measureDarkFillRatio(
        pixels: IntArray,
        w: Int,
        h: Int,
        cx: Int,
        cy: Int,
        radius: Int,
    ): Float {
        var darkSum = 0f
        var samples = 0
        val rSq = radius * radius
        val yMin = max(0, cy - radius)
        val yMax = min(h - 1, cy + radius)
        val xMin = max(0, cx - radius)
        val xMax = min(w - 1, cx + radius)

        for (y in yMin..yMax) {
            val dy = y - cy
            val rowOff = y * w
            for (x in xMin..xMax) {
                val dx = x - cx
                if (dx * dx + dy * dy <= rSq) {
                    val luma = luminance(pixels[rowOff + x])
                    val darkness = (255f - luma) / 255f
                    if (darkness > 0.22f) darkSum += darkness
                    samples++
                }
            }
        }
        return if (samples == 0) 0f else (darkSum / samples).coerceIn(0f, 1f)
    }

    private fun luminance(argb: Int): Int {
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }
}
