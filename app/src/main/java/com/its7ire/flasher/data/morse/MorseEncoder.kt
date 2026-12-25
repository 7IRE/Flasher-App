package com.its7ire.flasher.data.morse

import com.its7ire.flasher.domain.MorseConfig

/**
 * Represents a single timed element in a compiled Morse transmission.
 */
data class MorseSymbolStep(
    val charIndex: Int,
    val character: Char,
    val symbol: Char?, // '.', '-', or null for gaps
    val isOn: Boolean,
    val durationMs: Long
)

data class MorseEncodingPreview(
    val morseText: String,
    val unsupportedChars: Set<Char>,
    val validCharCount: Int
)

/**
 * Pure-Kotlin International Morse Code encoder (PARIS standard: unit = 1200 / WPM ms).
 */
object MorseEncoder {

    const val MAX_MESSAGE_LENGTH = 200
    const val MIN_WPM = 5
    const val MAX_WPM = 25
    const val HIGH_WPM_TORCH_WARNING = 18

    val builtInPresets: List<Pair<String, String>> = listOf(
        "SOS" to "SOS",
        "HELP" to "HELP",
        "CQ" to "CQ",
        "OK" to "OK"
    )

    private val morseMap: Map<Char, String> = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
        'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
        'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
        'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
        'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
        'Z' to "--..",
        '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
        '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
        '.' to ".-.-.-", ',' to "--..--", '?' to "..--..", '\'' to ".----.",
        '!' to "-.-.--", '/' to "-..-.", '(' to "-.--.", ')' to "-.--.-",
        '&' to ".-...", ':' to "---...", ';' to "-.-.-.", '=' to "-...-",
        '+' to ".-.-.", '-' to "-....-", '_' to "..--.-", '"' to ".-..-.",
        '$' to "...-..-", '@' to ".--.-."
    )

    fun unitDurationMs(wpm: Int): Long {
        val safeWpm = wpm.coerceIn(MIN_WPM, MAX_WPM)
        return (1_200f / safeWpm).toLong().coerceAtLeast(1L)
    }

    fun encodeToPreview(message: String): MorseEncodingPreview {
        val trimmed = message.take(MAX_MESSAGE_LENGTH).uppercase()
        val unsupported = linkedSetOf<Char>()
        val words = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val encodedWords = mutableListOf<String>()
        var validCount = 0

        for (word in words) {
            val encodedChars = mutableListOf<String>()
            for (ch in word) {
                val pattern = morseMap[ch]
                if (pattern != null) {
                    encodedChars.add(pattern)
                    validCount++
                } else {
                    unsupported.add(ch)
                }
            }
            if (encodedChars.isNotEmpty()) {
                encodedWords.add(encodedChars.joinToString(" "))
            }
        }

        return MorseEncodingPreview(
            morseText = encodedWords.joinToString("   "),
            unsupportedChars = unsupported,
            validCharCount = validCount
        )
    }

    /**
     * Compiles [config] into exact timed steps following standard ratios:
     * dot = 1u, dash = 3u, intra-char gap = 1u, inter-char gap = 3u, word gap = 7u.
     * Optional Farnsworth spacing scales only the inter-char and word gaps.
     */
    fun compile(config: MorseConfig): List<MorseSymbolStep> {
        val cleaned = config.message.take(MAX_MESSAGE_LENGTH).trim().uppercase()
        if (cleaned.isEmpty()) return emptyList()

        val unit = unitDurationMs(config.wpm)
        val gapScale = if (config.farnsworthEnabled) {
            config.farnsworthExtraMultiplier.coerceIn(1.0f, 4.0f)
        } else {
            1.0f
        }
        val interCharGapMs = (unit * 3 * gapScale).toLong()
        val wordGapMs = (unit * 7 * gapScale).toLong()

        val steps = mutableListOf<MorseSymbolStep>()
        var lastWasWordGap = true
        var lastCharIndex = -1
        var lastChar = ' '

        for (i in cleaned.indices) {
            val ch = cleaned[i]
            if (ch.isWhitespace()) {
                if (!lastWasWordGap) {
                    steps.add(
                        MorseSymbolStep(
                            charIndex = lastCharIndex.coerceAtLeast(0),
                            character = ' ',
                            symbol = null,
                            isOn = false,
                            durationMs = wordGapMs
                        )
                    )
                    lastWasWordGap = true
                }
                continue
            }

            val pattern = morseMap[ch] ?: continue
            if (!lastWasWordGap) {
                steps.add(
                    MorseSymbolStep(
                        charIndex = lastCharIndex,
                        character = lastChar,
                        symbol = null,
                        isOn = false,
                        durationMs = interCharGapMs
                    )
                )
            }

            for (s in pattern.indices) {
                val sym = pattern[s]
                val duration = if (sym == '.') unit else unit * 3
                steps.add(
                    MorseSymbolStep(
                        charIndex = i,
                        character = ch,
                        symbol = sym,
                        isOn = true,
                        durationMs = duration
                    )
                )
                if (s < pattern.lastIndex) {
                    steps.add(
                        MorseSymbolStep(
                            charIndex = i,
                            character = ch,
                            symbol = null,
                            isOn = false,
                            durationMs = unit
                        )
                    )
                }
            }

            lastWasWordGap = false
            lastCharIndex = i
            lastChar = ch
        }

        return steps
    }
}
