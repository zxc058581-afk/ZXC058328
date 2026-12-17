package com.qindialer.app.ui.screens

import android.telecom.Call
import android.telecom.CallAudioState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qindialer.app.data.IsraeliNumberHelper
import com.qindialer.app.telecom.ActiveCallUiState
import com.qindialer.app.ui.components.qinButtonFocusHighlight
import com.qindialer.app.ui.components.qinHardwareItem

@Composable
fun InCallScreen(
    state: ActiveCallUiState,
    isRecording: Boolean,
    recordingSeconds: Long,
    recordingStatus: String?,
    onAnswer: () -> Unit,
    onRejectOrEnd: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleRecord: () -> Unit,
    onToggleHold: () -> Unit,
    onBackspaceDtmf: () -> Unit,
    onClearDtmf: () -> Unit
) {
    val isRinging = state.callState == Call.STATE_RINGING
    val primaryFocus = remember { FocusRequester() }

    LaunchedEffect(isRinging) {
        runCatching { primaryFocus.requestFocus() }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0F1419)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val initial = state.callerName?.firstOrNull()
                        ?: state.phoneNumber.firstOrNull()
                        ?: '?'
                    Text(
                        text = initial.toString(),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            val displayTitle = state.callerName?.takeIf { it.isNotBlank() }
                ?: IsraeliNumberHelper.formatForDisplay(state.phoneNumber).ifBlank { "מספר חסוי" }
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!state.callerName.isNullOrBlank() && state.phoneNumber.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = IsraeliNumberHelper.formatForDisplay(state.phoneNumber),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB0BEC5),
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            val statusLabel = when (state.callState) {
                Call.STATE_RINGING -> "שיחה נכנסת..."
                Call.STATE_DIALING -> "מחייג..."
                Call.STATE_CONNECTING -> "מתחבר..."
                Call.STATE_HOLDING -> "בהמתנה"
                Call.STATE_ACTIVE -> "%02d:%02d".format(state.durationSeconds / 60, state.durationSeconds % 60)
                Call.STATE_DISCONNECTED -> "השיחה הסתיימה"
                else -> ""
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleMedium,
                color = if (isRinging) Color(0xFF81C784) else Color(0xFFA8C7FA)
            )

            if (isRecording) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF8E1B1B)
                ) {
                    Text(
                        text = "● מקליט %02d:%02d".format(recordingSeconds / 60, recordingSeconds % 60),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else if (!recordingStatus.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = recordingStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB0BEC5),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.weight(1f))

            if (isRinging) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onAnswer,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B873F)),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .focusRequester(primaryFocus)
                            .qinButtonFocusHighlight(shape = RoundedCornerShape(24.dp), onCallKey = onAnswer)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("מענה", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onRejectOrEnd,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBA1A1A)),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .qinButtonFocusHighlight(shape = RoundedCornerShape(24.dp))
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("דחייה", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(16.dp))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InCallActionTile(
                            label = "השתק",
                            icon = Icons.Default.MicOff,
                            active = state.isMuted,
                            modifier = Modifier.weight(1f),
                            onClick = onToggleMute
                        )
                        val isBt = state.audioRoute == CallAudioState.ROUTE_BLUETOOTH
                        val isSpeaker = state.audioRoute == CallAudioState.ROUTE_SPEAKER
                        InCallActionTile(
                            label = if (isBt) "בלוטות'" else "רמקול",
                            icon = if (isBt) Icons.Default.BluetoothAudio else Icons.AutoMirrored.Filled.VolumeUp,
                            active = isSpeaker || isBt,
                            modifier = Modifier.weight(1f),
                            onClick = onToggleSpeaker
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InCallActionTile(
                            label = if (isRecording) "עצור הקלטה" else "הקלטה",
                            icon = Icons.Default.FiberManualRecord,
                            active = isRecording,
                            activeColor = Color(0xFFB3261E),
                            modifier = Modifier.weight(1f),
                            onClick = onToggleRecord
                        )
                        val isHolding = state.callState == Call.STATE_HOLDING
                        InCallActionTile(
                            label = if (isHolding) "המשך" else "המתן",
                            icon = if (isHolding) Icons.Default.PlayArrow else Icons.Default.Pause,
                            active = isHolding,
                            modifier = Modifier.weight(1f),
                            onClick = onToggleHold
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = onRejectOrEnd,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBA1A1A)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(44.dp)
                        .focusRequester(primaryFocus)
                        .qinButtonFocusHighlight(shape = RoundedCornerShape(24.dp))
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("נתק", fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1B222C),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = state.dtmfDigits.ifEmpty { "הקש במקלדת הפיזית לשלוחות" },
                                color = if (state.dtmfDigits.isEmpty()) Color(0xFF78909C) else Color.White,
                                style = if (state.dtmfDigits.isEmpty()) {
                                    MaterialTheme.typography.labelSmall
                                } else {
                                    MaterialTheme.typography.titleMedium
                                },
                                maxLines = 1,
                                overflow = TextOverflow.StartEllipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (state.dtmfDigits.isNotEmpty()) {
                            IconButton(
                                onClick = onBackspaceDtmf,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "מחק ספרה",
                                    tint = Color(0xFFCFD8DC),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "נקה",
                                color = Color(0xFFA8C7FA),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .qinHardwareItem(onClick = onClearDtmf)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InCallActionTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color = Color(0xFF0B57D0),
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (active) activeColor else Color(0xFF1F2732)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier
            .height(50.dp)
            .qinHardwareItem(
                shape = RoundedCornerShape(14.dp),
                focusedBackground = bg.copy(alpha = 0.85f),
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}