package com.qindialer.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Composable
fun EntryActionsDialog(
    title: String,
    phoneNumber: String,
    showSaveContact: Boolean,
    showDeleteCallLog: Boolean,
    onCall: () -> Unit,
    onSaveContact: () -> Unit,
    onCopyNumber: () -> Unit,
    onDeleteCallLog: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (phoneNumber.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = phoneNumber,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ActionDialogRow(Icons.Default.Call, "חייג למספר", Color(0xFF1B873F)) {
                    onDismiss()
                    onCall()
                }
                if (showSaveContact && phoneNumber.isNotBlank()) {
                    ActionDialogRow(Icons.Default.PersonAdd, "שמור באנשי קשר", MaterialTheme.colorScheme.primary) {
                        onDismiss()
                        onSaveContact()
                    }
                }
                if (phoneNumber.isNotBlank()) {
                    ActionDialogRow(Icons.Default.ContentCopy, "העתק מספר", MaterialTheme.colorScheme.onSurface) {
                        onDismiss()
                        onCopyNumber()
                    }
                }
                if (showDeleteCallLog) {
                    ActionDialogRow(Icons.Default.Delete, "מחק מיומן השיחות", MaterialTheme.colorScheme.error) {
                        onDismiss()
                        onDeleteCallLog()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("סגור") }
        }
    )
}

@Composable
private fun ActionDialogRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .qinHardwareItem(shape = RoundedCornerShape(10.dp), onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}