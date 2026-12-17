package com.qindialer.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.qindialer.app.QinDialerApp
import com.qindialer.app.data.CallLogItem
import com.qindialer.app.data.CallRecordingItem
import com.qindialer.app.data.ContactEntry
import com.qindialer.app.data.GroupedCallLogItem
import com.qindialer.app.data.TelecomContentObserver
import com.qindialer.app.ui.components.EntryActionsDialog
import com.qindialer.app.ui.components.mapPhysicalKeyToDialChar
import com.qindialer.app.ui.screens.MainDialerScreen
import com.qindialer.app.ui.screens.MainTab
import com.qindialer.app.ui.screens.PermissionOnboardingScreen
import com.qindialer.app.ui.screens.RecordingsScreen
import com.qindialer.app.ui.screens.SettingsScreen
import com.qindialer.app.ui.theme.QinDialerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var toneGenerator: ToneGenerator? = null
    private var contentObserver: TelecomContentObserver? = null

    private var hasPermissionsState by mutableStateOf(false)
    private var contactsState by mutableStateOf<List<ContactEntry>>(emptyList())
    private var recentsState by mutableStateOf<List<CallLogItem>>(emptyList())
    private var recordingsState by mutableStateOf<List<CallRecordingItem>>(emptyList())
    private var dialerQueryState by mutableStateOf("")
    private var isDefaultDialerState by mutableStateOf(false)
    private var isBatteryExemptState by mutableStateOf(false)

    private val requiredPermissions = arrayOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.WRITE_CONTACTS,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.WRITE_CALL_LOG,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.ANSWER_PHONE_CALLS,
        Manifest.permission.RECORD_AUDIO
    )

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermissionsState = hasAllPermissions()
        if (hasPermissionsState) {
            contentObserver?.register()
            refreshData()
        }
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshSystemFlags()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        toneGenerator = runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 65) }.getOrNull()
        contentObserver = TelecomContentObserver(contentResolver) {
            if (hasAllPermissions()) refreshData()
        }

        handleIncomingDialIntent(intent)
        hasPermissionsState = hasAllPermissions()
        if (!hasPermissionsState) {
            permissionLauncher.launch(requiredPermissions)
        } else {
            refreshData()
        }
        refreshSystemFlags()

        val app = QinDialerApp.instance

        setContent {
            val fontPreset by app.settingsStore.fontSize.collectAsState()
            val t9Layout by app.settingsStore.t9Layout.collectAsState()
            val dialpadTone by app.settingsStore.dialpadTone.collectAsState()
            val autoRecordCalls by app.settingsStore.autoRecordCalls.collectAsState()
            val vibrateOnConnect by app.settingsStore.vibrateOnConnect.collectAsState()
            val speedDials by app.settingsStore.speedDials.collectAsState()

            var selectedTab by remember { mutableStateOf(MainTab.RECENTS) }
            var isDialpadExpanded by remember { mutableStateOf(false) }
            var showRecordings by remember { mutableStateOf(false) }
            var activeRecentDialog by remember { mutableStateOf<GroupedCallLogItem?>(null) }
            var activeContactDialog by remember { mutableStateOf<ContactEntry?>(null) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(showRecordings) {
                if (showRecordings) {
                    recordingsState = app.recordingsRepository.loadRecordings()
                }
            }

            QinDialerTheme(fontPreset = fontPreset) {
                if (!hasPermissionsState) {
                    PermissionOnboardingScreen(
                        onGrantClick = { permissionLauncher.launch(requiredPermissions) }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onPreviewKeyEvent { ev ->
                                val nk = ev.nativeKeyEvent
                                if (nk.action == KeyEvent.ACTION_DOWN && nk.isLongPress) {
                                    if (selectedTab != MainTab.SETTINGS && !showRecordings) {
                                        if (tryHandleSpeedDialHold(nk.keyCode)) {
                                            return@onPreviewKeyEvent true
                                        }
                                    }
                                }
                                if (nk.action == KeyEvent.ACTION_DOWN && nk.repeatCount == 0) {
                                    val dialChar = if (selectedTab != MainTab.SETTINGS && !showRecordings) {
                                        mapPhysicalKeyToDialChar(nk.keyCode)
                                    } else null

                                    if (dialChar != null) {
                                        if (dialpadTone) playKeyTone(dialChar)
                                        dialerQueryState += dialChar
                                        return@onPreviewKeyEvent true
                                    }

                                    when (nk.keyCode) {
                                        KeyEvent.KEYCODE_DEL -> {
                                            if (dialerQueryState.isNotEmpty()) {
                                                dialerQueryState = dialerQueryState.dropLast(1)
                                                return@onPreviewKeyEvent true
                                            }
                                        }
                                        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ENDCALL -> {
                                            if (showRecordings) {
                                                showRecordings = false
                                                return@onPreviewKeyEvent true
                                            }
                                            if (dialerQueryState.isNotEmpty()) {
                                                dialerQueryState = dialerQueryState.dropLast(1)
                                                return@onPreviewKeyEvent true
                                            }
                                            if (isDialpadExpanded) {
                                                isDialpadExpanded = false
                                                return@onPreviewKeyEvent true
                                            }
                                        }
                                        KeyEvent.KEYCODE_CALL -> {
                                            if (dialerQueryState.isNotBlank()) {
                                                placeCall(dialerQueryState)
                                                return@onPreviewKeyEvent true
                                            }
                                        }
                                    }
                                }
                                false
                            }
                    ) {
                        if (showRecordings) {
                            RecordingsScreen(
                                recordings = recordingsState,
                                onDelete = { item ->
                                    scope.launch {
                                        app.recordingsRepository.deleteRecording(item.uri)
                                        recordingsState = app.recordingsRepository.loadRecordings()
                                    }
                                },
                                onBack = { showRecordings = false }
                            )
                        } else {
                            MainDialerScreen(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it },
                                dialerQuery = dialerQueryState,
                                isDialpadExpanded = isDialpadExpanded,
                                onExpandDialpad = { isDialpadExpanded = it },
                                onDigitAppend = { ch ->
                                    if (dialpadTone) ch.firstOrNull()?.let(::playKeyTone)
                                    dialerQueryState += ch
                                },
                                onDigitLongPress = { digit ->
                                    when (digit) {
                                        "0" -> dialerQueryState += "+"
                                        "1" -> placeCall(app.settingsStore.voicemailNumber.value)
                                        else -> {
                                            val keyNum = digit.toIntOrNull()
                                            val target = keyNum?.let { speedDials[it]?.number }
                                            if (!target.isNullOrBlank()) {
                                                placeCall(target)
                                            }
                                        }
                                    }
                                },
                                onBackspace = {
                                    if (dialerQueryState.isNotEmpty()) {
                                        dialerQueryState = dialerQueryState.dropLast(1)
                                    }
                                },
                                onPlaceCall = { number -> placeCall(number) },
                                onSaveNumberToContacts = ::saveNumberToContacts,
                                onOpenRecentActions = { activeRecentDialog = it },
                                onOpenContactActions = { activeContactDialog = it },
                                recentCalls = recentsState,
                                contacts = contactsState,
                                t9Layout = t9Layout,
                                needsDefaultDialer = !isDefaultDialerState,
                                needsBatteryExemption = !isBatteryExemptState,
                                onRequestDefaultDialer = ::requestDefaultDialerRole,
                                onRequestBatteryExemption = ::requestIgnoreBatteryOptimizations,
                                settingsContent = {
                                    SettingsScreen(
                                        fontPreset = fontPreset,
                                        onFontPresetChange = app.settingsStore::setFontSize,
                                        t9Layout = t9Layout,
                                        onT9LayoutChange = app.settingsStore::setT9Layout,
                                        dialpadTone = dialpadTone,
                                        onDialpadToneChange = app.settingsStore::setDialpadTone,
                                        autoRecordCalls = autoRecordCalls,
                                        onAutoRecordChange = app.settingsStore::setAutoRecordCalls,
                                        vibrateOnConnect = vibrateOnConnect,
                                        onVibrateConnectChange = app.settingsStore::setVibrateOnConnect,
                                        speedDials = speedDials,
                                        contacts = contactsState,
                                        onAssignSpeedDial = { key, c ->
                                            app.settingsStore.assignSpeedDial(key, c.name, c.phoneNumber)
                                        },
                                        onClearSpeedDial = app.settingsStore::clearSpeedDial,
                                        isDefaultDialer = isDefaultDialerState,
                                        isBatteryExempt = isBatteryExemptState,
                                        onRequestDefaultDialer = ::requestDefaultDialerRole,
                                        onRequestBatteryExemption = ::requestIgnoreBatteryOptimizations,
                                        onOpenRecordings = { showRecordings = true }
                                    )
                                }
                            )
                        }

                        activeRecentDialog?.let { group ->
                            val call = group.latest
                            EntryActionsDialog(
                                title = call.displayTitle,
                                phoneNumber = call.number,
                                showSaveContact = call.cachedName.isNullOrBlank(),
                                showDeleteCallLog = true,
                                onCall = { placeCall(call.number) },
                                onSaveContact = { saveNumberToContacts(call.number) },
                                onCopyNumber = { copyToClipboard(call.number) },
                                onDeleteCallLog = {
                                    scope.launch {
                                        app.callLogRepository.deleteCallLogEntries(group.allIds)
                                        refreshData()
                                    }
                                },
                                onDismiss = { activeRecentDialog = null }
                            )
                        }

                        activeContactDialog?.let { contact ->
                            EntryActionsDialog(
                                title = contact.name,
                                phoneNumber = contact.phoneNumber,
                                showSaveContact = false,
                                showDeleteCallLog = false,
                                onCall = { placeCall(contact.phoneNumber) },
                                onSaveContact = {},
                                onCopyNumber = { copyToClipboard(contact.phoneNumber) },
                                onDeleteCallLog = {},
                                onDismiss = { activeContactDialog = null }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (hasAllPermissions()) contentObserver?.register()
    }

    override fun onStop() {
        contentObserver?.unregister()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        hasPermissionsState = hasAllPermissions()
        refreshSystemFlags()
        if (hasPermissionsState) refreshData()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingDialIntent(intent)
    }

    override fun onDestroy() {
        toneGenerator?.release()
        toneGenerator = null
        super.onDestroy()
    }

    private fun tryHandleSpeedDialHold(keyCode: Int): Boolean {
        val digit = mapPhysicalKeyToDialChar(keyCode)?.digitToIntOrNull() ?: return false
        val store = QinDialerApp.instance.settingsStore
        val targetNumber = when (digit) {
            1 -> store.voicemailNumber.value
            in 2..9 -> store.speedDials.value[digit]?.number
            else -> null
        } ?: return false

        if (dialerQueryState == digit.toString()) {
            dialerQueryState = ""
            placeCall(targetNumber)
            return true
        }
        return false
    }

    private fun handleIncomingDialIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "tel") {
            dialerQueryState = data.schemeSpecificPart.orEmpty()
        }
    }

    private fun hasAllPermissions(): Boolean = requiredPermissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun refreshData() {
        val app = QinDialerApp.instance
        lifecycleScope.launch {
            contactsState = app.contactsRepository.loadContacts()
            recentsState = app.callLogRepository.loadRecentCalls()
        }
    }

    private fun refreshSystemFlags() {
        val telecom = getSystemService(TelecomManager::class.java)
        isDefaultDialerState = telecom?.defaultDialerPackage == packageName

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        isBatteryExemptState = pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun requestDefaultDialerRole() {
        val roleManager = getSystemService(RoleManager::class.java) ?: return
        if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
        ) {
            roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        }
    }

    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOptimizations() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }
    }

    private fun saveNumberToContacts(phoneNumber: String) {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, phoneNumber)
        }
        runCatching { startActivity(intent) }
    }

    private fun copyToClipboard(text: String) {
        val cm = getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("phone", text))
        Toast.makeText(this, "המספר הועתק", Toast.LENGTH_SHORT).show()
    }

    @SuppressLint("MissingPermission")
    private fun placeCall(rawNumber: String) {
        val number = rawNumber.trim()
        if (number.isEmpty()) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CALL_PHONE))
            return
        }
        val telecom = getSystemService(TelecomManager::class.java)
        val uri = Uri.fromParts("tel", number, null)
        telecom?.placeCall(uri, Bundle())
    }

    private fun playKeyTone(ch: Char) {
        val tone = when (ch) {
            '0' -> ToneGenerator.TONE_DTMF_0
            '1' -> ToneGenerator.TONE_DTMF_1
            '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3
            '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5
            '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7
            '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        toneGenerator?.startTone(tone, 80)
    }
}