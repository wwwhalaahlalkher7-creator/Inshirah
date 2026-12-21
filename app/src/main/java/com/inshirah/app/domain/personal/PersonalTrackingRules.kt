package com.inshirah.app.domain.personal

import java.time.LocalDate

object PeriodTimelineRules {
    /** Sorts and validates a new timeline without changing the source collection. */
    fun sortAndValidate(periods: List<PeriodRecord>): List<PeriodRecord> {
        require(periods.size <= PersonalRecordsCodec.MAX_PERIODS) { "Too many period records." }
        val sorted = periods.sortedBy { it.startEpochDay }
        require(sorted.map { it.startEpochDay }.distinct().size == sorted.size) {
            "Two period records cannot share the same start date."
        }
        sorted.zipWithNext().forEach { (previous, next) ->
            require(previous.endEpochDay != null) { "Close the active period before adding another." }
            require(next.startEpochDay > previous.endEpochDay) { "Period records cannot overlap." }
        }
        return sorted
    }
}

object QadaBalanceRules {
    fun applyAdjustment(records: PersonalRecords, delta: Int, date: LocalDate): PersonalRecords {
        require(delta != 0) { "Qada adjustment must not be zero." }
        val updatedBalance = (records.qadaDays.toLong() + delta.toLong())
            .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        val appliedDelta = updatedBalance.toLong() - records.qadaDays.toLong()
        val history = if (appliedDelta == 0L) records.qadaHistory else {
            (records.qadaHistory + QadaEntry(date.toEpochDay(), appliedDelta.toInt()))
                .takeLast(PersonalRecordsCodec.MAX_QADA_ENTRIES)
        }
        return records.copy(qadaDays = updatedBalance, qadaHistory = history)
    }
}
