package com.example.domain

import com.example.data.model.CefrLevel
import com.example.data.model.ReviewCard
import kotlin.math.max
import kotlin.math.roundToLong

enum class ReviewGrade(val quality: Int, val labelAr: String, val labelEn: String) {
    AGAIN(1, "نسيتها", "Again"),
    HARD(3, "صعبة", "Hard"),
    GOOD(4, "جيدة", "Good"),
    EASY(5, "متقنة", "Easy")
}

object SpacedRepetitionEngine {
    const val MASTERY_THRESHOLD_PERCENT = 85L
    private const val ONE_DAY_MS = 86_400_000L

    /**
     * Scientifically calibrated SM-2 / FSRS hybrid scheduler:
     * Distinguishes Again (re-learn in 10m), Hard (conservative growth), Good (standard EF), and Easy (bonus stability).
     */
    fun scheduleNext(card: ReviewCard, grade: ReviewGrade, nowMs: Long = System.currentTimeMillis()): ReviewCard {
        val q = grade.quality
        var ef = card.easeFactor.coerceIn(1.3, 3.5)
        var reps = card.repetitions
        var lapses = card.lapses
        var interval = card.intervalDays

        if (q < 3) {
            reps = 0L
            lapses += 1L
            interval = 0L // Review again within 10 minutes
        } else {
            reps += 1L
            interval = when (grade) {
                ReviewGrade.HARD -> when (reps) {
                    1L -> 1L
                    2L -> 3L
                    else -> max(interval + 1L, (interval * 1.2).roundToLong())
                }
                ReviewGrade.GOOD -> when (reps) {
                    1L -> 1L
                    2L -> 6L
                    else -> max(interval + 1L, (interval * ef).roundToLong())
                }
                ReviewGrade.EASY -> when (reps) {
                    1L -> 4L
                    2L -> 8L
                    else -> max(interval + 2L, (interval * ef * 1.3).roundToLong())
                }
                ReviewGrade.AGAIN -> 0L
            }.coerceAtMost(3650L)
        }

        val delta = 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)
        ef = (ef + delta).coerceIn(1.3, 3.5)

        val nextDue = if (interval == 0L) {
            nowMs + 10 * 60_000L
        } else {
            nowMs + interval * ONE_DAY_MS
        }

        val stillWeak = q < 4 || lapses > reps
        return card.copy(
            easeFactor = ef,
            intervalDays = interval,
            repetitions = reps,
            lapses = lapses,
            weak = stillWeak,
            nextReviewEpochMs = nextDue
        )
    }

    fun isDue(card: ReviewCard, nowMs: Long = System.currentTimeMillis()): Boolean {
        return card.nextReviewEpochMs <= nowMs
    }

    fun meetsMasteryThreshold(scorePercent: Int): Boolean {
        return scorePercent >= MASTERY_THRESHOLD_PERCENT
    }

    /**
     * Adaptive Placement Engine:
     * Maps weighted score (0..100) across spelling, morphology, grammar, cohesion, and style to CEFR Pre-A1..C2.
     */
    fun estimateCefrLevel(weightedScore: Int): CefrLevel {
        val clamped = weightedScore.coerceIn(0, 100)
        return when {
            clamped < 18 -> CefrLevel.PRE_A1
            clamped < 34 -> CefrLevel.A1
            clamped < 50 -> CefrLevel.A2
            clamped < 66 -> CefrLevel.B1
            clamped < 82 -> CefrLevel.B2
            clamped < 93 -> CefrLevel.C1
            else -> CefrLevel.C2
        }
    }
}
