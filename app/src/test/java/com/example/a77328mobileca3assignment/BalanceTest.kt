package com.example.a77328mobileca3assignment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BalanceTest {
    @Test
    fun acceptsPositiveDecimals() {
        assertEquals(25.50, requireNotNull(parseBalance("25.50")), 0.0)
        assertEquals(25.50, requireNotNull(parseBalance(" 25,50 ")), 0.0)
    }

    @Test
    fun rejectsZero() = assertNull(parseBalance("0"))

    @Test
    fun rejectsNegativeNumbers() = assertNull(parseBalance("-10.50"))

    @Test
    fun rejectsText() = assertNull(parseBalance("abc"))

    @Test
    fun rejectsBlankInput() {
        assertNull(parseBalance(""))
        assertNull(parseBalance(" "))
    }

    @Test
    fun rejectsNonFiniteNumbers() {
        assertNull(parseBalance("NaN"))
        assertNull(parseBalance("Infinity"))
        assertNull(parseBalance("9".repeat(400)))
    }
}
