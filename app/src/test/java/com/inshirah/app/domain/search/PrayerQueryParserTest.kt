package com.inshirah.app.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrayerQueryParserTest {
    @Test fun detectsNextPrayerRequest() {
        assertEquals(PrayerQuery.Next, PrayerQueryParser.parse("ما الصلاة القادمة؟"))
    }

    @Test fun detectsPrayerTimetableRequest() {
        assertEquals(PrayerQuery.Timetable, PrayerQueryParser.parse("مواقيت الصلاة اليوم"))
    }

    @Test fun detectsNamedPrayerTime() {
        assertEquals(PrayerQuery.Named("المغرب"), PrayerQueryParser.parse("متى أذان المغرب؟"))
        assertEquals(PrayerQuery.Named("الظهر"), PrayerQueryParser.parse("ما الساعة القادمة لصلاة الظهر؟"))
    }

    @Test fun detectsGenericRemainingTimeQuestion() {
        assertEquals(PrayerQuery.Next, PrayerQueryParser.parse("كم باقي على الصلاة؟"))
    }

    @Test fun doesNotTreatGeneralReligiousQuestionAsPrayerTime() {
        assertNull(PrayerQueryParser.parse("ما معنى الصبر في القرآن؟"))
    }
}
