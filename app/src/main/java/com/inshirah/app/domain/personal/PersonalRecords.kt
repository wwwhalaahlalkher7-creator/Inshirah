package com.inshirah.app.domain.personal

import java.time.LocalDate
import kotlin.math.sqrt

/** Dates are stored as LocalDate epoch days. A null end date means the record is still open. */
data class PeriodRecord(val startEpochDay: Long, val endEpochDay: Long?) {
    init {
        LocalDate.ofEpochDay(startEpochDay)
        endEpochDay?.let(LocalDate::ofEpochDay)
        require(endEpochDay == null || endEpochDay >= startEpochDay) {
            "A period end date cannot precede its start date."
        }
    }
}

/** A signed change to the outstanding qada balance. Positive adds days; negative records completion. */
data class QadaEntry(val dateEpochDay: Long, val delta: Int) {
    init {
        LocalDate.ofEpochDay(dateEpochDay)
        require(delta != 0) { "A qada history entry must change the balance." }
    }
}

data class CycleEstimate(
    val averageDays: Int,
    val spreadDays: Int,
    val sampleCount: Int,
    val expectedStartEpochDay: Long
) {
    val windowStartEpochDay: Long get() = expectedStartEpochDay - spreadDays
    val windowEndEpochDay: Long get() = expectedStartEpochDay + spreadDays
}

data class PersonalRecords(
    val qadaDays: Int = 0,
    val periods: List<PeriodRecord> = emptyList(),
    val qadaHistory: List<QadaEntry> = emptyList()
) {
    init {
        require(qadaDays >= 0) { "Qada day count cannot be negative." }
        require(periods.size <= PersonalRecordsCodec.MAX_PERIODS) { "Too many period records." }
        require(qadaHistory.size <= PersonalRecordsCodec.MAX_QADA_ENTRIES) { "Too many qada history entries." }
    }

    val isPeriodActive: Boolean
        get() = periods.any { it.endEpochDay == null }

    /**
     * Returns a lightweight estimate only after at least two observed cycle intervals.
     * No default 28-day estimate is invented when there is insufficient history.
     */
    fun cycleEstimate(): CycleEstimate? {
        val starts = periods.map { it.startEpochDay }.distinct().sorted()
        // An unusually long/short gap breaks the recent sequence; do not build a forecast
        // from stale intervals that happened before a more recent irregular cycle.
        val recentIntervals = mutableListOf<Long>()
        starts.zipWithNext { first, second -> second - first }.forEach { interval ->
            if (interval in MIN_CYCLE_INTERVAL_DAYS..MAX_CYCLE_INTERVAL_DAYS) {
                recentIntervals += interval
            } else {
                recentIntervals.clear()
            }
        }
        val intervals = recentIntervals.takeLast(MAX_ESTIMATE_INTERVALS)
        if (intervals.size < MIN_ESTIMATE_INTERVALS) return null

        val average = intervals.average()
        val deviation = sqrt(intervals.map { value ->
            val difference = value.toDouble() - average
            difference * difference
        }.average())
        val spread = deviation.toInt().coerceAtLeast(2).coerceAtMost(10)
        val lastStart = starts.lastOrNull() ?: return null
        val averageDays = average.toInt().coerceAtLeast(1)
        return CycleEstimate(
            averageDays = averageDays,
            spreadDays = spread,
            sampleCount = intervals.size,
            expectedStartEpochDay = lastStart + averageDays
        )
    }

    fun lastCompletedPeriodLength(): Int? = periods.lastOrNull { it.endEpochDay != null }
        ?.let { (it.endEpochDay!! - it.startEpochDay + 1).coerceIn(1, Int.MAX_VALUE.toLong()).toInt() }

    companion object {
        const val MIN_CYCLE_INTERVAL_DAYS = 7L
        const val MAX_CYCLE_INTERVAL_DAYS = 90L
        const val MIN_ESTIMATE_INTERVALS = 2
        const val MAX_ESTIMATE_INTERVALS = 6
        val EMPTY = PersonalRecords()
    }
}

/** Stable bounded binary format. Version 2 adds a qada audit trail and still reads version 1. */
object PersonalRecordsCodec {
    const val MAX_PERIODS = 1_000
    const val MAX_QADA_ENTRIES = 2_000
    private const val MAGIC = 0x494E5348 // INSH
    private const val FORMAT_VERSION = 2
    private const val LEGACY_FORMAT_VERSION = 1
    private const val HEADER_BYTES = 16
    private const val PERIOD_BYTES_MAX = 17
    private const val QADA_ENTRY_BYTES = 12
    private const val MAX_PAYLOAD_BYTES = HEADER_BYTES + MAX_PERIODS * PERIOD_BYTES_MAX + 4 + MAX_QADA_ENTRIES * QADA_ENTRY_BYTES

    fun encode(records: PersonalRecords): ByteArray {
        require(records.qadaDays >= 0)
        require(records.periods.size <= MAX_PERIODS)
        require(records.qadaHistory.size <= MAX_QADA_ENTRIES)
        val bytes = java.io.ByteArrayOutputStream()
        java.io.DataOutputStream(bytes).use { output ->
            output.writeInt(MAGIC)
            output.writeInt(FORMAT_VERSION)
            output.writeInt(records.qadaDays)
            output.writeInt(records.periods.size)
            records.periods.forEach { period ->
                output.writeLong(period.startEpochDay)
                output.writeBoolean(period.endEpochDay != null)
                period.endEpochDay?.let(output::writeLong)
            }
            output.writeInt(records.qadaHistory.size)
            records.qadaHistory.forEach { entry ->
                output.writeLong(entry.dateEpochDay)
                output.writeInt(entry.delta)
            }
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): PersonalRecords {
        require(bytes.size in HEADER_BYTES..MAX_PAYLOAD_BYTES) { "Invalid personal record payload size." }
        java.io.DataInputStream(java.io.ByteArrayInputStream(bytes)).use { input ->
            require(input.readInt() == MAGIC) { "Invalid personal record payload header." }
            val format = input.readInt()
            require(format == LEGACY_FORMAT_VERSION || format == FORMAT_VERSION) {
                "Unsupported personal record payload version."
            }
            val qadaDays = input.readInt()
            require(qadaDays >= 0) { "Invalid qada day count." }
            val count = input.readInt()
            require(count in 0..MAX_PERIODS) { "Invalid period record count." }
            val periods = ArrayList<PeriodRecord>(count)
            repeat(count) {
                val start = input.readLong()
                val end = if (input.readBoolean()) input.readLong() else null
                periods += PeriodRecord(start, end)
            }
            val qadaHistory = if (format >= FORMAT_VERSION) {
                val historyCount = input.readInt()
                require(historyCount in 0..MAX_QADA_ENTRIES) { "Invalid qada history count." }
                ArrayList<QadaEntry>(historyCount).apply {
                    repeat(historyCount) { add(QadaEntry(input.readLong(), input.readInt())) }
                }
            } else {
                emptyList()
            }
            require(input.available() == 0) { "Unexpected trailing personal record data." }
            return PersonalRecords(qadaDays, periods, qadaHistory)
        }
    }
}
