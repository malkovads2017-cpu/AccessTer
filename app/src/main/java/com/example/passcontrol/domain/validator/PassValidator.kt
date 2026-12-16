package com.example.passcontrol.domain.validator

import com.example.passcontrol.domain.model.PassInput
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/**
 * Предметный валидатор заявок на пропуск (день 7).
 * Не зависит от Android SDK и Room, используется как в ядре, так и в UI.
 */
class PassValidator {

    companion object {
        private val NAME_REGEX = Regex("^[А-Яа-яЁёA-Za-z\s-]{5,80}$")
        private val DOC_LAST4_REGEX = Regex("^\d{4}$")
        private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter
            .ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT)
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter
            .ofPattern("HH:mm")
            .withResolverStyle(ResolverStyle.STRICT)

        val FIELD_TITLES = mapOf(
            "visitorName" to "ФИО посетителя",
            "docLast4" to "Номер документа (4 цифры)",
            "purpose" to "Цель визита",
            "hostEmployee" to "Принимающий сотрудник",
            "visitDate" to "Дата визита",
            "timeFrom" to "Время начала",
            "timeTo" to "Время окончания"
        )
    }

    fun validate(input: PassInput, today: LocalDate = LocalDate.now()): Map<String, String> {
        val errors = mutableMapOf<String, String>()

        if (input.visitorName.isBlank()) {
            errors["visitorName"] = "Поле «${FIELD_TITLES["visitorName"]}» обязательно для заполнения"
        } else if (!NAME_REGEX.matches(input.visitorName.trim())) {
            errors["visitorName"] = "ФИО посетителя должно содержать минимум 5 символов (только буквы, пробел и дефис)"
        }

        if (input.docLast4.isBlank()) {
            errors["docLast4"] = "Поле «${FIELD_TITLES["docLast4"]}» обязательно для заполнения"
        } else if (!DOC_LAST4_REGEX.matches(input.docLast4.trim())) {
            errors["docLast4"] = "Номер документа должен содержать ровно 4 цифры"
        }

        if (input.purpose.isBlank()) {
            errors["purpose"] = "Поле «${FIELD_TITLES["purpose"]}» обязательно для заполнения"
        }

        if (input.hostEmployee.isBlank()) {
            errors["hostEmployee"] = "Поле «${FIELD_TITLES["hostEmployee"]}» обязательно для заполнения"
        }

        var parsedDate: LocalDate? = null
        if (input.visitDate.isBlank()) {
            errors["visitDate"] = "Поле «${FIELD_TITLES["visitDate"]}» обязательно для заполнения"
        } else {
            try {
                parsedDate = LocalDate.parse(input.visitDate.trim(), DATE_FORMATTER)
                if (parsedDate.isBefore(today)) {
                    errors["visitDate"] = "Дата визита не может быть в прошлом"
                }
            } catch (e: DateTimeParseException) {
                errors["visitDate"] = "Дата визита: несуществующая дата"
            }
        }

        var parsedFrom: LocalTime? = null
        var parsedTo: LocalTime? = null

        if (input.timeFrom.isBlank()) {
            errors["timeFrom"] = "Поле «${FIELD_TITLES["timeFrom"]}» обязательно для заполнения"
        } else {
            try {
                parsedFrom = LocalTime.parse(input.timeFrom.trim(), TIME_FORMATTER)
            } catch (e: DateTimeParseException) {
                errors["timeFrom"] = "Время начала: укажите корректное время ЧЧ:ММ"
            }
        }

        if (input.timeTo.isBlank()) {
            errors["timeTo"] = "Поле «${FIELD_TITLES["timeTo"]}» обязательно для заполнения"
        } else {
            try {
                parsedTo = LocalTime.parse(input.timeTo.trim(), TIME_FORMATTER)
            } catch (e: DateTimeParseException) {
                errors["timeTo"] = "Время окончания: укажите корректное время ЧЧ:ММ"
            }
        }

        if (parsedFrom != null && parsedTo != null && !parsedTo.isAfter(parsedFrom)) {
            errors["timeTo"] = "Время окончания должно быть позже времени начала"
        }

        return errors
    }

    fun toIsoDate(ddMmYyyy: String): String {
        val date = LocalDate.parse(ddMmYyyy.trim(), DATE_FORMATTER)
        return date.toString() // YYYY-MM-DD
    }
}
