package com.authenticatordesktop.mobile

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

private val ANSI_PATTERN = Regex("""\u001B(?:\[([0-9;?]*)([A-Za-z])|\][^\u0007\u001B]*(?:\u0007|\u001B\\)|[@-Z\\-_])""")

private val STANDARD_COLORS = arrayOf(
    Color(0xFF475569), // 30 black/slate
    Color(0xFFF87171), // 31 red
    Color(0xFF34D399), // 32 green
    Color(0xFFFBBF24), // 33 yellow
    Color(0xFF60A5FA), // 34 blue
    Color(0xFFC084FC), // 35 magenta
    Color(0xFF22D3EE), // 36 cyan
    Color(0xFFE2E8F0), // 37 white
)

private val BRIGHT_COLORS = arrayOf(
    Color(0xFF94A3B8), // 90 bright black
    Color(0xFFFCA5A5), // 91 bright red
    Color(0xFF6EE7B7), // 92 bright green
    Color(0xFFFDE68A), // 93 bright yellow
    Color(0xFF93C5FD), // 94 bright blue
    Color(0xFFD8B4FE), // 95 bright magenta
    Color(0xFF67E8F9), // 96 bright cyan
    Color(0xFFFFFFFF), // 97 bright white
)

/**
 * Parse ANSI SGR color sequences into a Compose [AnnotatedString] while
 * stripping non-display cursor/OSC control sequences so SSH output renders
 * cleanly without raw escape characters.
 */
fun parseAnsiLine(raw: String, defaultColor: Color = Color(0xFFEAF3FF)): AnnotatedString {
    if ('\u001B' !in raw) {
        return AnnotatedString(raw)
    }
    return buildAnnotatedString {
        var currentColor = defaultColor
        var bold = false
        var cursor = 0

        fun emitSegment(segment: String) {
            if (segment.isEmpty()) return
            val start = length
            append(segment)
            if (currentColor != defaultColor || bold) {
                addStyle(
                    SpanStyle(
                        color = currentColor,
                        fontWeight = if (bold) FontWeight.Bold else null,
                    ),
                    start,
                    length,
                )
            }
        }

        for (match in ANSI_PATTERN.findAll(raw)) {
            emitSegment(raw.substring(cursor, match.range.first))
            cursor = match.range.last + 1
            val command = match.groupValues[2]
            if (command == "m") {
                val params = match.groupValues[1]
                    .split(';')
                    .mapNotNull { it.toIntOrNull() }
                    .ifEmpty { listOf(0) }
                var idx = 0
                while (idx < params.size) {
                    when (val code = params[idx]) {
                        0 -> {
                            currentColor = defaultColor
                            bold = false
                        }
                        1 -> bold = true
                        22 -> bold = false
                        39 -> currentColor = defaultColor
                        in 30..37 -> currentColor = STANDARD_COLORS[code - 30]
                        in 90..97 -> currentColor = BRIGHT_COLORS[code - 90]
                        38 -> {
                            // 256-color or truecolor foreground
                            if (idx + 2 < params.size && params[idx + 1] == 5) {
                                val paletteIdx = params[idx + 2]
                                currentColor = when (paletteIdx) {
                                    in 0..7 -> STANDARD_COLORS[paletteIdx]
                                    in 8..15 -> BRIGHT_COLORS[paletteIdx - 8]
                                    else -> defaultColor
                                }
                                idx += 2
                            } else if (idx + 4 < params.size && params[idx + 1] == 2) {
                                currentColor = Color(
                                    red = params[idx + 2].coerceIn(0, 255),
                                    green = params[idx + 3].coerceIn(0, 255),
                                    blue = params[idx + 4].coerceIn(0, 255),
                                )
                                idx += 4
                            }
                        }
                    }
                    idx += 1
                }
            }
        }
        if (cursor < raw.length) {
            emitSegment(raw.substring(cursor))
        }
    }
}
