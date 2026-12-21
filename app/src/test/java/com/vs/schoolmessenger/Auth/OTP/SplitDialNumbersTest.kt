package com.vs.schoolmessenger.Auth.OTP

import org.junit.Assert.assertEquals
import org.junit.Test

/** The OTP "contact us" sheet reads the backend's comma-separated dial_numbers; it must never index past the list. */
class SplitDialNumbersTest {

    @Test
    fun twoNumbers() {
        assertEquals(listOf("04443411000", "04443411001"), splitDialNumbers("04443411000,04443411001"))
    }

    @Test
    fun singleNumber_noSecondEntry() {
        val numbers = splitDialNumbers("04443411000")
        assertEquals(listOf("04443411000"), numbers)
        assertEquals(null, numbers.getOrNull(1))
    }

    @Test
    fun spacesAndBlankEntriesAreDropped() {
        assertEquals(listOf("111", "222"), splitDialNumbers(" 111 , ,222, "))
    }

    @Test
    fun nullOrEmpty_givesEmptyList() {
        assertEquals(emptyList<String>(), splitDialNumbers(null))
        assertEquals(emptyList<String>(), splitDialNumbers(""))
        assertEquals(emptyList<String>(), splitDialNumbers(" , "))
    }
}
