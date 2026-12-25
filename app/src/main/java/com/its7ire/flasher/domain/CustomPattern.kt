package com.its7ire.flasher.domain

/**
 * Pure-Kotlin helper validating and encoding custom user-built blink sequences.
 */
object CustomPattern {
    const val MIN_STEP_DURATION_MS = 50L
    const val MAX_STEP_DURATION_MS = 10_000L
    const val MAX_STEPS = 32

    val defaultSteps: List<TimedStep> = listOf(
        TimedStep(isOn = true, durationMs = 200L),
        TimedStep(isOn = false, durationMs = 200L),
        TimedStep(isOn = true, durationMs = 600L),
        TimedStep(isOn = false, durationMs = 400L)
    )

    fun sanitize(steps: List<TimedStep>): List<TimedStep> {
        return steps
            .take(MAX_STEPS)
            .map { step ->
                step.copy(
                    durationMs = step.durationMs.coerceIn(
                        MIN_STEP_DURATION_MS,
                        MAX_STEP_DURATION_MS
                    )
                )
            }
    }

    /**
     * Compact wire format for intents: `"1:200,0:200,1:600,0:400"`.
     */
    fun encode(steps: List<TimedStep>): String {
        return sanitize(steps).joinToString(",") { step ->
            val flag = if (step.isOn) "1" else "0"
            "$flag:${step.durationMs}"
        }
    }

    fun decode(raw: String?): List<TimedStep> {
        if (raw.isNullOrBlank()) return emptyList()
        val parsed = raw.split(",").mapNotNull { token ->
            val parts = token.split(":")
            if (parts.size != 2) return@mapNotNull null
            val isOn = when (parts[0]) {
                "1" -> true
                "0" -> false
                else -> return@mapNotNull null
            }
            val duration = parts[1].toLongOrNull() ?: return@mapNotNull null
            TimedStep(isOn = isOn, durationMs = duration)
        }
        return sanitize(parsed)
    }
}
