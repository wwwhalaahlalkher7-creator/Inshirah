package com.inshirah.app.data.migration

import com.inshirah.app.domain.personal.PeriodRecord
import com.inshirah.app.domain.personal.PersonalRecordsCodec

/** Strict parser: malformed legacy data aborts migration so the plaintext source is never discarded. */
internal object LegacyPeriodParser {
    fun parse(encoded: String?): List<PeriodRecord> {
        if (encoded.isNullOrBlank()) return emptyList()
        val rows = encoded.split(';').filter { it.isNotBlank() }
        require(rows.size <= PersonalRecordsCodec.MAX_PERIODS) { "Too many legacy period records." }
        return rows.map { item ->
            val separator = item.indexOf('-')
            require(separator > 0) { "A legacy period row is malformed." }
            val start = item.substring(0, separator).toLongOrNull()
                ?: throw IllegalArgumentException("A legacy period start date is malformed.")
            val endText = item.substring(separator + 1)
            val end = if (endText.isBlank()) null else endText.toLongOrNull()
                ?: throw IllegalArgumentException("A legacy period end date is malformed.")
            PeriodRecord(start, end)
        }
    }
}
