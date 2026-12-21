package com.inshirah.app.domain.personal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PersonalRecordsCodecTest {
    @Test
    fun codecRoundTripsPersonalRecords() {
        val original = PersonalRecords(
            qadaDays = 12,
            periods = listOf(
                PeriodRecord(20_000, 20_005),
                PeriodRecord(20_028, null)
            )
        )
        assertEquals(original, PersonalRecordsCodec.decode(PersonalRecordsCodec.encode(original)))
    }

    @Test
    fun decoderRejectsUnknownHeader() {
        val payload = PersonalRecordsCodec.encode(PersonalRecords.EMPTY).also { it[0] = 0 }
        assertThrows(IllegalArgumentException::class.java) { PersonalRecordsCodec.decode(payload) }
    }

    @Test
    fun activePeriodIsDetected() {
        val current = PersonalRecords(periods = listOf(PeriodRecord(20_100, null)))
        assertEquals(true, current.isPeriodActive)
    }

    @Test
    fun datesOutsideLocalDateRangeAreRejected() {
        assertThrows( java.time.DateTimeException::class.java) {
            PeriodRecord(Long.MAX_VALUE, null)
        }
    }
}
