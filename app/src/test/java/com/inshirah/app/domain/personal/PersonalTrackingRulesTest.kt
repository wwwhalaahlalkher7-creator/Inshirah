package com.inshirah.app.domain.personal

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PersonalTrackingRulesTest {
    @Test
    fun timelineSortsValidHistoricalEntries() {
        val sorted = PeriodTimelineRules.sortAndValidate(
            listOf(PeriodRecord(20_028, 20_032), PeriodRecord(20_000, 20_004))
        )
        assertEquals(listOf(PeriodRecord(20_000, 20_004), PeriodRecord(20_028, 20_032)), sorted)
    }

    @Test
    fun timelineRejectsOverlapsAndMultipleOpenPeriods() {
        assertThrows(IllegalArgumentException::class.java) {
            PeriodTimelineRules.sortAndValidate(listOf(PeriodRecord(20_000, 20_030), PeriodRecord(20_028, 20_032)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            PeriodTimelineRules.sortAndValidate(listOf(PeriodRecord(20_000, null), PeriodRecord(20_028, null)))
        }
    }

    @Test
    fun qadaAdjustmentsAreBoundedAndLoggedWithActualAppliedDelta() {
        val base = PersonalRecords(qadaDays = 1)
        val completed = QadaBalanceRules.applyAdjustment(base, -3, LocalDate.of(2026, 12, 21))
        assertEquals(0, completed.qadaDays)
        assertEquals(listOf(QadaEntry(LocalDate.of(2026, 12, 21).toEpochDay(), -1)), completed.qadaHistory)

        val increased = QadaBalanceRules.applyAdjustment(completed, 2, LocalDate.of(2026, 12, 22))
        assertEquals(2, increased.qadaDays)
        assertEquals(2, increased.qadaHistory.last().delta)
    }

    @Test
    fun saturatedQadaAdjustmentDoesNotCreateAFalseHistoryEvent() {
        val base = PersonalRecords(qadaDays = Int.MAX_VALUE)
        val same = QadaBalanceRules.applyAdjustment(base, 1, LocalDate.of(2026, 12, 21))
        assertEquals(Int.MAX_VALUE, same.qadaDays)
        assertEquals(base.qadaHistory, same.qadaHistory)
    }
}
