package ru.college.propusk.ui

import ru.college.propusk.domain.model.Pass
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

fun LocalDate.asText(): String = format(DATE)

fun Long.asDateTime(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(DATE_TIME)

fun Pass.periodText(): String =
    if (validFrom == validTo) validFrom.asText() else "${validFrom.asText()} - ${validTo.asText()}"

/** В списке номер документа скрыт, кроме последних четырёх знаков. */
fun maskDocument(number: String): String =
    if (number.length <= 4) number else "•".repeat(number.length - 4) + number.takeLast(4)
