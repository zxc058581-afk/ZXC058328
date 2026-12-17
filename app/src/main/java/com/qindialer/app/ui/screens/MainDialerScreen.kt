package com.qindialer.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.qindialer.app.data.CallDirection
import com.qindialer.app.data.CallLogItem
import com.qindialer.app.data.ContactEntry
import com.qindialer.app.data.ContactsRepository
import com.qindialer.app.data.GroupedCallLogItem
import com.qindialer.app.data.HebrewT9Layout
import com.qindialer.app.data.IsraeliNumberHelper
import com.qindialer.app.data.groupConsecutiveCalls
import com.qindialer.app.t9.T9MatchResult
import com.qindialer.app.t9.T9Matcher
import com.qindialer.app.ui.components.CollapsibleOnScreenDialpad
import com.qindialer.app.ui.components.DialerQueryStrip
import com.qindialer.app.ui.components.qinHardwareItem

enum class MainTab(val labelHe: String) {
    RECENTS("אחרונות"),
    CONTACTS("אנשי קשר"),
    SETTINGS("הגדרות")
}

private enum class RecentsFilter(val labelHe: String) {
    ALL("הכל"),
    MISSED("שלא נענו")
}

private data class FilteredContact(
    val contact: ContactEntry,
    val match: T9MatchResult
)

@Composable
fun MainDialerScreen(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    dialerQuery: String,
    isDialpadExpanded: Boolean,
    onExpandDialpad: (Boolean) -> Unit,
    onDigitAppend: (String) -> Unit,
    onDigitLongPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onPlaceCall: (String) -> Unit,
    onSaveNumberToContacts: (String) -> Unit,
    onOpenRecentActions: (GroupedCallLogItem) -> Unit,
    onOpenContactActions: (ContactEntry) -> Unit,
    recentCalls: List<CallLogItem>,
    contacts: List<ContactEntry>,
    t9Layout: HebrewT9Layout,
    needsDefaultDialer: Boolean,
    needsBatteryExemption: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    settingsContent: @Composable () -> Unit
) {
    val listState = rememberLazyListState()
    var recentsFilter by remember { mutableStateOf(RecentsFilter.ALL) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && isDialpadExpanded) {
            onExpandDialpad(false)
        }
    }

    val filteredContacts = remember(dialerQuery, contacts, t9Layout) {
        if (dialerQuery.isBlank()) {
            contacts.map { FilteredContact(it, T9MatchResult(0)) }
        } else {
            contacts.mapNotNull { contact ->
                T9Matcher.match(dialerQuery, contact.name, contact.phoneNumber, t9Layout)
                    ?.let { FilteredContact(contact, it) }
            }.sortedByDescending { it.match.score }
        }
    }

    val groupedRecents = remember(recentCalls, recentsFilter) {
        val base = if (recentsFilter == RecentsFilter.MISSED) {
            recentCalls.filter { it.direction == CallDirection.MISSED || it.direction == CallDirection.REJECTED }
        } else {
            recentCalls
        }
        base.groupConsecutiveCalls()
    }

    val filteredRecents = remember(dialerQuery, recentCalls, t9Layout) {
        if (dialerQuery.isBlank()) {
            emptyList()
        } else {
            recentCalls.filter {
                T9Matcher.match(dialerQuery, it.displayTitle, it.number, t9Layout) != null
            }.groupConsecutiveCalls()
        }
    }

    val showSaveForQuery = remember(dialerQuery, contacts) {
        if (dialerQuery.length < 3) false
        else if (IsraeliNumberHelper.identifySpecialLabel(dialerQuery) != null) false
        else {
            val normQ = ContactsRepository.normalizePhone(dialerQuery)
            contacts.none { it.normalizedNumber == normQ }
        }
    }

    Scaffold(
        topBar = {
            Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedTab.labelHe,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (dialerQuery.isNotEmpty()) {
                        Text(
                            text = "חיפוש T9",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        bottomBar = {
            Column {
                if (selectedTab != MainTab.SETTINGS) {
                    CollapsibleOnScreenDialpad(
                        visible = isDialpadExpanded,
                        query = dialerQuery,
                        t9Layout = t9Layout,
                        showSaveContact = showSaveForQuery,
                        onDigitPress = onDigitAppend,
                        onDigitLongPress = onDigitLongPress,
                        onBackspace = onBackspace,
                        onSaveContact = { onSaveNumberToContacts(dialerQuery) },
                        onDial = { onPlaceCall(dialerQuery) },
                        onCollapse = { onExpandDialpad(false) }
                    )

                    if (!isDialpadExpanded && dialerQuery.isNotEmpty()) {
                        DialerQueryStrip(
                            query = dialerQuery,
                            showCollapseButton = false,
                            showSaveContact = showSaveForQuery,
                            onCollapse = {},
                            onBackspace = onBackspace,
                            onSaveContact = { onSaveNumberToContacts(dialerQuery) },
                            onDial = { onPlaceCall(dialerQuery) }
                        )
                    }
                }

                NavigationBar(modifier = Modifier.height(50.dp)) {
                    NavigationBarItem(
                        selected = selectedTab == MainTab.RECENTS,
                        onClick = { onSelectTab(MainTab.RECENTS) },
                        icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(19.dp)) },
                        label = { Text(MainTab.RECENTS.labelHe, maxLines = 1) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == MainTab.CONTACTS,
                        onClick = { onSelectTab(MainTab.CONTACTS) },
                        icon = { Icon(Icons.Default.Contacts, contentDescription = null, modifier = Modifier.size(19.dp)) },
                        label = { Text(MainTab.CONTACTS.labelHe, maxLines = 1) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == MainTab.SETTINGS,
                        onClick = {
                            onExpandDialpad(false)
                            onSelectTab(MainTab.SETTINGS)
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(19.dp)) },
                        label = { Text(MainTab.SETTINGS.labelHe, maxLines = 1) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTab != MainTab.SETTINGS && !isDialpadExpanded) {
                FloatingActionButton(
                    onClick = { onExpandDialpad(true) },
                    modifier = Modifier.size(46.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Dialpad,
                        contentDescription = "פתח לוח מקשים",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (selectedTab == MainTab.SETTINGS) {
                settingsContent()
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (needsDefaultDialer || needsBatteryExemption) {
                        item(key = "setup_banner") {
                            SetupAlertBanner(
                                needsDefaultDialer = needsDefaultDialer,
                                needsBatteryExemption = needsBatteryExemption,
                                onRequestDefaultDialer = onRequestDefaultDialer,
                                onRequestBatteryExemption = onRequestBatteryExemption
                            )
                        }
                    }

                    if (dialerQuery.isNotEmpty()) {
                        if (filteredContacts.isEmpty() && filteredRecents.isEmpty()) {
                            item { EmptyListMessage("לא נמצאו תוצאות עבור \"$dialerQuery\"") }
                        } else {
                            items(filteredContacts, key = { "fc_${it.contact.id}_${it.contact.normalizedNumber}" }) { item ->
                                ContactRow(
                                    contact = item.contact,
                                    highlightRange = item.match.matchedNameIndices,
                                    onLongClick = { onOpenContactActions(item.contact) },
                                    onClick = { onPlaceCall(item.contact.phoneNumber) }
                                )
                            }
                            if (selectedTab == MainTab.RECENTS && filteredRecents.isNotEmpty()) {
                                items(filteredRecents.take(15), key = { "fr_${it.latest.id}" }) { group ->
                                    RecentCallRow(
                                        group = group,
                                        onLongClick = { onOpenRecentActions(group) },
                                        onClick = { onPlaceCall(group.latest.number) }
                                    )
                                }
                            }
                        }
                    } else if (selectedTab == MainTab.RECENTS) {
                        item(key = "recents_filter") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RecentsFilter.entries.forEach { filter ->
                                    FilterChip(
                                        selected = recentsFilter == filter,
                                        onClick = { recentsFilter = filter },
                                        label = { Text(filter.labelHe, style = MaterialTheme.typography.labelMedium) },
                                        modifier = Modifier.height(28.dp)
                                    )
                                }
                            }
                        }

                        if (groupedRecents.isEmpty()) {
                            item {
                                EmptyListMessage(
                                    if (recentsFilter == RecentsFilter.MISSED) "אין שיחות שלא נענו"
                                    else "אין שיחות אחרונות"
                                )
                            }
                        } else {
                            items(groupedRecents, key = { "r_${it.latest.id}" }) { group ->
                                RecentCallRow(
                                    group = group,
                                    onLongClick = { onOpenRecentActions(group) },
                                    onClick = { onPlaceCall(group.latest.number) }
                                )
                            }
                        }
                    } else {
                        val starred = filteredContacts.filter { it.contact.isStarred }
                        val regular = filteredContacts.filterNot { it.contact.isStarred }

                        if (filteredContacts.isEmpty()) {
                            item { EmptyListMessage("אין אנשי קשר") }
                        } else {
                            if (starred.isNotEmpty()) {
                                item(key = "hdr_starred") { SectionHeader("מועדפים ★") }
                                items(starred, key = { "cs_${it.contact.id}_${it.contact.normalizedNumber}" }) { item ->
                                    ContactRow(
                                        contact = item.contact,
                                        highlightRange = null,
                                        onLongClick = { onOpenContactActions(item.contact) },
                                        onClick = { onPlaceCall(item.contact.phoneNumber) }
                                    )
                                }
                                if (regular.isNotEmpty()) {
                                    item(key = "hdr_all") { SectionHeader("כל אנשי הקשר") }
                                }
                            }
                            items(regular, key = { "c_${it.contact.id}_${it.contact.normalizedNumber}" }) { item ->
                                ContactRow(
                                    contact = item.contact,
                                    highlightRange = null,
                                    onLongClick = { onOpenContactActions(item.contact) },
                                    onClick = { onPlaceCall(item.contact.phoneNumber) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun SetupAlertBanner(
    needsDefaultDialer: Boolean,
    needsBatteryExemption: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onRequestBatteryExemption: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "נדרשת הגדרה לשיחות נכנסות במסך נעול",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (needsDefaultDialer) {
                    TextButton(onClick = onRequestDefaultDialer, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text("חייגן ברירת מחדל", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (needsBatteryExemption) {
                    TextButton(onClick = onRequestBatteryExemption, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text("בטל חיסכון בסוללה", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentCallRow(
    group: GroupedCallLogItem,
    onLongClick: () -> Unit,
    onClick: () -> Unit
) {
    val call = group.latest
    val dirIcon = when (call.direction) {
        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
        CallDirection.MISSED, CallDirection.REJECTED, CallDirection.BLOCKED -> Icons.AutoMirrored.Filled.CallMissed
        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
    }
    val dirColor = when (call.direction) {
        CallDirection.MISSED, CallDirection.REJECTED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .qinHardwareItem(onLongClick = onLongClick, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = call.displayTitle.firstOrNull()?.toString() ?: "#",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                val countSuffix = if (group.count > 1) " (${group.count})" else ""
                Text(
                    text = "${call.displayTitle}$countSuffix",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (call.direction == CallDirection.MISSED) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = dirIcon,
                        contentDescription = call.direction.labelHe,
                        tint = dirColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${call.direction.labelHe} • ${call.formattedTime}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onLongClick, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "אפשרויות",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "חייג",
                tint = Color(0xFF1B873F),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ContactRow(
    contact: ContactEntry,
    highlightRange: IntRange?,
    onLongClick: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .qinHardwareItem(onLongClick = onLongClick, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (contact.isStarred) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "מועדף",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = contact.name.firstOrNull()?.toString() ?: "?",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                val annotatedName = buildAnnotatedString {
                    if (highlightRange != null && highlightRange.first >= 0 && highlightRange.last < contact.name.length) {
                        append(contact.name.substring(0, highlightRange.first))
                        withStyle(
                            SpanStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append(contact.name.substring(highlightRange.first, highlightRange.last + 1))
                        }
                        append(contact.name.substring(highlightRange.last + 1))
                    } else {
                        append(contact.name)
                    }
                }
                Text(
                    text = annotatedName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${contact.typeLabel}: ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = IsraeliNumberHelper.formatForDisplay(contact.phoneNumber),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
            IconButton(onClick = onLongClick, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "אפשרויות",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "חייג",
                tint = Color(0xFF1B873F),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EmptyListMessage(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}