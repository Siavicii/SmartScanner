package com.smartscanner.app

import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * On-device adaptive scoring ("AI" that learns on the phone).
 *
 * Honest description: this is a small statistical learner, not a cloud model.
 * It remembers, locally only, how often each location/protocol path answered
 * in previous scans and how good its score was, then blends that history with
 * the fresh probe result (Bayesian smoothing + recency decay). Nothing is
 * sent anywhere; there is no external API. History can be cleared in-app.
 */
data class HistoryEntry(
    val key: String,
    val attempts: Int = 0,
    val successes: Int = 0,
    /** Exponentially-weighted average score 0..100. */
    val avgScore: Double = 0.0,
    val lastSeenMs: Long = 0L
) {
    fun record(ok: Boolean, score: Int, nowMs: Long): HistoryEntry {
        val alpha = 0.35 // weight of the newest observation
        val newAvg = if (attempts == 0) score.toDouble()
        else avgScore * (1 - alpha) + score * alpha
        return copy(
            attempts = attempts + 1,
            successes = successes + if (ok) 1 else 0,
            avgScore = newAvg,
            lastSeenMs = nowMs
        )
    }

    /** Smoothed success rate 0..1 (Laplace prior: starts neutral at 0.5). */
    val successRate: Double get() = (successes + 1.0) / (attempts + 2.0)

    /** Recency weight 0..1; history halves roughly every 14 days. */
    fun recency(nowMs: Long): Double {
        if (lastSeenMs <= 0L) return 0.0
        val ageDays = (nowMs - lastSeenMs).coerceAtLeast(0L) / 86_400_000.0
        return exp(-ageDays / 20.0)
    }

    /** History-only quality estimate 0..100. */
    fun historyScore(nowMs: Long): Double =
        (successRate * 60.0 + avgScore * 0.4) * recency(nowMs)

    /** How much to trust history vs the fresh probe, 0..0.45. */
    fun trust(nowMs: Long): Double {
        if (attempts == 0) return 0.0
        val byCount = attempts / (attempts + 3.0) // 1→.25, 3→.5, 9→.75
        return (0.45 * byCount * recency(nowMs)).coerceIn(0.0, 0.45)
    }
}

enum class Reason { HISTORY_STRONG, HISTORY_WEAK, FRESH_FAST, FRESH_ONLY, NO_HISTORY }

data class Adjusted(val score: Int, val reason: Reason, val historyAttempts: Int)

object AdaptiveEngine {
    /**
     * Blend a fresh probe score with learned history for the same key.
     * A path that keeps answering on this network rises; one that keeps
     * failing sinks, even if a single fresh probe looks lucky.
     */
    fun adjust(freshScore: Int, entry: HistoryEntry?, nowMs: Long): Adjusted {
        if (entry == null || entry.attempts == 0) {
            return Adjusted(freshScore, Reason.NO_HISTORY, 0)
        }
        val trust = entry.trust(nowMs)
        if (trust < 0.03) return Adjusted(freshScore, Reason.FRESH_ONLY, entry.attempts)
        val hist = entry.historyScore(nowMs)
        val blended = (freshScore * (1 - trust) + hist * trust).roundToInt().coerceIn(0, 100)
        val reason = when {
            hist >= 65 && blended >= freshScore -> Reason.HISTORY_STRONG
            hist <= 35 && blended <= freshScore -> Reason.HISTORY_WEAK
            freshScore >= 80 -> Reason.FRESH_FAST
            else -> Reason.FRESH_ONLY
        }
        return Adjusted(blended, reason, entry.attempts)
    }

    /** Predicted best key from history alone (before a new scan), or null. */
    fun predictBest(entries: Collection<HistoryEntry>, nowMs: Long): HistoryEntry? =
        entries.filter { it.attempts >= 2 }
            .maxByOrNull { it.historyScore(nowMs) }
            ?.takeIf { it.historyScore(nowMs) >= 40.0 }

    // --- tiny local serialization (key|attempts|successes|avg|lastSeen per line) ---
    fun serialize(entries: Collection<HistoryEntry>): String =
        entries.joinToString("\n") {
            "${it.key}|${it.attempts}|${it.successes}|${it.avgScore}|${it.lastSeenMs}"
        }

    fun deserialize(raw: String?): MutableMap<String, HistoryEntry> {
        val out = mutableMapOf<String, HistoryEntry>()
        raw?.lineSequence()?.forEach { line ->
            val p = line.split("|")
            if (p.size == 5) {
                runCatching {
                    out[p[0]] = HistoryEntry(p[0], p[1].toInt(), p[2].toInt(), p[3].toDouble(), p[4].toLong())
                }
            }
        }
        return out
    }
}
