package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.BahrainBank
import com.example.domain.SpeechFormat
import com.example.domain.VoiceLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dinar_voice_prefs")

data class UserSettings(
    val isListeningEnabled: Boolean = true,
    val speechFormat: SpeechFormat = SpeechFormat.DINARS_AND_FILS,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.AUTO,
    val boostVolume: Boolean = true,
    val playChime: Boolean = true,
    val repeatTwice: Boolean = false,
    val speechRate: Float = 0.95f,
    val enabledBankIds: Set<String> = BahrainBank.defaultEnabledIds,
    val filteredNonCreditCount: Int = 0
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LISTENING_ENABLED = booleanPreferencesKey("listening_enabled")
        val SPEECH_FORMAT = stringPreferencesKey("speech_format")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val BOOST_VOLUME = booleanPreferencesKey("boost_volume")
        val PLAY_CHIME = booleanPreferencesKey("play_chime")
        val REPEAT_TWICE = booleanPreferencesKey("repeat_twice")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val ENABLED_BANKS = stringSetPreferencesKey("enabled_banks")
        val FILTERED_COUNT = intPreferencesKey("filtered_count")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            isListeningEnabled = prefs[Keys.LISTENING_ENABLED] ?: true,
            speechFormat = prefs[Keys.SPEECH_FORMAT]?.let { raw ->
                SpeechFormat.entries.firstOrNull { it.name == raw }
            } ?: SpeechFormat.DINARS_AND_FILS,
            voiceLanguage = prefs[Keys.VOICE_LANGUAGE]?.let { raw ->
                VoiceLanguage.entries.firstOrNull { it.name == raw }
            } ?: VoiceLanguage.AUTO,
            boostVolume = prefs[Keys.BOOST_VOLUME] ?: true,
            playChime = prefs[Keys.PLAY_CHIME] ?: true,
            repeatTwice = prefs[Keys.REPEAT_TWICE] ?: false,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 0.95f,
            enabledBankIds = prefs[Keys.ENABLED_BANKS] ?: BahrainBank.defaultEnabledIds,
            filteredNonCreditCount = prefs[Keys.FILTERED_COUNT] ?: 0
        )
    }

    suspend fun getCurrentSettings(): UserSettings = settingsFlow.first()

    suspend fun setListeningEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LISTENING_ENABLED] = enabled }
    }

    suspend fun setSpeechFormat(format: SpeechFormat) {
        context.dataStore.edit { it[Keys.SPEECH_FORMAT] = format.name }
    }

    suspend fun setVoiceLanguage(language: VoiceLanguage) {
        context.dataStore.edit { it[Keys.VOICE_LANGUAGE] = language.name }
    }

    suspend fun setBoostVolume(boost: Boolean) {
        context.dataStore.edit { it[Keys.BOOST_VOLUME] = boost }
    }

    suspend fun setPlayChime(play: Boolean) {
        context.dataStore.edit { it[Keys.PLAY_CHIME] = play }
    }

    suspend fun setRepeatTwice(repeat: Boolean) {
        context.dataStore.edit { it[Keys.REPEAT_TWICE] = repeat }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun toggleBank(bankId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.ENABLED_BANKS] ?: BahrainBank.defaultEnabledIds
            val updated = if (bankId in current) {
                current - bankId
            } else {
                current + bankId
            }
            prefs[Keys.ENABLED_BANKS] = updated
        }
    }

    suspend fun enableAllBanks() {
        context.dataStore.edit { it[Keys.ENABLED_BANKS] = BahrainBank.defaultEnabledIds }
    }

    suspend fun incrementFilteredCount() {
        context.dataStore.edit { prefs ->
            prefs[Keys.FILTERED_COUNT] = (prefs[Keys.FILTERED_COUNT] ?: 0) + 1
        }
    }
}
