package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DinarVoiceApp
import com.example.data.CreditRecordEntity
import com.example.data.UserSettings
import com.example.domain.BahrainBankSmsParser
import com.example.domain.SmsParseResult
import com.example.domain.SpeechFormat
import com.example.domain.VoiceLanguage
import com.example.service.VoiceMonitorService
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface TestLabOutcome {
    data object Idle : TestLabOutcome
    data class Spoken(
        val bankName: String,
        val formattedBhd: String,
        val spokenPhrase: String
    ) : TestLabOutcome
    data class Ignored(val reason: String) : TestLabOutcome
}

data class MainUiState(
    val settings: UserSettings = UserSettings(),
    val credits: List<CreditRecordEntity> = emptyList(),
    val todayTotalFormatted: String = "0.000",
    val todayCount: Int = 0,
    val isSpeaking: Boolean = false,
    val ttsReady: Boolean = false,
    val testOutcome: TestLabOutcome = TestLabOutcome.Idle,
    val statusMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DinarVoiceApp
    private val repo = app.creditRepository
    private val announcer = app.voiceAnnouncer

    private val testOutcome = MutableStateFlow<TestLabOutcome>(TestLabOutcome.Idle)
    private val statusMessage = MutableStateFlow<String?>(null)

    private val baseFlow = combine(
        repo.settingsFlow,
        repo.allCredits,
        repo.todayTotalFils(),
        repo.todayCount(),
        announcer.isSpeaking
    ) { settings, credits, todayFils, todayCount, speaking ->
        BaseState(settings, credits, todayFils, todayCount, speaking)
    }

    val uiState: StateFlow<MainUiState> = combine(
        baseFlow,
        announcer.ttsReady,
        testOutcome,
        statusMessage
    ) { base, ttsReady, outcome, message ->
        val totalBhd = BigDecimal(base.todayFils).movePointLeft(3)
        MainUiState(
            settings = base.settings,
            credits = base.credits,
            todayTotalFormatted = BahrainBankSmsParser.formatBhdDisplay(totalBhd),
            todayCount = base.todayCount,
            isSpeaking = base.speaking,
            ttsReady = ttsReady,
            testOutcome = outcome,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    private data class BaseState(
        val settings: UserSettings,
        val credits: List<CreditRecordEntity>,
        val todayFils: Long,
        val todayCount: Int,
        val speaking: Boolean
    )

    fun setListeningEnabled(enabled: Boolean, hasSmsPermission: Boolean) {
        viewModelScope.launch {
            repo.setListeningEnabled(enabled)
            if (enabled && hasSmsPermission) {
                runCatching { VoiceMonitorService.start(app) }
            } else {
                runCatching { VoiceMonitorService.stop(app) }
            }
        }
    }

    fun syncForegroundService(hasSmsPermission: Boolean) {
        viewModelScope.launch {
            val current = uiState.value.settings.isListeningEnabled
            if (current && hasSmsPermission) {
                runCatching { VoiceMonitorService.start(app) }
            }
        }
    }

    fun runSimulatedSms(sender: String, body: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repo.processIncomingSms(
                    sender = sender,
                    body = body,
                    timestampMillis = System.currentTimeMillis(),
                    isSimulated = true,
                    speakAloud = true
                )
            }
            val currentSettings = uiState.value.settings
            testOutcome.value = when (result) {
                is SmsParseResult.CreditDetected -> {
                    val (spoken, _) = BahrainBankSmsParser.buildSpokenText(
                        amountBhd = result.amountBhd,
                        format = currentSettings.speechFormat,
                        voiceLanguage = currentSettings.voiceLanguage,
                        isArabicSms = result.isArabicSms
                    )
                    TestLabOutcome.Spoken(
                        bankName = result.bank.displayName,
                        formattedBhd = result.formattedAmount,
                        spokenPhrase = spoken
                    )
                }
                is SmsParseResult.Ignored -> TestLabOutcome.Ignored(result.reason)
            }
        }
    }

    fun clearTestOutcome() {
        testOutcome.value = TestLabOutcome.Idle
    }

    fun scanRecentInbox() {
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                repo.scanRecentInboxSms(app.contentResolver)
            }
            statusMessage.value = if (imported > 0) {
                "Imported $imported Bahrain bank credit(s) from SMS inbox"
            } else {
                "No new Bahrain bank credit SMS found in recent inbox"
            }
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun replayRecord(record: CreditRecordEntity) {
        viewModelScope.launch {
            repo.replayRecord(record)
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteRecord(id)
        }
    }

    fun clearAllRecords() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearAllRecords()
        }
    }

    fun speakSampleVoice() {
        viewModelScope.launch {
            repo.speakSampleVoice()
        }
    }

    fun setSpeechFormat(format: SpeechFormat) {
        viewModelScope.launch { repo.setSpeechFormat(format) }
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        viewModelScope.launch { repo.setVoiceLanguage(language) }
    }

    fun setBoostVolume(boost: Boolean) {
        viewModelScope.launch { repo.setBoostVolume(boost) }
    }

    fun setPlayChime(play: Boolean) {
        viewModelScope.launch { repo.setPlayChime(play) }
    }

    fun setRepeatTwice(repeat: Boolean) {
        viewModelScope.launch { repo.setRepeatTwice(repeat) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { repo.setSpeechRate(rate) }
    }

    fun toggleBank(bankId: String) {
        viewModelScope.launch { repo.toggleBank(bankId) }
    }

    fun enableAllBanks() {
        viewModelScope.launch { repo.enableAllBanks() }
    }
}
