package com.example.passcontrol

import com.example.passcontrol.domain.model.PassInput
import com.example.passcontrol.domain.validator.PassValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Модульные тесты предметного валидатора заявок (день 7).
 */
class PassValidatorTest {

    private val validator = PassValidator()
    private val today = LocalDate.of(2026, 12, 8)

    private fun validInput() = PassInput(
        visitorName = "Петров Алексей Сергеевич",
        docLast4 = "4821",
        purpose = "Деловая встреча",
        hostEmployee = "Смирнов И.В. (Отдел ИТ)",
        visitDate = "15.12.2026",
        timeFrom = "10:00",
        timeTo = "12:00"
    )

    @Test
    fun validInput_returnsNoErrors() {
        assertTrue(validator.validate(validInput(), today).isEmpty())
    }

    @Test
    fun emptyRequiredFields_areBlocked() {
        val errors = validator.validate(
            PassInput("", "", "", "", "", "", ""),
            today
        )
        assertEquals(7, errors.size)
    }

    @Test
    fun invalidDocLast4_isRejected() {
        assertTrue(validator.validate(validInput().copy(docLast4 = "123"), today).containsKey("docLast4"))
        assertTrue(validator.validate(validInput().copy(docLast4 = "12A4"), today).containsKey("docLast4"))
    }

    @Test
    fun nonexistentOrPastDate_isRejected() {
        val nonExistent = validator.validate(validInput().copy(visitDate = "31.02.2026"), today)
        assertEquals("Дата визита: несуществующая дата", nonExistent["visitDate"])

        val pastDate = validator.validate(validInput().copy(visitDate = "01.12.2026"), today)
        assertEquals("Дата визита не может быть в прошлом", pastDate["visitDate"])
    }

    @Test
    fun invalidTimeInterval_isRejected() {
        val equalTime = validator.validate(validInput().copy(timeFrom = "14:00", timeTo = "14:00"), today)
        assertEquals("Время окончания должно быть позже времени начала", equalTime["timeTo"])

        val reverseTime = validator.validate(validInput().copy(timeFrom = "14:00", timeTo = "11:00"), today)
        assertEquals("Время окончания должно быть позже времени начала", reverseTime["timeTo"])
    }
}
