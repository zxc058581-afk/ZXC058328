package com.qindialer.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qindialer.app.data.ContactEntry
import com.qindialer.app.data.FontSizePreset
import com.qindialer.app.data.HebrewT9Layout
import com.qindialer.app.data.SpeedDialTarget
import com.qindialer.app.ui.components.qinHardwareItem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    fontPreset: FontSizePreset,
    onFontPresetChange: (FontSizePreset) -> Unit,
    t9Layout: HebrewT9Layout,
    onT9LayoutChange: (HebrewT9Layout) -> Unit,
    dialpadTone: Boolean,
    onDialpadToneChange: (Boolean) -> Unit,
    autoRecordCalls: Boolean,
    onAutoRecordChange: (Boolean) -> Unit,
    vibrateOnConnect: Boolean,
    onVibrateConnectChange: (Boolean) -> Unit,
    speedDials: Map<Int, SpeedDialTarget>,
    contacts: List<ContactEntry>,
    onAssignSpeedDial: (Int, ContactEntry) -> Unit,
    onClearSpeedDial: (Int) -> Unit,
    isDefaultDialer: Boolean,
    isBatteryExempt: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onOpenRecordings: () -> Unit
) {
    var pickingSpeedDialKey by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SettingsCard(title = "גודל גופן") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FontSizePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = fontPreset == preset,
                            onClick = { onFontPresetChange(preset) },
                            label = { Text(preset.labelHe) }
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(title = "הקלטות שיחה") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .qinHardwareItem(onClick = onOpenRecordings)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("צפה והשמע הקלטות שיחה", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "תיקיית Music/CallRecordings",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(title = "אוטומציה ונוחות שיחה") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .qinHardwareItem(onClick = { onAutoRecordChange(!autoRecordCalls) }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("הקלטת שיחות אוטומטית", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "מתחיל להקליט אוטומטית בכל שיחה פעילה",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = autoRecordCalls, onCheckedChange = onAutoRecordChange)
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .qinHardwareItem(onClick = { onVibrateConnectChange(!vibrateOnConnect) }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("רטט במענה ובניתוק", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "רטט עדין כשהצד השני עונה או מנתק",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = vibrateOnConnect, onCheckedChange = onVibrateConnectChange)
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .qinHardwareItem(onClick = { onDialpadToneChange(!dialpadTone) }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("צלילי מקשים בחיוג", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = dialpadTone, onCheckedChange = onDialpadToneChange)
                }
            }
        }

        item {
            SettingsCard(title = "חיוג מהיר (לחיצה ארוכה 29)") {
                (2..9).forEach { key ->
                    val assigned = speedDials[key]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .qinHardwareItem(onClick = { pickingSpeedDialKey = key })
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(key.toString(), fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = assigned?.name ?: "לא משויך — לחץ לבחירה",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (assigned == null) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (assigned != null) {
                            IconButton(onClick = { onClearSpeedDial(key) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "נקה", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(title = "פריסת מקשים T9 בעברית") {
                HebrewT9Layout.entries.forEach { layout ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .qinHardwareItem(onClick = { onT9LayoutChange(layout) })
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = t9Layout == layout,
                            onClick = { onT9LayoutChange(layout) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(layout.labelHe, style = MaterialTheme.typography.titleSmall)
                            Text(
                                layout.subtitleHe,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(title = "אמינות שיחות נכנסות (רקע ומסך נעול)") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isDefaultDialer) Icons.Default.CheckCircle else Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = if (isDefaultDialer) Color(0xFF1B873F) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isDefaultDialer) "מוגדר כחייגן ברירת מחדל" else "אינו מוגדר כחייגן ברירת מחדל",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (!isDefaultDialer) {
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = onRequestDefaultDialer, modifier = Modifier.fillMaxWidth()) {
                        Text("הגדר כחייגן ברירת מחדל")
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isBatteryExempt) Icons.Default.CheckCircle else Icons.Default.BatteryChargingFull,
                        contentDescription = null,
                        tint = if (isBatteryExempt) Color(0xFF1B873F) else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBatteryExempt) "אופטימיזציית סוללה כבויה (תקין)"
                        else "חיסכון בסוללה מופעל — עלול לחסום שיחות נכנסות",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (!isBatteryExempt) {
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = onRequestBatteryExemption, modifier = Modifier.fillMaxWidth()) {
                        Text("בטל אופטימיזציית סוללה")
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "מדריך ל-Xiaomi Qin F21 Pro:\n" +
                        "1. בטל חיסכון בסוללה כאן למעלה.\n" +
                        "2. בהגדרות המכשיר -> יישומים -> טלפון -> סוללה: בחר 'ללא הגבלה'.\n" +
                        "3. בהגדרות מערכת -> הרשאות -> הפעלה אוטומטית (Autostart): אשר הפעלה ברקע.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val targetKey = pickingSpeedDialKey
    if (targetKey != null) {
        AlertDialog(
            onDismissRequest = { pickingSpeedDialKey = null },
            title = { Text("בחר איש קשר למקש $targetKey", style = MaterialTheme.typography.titleMedium) },
            text = {
                if (contacts.isEmpty()) {
                    Text("אין אנשי קשר זמינים")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(contacts, key = { "sd_${it.id}_${it.normalizedNumber}" }) { c ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .qinHardwareItem(shape = RoundedCornerShape(8.dp)) {
                                        onAssignSpeedDial(targetKey, c)
                                        pickingSpeedDialKey = null
                                    }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(c.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        c.phoneNumber,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingSpeedDialKey = null }) { Text("סגור") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}