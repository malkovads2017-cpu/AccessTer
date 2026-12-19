package ru.college.propusk.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.college.propusk.MainActivity
import ru.college.propusk.PropuskApp

/**
 * Сквозные сценарии на эмуляторе. Тесты работают с базой приложения,
 * поэтому создают свои записи и не зависят от порядка запуска.
 */
@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetSession() {
        rule.runOnIdle { (rule.activity.application as PropuskApp).container.session.end() }
        waitForTag("login")
    }

    private fun login(name: String, pin: String) {
        rule.onNodeWithTag("login").performTextInput(name)
        rule.onNodeWithTag("pin").performTextInput(pin)
        rule.onNodeWithTag("loginButton").performClick()
    }

    private fun waitForTag(tag: String) {
        rule.waitUntil(15_000) { rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun wrongPin_showsError_thenCorrectPinLogsIn() {
        login("sotrudnik", "0000")
        waitForTag("loginError")
        rule.onNodeWithTag("loginError").assertIsDisplayed()
        rule.onNodeWithTag("pin").performTextInput("1111")
        rule.onNodeWithTag("loginButton").performClick()
        waitForTag("createPass")
    }

    @Test
    fun employee_createsPass_andSeesQr() {
        login("sotrudnik", "1111")
        waitForTag("createPass")
        rule.onNodeWithText("Мои заявки").assertIsDisplayed()
        rule.onNodeWithTag("createPass").performClick()
        waitForTag("savePass")

        // Пустая форма не сохраняется.
        rule.onNodeWithTag("savePass").performScrollTo().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Обязательное поле").fetchSemanticsNodes().isNotEmpty() }

        rule.onNodeWithTag("lastName").performScrollTo().performTextInput("Тестовый")
        rule.onNodeWithTag("firstName").performScrollTo().performTextInput("Автотест")
        rule.onNodeWithTag("organization").performScrollTo().performTextInput("ООО Проверка")
        rule.onNodeWithTag("documentNumber").performScrollTo().performTextInput("4510123456")
        rule.onNodeWithTag("purpose").performScrollTo().performTextInput("Приёмочное тестирование")
        rule.onNodeWithTag("savePass").performScrollTo().performClick()

        waitForTag("qr")
        rule.onNodeWithTag("status").assertIsDisplayed()
        rule.onNodeWithText("Действует").assertIsDisplayed()
    }

    @Test
    fun guard_getsDenialForUnknownPass() {
        login("ohrana", "2222")
        waitForTag("checkPass")
        rule.onNodeWithText("Все пропуска").assertIsDisplayed()
        rule.onNodeWithTag("checkPass").performClick()
        waitForTag("manualInput")
        rule.onNodeWithTag("manualInput").performTextInput("999999")
        rule.onNodeWithTag("manualCheck").performClick()
        waitForTag("checkResult")
        rule.onNodeWithText("Отказ: Пропуск не найден в базе").assertIsDisplayed()
    }

    @Test
    fun employee_hasNoCheckButton() {
        login("sotrudnik", "1111")
        waitForTag("createPass")
        rule.onNodeWithContentDescription("Журнал проходов").assertDoesNotExist()
        rule.onNodeWithTag("checkPass").assertDoesNotExist()
    }
}
