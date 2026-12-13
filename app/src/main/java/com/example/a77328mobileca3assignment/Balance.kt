package com.example.a77328mobileca3assignment

private val decimalBalance = Regex("""[+-]?(?:[0-9]+(?:[.,][0-9]*)?|[.,][0-9]+)""")

internal fun parseBalance(input: String): Double? {
    val value = input.trim()
    if (!decimalBalance.matches(value)) return null
    return value.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
}
