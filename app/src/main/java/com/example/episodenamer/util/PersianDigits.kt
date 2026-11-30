package com.example.episodenamer.util

/** نمایش اعداد با ارقام فارسی در رابط کاربری (مستقل از زبان دستگاه). */
fun Int.toPersianDigits(): String = toString().toPersianDigits()

fun String.toPersianDigits(): String {
    val out = StringBuilder(length)
    for (ch in this) {
        out.append(if (ch in '0'..'9') '\u06F0' + (ch - '0') else ch)
    }
    return out.toString()
}
