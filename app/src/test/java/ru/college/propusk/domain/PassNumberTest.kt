package ru.college.propusk.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PassNumberTest {

    @Test
    fun format_padsIdAndYear() {
        assertEquals("П-2026-00012", PassNumber.format(12, 2026))
    }

    @Test
    fun parse_acceptsFullShortAndLatinForms() {
        assertEquals(PassNumber.Parsed(12, null), PassNumber.parse(" 12 "))
        assertEquals(PassNumber.Parsed(12, "П-2026-00012"), PassNumber.parse("П-2026-00012"))
        assertEquals(PassNumber.Parsed(12, "П-2026-00012"), PassNumber.parse("p-2026-12"))
    }

    @Test
    fun parse_rejectsGarbage() {
        assertNull(PassNumber.parse("0"))
        assertNull(PassNumber.parse("abc"))
        assertNull(PassNumber.parse("П-26-1"))
    }
}
