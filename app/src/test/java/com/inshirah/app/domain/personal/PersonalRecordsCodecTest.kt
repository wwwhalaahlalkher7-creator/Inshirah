package com.inshirah.app.domain.personal

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalRecordsCodecTest {
    @Test
    fun codecRoundTripsPeriodAndQadaHistory() {
        val original = PersonalRecords(
            qadaDays = 12,
            periods = listOf(
                PeriodRecord(20_000, 20_005),
                PeriodRecord(20_028, null)
            ),
            qadaHistory = listOf(QadaEntry(20_031, 3), QadaEntry(20_040, -1))
        )
        assertEquals(original, PersonalRecordsCodec.decode(PersonalRecordsCodec.encode(original)))
    }

    @Test
    fun decoderStillReadsVersionOneVaultPayloads() {
        val oldPayload = ByteArrayOutputStream().use { bytes ->
            DataOutputStream(bytes).use { output ->
                output.writeInt(0x494E5348)
                output.writeInt(1)
                output.writeInt(7)
                output.writeInt(1)
                output.writeLong(20_000)
                output.writeBoolean(true)
                output.writeLong(20_004)
            }
            bytes.toByteArray()
        }
        val decoded = PersonalRecordsCodec.decode(oldPayload)
        assertEquals(7, decoded.qadaDays)
        assertEquals(listOf(PeriodRecord(20_000, 20_004)), decoded.periods)
        assertTrue(decoded.qadaHistory.isEmpty())
        assertEquals(decoded, PersonalRecordsCodec.decode(PersonalRecordsCodec.encode(decoded)))
    }

    @Test
    fun decoderRejectsUnknownHeaderAndTrailingBytes() {
        val payload = PersonalRecordsCodec.encode(PersonalRecords.EMPTY).also { it[0] = 0 }
        assertThrows(IllegalArgumentException::class.java) { PersonalRecordsCodec.decode(payload) }
        val withTrailingByte = PersonalRecordsCodec.encode(PersonalRecords.EMPTY) + byteArrayOf(1)
        assertThrows(IllegalArgumentException::class.java) { PersonalRecordsCodec.decode(withTrailingByte) }
    }

    @Test
    fun activePeriodIsDetected() {
        val current = PersonalRecords(periods = listOf(PeriodRecord(20_100, null)))
        assertTrue(current.isPeriodActive)
    }

    @Test
    fun cycleEstimateRequiresEnoughRecordedIntervals() {
        val twoStarts = PersonalRecords(periods = listOf(PeriodRecord(20_000, 20_004), PeriodRecord(20_028, 20_032)))
        assertNull(twoStarts.cycleEstimate())

        val threeStarts = PersonalRecords(
            periods = listOf(
                PeriodRecord(20_000, 20_004),
                PeriodRecord(20_028, 20_032),
                PeriodRecord(20_058, null)
            )
        )
        val estimate = threeStarts.cycleEstimate()
        assertNotNull(estimate)
        assertEquals(29, estimate!!.averageDays)
        assertEquals(2, estimate.sampleCount)
        assertEquals(20_087L, estimate.expectedStartEpochDay)
    }

    @Test
    fun cycleEstimateDoesNotUseImplausiblyLongIntervals() {
        val records = PersonalRecords(
            periods = listOf(
                PeriodRecord(10_000, 10_003),
                PeriodRecord(10_120, 10_124),
                PeriodRecord(10_148, 10_152),
                PeriodRecord(10_176, null)
            )
        )
        assertEquals(28, records.cycleEstimate()?.averageDays)
    }


    @Test
    fun cycleEstimateDoesNotReuseOldIntervalsAcrossARecentIrregularGap() {
        val records = PersonalRecords(
            periods = listOf(
                PeriodRecord(10_000, 10_004),
                PeriodRecord(10_028, 10_032),
                PeriodRecord(10_056, 10_060),
                PeriodRecord(10_180, 10_184)
            )
        )
        assertNull(records.cycleEstimate())
    }

    @Test
    fun datesOutsideLocalDateRangeAreRejected() {
        assertThrows(java.time.DateTimeException::class.java) {
            PeriodRecord(Long.MAX_VALUE, null)
        }
    }

    @Test
    fun qadaEntriesMustHaveNonZeroDelta() {
        assertThrows(IllegalArgumentException::class.java) { QadaEntry(20_000, 0) }
        assertFalse(PersonalRecords(qadaHistory = listOf(QadaEntry(20_000, -1))).qadaHistory.isEmpty())
    }
}
