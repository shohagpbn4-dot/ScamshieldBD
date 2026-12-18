package com.scamshieldbd.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

class ChatNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val DEDUP_WINDOW_MS = 10 * 60 * 1000L
        private const val MAX_CACHE_ENTRIES = 150
        private const val HISTORY_LOG_MIN_SCORE = 20

        val SUPPORTED_CHAT_APPS: Map<String, String> = mapOf(
            "com.whatsapp" to "WhatsApp",
            "com.whatsapp.w4b" to "WhatsApp Business",
            "com.facebook.orca" to "Messenger",
            "com.facebook.mlite" to "Messenger Lite",
            "org.telegram.messenger" to "Telegram",
            "org.telegram.messenger.web" to "Telegram",
            "org.thunderdog.challegram" to "Telegram X",
            "com.imo.android.imoim" to "imo",
            "com.imo.android.imoimbeta" to "imo",
            "com.imo.android.imoimhd" to "imo",
            "com.imo.android.imoimlite" to "imo",
            "com.viber.voip" to "Viber",
            "com.instagram.android" to "Instagram"
        )

        private val summaryCountRegex = Regex(
            """^\d+\s+(new\s+)?messages?(\s+from\s+\d+\s+chats?)?$""",
            RegexOption.IGNORE_CASE
        )

        private val ignoredExactPhrases = setOf(
            "checking for new messages",
            "whatsapp web is currently active",
            "whatsapp web",
            "chat heads active",
            "bubbles active",
            "running in background",
            "incoming voice call",
            "incoming video call",
            "ongoing voice call",
            "ongoing video call",
            "missed voice call",
            "missed video call",
            "you have new messages",
            "new message",
            "new messages",
            "নতুন মেসেজ"
        )

        private val recentFingerprints = LinkedHashMap<String, Long>()

        @Synchronized
        private fun shouldScanNow(fingerprint: String, nowMs: Long): Boolean {
            val iterator = recentFingerprints.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (nowMs - entry.value > DEDUP_WINDOW_MS) {
                    iterator.remove()
                }
            }

            val previousTimestamp = recentFingerprints[fingerprint]
            if (previousTimestamp != null && nowMs - previousTimestamp <= DEDUP_WINDOW_MS) {
                return false
            }

            recentFingerprints[fingerprint] = nowMs
            while (recentFingerprints.size > MAX_CACHE_ENTRIES) {
                val eldestKey = recentFingerprints.keys.firstOrNull() ?: break
                recentFingerprints.remove(eldestKey)
            }
            return true
        }

        private fun isIgnoredPlaceholder(text: String): Boolean {
            val normalized = text.trim().lowercase()
            if (normalized.isEmpty()) return true
            if (normalized in ignoredExactPhrases) return true
            if (summaryCountRegex.matches(normalized)) return true
            return false
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val packageName = statusBarNotification.packageName ?: return

        if (packageName == applicationContext.packageName) return

        val appLabel = SUPPORTED_CHAT_APPS[packageName] ?: return
        val notification = statusBarNotification.notification ?: return

        val flags = notification.flags
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val category = notification.category
        if (
            category == Notification.CATEGORY_CALL ||
            category == Notification.CATEGORY_SERVICE ||
            category == Notification.CATEGORY_PROGRESS ||
            category == Notification.CATEGORY_SYSTEM
        ) {
            return
        }

        val extracted = extractMessagePayload(notification) ?: return
        val cleanBody = extracted.body.trim()

        if (cleanBody.isBlank() || isIgnoredPlaceholder(cleanBody)) return

        val cleanSender = extracted.sender
            ?.trim()
            ?.takeIf { it.isNotBlank() && !it.equals(appLabel, ignoreCase = true) }

        val fingerprint = "$packageName|${cleanSender.orEmpty()}|$cleanBody"
        if (!shouldScanNow(fingerprint, System.currentTimeMillis())) return

        val displaySender = if (cleanSender != null) {
            "$appLabel • $cleanSender"
        } else {
            appLabel
        }

        val result = ScamDetector.scan(
            rawText = cleanBody,
            sender = cleanSender ?: appLabel
        )

        val shouldRecordInHistory =
            result.detectedUrls.isNotEmpty() || result.riskScore >= HISTORY_LOG_MIN_SCORE

        if (shouldRecordInHistory) {
            ScanHistoryStore.add(
                context = applicationContext,
                result = result,
                senderOverride = displaySender
            )
        }

        if (result.riskScore >= ScamDetector.NOTIFY_THRESHOLD) {
            NotificationHelper.showScamAlert(
                context = applicationContext,
                result = result,
                sender = displaySender,
                sourceApp = appLabel
            )
        }
    }

    private data class ExtractedPayload(
        val sender: String?,
        val body: String
    )

    private fun extractMessagePayload(notification: Notification): ExtractedPayload? {
        val extras = notification.extras
        val messagingStyle = try {
            NotificationCompat.MessagingStyle
                .extractMessagingStyleFromNotification(notification)
        } catch (e: Exception) {
            null
        }

        var senderName: String? = null
        var messageBody: String? = null

        if (messagingStyle != null && messagingStyle.messages.isNotEmpty()) {
            val latestMessage = messagingStyle.messages.last()
            messageBody = latestMessage.text?.toString()?.trim()

            val personName = latestMessage.person?.name?.toString()?.trim()
            val convTitle = messagingStyle.conversationTitle?.toString()?.trim()

            senderName = when {
                !convTitle.isNullOrBlank() &&
                    !personName.isNullOrBlank() &&
                    !convTitle.equals(personName, ignoreCase = true) ->
                    "$convTitle ($personName)"
                !personName.isNullOrBlank() -> personName
                !convTitle.isNullOrBlank() -> convTitle
                else -> null
            }
        }

        if (messageBody.isNullOrBlank() && extras != null) {
            val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            val lastLine = textLines?.lastOrNull()?.toString()?.trim()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()

            messageBody = when {
                !bigText.isNullOrBlank() -> bigText
                !lastLine.isNullOrBlank() -> lastLine
                !normalText.isNullOrBlank() -> normalText
                else -> null
            }
        }

        if (senderName.isNullOrBlank() && extras != null) {
            val convTitle = extras
                .getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
                ?.toString()
                ?.trim()
            val title = extras
                .getCharSequence(Notification.EXTRA_TITLE)
                ?.toString()
                ?.trim()

            senderName = when {
                !convTitle.isNullOrBlank() &&
                    !title.isNullOrBlank() &&
                    !convTitle.equals(title, ignoreCase = true) ->
                    "$convTitle ($title)"
                !title.isNullOrBlank() -> title
                !convTitle.isNullOrBlank() -> convTitle
                else -> null
            }
        }

        val finalBody = messageBody?.takeIf { it.isNotBlank() } ?: return null
        return ExtractedPayload(
            sender = senderName,
            body = finalBody
        )
    }
}
