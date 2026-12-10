package com.scamshieldbd.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            return
        }

        val messages = try {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)
        } catch (e: Exception) {
            null
        } ?: return

        if (messages.isEmpty()) return

        val groupedMessages = messages.groupBy { message ->
            message.displayOriginatingAddress
                ?: message.originatingAddress
                ?: "Unknown"
        }

        groupedMessages.forEach { (sender, parts) ->
            val body = parts.joinToString(separator = "") { message ->
                message.messageBody.orEmpty()
            }

            if (body.isBlank()) return@forEach

            val result = ScamDetector.scan(
                rawText = body,
                sender = sender
            )

            ScanHistoryStore.add(
                context = context.applicationContext,
                result = result,
                senderOverride = sender
            )

            if (result.riskScore >= 50) {
                NotificationHelper.showScamAlert(
                    context = context.applicationContext,
                    result = result,
                    sender = sender
                )
            }
        }
    }
}
