package com.inshirah.app.domain.personal

import java.time.LocalDate

/** Dates are stored as LocalDate epoch days. A null end date means the record is active. */
data class PeriodRecord(val startEpochDay: Long, val endEpochDay: Long?) {
    init {
        // Validate the persisted epoch values before any UI formats them as dates.
        LocalDate.ofEpochDay(startEpochDay)
        endEpochDay?.let(LocalDate::ofEpochDay)
        require(endEpochDay == null || endEpochDay >= startEpochDay) {
            "A period end date cannot precede its start date."
        }
    }
}

data class PersonalRecords(
    val qadaDays: Int = 0,
    val periods: List<PeriodRecord> = emptyList()
) {
    init {
        require(qadaDays >= 0) { "Qada day count cannot be negative." }
        require(periods.size <= PersonalRecordsCodec.MAX_PERIODS) { "Too many period records." }
    }

    val isPeriodActive: Boolean
        get() = periods.lastOrNull()?.endEpochDay == null && periods.isNotEmpty()

    fun averageCycleLength(): Int {
        val starts = periods.map { it.startEpochDay }
        if (starts.size < 2) return 28
        val recentIntervals = starts.zipWithNext { first, second -> (second - first).toDouble() }
            .takeLast(6)
        return recentIntervals.average().toInt().coerceIn(21, 45)
    }

    fun lastCompletedPeriodLength(): Int? = periods.lastOrNull { it.endEpochDay != null }
        ?.let { (it.endEpochDay!! - it.startEpochDay + 1).coerceIn(1, Int.MAX_VALUE.toLong()).toInt() }

    companion object {
        val EMPTY = PersonalRecords()
    }
}

/** Stable, bounded binary format so sensitive records can be encrypted without JSON dependencies. */
object PersonalRecordsCodec {
    const val MAX_PERIODS = 1_000
    private const val MAGIC = 0x494E5348 // INSH
    private const val FORMAT_VERSION = 1

    fun encode(records: PersonalRecords): ByteArray {
        require(records.qadaDays >= 0)
        require(records.periods.size <= MAX_PERIODS)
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
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): PersonalRecords {
        require(bytes.size in 16..(16 + MAX_PERIODS * 17)) { "Invalid personal record payload size." }
        java.io.DataInputStream(java.io.ByteArrayInputStream(bytes)).use { input ->
            require(input.readInt() == MAGIC) { "Invalid personal record payload header." }
            require(input.readInt() == FORMAT_VERSION) { "Unsupported personal record payload version." }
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
            require(input.available() == 0) { "Unexpected trailing personal record data." }
            return PersonalRecords(qadaDays, periods)
        }
    }
}
