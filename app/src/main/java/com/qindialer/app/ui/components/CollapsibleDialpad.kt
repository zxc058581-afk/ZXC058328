package com.qindialer.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qindialer.app.data.HebrewT9Layout
import com.qindialer.app.data.IsraeliNumberHelper

private data class DialKeySpec(
    val digit: String,
    val en: String,
    val heIsraeli: String,
    val heSequential: String
)

private val dialKeys = listOf(
    listOf(
        DialKeySpec("1", "תא קולי", "", ""),
        DialKeySpec("2", "ABC", "דהו", "אבג"),
        DialKeySpec("3", "DEF", "אבג", "דהו")
    ),
    listOf(
        DialKeySpec("4", "GHI", "מנן", "זחט"),
        DialKeySpec("5", "JKL", "יכל", "יכל"),
        DialKeySpec("6", "MNO", "זחט", "מנן")
    ),
    listOf(
        DialKeySpec("7", "PQRS", "רשת", "סעפ"),
        DialKeySpec("8", "TUV", "צק", "צק"),
        DialKeySpec("9", "WXYZ", "סעפ", "רשת")
    ),
    listOf(
        DialKeySpec("*", "", "", ""),
        DialKeySpec("0", "+", "", ""),
        DialKeySpec("#", "", "", "")
    )
)

@Composable
fun DialerQueryStrip(
    query: String,
    showCollapseButton: Boolean,
    showSaveContact: Boolean,
    onCollapse: () -> Unit,
    onBackspace: () -> Unit,
    onSaveContact: () -> Unit,
    onDial: () -> Unit
) {
    val specialLabel = IsraeliNumberHelper.identifySpecialLabel(query)

    Surface(
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (specialLabel != null) {
                Text(
                    text = "מספר חירום/שירות: $specialLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showCollapseButton) {
                    IconButton(onClick = onCollapse, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "מזער לוח מקשים"
                        )
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = query.ifEmpty { "הקלד מספר או שם..." },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.StartEllipsis,
                        color = if (query.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                if (query.isNotEmpty()) {
                    if (showSaveContact) {
                        IconButton(onClick = onSaveContact, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = "שמור כאיש קשר",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onBackspace, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "מחק ספרה"
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = onDial,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B873F))
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "חייג", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CollapsibleOnScreenDialpad(
    visible: Boolean,
    query: String,
    t9Layout: HebrewT9Layout,
    showSaveContact: Boolean,
    onDigitPress: (String) -> Unit,
    onDigitLongPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onSaveContact: () -> Unit,
    onDial: () -> Unit,
    onCollapse: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(expandFrom = Alignment.Bottom),
        exit = shrinkVertically(shrinkTowards = Alignment.Bottom)
    ) {
        Surface(
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                DialerQueryStrip(
                    query = query,
                    showCollapseButton = true,
                    showSaveContact = showSaveContact,
                    onCollapse = onCollapse,
                    onBackspace = onBackspace,
                    onSaveContact = onSaveContact,
                    onDial = onDial
                )

                Spacer(Modifier.height(4.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (row in dialKeys) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (key in row) {
                                    val hebrew = if (t9Layout == HebrewT9Layout.ISRAELI_RTL) {
                                        key.heIsraeli
                                    } else {
                                        key.heSequential
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .combinedClickable(
                                                onClick = { onDigitPress(key.digit) },
                                                onLongClick = { onDigitLongPress(key.digit) }
                                            ),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = key.digit,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 16.sp
                                            )
                                            val sub = listOf(hebrew, key.en)
                                                .filter { it.isNotEmpty() }
                                                .joinToString(" ")
                                            if (sub.isNotEmpty()) {
                                                Text(
                                                    text = sub,
                                                    fontSize = 8.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    lineHeight = 10.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = onDial,
                        enabled = query.isNotBlank(),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B873F)),
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(38.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("חייג", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}