package com.qindialer.app.ui.components

import android.view.KeyEvent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.qinHardwareItem(
    shape: Shape = RoundedCornerShape(12.dp),
    focusedBackground: Color? = null,
    onCallKey: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val focusColor = MaterialTheme.colorScheme.primary
    val bgHighlight = focusedBackground ?: MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)

    this
        .clip(shape)
        .onFocusChanged { isFocused = it.isFocused }
        .then(
            if (isFocused) {
                Modifier
                    .background(bgHighlight, shape)
                    .border(2.dp, focusColor, shape)
            } else {
                Modifier
            }
        )
        .onPreviewKeyEvent { ev ->
            val nk = ev.nativeKeyEvent
            if (nk.action == KeyEvent.ACTION_DOWN && nk.repeatCount == 0) {
                when (nk.keyCode) {
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        onClick()
                        true
                    }
                    KeyEvent.KEYCODE_CALL -> {
                        (onCallKey ?: onClick).invoke()
                        true
                    }
                    KeyEvent.KEYCODE_MENU -> {
                        if (onLongClick != null) {
                            onLongClick()
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            } else {
                false
            }
        }
        .focusable()
        .combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = LocalIndication.current,
            onLongClick = onLongClick,
            onClick = onClick
        )
}

fun Modifier.qinButtonFocusHighlight(
    shape: Shape = RoundedCornerShape(24.dp),
    borderColor: Color = Color.White,
    onCallKey: (() -> Unit)? = null
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }

    this
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .then(
            if (isFocused) {
                Modifier.border(2.5.dp, borderColor, shape)
            } else {
                Modifier
            }
        )
        .onPreviewKeyEvent { ev ->
            val nk = ev.nativeKeyEvent
            if (nk.action == KeyEvent.ACTION_DOWN && nk.repeatCount == 0 && nk.keyCode == KeyEvent.KEYCODE_CALL) {
                onCallKey?.invoke()
                onCallKey != null
            } else {
                false
            }
        }
}

fun mapPhysicalKeyToDialChar(keyCode: Int): Char? = when (keyCode) {
    KeyEvent.KEYCODE_0 -> '0'
    KeyEvent.KEYCODE_1 -> '1'
    KeyEvent.KEYCODE_2 -> '2'
    KeyEvent.KEYCODE_3 -> '3'
    KeyEvent.KEYCODE_4 -> '4'
    KeyEvent.KEYCODE_5 -> '5'
    KeyEvent.KEYCODE_6 -> '6'
    KeyEvent.KEYCODE_7 -> '7'
    KeyEvent.KEYCODE_8 -> '8'
    KeyEvent.KEYCODE_9 -> '9'
    KeyEvent.KEYCODE_STAR -> '*'
    KeyEvent.KEYCODE_POUND -> '#'
    else -> null
}