package ru.college.propusk.domain.check

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.college.propusk.TestData
import ru.college.propusk.TestData.today
import ru.college.propusk.domain.model.GateAction
import ru.college.propusk.domain.model.Pass
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.qr.QrCodec

class PassVerifierTest {

    private class FakeLookup(vararg passes: Pass) : PassLookup {
        private val byId = passes.associateBy { it.id }
        override suspend fun findById(id: Long): Pass? = byId[id]
    }

    private val codec = QrCodec("unit-test-key")

    private fun verifier(vararg passes: Pass) = PassVerifier(FakeLookup(*passes), codec, TestData.clock)

    private fun reason(result: CheckResult) = (result as CheckResult.Denied).reason

    @Test
    fun activePass_today_allowsEntry() = runTest {
        val pass = TestData.pass()
        val result = verifier(pass).checkQr(codec.encode(pass.id, pass.token))
        assertEquals(CheckResult.Allowed(pass, GateAction.ENTRY), result)
    }

    @Test
    fun visitorInside_allowsExit_evenAfterExpiry() = runTest {
        val pass = TestData.pass(status = PassStatus.INSIDE, from = today.minusDays(3), to = today.minusDays(1))
        val result = verifier(pass).checkQr(codec.encode(pass.id, pass.token))
        assertEquals(GateAction.EXIT, (result as CheckResult.Allowed).action)
    }

    @Test
    fun cancelledAndCompleted_areDenied() = runTest {
        val cancelled = TestData.pass(id = 1, status = PassStatus.CANCELLED)
        val completed = TestData.pass(id = 2, status = PassStatus.COMPLETED)
        val v = verifier(cancelled, completed)
        assertEquals(DenyReason.CANCELLED, reason(v.checkManual("1")))
        assertEquals(DenyReason.COMPLETED, reason(v.checkManual("2")))
    }

    @Test
    fun datesOutsidePeriod_areDenied() = runTest {
        val future = TestData.pass(id = 1, from = today.plusDays(1), to = today.plusDays(2))
        val past = TestData.pass(id = 2, from = today.minusDays(2), to = today.minusDays(1))
        val v = verifier(future, past)
        assertEquals(DenyReason.NOT_STARTED, reason(v.checkManual("П-2026-00001")))
        assertEquals(DenyReason.EXPIRED, reason(v.checkManual("П-2026-00002")))
    }

    @Test
    fun lastDayOfPeriod_isStillValid() = runTest {
        val pass = TestData.pass(from = today.minusDays(5), to = today)
        assertTrue(verifier(pass).checkManual("1") is CheckResult.Allowed)
    }

    @Test
    fun tokenMismatch_isTreatedAsForgery() = runTest {
        val pass = TestData.pass()
        val qr = codec.encode(pass.id, "ffffffffffffffffffffffffffffffff")
        assertEquals(DenyReason.FORGED, reason(verifier(pass).checkQr(qr)))
    }

    @Test
    fun unknownOrBrokenCodes_areDenied() = runTest {
        val v = verifier(TestData.pass())
        assertEquals(DenyReason.NOT_FOUND, reason(v.checkManual("99")))
        assertEquals(DenyReason.NOT_FOUND, reason(v.checkManual("П-2025-00001")))
        assertEquals(DenyReason.EMPTY_INPUT, reason(v.checkManual("   ")))
        assertEquals(DenyReason.MALFORMED, reason(v.checkQr("hello")))
        assertEquals(DenyReason.FORGED, reason(v.checkQr(QrCodec("other").encode(1, TestData.pass().token))))
    }

    @Test
    fun statusAfterExit_dependsOnRemainingDays() {
        val multiDay = TestData.pass(status = PassStatus.INSIDE, to = today.plusDays(2))
        val oneDay = TestData.pass(status = PassStatus.INSIDE, to = today)
        assertEquals(PassStatus.ACTIVE, PassVerifier.statusAfter(GateAction.EXIT, multiDay, today))
        assertEquals(PassStatus.COMPLETED, PassVerifier.statusAfter(GateAction.EXIT, oneDay, today))
        assertEquals(PassStatus.INSIDE, PassVerifier.statusAfter(GateAction.ENTRY, oneDay, today))
    }
}
