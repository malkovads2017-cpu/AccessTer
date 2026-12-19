package ru.college.propusk.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRulesTest {

    @Test
    fun pinHash_isVerifiedAndSalted() {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash("1111", salt)
        assertTrue(PinHasher.verify("1111", salt, hash))
        assertFalse(PinHasher.verify("1112", salt, hash))
        assertNotEquals(hash, PinHasher.hash("1111", PinHasher.newSalt()))
        assertFalse(hash.contains("1111"))
    }

    @Test
    fun fifthFailure_locksForFiveMinutes() {
        val now = 1_000_000L
        var state = LoginPolicy.State(0, 0)
        repeat(4) { state = LoginPolicy.afterFailure(state.failedAttempts, now) }
        assertEquals(4, state.failedAttempts)
        assertFalse(LoginPolicy.isLocked(state.lockedUntil, now))

        state = LoginPolicy.afterFailure(state.failedAttempts, now)
        assertTrue(LoginPolicy.isLocked(state.lockedUntil, now))
        assertEquals(5, LoginPolicy.minutesLeft(state.lockedUntil, now))
        assertFalse(LoginPolicy.isLocked(state.lockedUntil, now + LoginPolicy.LOCK_MILLIS))
    }
}
