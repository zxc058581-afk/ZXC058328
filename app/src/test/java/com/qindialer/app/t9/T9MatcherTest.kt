package com.qindialer.app.t9

import com.qindialer.app.data.HebrewT9Layout
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class T9MatcherTest {

    @Test
    fun `israeli RTL matches hebrew name and final letters`() {
        val match = T9Matcher.match("524", "דוד כהן", "050-1234567", HebrewT9Layout.ISRAELI_RTL)
        assertNotNull(match)
        assertNotNull(match?.matchedNameIndices)
    }

    @Test
    fun `sequential LTR matches hebrew name`() {
        val match = T9Matcher.match("222", "אבא", "052-7654321", HebrewT9Layout.SEQUENTIAL_LTR)
        assertNotNull(match)
    }

    @Test
    fun `english T9 matches latin contact name`() {
        val match = T9Matcher.match("326", "Dan Levi", "054-0001111", HebrewT9Layout.ISRAELI_RTL)
        assertNotNull(match)
    }

    @Test
    fun `normalizes +972 prefix for numeric search`() {
        val match = T9Matcher.match("05012", "משרד", "+972501234567", HebrewT9Layout.ISRAELI_RTL)
        assertNotNull(match)
    }

    @Test
    fun `non matching query returns null`() {
        val match = T9Matcher.match("9999", "אבא", "0501234567", HebrewT9Layout.ISRAELI_RTL)
        assertNull(match)
    }
}