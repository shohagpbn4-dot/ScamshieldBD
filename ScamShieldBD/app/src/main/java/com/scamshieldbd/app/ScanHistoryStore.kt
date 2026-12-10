package com.scamshieldbd.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ScanHistoryItem(
    val id: String,
    val sender: String?,
    val text: String,
    val status: ScanStatus,
    val riskScore: Int,
    val reasons: List<String>,
    val detectedUrls: List<String>,
    val timestamp: Long
)

data class ScanStats(
    val total: Int,
    val blocked: Int,
    val safe: Int
)

object ScanHistoryStore {

    private const val PREFS_NAME = "scamshield_history"
    private const val KEY_ITEMS = "scan_items_json"
    private const val MAX_ITEMS = 100

    @Synchronized
    fun add(
        context: Context,
        result: ScanResult,
        senderOverride: String? = null
    ): ScanHistoryItem {
        val item = ScanHistoryItem(
            id = UUID.randomUUID().toString(),
            sender = senderOverride ?: result.sender,
            text = result.text,
            status = result.status,
            riskScore = result.riskScore,
            reasons = result.reasons,
            detectedUrls = result.detectedUrls,
            timestamp = result.timestamp
        )

        val existing = load(context).toMutableList()
        existing.add(0, item)

        save(
            context = context,
            items = existing.take(MAX_ITEMS)
        )

        return item
    }

    @Synchronized
    fun load(context: Context): List<ScanHistoryItem> {
        val jsonText = preferences(context)
            .getString(KEY_ITEMS, null)
            ?.takeIf { it.isNotBlank() }
            ?: return emptyList()

        return try {
            val array = JSONArray(jsonText)
            val items = mutableListOf<ScanHistoryItem>()

            for (index in 0 until array.length()) {
                val itemObject = array.optJSONObject(index) ?: continue

                val status = try {
                    ScanStatus.valueOf(
                        itemObject.optString("status", ScanStatus.SAFE.name)
                    )
                } catch (e: IllegalArgumentException) {
                    ScanStatus.SAFE
                }

                val sender = itemObject
                    .optString("sender")
                    .takeIf { it.isNotBlank() && it != "null" }

                items.add(
                    ScanHistoryItem(
                        id = itemObject.optString("id")
                            .ifBlank { UUID.randomUUID().toString() },
                        sender = sender,
                        text = itemObject.optString("text"),
                        status = status,
                        riskScore = itemObject.optInt("riskScore", 0),
                        reasons = parseStringList(
                            itemObject.optJSONArray("reasons")
                        ),
                        detectedUrls = parseStringList(
                            itemObject.optJSONArray("detectedUrls")
                        ),
                        timestamp = itemObject.optLong(
                            "timestamp",
                            System.currentTimeMillis()
                        )
                    )
                )
            }

            items.sortedByDescending { it.timestamp }
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun clear(context: Context) {
        preferences(context)
            .edit()
            .remove(KEY_ITEMS)
            .apply()
    }

    fun stats(items: List<ScanHistoryItem>): ScanStats {
        return ScanStats(
            total = items.size,
            blocked = items.count { it.riskScore >= 50 },
            safe = items.count { it.status == ScanStatus.SAFE }
        )
    }

    private fun save(
        context: Context,
        items: List<ScanHistoryItem>
    ) {
        val array = JSONArray()

        items.forEach { item ->
            val reasonsArray = JSONArray()
            item.reasons.forEach { reasonsArray.put(it) }

            val urlsArray = JSONArray()
            item.detectedUrls.forEach { urlsArray.put(it) }

            val itemObject = JSONObject().apply {
                put("id", item.id)

                if (item.sender == null) {
                    put("sender", JSONObject.NULL)
                } else {
                    put("sender", item.sender)
                }

                put("text", item.text)
                put("status", item.status.name)
                put("riskScore", item.riskScore)
                put("reasons", reasonsArray)
                put("detectedUrls", urlsArray)
                put("timestamp", item.timestamp)
            }

            array.put(itemObject)
        }

        preferences(context)
            .edit()
            .putString(KEY_ITEMS, array.toString())
            .apply()
    }

    private fun parseStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()

        return List(array.length()) { index ->
            array.optString(index)
        }.filter { it.isNotBlank() }
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
}
