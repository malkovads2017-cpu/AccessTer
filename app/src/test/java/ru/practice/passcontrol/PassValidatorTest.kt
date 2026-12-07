package ru.practice.passcontrol

import org.junit.Assert.*
import org.junit.Test
import ru.practice.passcontrol.domain.PassDraft
import ru.practice.passcontrol.domain.PassValidator

class PassValidatorTest {
    @Test fun validDraftHasNoErrors() {
        val now = 1_000L
        val draft = PassDraft("Иванов Иван", "Петров Пётр", "Встреча", now, now + 60_000)
        assertTrue(PassValidator.validate(draft).isEmpty())
    }

    @Test fun blankVisitorIsRejected() {
        val draft = PassDraft("", "Петров Пётр", "Встреча", 1_000, 2_000)
        assertTrue(PassValidator.validate(draft).any { it.contains("ФИО") })
    }

    @Test fun invalidPeriodIsRejected() {
        val draft = PassDraft("Иванов Иван", "Петров Пётр", "Встреча", 2_000, 1_000)
        assertTrue(PassValidator.validate(draft).any { it.contains("позже") })
    }
}
