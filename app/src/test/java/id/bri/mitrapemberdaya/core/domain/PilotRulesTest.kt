package id.bri.mitrapemberdaya.core.domain

import org.junit.Assert.*
import org.junit.Test

class PilotRulesTest {
    @Test fun `recommendation and approval do not earn a graduation fee`() {
        for (stage in listOf("NONE", "RECOMMENDED", "REVIEWED", "APPROVED"))
            assertFalse(PilotRules.graduationEligible(stage, 150L, 100L, 200L))
        assertTrue(PilotRules.graduationEligible("GRADUATED", 150L, 100L, 200L))
    }
    @Test fun `graduation belongs to one quarter only`() {
        assertTrue(PilotRules.graduationEligible("GRADUATED", 100L, 100L, 200L))
        assertFalse(PilotRules.graduationEligible("GRADUATED", 200L, 100L, 200L))
        assertFalse(PilotRules.graduationEligible("GRADUATED", null, 100L, 200L))
        assertFalse(PilotRules.graduationEligible("GRADUATED", 99L, 100L, 200L))
    }
    @Test(expected = IllegalArgumentException::class)
    fun `completion needs an actual result`() { PilotRules.validateFollowUp("Kunjungan", " ", true) }
    @Test fun `plan can be saved before its outcome is known`() { PilotRules.validateFollowUp("Kunjungan", "", false) }
    @Test fun `overdue plan takes priority over a general signal`() {
        assertEquals("Tindak lanjut melewati tenggat", PilotRules.taskReason(true, 35, 100, 101))
    }
    @Test fun `never visited borrower remains visible as an early signal`() {
        val signal = DomainRules.evaluateSignals(emptyList(), emptyList(), null)
        assertTrue(signal.neverVisited)
        assertTrue(signal.any)
    }
    @Test fun `first visit has an explicit reason`() {
        assertEquals("Belum pernah dikunjungi", PilotRules.taskReason(false, null, null, 100))
    }
}
