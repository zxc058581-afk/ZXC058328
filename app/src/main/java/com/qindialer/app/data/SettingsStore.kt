package com.qindialer.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class FontSizePreset(val labelHe: String, val scale: Float) {
    SMALL("קטן", 0.85f),
    NORMAL("רגיל", 1.0f),
    LARGE("גדול", 1.18f),
    XLARGE("ענק", 1.36f)
}

enum class HebrewT9Layout(val labelHe: String, val subtitleHe: String) {
    ISRAELI_RTL(
        "פריסה ישראלית",
        "3: אבג  •  2: דהו  •  6: זחט  •  5: יכל  •  4: מנן  •  9: סעפ  •  8: צק  •  7: רשת"
    ),
    SEQUENTIAL_LTR(
        "פריסה רציפה",
        "2: אבג  •  3: דהו  •  4: זחט  •  5: יכל  •  6: מנן  •  7: סעפ  •  8: צק  •  9: רשת"
    )
}

data class SpeedDialTarget(
    val key: Int,
    val name: String,
    val number: String
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("qin_dialer_settings", Context.MODE_PRIVATE)

    private val _fontSize = MutableStateFlow(loadFontSize())
    val fontSize: StateFlow<FontSizePreset> = _fontSize.asStateFlow()

    private val _t9Layout = MutableStateFlow(loadT9Layout())
    val t9Layout: StateFlow<HebrewT9Layout> = _t9Layout.asStateFlow()

    private val _dialpadTone = MutableStateFlow(prefs.getBoolean(KEY_DIALPAD_TONE, true))
    val dialpadTone: StateFlow<Boolean> = _dialpadTone.asStateFlow()

    private val _autoRecordCalls = MutableStateFlow(prefs.getBoolean(KEY_AUTO_RECORD, false))
    val autoRecordCalls: StateFlow<Boolean> = _autoRecordCalls.asStateFlow()

    private val _vibrateOnConnect = MutableStateFlow(prefs.getBoolean(KEY_VIBRATE_CONNECT, true))
    val vibrateOnConnect: StateFlow<Boolean> = _vibrateOnConnect.asStateFlow()

    private val _voicemailNumber = MutableStateFlow(prefs.getString(KEY_VOICEMAIL, "*151") ?: "*151")
    val voicemailNumber: StateFlow<String> = _voicemailNumber.asStateFlow()

    private val _speedDials = MutableStateFlow(loadSpeedDials())
    val speedDials: StateFlow<Map<Int, SpeedDialTarget>> = _speedDials.asStateFlow()

    fun setFontSize(preset: FontSizePreset) {
        prefs.edit().putString(KEY_FONT_SIZE, preset.name).apply()
        _fontSize.value = preset
    }

    fun setT9Layout(layout: HebrewT9Layout) {
        prefs.edit().putString(KEY_T9_LAYOUT, layout.name).apply()
        _t9Layout.value = layout
    }

    fun setDialpadTone(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DIALPAD_TONE, enabled).apply()
        _dialpadTone.value = enabled
    }

    fun setAutoRecordCalls(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_RECORD, enabled).apply()
        _autoRecordCalls.value = enabled
    }

    fun setVibrateOnConnect(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATE_CONNECT, enabled).apply()
        _vibrateOnConnect.value = enabled
    }

    fun setVoicemailNumber(number: String) {
        val clean = number.trim()
        prefs.edit().putString(KEY_VOICEMAIL, clean).apply()
        _voicemailNumber.value = clean
    }

    fun assignSpeedDial(key: Int, name: String, number: String) {
        if (key !in 2..9) return
        prefs.edit()
            .putString("${KEY_SD_NAME}_$key", name)
            .putString("${KEY_SD_NUM}_$key", number)
            .apply()
        _speedDials.value = loadSpeedDials()
    }

    fun clearSpeedDial(key: Int) {
        if (key !in 2..9) return
        prefs.edit()
            .remove("${KEY_SD_NAME}_$key")
            .remove("${KEY_SD_NUM}_$key")
            .apply()
        _speedDials.value = loadSpeedDials()
    }

    private fun loadFontSize(): FontSizePreset {
        val raw = prefs.getString(KEY_FONT_SIZE, FontSizePreset.NORMAL.name)
        return runCatching { FontSizePreset.valueOf(raw ?: "") }.getOrDefault(FontSizePreset.NORMAL)
    }

    private fun loadT9Layout(): HebrewT9Layout {
        val raw = prefs.getString(KEY_T9_LAYOUT, HebrewT9Layout.ISRAELI_RTL.name)
        return runCatching { HebrewT9Layout.valueOf(raw ?: "") }.getOrDefault(HebrewT9Layout.ISRAELI_RTL)
    }

    private fun loadSpeedDials(): Map<Int, SpeedDialTarget> = buildMap {
        for (k in 2..9) {
            val num = prefs.getString("${KEY_SD_NUM}_$k", null)
            if (!num.isNullOrBlank()) {
                val name = prefs.getString("${KEY_SD_NAME}_$k", num) ?: num
                put(k, SpeedDialTarget(k, name, num))
            }
        }
    }

    companion object {
        private const val KEY_FONT_SIZE = "font_size"
        private const val KEY_T9_LAYOUT = "t9_layout"
        private const val KEY_DIALPAD_TONE = "dialpad_tone"
        private const val KEY_AUTO_RECORD = "auto_record_calls"
        private const val KEY_VIBRATE_CONNECT = "vibrate_on_connect"
        private const val KEY_VOICEMAIL = "voicemail_number"
        private const val KEY_SD_NAME = "sd_name"
        private const val KEY_SD_NUM = "sd_num"
    }
}