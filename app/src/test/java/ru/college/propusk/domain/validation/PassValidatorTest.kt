package ru.college.propusk.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.college.propusk.domain.model.DocumentType
import java.time.LocalDate

class PassValidatorTest {

    private val today = LocalDate.of(2026, 12, 10)

    private fun form(
        lastName: String = "Иванов",
        firstName: String = "Пётр",
        middleName: String = "",
        documentType: DocumentType = DocumentType.PASSPORT_RF,
        documentNumber: String = "4510 123456",
        organization: String = "ООО \"Ромашка\"",
        purpose: String = "Поставка",
        vehicleNumber: String = "",
        validFrom: String = "10.12.2026",
        validTo: String = "10.12.2026"
    ) = PassForm(
        lastName, firstName, middleName, documentType, documentNumber,
        organization, purpose, vehicleNumber, validFrom, validTo
    )

    private fun errors(f: PassForm): Map<Field, String> =
        (PassValidator.validate(f, today) as? ValidationResult.Invalid)?.errors ?: emptyMap()

    @Test
    fun correctForm_isValid_andNormalized() {
        val result = PassValidator.validate(
            form(lastName = "  иванов-петров ", documentNumber = "4510 123456", vehicleNumber = "a123bc 77"),
            today
        )
        assertTrue(result is ValidationResult.Valid)
        val data = (result as ValidationResult.Valid).data
        assertEquals("Иванов-Петров", data.lastName)
        assertEquals("4510123456", data.documentNumber)
        assertEquals("А123ВС77", data.vehicleNumber)
        assertEquals(today, data.validFrom)
    }

    @Test
    fun emptyRequiredFields_areReported() {
        val e = errors(form(lastName = "", firstName = " ", documentNumber = "", organization = "", purpose = ""))
        assertTrue(e.containsKey(Field.LAST_NAME))
        assertTrue(e.containsKey(Field.FIRST_NAME))
        assertTrue(e.containsKey(Field.DOCUMENT_NUMBER))
        assertTrue(e.containsKey(Field.ORGANIZATION))
        assertTrue(e.containsKey(Field.PURPOSE))
        assertFalse(e.containsKey(Field.MIDDLE_NAME))
    }

    @Test
    fun nameWithDigits_isRejected() {
        assertTrue(errors(form(lastName = "Иван0в")).containsKey(Field.LAST_NAME))
        assertTrue(errors(form(lastName = "И")).containsKey(Field.LAST_NAME))
    }

    @Test
    fun passportNumber_mustHaveTenDigits() {
        assertTrue(errors(form(documentNumber = "4510 12345")).containsKey(Field.DOCUMENT_NUMBER))
        assertTrue(errors(form(documentNumber = "4510 1234567")).containsKey(Field.DOCUMENT_NUMBER))
        assertFalse(errors(form(documentNumber = "45 10 123456")).containsKey(Field.DOCUMENT_NUMBER))
    }

    @Test
    fun driverLicense_format() {
        assertFalse(errors(form(documentType = DocumentType.DRIVER_LICENSE, documentNumber = "77 АВ 123456"))
            .containsKey(Field.DOCUMENT_NUMBER))
        assertTrue(errors(form(documentType = DocumentType.DRIVER_LICENSE, documentNumber = "77АВ12345"))
            .containsKey(Field.DOCUMENT_NUMBER))
    }

    @Test
    fun vehicleNumber_onlyRussianFormat() {
        assertFalse(errors(form(vehicleNumber = "А123ВС777")).containsKey(Field.VEHICLE_NUMBER))
        assertTrue(errors(form(vehicleNumber = "Б123ВС77")).containsKey(Field.VEHICLE_NUMBER))
        assertTrue(errors(form(vehicleNumber = "А12ВС77")).containsKey(Field.VEHICLE_NUMBER))
    }

    @Test
    fun startDate_inPast_isRejected() {
        assertTrue(errors(form(validFrom = "09.12.2026")).containsKey(Field.VALID_FROM))
    }

    @Test
    fun wrongDate_isRejected() {
        assertTrue(errors(form(validFrom = "31.02.2027")).containsKey(Field.VALID_FROM))
        assertTrue(errors(form(validTo = "2026-12-10")).containsKey(Field.VALID_TO))
    }

    @Test
    fun endBeforeStart_isRejected() {
        val e = errors(form(validFrom = "12.12.2026", validTo = "11.12.2026"))
        assertEquals("Окончание раньше начала", e[Field.VALID_TO])
    }

    @Test
    fun periodBoundary_30daysAllowed_31Rejected() {
        assertNull(errors(form(validFrom = "10.12.2026", validTo = "08.01.2027"))[Field.VALID_TO])
        assertTrue(errors(form(validFrom = "10.12.2026", validTo = "09.01.2027")).containsKey(Field.VALID_TO))
    }

    @Test
    fun daysAheadBoundary_60allowed_61rejected() {
        assertNull(errors(form(validFrom = "08.02.2027", validTo = "08.02.2027"))[Field.VALID_FROM])
        assertTrue(errors(form(validFrom = "09.02.2027", validTo = "09.02.2027")).containsKey(Field.VALID_FROM))
    }
}
