package ru.college.propusk.domain

import java.util.Locale

/** Номер пропуска вида П-2026-00012: год оформления и код записи в базе. */
object PassNumber {

    private val FULL_RE = Regex("^[ПпPp]-?(\\d{4})-?(\\d{1,9})$")
    private val SHORT_RE = Regex("^\\d{1,9}$")

    data class Parsed(val id: Long, val full: String?)

    fun format(id: Long, year: Int): String =
        String.format(Locale.ROOT, "П-%04d-%05d", year, id)

    /** Разбирает номер, введённый охранником вручную. */
    fun parse(input: String): Parsed? {
        val text = input.trim().replace(" ", "")
        SHORT_RE.matchEntire(text)?.let {
            val id = text.toLong()
            return if (id > 0) Parsed(id, null) else null
        }
        val match = FULL_RE.matchEntire(text) ?: return null
        val year = match.groupValues[1].toInt()
        val id = match.groupValues[2].toLong()
        if (id <= 0) return null
        return Parsed(id, format(id, year))
    }
}
