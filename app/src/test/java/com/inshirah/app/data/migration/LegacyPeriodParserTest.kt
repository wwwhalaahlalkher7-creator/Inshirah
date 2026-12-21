package com.inshirah.app.data.migration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LegacyPeriodParserTest {
    @Test
    fun parsesCompletedAndActiveLegacyRecords() {
        assertEquals(
            listOf(
                com.inshirah.app.domain.personal.PeriodRecord(20_000, 20_005),
                com.inshirah.app.domain.personal.PeriodRecord(20_028, null)
            ),
            LegacyPeriodParser.parse("20000-20005;20028-")
        )
    }

    @Test
    fun malformedLegacyRowsAbortMigrationInsteadOfDiscardingSourceData() {
        assertThrows(IllegalArgumentException::class.java) {
            LegacyPeriodParser.parse("bad;20028-;20040-not-a-number;20050-20020")
        }
    }
}
