package ru.practice.passcontrol.domain

data class PassDraft(
    val visitorName: String,
    val invitedBy: String,
    val purpose: String,
    val validFrom: Long,
    val validUntil: Long
)

object PassValidator {
    fun validate(draft: PassDraft): List<String> = buildList {
        if (draft.visitorName.isBlank()) add("Укажите ФИО посетителя")
        if (draft.invitedBy.isBlank()) add("Укажите приглашающего сотрудника")
        if (draft.purpose.isBlank()) add("Укажите цель визита")
        if (draft.validUntil <= draft.validFrom) add("Окончание действия должно быть позже начала")
    }
}
