package com.example.episodenamer.domain

/** تبدیل ارقام فارسی و عربی به ارقام لاتین تا الگوها یکسان کار کنند. */
object DigitNormalizer {

    fun toAscii(input: String): String {
        val out = StringBuilder(input.length)
        for (ch in input) {
            out.append(
                when (ch) {
                    in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0') // ۰-۹ (فارسی)
                    in '\u0660'..'\u0669' -> '0' + (ch - '\u0660') // ٠-٩ (عربی)
                    else -> ch
                }
            )
        }
        return out.toString()
    }
}
