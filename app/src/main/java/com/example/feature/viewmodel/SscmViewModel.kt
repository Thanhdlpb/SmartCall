package com.example.feature.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.LocaleHelper
import com.example.core.common.LocalizedLabels
import com.example.core.data.repository.SscmRepository
import com.example.core.database.entity.AppSettingsEntity
import com.example.core.database.entity.BlocklistEntity
import com.example.core.database.entity.CallScreeningEventEntity
import com.example.core.database.entity.DatabaseSyncEntity
import com.example.core.database.entity.UserRuleEntity
import com.example.core.database.entity.WhitelistEntity
import com.example.core.domain.model.BlockingMode
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.LookupResult
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.ScreeningDecision
import com.example.core.domain.model.UserRuleType
import com.example.core.domain.model.WhitelistTrustType
import com.example.core.security.BackupManager
import com.example.core.telephony.SamsungCompatibilityStatus
import com.example.core.telephony.SamsungDeviceCompatibilityHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DashboardStatsUiState(
    val totalScreened: Int = 0,
    val spamDetected: Int = 0,
    val callsBlocked: Int = 0,
    val trustedCount: Int = 0,
    val reputationCount: Int = 0
)

sealed interface LookupUiState {
    data object Idle : LookupUiState
    data object Loading : LookupUiState
    data class Success(val result: LookupResult) : LookupUiState
    data class Error(val message: String) : LookupUiState
}

class SscmViewModel(
    private val appContext: Context,
    private val repository: SscmRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    private fun localizedCtx(): Context = LocaleHelper.wrapContext(appContext)

    private val _selectedLanguage = MutableStateFlow(LocaleHelper.getPersistedLanguage(appContext))

    val settings: StateFlow<AppSettingsEntity> = combine(
        repository.settingsFlow,
        _selectedLanguage
    ) { dbSettings, activeLang ->
        dbSettings.copy(languageCode = activeLang)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettingsEntity(languageCode = _selectedLanguage.value)
    )

    val recentEvents: StateFlow<List<CallScreeningEventEntity>> = repository.recentEventsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestAlerts: StateFlow<List<CallScreeningEventEntity>> = repository.latestAlertsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blocklist: StateFlow<List<BlocklistEntity>> = repository.blocklistFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val whitelist: StateFlow<List<WhitelistEntity>> = repository.whitelistFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rules: StateFlow<List<UserRuleEntity>> = repository.rulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncLogs: StateFlow<List<DatabaseSyncEntity>> = repository.syncLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<DashboardStatsUiState> = combine(
        repository.totalScreenedFlow,
        repository.spamDetectedCountFlow,
        repository.blockedCountFlow,
        repository.whitelistCountFlow,
        repository.reputationCountFlow
    ) { total, spam, blocked, trusted, rep ->
        DashboardStatsUiState(
            totalScreened = total,
            spamDetected = spam,
            callsBlocked = blocked,
            trustedCount = trusted,
            reputationCount = rep
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStatsUiState())

    private val _compatibilityStatus = MutableStateFlow<SamsungCompatibilityStatus?>(null)
    val compatibilityStatus: StateFlow<SamsungCompatibilityStatus?> = _compatibilityStatus.asStateFlow()

    private val _lookupState = MutableStateFlow<LookupUiState>(LookupUiState.Idle)
    val lookupState: StateFlow<LookupUiState> = _lookupState.asStateFlow()

    private val _dryRunDecision = MutableStateFlow<ScreeningDecision?>(null)
    val dryRunDecision: StateFlow<ScreeningDecision?> = _dryRunDecision.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun refreshDeviceCompatibility(context: Context) {
        _compatibilityStatus.value = SamsungDeviceCompatibilityHelper.inspectStatus(context)
    }

    fun setLanguage(languageCode: String) {
        val normalized = if (languageCode == LocaleHelper.LANG_EN) LocaleHelper.LANG_EN else LocaleHelper.LANG_VI
        _selectedLanguage.value = normalized
        LocaleHelper.applyAppLocale(appContext, normalized)
        viewModelScope.launch {
            repository.updateSettings { it.copy(languageCode = normalized) }
        }
    }

    fun toggleMasterProtection(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(protectionEnabled = enabled) }
        }
    }

    fun updateBlockingMode(mode: BlockingMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(blockingMode = mode) }
        }
    }

    fun updateSensitivity(value: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(sensitivityLevel = value.coerceIn(0.3f, 0.9f)) }
        }
    }

    fun updateSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun runDryScreeningTest(rawNumber: String) {
        viewModelScope.launch {
            val decision = repository.screenIncomingCall(rawNumber, recordEvent = true)
            _dryRunDecision.value = decision
        }
    }

    fun lookupNumber(rawNumber: String, queryExternal: Boolean) {
        val ctx = localizedCtx()
        if (rawNumber.isBlank()) {
            _lookupState.value = LookupUiState.Error(ctx.getString(R.string.msg_enter_phone_number))
            return
        }
        viewModelScope.launch {
            _lookupState.value = LookupUiState.Loading
            try {
                val res = repository.lookupNumber(rawNumber, allowExternalQuery = queryExternal)
                _lookupState.value = LookupUiState.Success(res)
            } catch (e: Exception) {
                _lookupState.value = LookupUiState.Error(
                    LocalizedLabels.resolveExceptionMessage(ctx, e, R.string.msg_lookup_failed)
                )
            }
        }
    }

    fun addBlocklist(
        numberOrPrefix: String,
        isPrefix: Boolean,
        label: String,
        groupName: String? = null,
        reason: String? = null,
        durationHours: Int? = null
    ) {
        viewModelScope.launch {
            val ctx = localizedCtx()
            val res = repository.addBlocklistEntry(
                rawOrPrefix = numberOrPrefix,
                isPrefix = isPrefix,
                label = label,
                groupName = groupName ?: ctx.getString(R.string.group_custom),
                reason = reason ?: ctx.getString(R.string.reason_manual_block),
                durationHours = durationHours
            )
            res.onSuccess {
                _messages.tryEmit(ctx.getString(R.string.msg_added_blocklist))
            }.onFailure { err ->
                _messages.tryEmit(LocalizedLabels.resolveExceptionMessage(ctx, err, R.string.msg_invalid_phone_format))
            }
        }
    }

    fun removeBlocklistItems(ids: List<Long>) {
        viewModelScope.launch {
            repository.removeBlocklistByIds(ids)
            _messages.tryEmit(localizedCtx().getString(R.string.msg_removed_blocklist, ids.size))
        }
    }

    fun unblockNumber(number: String) {
        viewModelScope.launch {
            repository.removeBlocklistByNumber(number)
            _messages.tryEmit(localizedCtx().getString(R.string.msg_unblocked, number))
        }
    }

    fun addWhitelist(
        rawNumber: String,
        displayName: String,
        trustType: WhitelistTrustType = WhitelistTrustType.CUSTOM
    ) {
        viewModelScope.launch {
            val ctx = localizedCtx()
            val res = repository.addWhitelistEntry(rawNumber, displayName, trustType)
            res.onSuccess {
                _messages.tryEmit(ctx.getString(R.string.msg_added_whitelist))
            }.onFailure { err ->
                _messages.tryEmit(LocalizedLabels.resolveExceptionMessage(ctx, err, R.string.msg_invalid_phone_format))
            }
        }
    }

    fun removeWhitelistItems(ids: List<Long>) {
        viewModelScope.launch {
            repository.removeWhitelistByIds(ids)
            _messages.tryEmit(localizedCtx().getString(R.string.msg_removed_whitelist, ids.size))
        }
    }

    fun importPickedContact(context: Context, contactUri: Uri) {
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = context.contentResolver
                    var name = ""
                    var number = ""
                    cr.query(contactUri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                            if (nameIdx >= 0) name = cursor.getString(nameIdx).orEmpty()
                            val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                            val hasPhoneIdx = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)
                            val id = if (idIdx >= 0) cursor.getString(idIdx) else null
                            val hasPhone = if (hasPhoneIdx >= 0) cursor.getInt(hasPhoneIdx) > 0 else false
                            if (id != null && hasPhone) {
                                cr.query(
                                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                    null,
                                    "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                    arrayOf(id),
                                    null
                                )?.use { phoneCursor ->
                                    if (phoneCursor.moveToFirst()) {
                                        val numIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                        if (numIdx >= 0) number = phoneCursor.getString(numIdx).orEmpty()
                                    }
                                }
                            }
                        }
                    }
                    name to number
                }.getOrNull()
            }
            if (imported != null && imported.second.isNotBlank()) {
                addWhitelist(imported.second, imported.first, WhitelistTrustType.TRUSTED_CONTACT)
            } else {
                _messages.tryEmit(localizedCtx().getString(R.string.msg_contact_import_failed))
            }
        }
    }

    fun submitSpamReport(rawNumber: String, category: CallerCategory, comment: String) {
        viewModelScope.launch {
            val ctx = localizedCtx()
            val res = repository.submitCommunityReport(rawNumber, category, comment)
            res.onSuccess { status ->
                _messages.tryEmit(ctx.getString(R.string.msg_report_recorded, LocalizedLabels.formatReportStatus(ctx, status)))
                lookupNumber(rawNumber, queryExternal = false)
            }.onFailure { err ->
                _messages.tryEmit(LocalizedLabels.resolveExceptionMessage(ctx, err, R.string.msg_report_failed))
            }
        }
    }

    fun reportFalsePositive(eventId: Long?, rawNumber: String) {
        viewModelScope.launch {
            val ctx = localizedCtx()
            repository.reportFalsePositive(eventId, rawNumber, note = ctx.getString(R.string.note_user_reported_safe))
            _messages.tryEmit(ctx.getString(R.string.msg_false_positive_updated))
        }
    }

    fun addCustomRule(name: String, type: UserRuleType, pattern: String, action: RuleAction) {
        viewModelScope.launch {
            val ctx = localizedCtx()
            val res = repository.addCustomRule(name, type, pattern, action)
            res.onSuccess { _messages.tryEmit(ctx.getString(R.string.msg_rule_saved)) }
                .onFailure { err ->
                    _messages.tryEmit(LocalizedLabels.resolveExceptionMessage(ctx, err, R.string.msg_invalid_rule))
                }
        }
    }

    fun toggleRule(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.toggleRule(id, enabled) }
    }

    fun deleteRule(id: Long) {
        viewModelScope.launch { repository.deleteRule(id) }
    }

    fun deleteEvent(id: Long) {
        viewModelScope.launch { repository.deleteEvent(id) }
    }

    suspend fun exportBackupJson(): String {
        val json = backupManager.exportToJson()
        _messages.tryEmit(localizedCtx().getString(R.string.msg_backup_exported))
        return json
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val ctx = localizedCtx()
            val result = backupManager.importFromJson(rawJson)
            result.onSuccess { summary ->
                _messages.tryEmit(
                    ctx.getString(
                        R.string.msg_backup_imported,
                        summary.importedBlocklist,
                        summary.importedWhitelist,
                        summary.importedRules
                    )
                )
            }.onFailure { err ->
                _messages.tryEmit(LocalizedLabels.resolveExceptionMessage(ctx, err, R.string.msg_import_failed))
            }
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            backupManager.deleteAllUserData()
            _dryRunDecision.value = null
            _lookupState.value = LookupUiState.Idle
            _messages.tryEmit(localizedCtx().getString(R.string.msg_all_data_deleted))
        }
    }

    fun triggerSyncNow() {
        viewModelScope.launch {
            repository.runMaintenanceAndSync()
            _messages.tryEmit(localizedCtx().getString(R.string.msg_sync_completed))
        }
    }

    class Factory(
        private val appContext: Context,
        private val repository: SscmRepository,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SscmViewModel(appContext.applicationContext, repository, backupManager) as T
        }
    }
}
