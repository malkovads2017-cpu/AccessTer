package ru.college.propusk.domain.access

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.college.propusk.TestData
import ru.college.propusk.TestData.employee
import ru.college.propusk.TestData.guard
import ru.college.propusk.TestData.otherEmployee
import ru.college.propusk.TestData.today
import ru.college.propusk.domain.model.AccessDeniedException
import ru.college.propusk.domain.model.PassStatus

class AccessPolicyTest {

    @Test
    fun employee_createsAndEditsOwnActivePass() {
        val pass = TestData.pass()
        assertTrue(AccessPolicy.canCreate(employee))
        assertTrue(AccessPolicy.canEdit(employee, pass, today))
        assertTrue(AccessPolicy.canCancel(employee, pass, today))
        assertFalse(AccessPolicy.canDelete(employee, pass, today))
    }

    @Test
    fun employee_cannotTouchForeignPass() {
        val pass = TestData.pass()
        assertFalse(AccessPolicy.canView(otherEmployee, pass))
        assertFalse(AccessPolicy.canEdit(otherEmployee, pass, today))
        assertFalse(AccessPolicy.canCheck(employee))
        assertFalse(AccessPolicy.canViewJournal(employee))
    }

    @Test
    fun guard_checksButDoesNotEdit() {
        val pass = TestData.pass()
        assertTrue(AccessPolicy.canCheck(guard))
        assertTrue(AccessPolicy.canViewAll(guard))
        assertTrue(AccessPolicy.canView(guard, pass))
        assertFalse(AccessPolicy.canCreate(guard))
        assertFalse(AccessPolicy.canEdit(guard, pass, today))
    }

    @Test
    fun usedOrExpiredPass_cannotBeEdited_butCanBeDeleted() {
        val inside = TestData.pass(status = PassStatus.INSIDE)
        val expired = TestData.pass(from = today.minusDays(3), to = today.minusDays(1))
        assertFalse(AccessPolicy.canEdit(employee, inside, today))
        assertFalse(AccessPolicy.canDelete(employee, inside, today))
        assertFalse(AccessPolicy.canEdit(employee, expired, today))
        assertTrue(AccessPolicy.canDelete(employee, expired, today))
    }

    @Test(expected = AccessDeniedException::class)
    fun require_throwsWhenNotAllowed() {
        AccessPolicy.require(AccessPolicy.canCreate(guard), "оформление заявок")
    }
}
