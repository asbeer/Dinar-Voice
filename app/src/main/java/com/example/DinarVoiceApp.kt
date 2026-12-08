package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.CreditRepository
import com.example.data.PreferencesRepository
import com.example.tts.VoiceAnnouncer

class DinarVoiceApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var voiceAnnouncer: VoiceAnnouncer
        private set

    lateinit var creditRepository: CreditRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        voiceAnnouncer = VoiceAnnouncer(this)
        creditRepository = CreditRepository(
            dao = database.creditRecordDao(),
            prefs = preferencesRepository,
            voiceAnnouncer = voiceAnnouncer
        )
    }

    override fun onTerminate() {
        voiceAnnouncer.shutdown()
        super.onTerminate()
    }
}
