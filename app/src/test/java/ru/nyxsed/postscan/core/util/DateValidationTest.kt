package ru.nyxsed.postscan.core.util

import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.util.Constants.isValidDate
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DateValidationTest {

    @Test
    fun `should accept existing dates`() {
        assertTrue("01012026".isValidDate())
        assertTrue("29022024".isValidDate())
        assertTrue("31122100".isValidDate())
    }

    @Test
    fun `should reject dates that do not exist`() {
        assertFalse("29022026".isValidDate())
        assertFalse("31042026".isValidDate())
        assertFalse("00012026".isValidDate())
        assertFalse("01132026".isValidDate())
    }

    @Test
    fun `should reject incomplete input and unlikely years`() {
        assertFalse("".isValidDate())
        assertFalse("0101202".isValidDate())
        assertFalse("01010202".isValidDate())
        assertFalse("0101 026".isValidDate())
    }
}
