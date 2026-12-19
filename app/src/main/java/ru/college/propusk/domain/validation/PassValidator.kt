package ru.college.propusk.domain.validation

import ru.college.propusk.domain.model.DocumentType
import ru.college.propusk.domain.model.PassData
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

enum class Field {
    LAST_NAME, FIRST_NAME, MIDDLE_NAME, DOCUMENT_NUMBER, ORGANIZATION,
    PURPOSE, VEHICLE_NUMBER, VALID_FROM, VALID_TO
}

/** Данные формы в том виде, в каком их ввёл пользователь. */
data class PassForm(
    val lastName: String = "",
    val firstName: String = "",
    val middleName: String = "",
    val documentType: DocumentType = DocumentType.PASSPORT_RF,
    val documentNumber: String = "",
    val organization: String = "",
    val purpose: String = "",
    val vehicleNumber: String = "",
    val validFrom: String = "",
    val validTo: String = ""
)

sealed interface ValidationResult {
    data class Valid(val data: PassData) : ValidationResult
    data class Invalid(val errors: Map<Field, String>) : ValidationResult
}

object PassValidator {

    const val MAX_PERIOD_DAYS = 30L
    const val MAX_DAYS_AHEAD = 60L

    val DATE_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT)

    private val NAME_RE = Regex("^[A-Za-zА-Яа-яЁё][A-Za-zА-Яа-яЁё' -]{1,49}$")
    private val PASSPORT_RF_RE = Regex("^\\d{10}$")
    private val DRIVER_LICENSE_RE = Regex("^\\d{2}[0-9А-Я]{2}\\d{6}$")
    private val FOREIGN_RE = Regex("^[0-9A-ZА-Я]{5,20}$")
    // На номерах РФ допускаются только 12 букв, похожих на латинские.
    private val PLATE_RE = Regex("^[АВЕКМНОРСТУХ]\\d{3}[АВЕКМНОРСТУХ]{2}\\d{2,3}$")
    private val LATIN_TO_CYR = mapOf(
        'A' to 'А', 'B' to 'В', 'E' to 'Е', 'K' to 'К', 'M' to 'М', 'H' to 'Н',
        'O' to 'О', 'P' to 'Р', 'C' to 'С', 'T' to 'Т', 'Y' to 'У', 'X' to 'Х'
    )

    fun validate(form: PassForm, today: LocalDate): ValidationResult {
        val errors = linkedMapOf<Field, String>()

        val lastName = form.lastName.trim()
        val firstName = form.firstName.trim()
        val middleName = form.middleName.trim()
        checkName(lastName, required = true)?.let { errors[Field.LAST_NAME] = it }
        checkName(firstName, required = true)?.let { errors[Field.FIRST_NAME] = it }
        checkName(middleName, required = false)?.let { errors[Field.MIDDLE_NAME] = it }

        val document = normalizeDocument(form.documentNumber)
        checkDocument(form.documentType, document)?.let { errors[Field.DOCUMENT_NUMBER] = it }

        val organization = form.organization.trim()
        when {
            organization.isEmpty() -> errors[Field.ORGANIZATION] = "Укажите организацию посетителя"
            organization.length !in 2..100 -> errors[Field.ORGANIZATION] = "От 2 до 100 символов"
        }

        val purpose = form.purpose.trim()
        when {
            purpose.isEmpty() -> errors[Field.PURPOSE] = "Укажите цель визита"
            purpose.length !in 3..200 -> errors[Field.PURPOSE] = "От 3 до 200 символов"
        }

        val plate = normalizePlate(form.vehicleNumber)
        if (plate.isNotEmpty() && !PLATE_RE.matches(plate)) {
            errors[Field.VEHICLE_NUMBER] = "Формат номера: А123ВС77 или А123ВС777"
        }

        val from = parseDate(form.validFrom)
        val to = parseDate(form.validTo)
        when {
            form.validFrom.isBlank() -> errors[Field.VALID_FROM] = "Укажите дату начала"
            from == null -> errors[Field.VALID_FROM] = "Дата в формате ДД.ММ.ГГГГ"
            from.isBefore(today) -> errors[Field.VALID_FROM] = "Дата начала не может быть в прошлом"
            ChronoUnit.DAYS.between(today, from) > MAX_DAYS_AHEAD ->
                errors[Field.VALID_FROM] = "Заявку можно подать не более чем за $MAX_DAYS_AHEAD дней"
        }
        when {
            form.validTo.isBlank() -> errors[Field.VALID_TO] = "Укажите дату окончания"
            to == null -> errors[Field.VALID_TO] = "Дата в формате ДД.ММ.ГГГГ"
            from != null && to.isBefore(from) -> errors[Field.VALID_TO] = "Окончание раньше начала"
            from != null && ChronoUnit.DAYS.between(from, to) + 1 > MAX_PERIOD_DAYS ->
                errors[Field.VALID_TO] = "Срок пропуска не более $MAX_PERIOD_DAYS дней"
        }

        if (errors.isNotEmpty() || from == null || to == null) return ValidationResult.Invalid(errors)
        return ValidationResult.Valid(
            PassData(
                lastName = capitalize(lastName),
                firstName = capitalize(firstName),
                middleName = capitalize(middleName),
                documentType = form.documentType,
                documentNumber = document,
                organization = organization,
                purpose = purpose,
                vehicleNumber = plate,
                validFrom = from,
                validTo = to
            )
        )
    }

    fun parseDate(text: String): LocalDate? = try {
        LocalDate.parse(text.trim(), DATE_FORMAT)
    } catch (e: DateTimeParseException) {
        null
    }

    fun formatDate(date: LocalDate): String = date.format(DATE_FORMAT)

    fun normalizeDocument(text: String): String =
        text.uppercase().filter { !it.isWhitespace() && it != '-' }

    fun normalizePlate(text: String): String =
        text.uppercase()
            .filter { !it.isWhitespace() }
            .map { LATIN_TO_CYR[it] ?: it }
            .joinToString("")

    private fun checkName(value: String, required: Boolean): String? = when {
        value.isEmpty() && required -> "Обязательное поле"
        value.isEmpty() -> null
        !NAME_RE.matches(value) -> "Только буквы, дефис и пробел, от 2 до 50 символов"
        else -> null
    }

    private fun checkDocument(type: DocumentType, number: String): String? {
        if (number.isEmpty()) return "Укажите номер документа"
        return when (type) {
            DocumentType.PASSPORT_RF ->
                if (PASSPORT_RF_RE.matches(number)) null else "Серия и номер паспорта: 10 цифр"
            DocumentType.DRIVER_LICENSE ->
                if (DRIVER_LICENSE_RE.matches(number)) null else "Номер удостоверения: 10 знаков, например 77АВ123456"
            DocumentType.FOREIGN_PASSPORT ->
                if (FOREIGN_RE.matches(number)) null else "От 5 до 20 букв и цифр"
        }
    }

    private fun capitalize(value: String): String =
        value.split(" ").joinToString(" ") { part ->
            part.split("-").joinToString("-") { p ->
                p.lowercase().replaceFirstChar { it.uppercaseChar() }
            }
        }
}
