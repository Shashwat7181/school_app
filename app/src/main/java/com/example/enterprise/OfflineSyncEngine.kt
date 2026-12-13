/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.enterprise

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.data.PendingMutationEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class QueuedOperationStatus {
    PENDING,
    CONFLICT,
    SYNCED,
}

data class QueuedOperationRecord(
    val operationId: String,
    val localEntityId: Long = 0L,
    val tableName: String,
    val method: String,
    val recordKey: String,
    val summaryLabel: String,
    val clientTimestampMs: Long,
    val clientUpdatedAtIso: String,
    val baseRemoteUpdatedAtIso: String? = null,
    val payloadJson: String,
    val filterQuery: String = "",
    val onConflict: String = "",
    val status: QueuedOperationStatus = QueuedOperationStatus.PENDING,
)

data class ConflictFieldDiff(
    val field: String,
    val localValue: String,
    val remoteValue: String,
)

data class SyncConflictRecord(
    val operationId: String,
    val localEntityId: Long,
    val tableName: String,
    val method: String,
    val filterQuery: String,
    val onConflict: String,
    val recordKey: String,
    val summaryLabel: String,
    val clientUpdatedAtIso: String,
    val remoteUpdatedAtIso: String,
    val localPayloadJson: String,
    val remotePayloadJson: String,
    val diffRows: List<ConflictFieldDiff>,
)

enum class ConflictResolutionChoice {
    KEEP_LOCAL,
    KEEP_REMOTE,
}

data class OfflineFlushSummary(
    val syncedCount: Int,
    val conflictsDetected: List<SyncConflictRecord>,
    val remainingCount: Int,
)

/**
 * Offline-First Sync Engine
 * Wraps pending local writes with deterministic operation IDs, ISO timestamps,
 * remote timestamp conflict detection, and structured side-by-side field diffs.
 */
object OfflineSyncEngine {

    val MONITORED_TABLES = setOf(
        "attendance",
        "student_exam_ledger",
        "fee_transactions",
        "exam_marks",
    )

    fun newOperationId(): String = "op-${UUID.randomUUID().toString().take(12)}"

    fun formatIsoTimestamp(timeMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(timeMs))
    }

    fun buildEnvelopeJson(
        operationId: String,
        tableName: String,
        method: String,
        recordKey: String,
        summaryLabel: String,
        payloadJson: String,
        clientUpdatedAtIso: String,
        baseRemoteUpdatedAtIso: String?,
    ): String {
        val envelope = linkedMapOf<String, Any?>(
            "_op_id" to operationId,
            "_table" to tableName,
            "_method" to method,
            "_record_key" to recordKey,
            "_summary" to summaryLabel,
            "_client_updated_at" to clientUpdatedAtIso,
            "_base_remote_updated_at" to baseRemoteUpdatedAtIso,
            "_payload_raw" to payloadJson,
        )
        return CanonicalJson.canonicalize(envelope)
    }

    fun unwrapEntity(entity: PendingMutationEntity): QueuedOperationRecord {
        val trimmed = entity.bodyJson.trim()
        if (trimmed.startsWith("{") && trimmed.contains("\"_op_id\"")) {
            val map = CanonicalJson.parseObject(trimmed)
            val opId = map["_op_id"]?.toString()?.takeIf { it.isNotBlank() } ?: "op-legacy-${entity.id}"
            val rawPayload = map["_payload_raw"]?.toString() ?: entity.bodyJson
            val clientIso = map["_client_updated_at"]?.toString()?.takeIf { it.isNotBlank() }
                ?: formatIsoTimestamp(entity.createdAtMs)
            val baseRemote = map["_base_remote_updated_at"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            val recordKey = map["_record_key"]?.toString().orEmpty()
            val summary = map["_summary"]?.toString()?.takeIf { it.isNotBlank() }
                ?: "${entity.tableName} (${entity.method})"
            return QueuedOperationRecord(
                operationId = opId,
                localEntityId = entity.id,
                tableName = entity.tableName,
                method = entity.method,
                recordKey = recordKey,
                summaryLabel = summary,
                clientTimestampMs = entity.createdAtMs,
                clientUpdatedAtIso = clientIso,
                baseRemoteUpdatedAtIso = baseRemote,
                payloadJson = rawPayload,
                filterQuery = entity.filterQuery,
                onConflict = entity.onConflict,
            )
        }
        return QueuedOperationRecord(
            operationId = "op-legacy-${entity.id}",
            localEntityId = entity.id,
            tableName = entity.tableName,
            method = entity.method,
            recordKey = entity.onConflict.ifBlank { entity.filterQuery },
            summaryLabel = "${entity.tableName} (${entity.method})",
            clientTimestampMs = entity.createdAtMs,
            clientUpdatedAtIso = formatIsoTimestamp(entity.createdAtMs),
            baseRemoteUpdatedAtIso = null,
            payloadJson = entity.bodyJson,
            filterQuery = entity.filterQuery,
            onConflict = entity.onConflict,
        )
    }

    /**
     * Checks whether a remote row carries a newer `updated_at` timestamp than
     * the client mutation and actually differs in meaningful fields.
     */
    fun hasNewerRemoteConflict(
        clientUpdatedAtIso: String,
        baseRemoteUpdatedAtIso: String?,
        remoteUpdatedAtIso: String?,
        localPayloadJson: String,
        remotePayloadJson: String,
    ): Boolean {
        val remoteTs = remoteUpdatedAtIso?.trim().orEmpty()
        if (remoteTs.isBlank()) return false

        val normalizedLocal = normalizeForCompare(localPayloadJson)
        val normalizedRemote = normalizeForCompare(remotePayloadJson)
        if (normalizedLocal == normalizedRemote) return false

        val compareAgainst = baseRemoteUpdatedAtIso?.takeIf { it.isNotBlank() } ?: clientUpdatedAtIso
        return compareIsoTimestamps(remoteTs, compareAgainst) > 0
    }

    fun compareIsoTimestamps(aIso: String, bIso: String): Int {
        val aMs = parseIsoToEpochMs(aIso)
        val bMs = parseIsoToEpochMs(bIso)
        if (aMs != null && bMs != null) return aMs.compareTo(bMs)
        return aIso.compareTo(bIso)
    }

    private fun parseIsoToEpochMs(iso: String): Long? {
        val cleaned = iso.trim().replace(" ", "T")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd",
        )
        for (p in patterns) {
            runCatching {
                val fmt = SimpleDateFormat(p, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                return fmt.parse(cleaned)?.time
            }
        }
        return null
    }

    fun computeFieldDiff(localPayloadJson: String, remotePayloadJson: String): List<ConflictFieldDiff> {
        val localObj = extractPrimaryObject(localPayloadJson)
        val remoteObj = extractPrimaryObject(remotePayloadJson)
        val ignored = setOf("id", "created_at", "updated_at")
        val keys = (localObj.keys + remoteObj.keys).filterNot { it in ignored }.sorted()
        return keys.mapNotNull { key ->
            val lVal = formatFieldVal(localObj[key])
            val rVal = formatFieldVal(remoteObj[key])
            if (lVal != rVal) ConflictFieldDiff(field = key, localValue = lVal, remoteValue = rVal) else null
        }
    }

    private fun extractPrimaryObject(rawJson: String): Map<String, Any?> {
        val trimmed = rawJson.trim()
        return if (trimmed.startsWith("[")) {
            val arr = CanonicalJson.parseArrayOfObjects(trimmed)
            if (arr.size <= 1) arr.firstOrNull().orEmpty()
            else linkedMapOf("batch_rows" to "${arr.size} record(s)", "sample" to arr.first())
        } else {
            CanonicalJson.parseObject(trimmed)
        }
    }

    private fun normalizeForCompare(rawJson: String): String {
        val map = extractPrimaryObject(rawJson)
            .filterKeys { it !in setOf("id", "created_at", "updated_at") }
        return CanonicalJson.canonicalize(map)
    }

    private fun formatFieldVal(value: Any?): String = when (value) {
        null -> "—"
        is Map<*, *> -> CanonicalJson.canonicalize(value)
        is List<*> -> "${value.size} item(s)"
        else -> value.toString()
    }
}

/**
 * Observes OS connectivity transitions so queued offline writes replay automatically
 * the moment network capabilities return.
 */
class ConnectivityAutoMonitor(
    context: Context,
    private val onStatusChanged: (isOnline: Boolean) -> Unit,
) {
    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var registered = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            onStatusChanged(true)
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val ok = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            onStatusChanged(ok)
        }

        override fun onLost(network: Network) {
            val stillOnline = isCurrentlyOnline()
            onStatusChanged(stillOnline)
        }
    }

    fun isCurrentlyOnline(): Boolean {
        val manager = cm ?: return false
        val net = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun start() {
        if (registered || cm == null) return
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm?.registerNetworkCallback(req, callback)
            registered = true
        }
    }

    fun stop() {
        if (!registered || cm == null) return
        runCatching { cm?.unregisterNetworkCallback(callback) }
        registered = false
    }
}
