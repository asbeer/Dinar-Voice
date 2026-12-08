package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.DinarVoiceApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // Group concatenated multipart SMS PDUs by originating address
        val groupedBySender = linkedMapOf<String, StringBuilder>()
        var latestTimestamp = System.currentTimeMillis()

        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "UNKNOWN"
            val bodyPart = sms.displayMessageBody ?: sms.messageBody ?: ""
            if (sms.timestampMillis > 0L) {
                latestTimestamp = sms.timestampMillis
            }
            groupedBySender.getOrPut(sender) { StringBuilder() }.append(bodyPart)
        }

        val app = context.applicationContext as? DinarVoiceApp ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                for ((sender, bodyBuilder) in groupedBySender) {
                    val fullBody = bodyBuilder.toString()
                    app.creditRepository.processIncomingSms(
                        sender = sender,
                        body = fullBody,
                        timestampMillis = latestTimestamp,
                        isSimulated = false,
                        speakAloud = true
                    )
                }
            } catch (t: Throwable) {
                Log.e("SmsBroadcastReceiver", "Failed processing SMS: ${t.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
