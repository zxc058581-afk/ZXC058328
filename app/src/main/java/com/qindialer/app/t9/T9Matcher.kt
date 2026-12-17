package com.qindialer.app.t9

import com.qindialer.app.data.ContactsRepository
import com.qindialer.app.data.HebrewT9Layout

data class T9MatchResult(
    val score: Int,
    val matchedNameIndices: IntRange? = null
)

object T9Matcher {

    private val israeliRtlMap: Map<Char, Char> = buildMap {
        "abc".forEach { put(it, '2') }
        "def".forEach { put(it, '3') }
        "ghi".forEach { put(it, '4') }
        "jkl".forEach { put(it, '5') }
        "mno".forEach { put(it, '6') }
        "pqrs".forEach { put(it, '7') }
        "tuv".forEach { put(it, '8') }
        "wxyz".forEach { put(it, '9') }

        "אבג".forEach { put(it, '3') }
        "דהו".forEach { put(it, '2') }
        "זחט".forEach { put(it, '6') }
        "יכךל".forEach { put(it, '5') }
        "מםנן".forEach { put(it, '4') }
        "סעפף".forEach { put(it, '9') }
        "צץק".forEach { put(it, '8') }
        "רשת".forEach { put(it, '7') }
    }

    private val sequentialLtrMap: Map<Char, Char> = buildMap {
        "abc".forEach { put(it, '2') }
        "def".forEach { put(it, '3') }
        "ghi".forEach { put(it, '4') }
        "jkl".forEach { put(it, '5') }
        "mno".forEach { put(it, '6') }
        "pqrs".forEach { put(it, '7') }
        "tuv".forEach { put(it, '8') }
        "wxyz".forEach { put(it, '9') }

        "אבג".forEach { put(it, '2') }
        "דהו".forEach { put(it, '3') }
        "זחט".forEach { put(it, '4') }
        "יכךל".forEach { put(it, '5') }
        "מםנן".forEach { put(it, '6') }
        "סעפף".forEach { put(it, '7') }
        "צץק".forEach { put(it, '8') }
        "רשת".forEach { put(it, '9') }
    }

    fun match(
        queryDigits: String,
        name: String,
        phoneNumber: String,
        layout: HebrewT9Layout
    ): T9MatchResult? {
        if (queryDigits.isBlank()) return T9MatchResult(score = 0)
        val cleanQuery = queryDigits.trim()

        if (!cleanQuery.contains('*') && !cleanQuery.contains('#')) {
            val nameMatch = matchNameT9(cleanQuery, name, layout)
            if (nameMatch != null) return nameMatch
        }

        val normalizedPhone = ContactsRepository.normalizePhone(phoneNumber)
        val rawDigits = phoneNumber.filter { it.isDigit() || it == '*' || it == '#' || it == '+' }
        val normalizedQuery = ContactsRepository.normalizePhone(cleanQuery)

        return when {
            normalizedPhone.startsWith(normalizedQuery) -> T9MatchResult(score = 80)
            normalizedPhone.contains(normalizedQuery) -> T9MatchResult(score = 50)
            rawDigits.contains(cleanQuery) -> T9MatchResult(score = 45)
            else -> null
        }
    }

    private fun matchNameT9(
        query: String,
        name: String,
        layout: HebrewT9Layout
    ): T9MatchResult? {
        val map = if (layout == HebrewT9Layout.ISRAELI_RTL) israeliRtlMap else sequentialLtrMap

        val mappedChars = ArrayList<Pair<Int, Char>>(name.length)
        for (i in name.indices) {
            val ch = name[i].lowercaseChar()
            val digit = when {
                ch.isDigit() -> ch
                else -> map[ch]
            }
            if (digit != null) {
                mappedChars.add(i to digit)
            }
        }
        if (mappedChars.size < query.length) return null

        val encoded = CharArray(mappedChars.size) { mappedChars[it].second }
        val encodedStr = String(encoded)

        for (idx in mappedChars.indices) {
            val origIdx = mappedChars[idx].first
            val isWordStart = origIdx == 0 || !name[origIdx - 1].isLetterOrDigit()
            if (isWordStart && idx + query.length <= encodedStr.length) {
                if (encodedStr.regionMatches(idx, query, 0, query.length)) {
                    val startOrig = mappedChars[idx].first
                    val endOrig = mappedChars[idx + query.length - 1].first
                    val score = if (idx == 0) 120 else 100
                    return T9MatchResult(score = score, matchedNameIndices = startOrig..endOrig)
                }
            }
        }

        val subIdx = encodedStr.indexOf(query)
        if (subIdx >= 0) {
            val startOrig = mappedChars[subIdx].first
            val endOrig = mappedChars[subIdx + query.length - 1].first
            return T9MatchResult(score = 60, matchedNameIndices = startOrig..endOrig)
        }
        return null
    }
}