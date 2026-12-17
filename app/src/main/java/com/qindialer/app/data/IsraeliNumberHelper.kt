package com.qindialer.app.data

object IsraeliNumberHelper {

    private val specialNumbers = mapOf(
        "100" to "משטרה",
        "101" to "מד\"א (חירום רפואי)",
        "102" to "כבאות והצלה",
        "104" to "פיקוד העורף",
        "105" to "מוקד להגנה ברשת",
        "106" to "מוקד עירוני",
        "118" to "מוקד רווחה",
        "1201" to "ער\"ן (עזרה ראשונה נפשית)",
        "*1221" to "איחוד הצלה"
    )

    fun identifySpecialLabel(query: String): String? = specialNumbers[query.trim()]

    fun formatForDisplay(raw: String): String {
        val clean = raw.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (clean.startsWith("*") || clean.startsWith("#")) return clean

        val local = if (clean.startsWith("+972")) "0" + clean.removePrefix("+972") else clean
        return when {
            local.length == 10 && local.startsWith("05") ->
                "${local.substring(0, 3)}-${local.substring(3, 6)}-${local.substring(6)}"
            local.length == 9 && local.startsWith("0") ->
                "${local.substring(0, 2)}-${local.substring(2, 5)}-${local.substring(5)}"
            else -> raw
        }
    }
}