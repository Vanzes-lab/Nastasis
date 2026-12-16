package com.nastasis.ui.util

object PhoneUtils {
    fun formatPhone(rawInput: String): String {
        val digits = rawInput.filter { it.isDigit() }.let {
            if (it.startsWith("7") || it.startsWith("8")) it.drop(1) else it
        }.take(10)

        if (digits.isEmpty()) return ""

        val sb = StringBuilder("+7 (")
        for (i in digits.indices) {
            when (i) {
                3 -> sb.append(") ").append(digits[i])
                6 -> sb.append("-").append(digits[i])
                8 -> sb.append("-").append(digits[i])
                else -> sb.append(digits[i])
            }
        }
        return sb.toString()
    }

    fun getClean10Digits(rawInput: String): String {
        return rawInput.filter { it.isDigit() }.let {
            if (it.startsWith("7") || it.startsWith("8")) it.drop(1) else it
        }.take(10)
    }

    fun toCanonicalDbPhone(rawInput: String): String {
        val clean10 = getClean10Digits(rawInput)
        return if (clean10.length == 10) "7$clean10" else ""
    }
}
