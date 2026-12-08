package com.example.data

import android.content.ContentResolver
import android.provider.Telephony
import android.util.Log
import com.example.domain.BahrainBankSmsParser
import com.example.domain.SmsParseResult
import com.example.tts.VoiceAnnouncer
import java.security.MessageDigest
import java.util.Calendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class CreditRepository(
    private val dao: CreditRecordDao,
    private val prefs: PreferencesRepository,
    private val voiceAnnouncer: VoiceAnnouncer
) {

    val allCredits: Flow<List<CreditRecordEntity>> = dao.getAllCredits()
    val settingsFlow: Flow<UserSettings> = prefs.settingsFlow
    val isSpeaking: Flow<Boolean> = voiceAnnouncer.isSpeaking

    fun todayTotalFils(): Flow<Long> = dao.getTodayTotalFils(startOfTodayMillis())

    fun todayCount(): Flow<Int> = dao.getTodayCount(startOfTodayMillis())

    suspend fun processIncomingSms(
        sender: String,
        body: String,
        timestampMillis: Long = System.currentTimeMillis(),
        isSimulated: Boolean = false,
        speakAloud: Boolean = true
    ): SmsParseResult {
        val settings = prefs.getCurrentSettings()
        if (!isSimulated && !settings.isListeningEnabled) {
            return SmsParseResult.Ignored("Voice reader is currently paused")
        }

        val result = BahrainBankSmsParser.parse(
            sender = sender,
            body = body,
            enabledBankIds = settings.enabledBankIds
        )

        return when (result) {
            is SmsParseResult.Ignored -> {
                if (!isSimulated) {
                    prefs.incrementFilteredCount()
                }
                result
            }
            is SmsParseResult.CreditDetected -> {
                val (spokenText, useArabic) = BahrainBankSmsParser.buildSpokenText(
                    amountBhd = result.amountBhd,
                    format = settings.speechFormat,
                    voiceLanguage = settings.voiceLanguage,
                    isArabicSms = result.isArabicSms
                )

                val amountFils = result.amountBhd.movePointRight(3).toLong()
                val dedupKey = computeDedupKey(sender, body, timestampMillis, isSimulated)
                val alreadyExists = if (!isSimulated) dao.existsByDedupKey(dedupKey) else false

                if (!alreadyExists) {
                    val entity = CreditRecordEntity(
                        bankId = result.bank.id,
                        bankShortName = result.bank.shortCode,
                        sender = result.sender,
                        amountFils = amountFils,
                        formattedAmount = result.formattedAmount,
                        spokenPhrase = spokenText,
                        rawSnippet = result.rawSnippet,
                        timestampMillis = timestampMillis,
                        isSimulated = isSimulated,
                        dedupKey = dedupKey
                    )
                    dao.insert(entity)
                }

                if (speakAloud && (!alreadyExists || isSimulated)) {
                    voiceAnnouncer.speakReceivedAmount(
                        text = spokenText,
                        isArabic = useArabic,
                        speechRate = settings.speechRate,
                        boostVolume = settings.boostVolume,
                        playChime = settings.playChime,
                        repeatTwice = settings.repeatTwice
                    )
                }

                result
            }
        }
    }

    suspend fun replayRecord(record: CreditRecordEntity) {
        val settings = prefs.getCurrentSettings()
        val amountBhd = java.math.BigDecimal(record.amountFils).movePointLeft(3)
        val isArabicSms = record.rawSnippet.any { it in '\u0600'..'\u06FF' }
        val (spokenText, useArabic) = BahrainBankSmsParser.buildSpokenText(
            amountBhd = amountBhd,
            format = settings.speechFormat,
            voiceLanguage = settings.voiceLanguage,
            isArabicSms = isArabicSms
        )
        voiceAnnouncer.speakReceivedAmount(
            text = spokenText,
            isArabic = useArabic,
            speechRate = settings.speechRate,
            boostVolume = settings.boostVolume,
            playChime = settings.playChime,
            repeatTwice = settings.repeatTwice
        )
    }

    suspend fun speakSampleVoice() {
        val settings = prefs.getCurrentSettings()
        val sampleAmount = java.math.BigDecimal("25.500")
        val (spokenText, useArabic) = BahrainBankSmsParser.buildSpokenText(
            amountBhd = sampleAmount,
            format = settings.speechFormat,
            voiceLanguage = settings.voiceLanguage,
            isArabicSms = false
        )
        voiceAnnouncer.speakReceivedAmount(
            text = spokenText,
            isArabic = useArabic,
            speechRate = settings.speechRate,
            boostVolume = settings.boostVolume,
            playChime = settings.playChime,
            repeatTwice = settings.repeatTwice
        )
    }

    /**
     * Scans recent device SMS inbox messages (last 60 messages) for Bahrain bank credits
     * that aren't logged yet. Requires READ_SMS permission.
     */
    suspend fun scanRecentInboxSms(contentResolver: ContentResolver): Int {
        var importedCount = 0
        val settings = prefs.getCurrentSettings()
        try {
            val projection = arrayOf(
                Telephony.Sms.Inbox.ADDRESS,
                Telephony.Sms.Inbox.BODY,
                Telephony.Sms.Inbox.DATE
            )
            contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.Inbox.DATE} DESC"
            )?.use { cursor ->
                val addressIdx = cursor.getColumnIndex(Telephony.Sms.Inbox.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.Inbox.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.Inbox.DATE)
                var checked = 0
                while (cursor.moveToNext() && checked < 60) {
                    checked++
                    val sender = if (addressIdx >= 0) cursor.getString(addressIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()

                    val parsed = BahrainBankSmsParser.parse(sender, body, settings.enabledBankIds)
                    if (parsed is SmsParseResult.CreditDetected) {
                        val dedupKey = computeDedupKey(sender, body, date, isSimulated = false)
                        if (!dao.existsByDedupKey(dedupKey)) {
                            val (spokenText, _) = BahrainBankSmsParser.buildSpokenText(
                                amountBhd = parsed.amountBhd,
                                format = settings.speechFormat,
                                voiceLanguage = settings.voiceLanguage,
                                isArabicSms = parsed.isArabicSms
                            )
                            dao.insert(
                                CreditRecordEntity(
                                    bankId = parsed.bank.id,
                                    bankShortName = parsed.bank.shortCode,
                                    sender = parsed.sender,
                                    amountFils = parsed.amountBhd.movePointRight(3).toLong(),
                                    formattedAmount = parsed.formattedAmount,
                                    spokenPhrase = spokenText,
                                    rawSnippet = parsed.rawSnippet,
                                    timestampMillis = date,
                                    isSimulated = false,
                                    dedupKey = dedupKey
                                )
                            )
                            importedCount++
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e("CreditRepository", "Error scanning SMS inbox: ${t.message}")
        }
        return importedCount
    }

    suspend fun deleteRecord(id: Long) = dao.deleteById(id)

    suspend fun clearAllRecords() = dao.clearAll()

    suspend fun setListeningEnabled(enabled: Boolean) = prefs.setListeningEnabled(enabled)
    suspend fun setSpeechFormat(format: com.example.domain.SpeechFormat) = prefs.setSpeechFormat(format)
    suspend fun setVoiceLanguage(lang: com.example.domain.VoiceLanguage) = prefs.setVoiceLanguage(lang)
    suspend fun setBoostVolume(boost: Boolean) = prefs.setBoostVolume(boost)
    suspend fun setPlayChime(play: Boolean) = prefs.setPlayChime(play)
    suspend fun setRepeatTwice(repeat: Boolean) = prefs.setRepeatTwice(repeat)
    suspend fun setSpeechRate(rate: Float) = prefs.setSpeechRate(rate)
    suspend fun toggleBank(bankId: String) = prefs.toggleBank(bankId)
    suspend fun enableAllBanks() = prefs.enableAllBanks()

    private fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun computeDedupKey(
        sender: String,
        body: String,
        timestampMillis: Long,
        isSimulated: Boolean
    ): String {
        if (isSimulated) {
            return "sim_${System.nanoTime()}"
        }
        val secondBucket = timestampMillis / 10000L
        val raw = "${sender.trim().uppercase()}|${body.trim()}|$secondBucket"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
