package ru.nyxsed.postscan.core.util

import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.util.Constants.toDateEndLong
import ru.nyxsed.postscan.core.util.Constants.toDateLong
import ru.nyxsed.postscan.core.util.Constants.toStringDate
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DateUtilsTest {

    private val zone: ZoneId = ZoneId.systemDefault()

    @Test
    fun `date converts to the start of its day`() {
        val expected = LocalDate.of(2026, 1, 15).atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(expected, "15012026".toDateLong())
    }

    @Test
    fun `end of day is one millisecond before the next day start`() {
        val expected = LocalDate.of(2026, 3, 30).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        assertEquals(expected, "29032026".toDateEndLong())
    }

    @Test
    fun `milliseconds convert back to the formatted date`() {
        assertEquals("15.01.2026", "15012026".toDateLong().toStringDate())
    }

    @Test
    fun `invalid date is rejected instead of silently replaced`() {
        assertFailsWith<IllegalArgumentException> { "31042026".toDateLong() }
        assertFailsWith<IllegalArgumentException> { "31042026".toDateEndLong() }
    }
}
