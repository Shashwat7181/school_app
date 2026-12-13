/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.enterprise

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class BulkSnapshotType(val label: String) {
    MARKS_BATCH_SAVE("Marks Batch Save"),
    TERM_LEDGER_BATCH("Exam Ledger Sync"),
    FEE_SYNC("Fee Record Sync"),
    CLASS_PROMOTION("Class Promotion"),
    BATCH_DELETE("Batch Archive / Delete"),
}

data class SnapshotDiffItem(
    val recordLabel: String,
    val field: String,
    val beforeValue: String,
    val afterValue: String,
)

data class StateSnapshotRecord(
    val snapshotId: String,
    val operationType: String,
    val targetTable: String,
    val summaryLabel: String,
    val actorName: String,
    val actorEmail: String,
    val actorRole: String,
    val createdAtMs: Long,
    val createdAtIso: String,
    val affectedCount: Int,
    val beforeStateJson: String,
    val afterStateJson: String,
    val restoredAtIso: String? = null,
)

/**
 * Time-Travel Snapshot & 1-Click Rollback Engine
 * Captures `before_state` and `after_state` JSON snapshots prior to bulk ERP actions
 * and computes readable diff previews for Principal-only restoration.
 */
object SnapshotRollbackEngine {

    const val MAX_SNAPSHOT_HISTORY = 40

    fun createSnapshot(
        operationType: BulkSnapshotType,
        targetTable: String,
        summaryLabel: String,
        actorName: String,
        actorEmail: String,
        actorRole: String,
        affectedCount: Int,
        beforeStateJson: String,
        afterStateJson: String,
        createdAtMs: Long = System.currentTimeMillis(),
    ): StateSnapshotRecord {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date(createdAtMs))
        return StateSnapshotRecord(
            snapshotId = "snap-${UUID.randomUUID().toString().take(10)}",
            operationType = operationType.name,
            targetTable = targetTable,
            summaryLabel = summaryLabel,
            actorName = actorName,
            actorEmail = actorEmail,
            actorRole = actorRole,
            createdAtMs = createdAtMs,
            createdAtIso = iso,
            affectedCount = affectedCount,
            beforeStateJson = beforeStateJson,
            afterStateJson = afterStateJson,
            restoredAtIso = null,
        )
    }

    fun computeDiffPreview(
        beforeStateJson: String,
        afterStateJson: String,
        maxItems: Int = 25,
    ): List<SnapshotDiffItem> {
        val beforeList = parseRecords(beforeStateJson)
        val afterList = parseRecords(afterStateJson)

        val beforeById = beforeList.associateBy { recordIdentity(it) }
        val afterById = afterList.associateBy { recordIdentity(it) }
        val allIds = (beforeById.keys + afterById.keys).distinct()

        val diffs = mutableListOf<SnapshotDiffItem>()
        for (id in allIds) {
            val b = beforeById[id].orEmpty()
            val a = afterById[id].orEmpty()
            val label = a["student_name"]?.toString()
                ?: b["student_name"]?.toString()
                ?: a["name"]?.toString()
                ?: b["name"]?.toString()
                ?: id

            if (b.isEmpty() && a.isNotEmpty()) {
                diffs += SnapshotDiffItem(
                    recordLabel = label,
                    field = "Record Created",
                    beforeValue = "—",
                    afterValue = summarizeCompact(a),
                )
            } else if (a.isEmpty() && b.isNotEmpty()) {
                diffs += SnapshotDiffItem(
                    recordLabel = label,
                    field = "Record Removed",
                    beforeValue = summarizeCompact(b),
                    afterValue = "Archived / Deleted",
                )
            } else {
                val keys = (b.keys + a.keys).distinct()
                for (k in keys) {
                    val bv = b[k]?.toString() ?: "—"
                    val av = a[k]?.toString() ?: "—"
                    if (bv != av) {
                        diffs += SnapshotDiffItem(
                            recordLabel = label,
                            field = k,
                            beforeValue = bv,
                            afterValue = av,
                        )
                    }
                    if (diffs.size >= maxItems) break
                }
            }
            if (diffs.size >= maxItems) break
        }
        return diffs
    }

    private fun parseRecords(rawJson: String): List<Map<String, Any?>> {
        val trimmed = rawJson.trim()
        return if (trimmed.startsWith("[")) {
            CanonicalJson.parseArrayOfObjects(trimmed)
        } else if (trimmed.startsWith("{")) {
            listOf(CanonicalJson.parseObject(trimmed))
        } else {
            emptyList()
        }
    }

    private fun recordIdentity(map: Map<String, Any?>): String =
        map["id"]?.toString()?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(
                map["student_id"]?.toString(),
                map["student_roll_no"]?.toString(),
                map["roll_no"]?.toString(),
                map["subject"]?.toString(),
                map["subject_name"]?.toString(),
                map["receipt_no"]?.toString(),
            ).joinToString("_").ifBlank { CanonicalJson.canonicalize(map).hashCode().toString() }

    private fun summarizeCompact(map: Map<String, Any?>): String =
        map.entries.take(3).joinToString(" · ") { "${it.key}=${it.value}" }

    fun serializeSnapshots(list: List<StateSnapshotRecord>): String {
        val mapped = list.take(MAX_SNAPSHOT_HISTORY).map { s ->
            linkedMapOf<String, Any?>(
                "snapshot_id" to s.snapshotId,
                "operation_type" to s.operationType,
                "target_table" to s.targetTable,
                "summary_label" to s.summaryLabel,
                "actor_name" to s.actorName,
                "actor_email" to s.actorEmail,
                "actor_role" to s.actorRole,
                "created_at_ms" to s.createdAtMs,
                "created_at_iso" to s.createdAtIso,
                "affected_count" to s.affectedCount,
                "before_state" to s.beforeStateJson,
                "after_state" to s.afterStateJson,
                "restored_at_iso" to s.restoredAtIso,
            )
        }
        return CanonicalJson.canonicalize(mapped)
    }

    fun parseSnapshots(rawJson: String): List<StateSnapshotRecord> {
        return CanonicalJson.parseArrayOfObjects(rawJson).mapNotNull { m ->
            val id = m["snapshot_id"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            StateSnapshotRecord(
                snapshotId = id,
                operationType = m["operation_type"]?.toString().orEmpty(),
                targetTable = m["target_table"]?.toString().orEmpty(),
                summaryLabel = m["summary_label"]?.toString().orEmpty(),
                actorName = m["actor_name"]?.toString().orEmpty(),
                actorEmail = m["actor_email"]?.toString().orEmpty(),
                actorRole = m["actor_role"]?.toString().orEmpty(),
                createdAtMs = (m["created_at_ms"] as? Number)?.toLong() ?: 0L,
                createdAtIso = m["created_at_iso"]?.toString().orEmpty(),
                affectedCount = (m["affected_count"] as? Number)?.toInt() ?: 0,
                beforeStateJson = m["before_state"]?.toString().orEmpty(),
                afterStateJson = m["after_state"]?.toString().orEmpty(),
                restoredAtIso = m["restored_at_iso"]?.toString()?.takeIf { it.isNotBlank() && it != "null" },
            )
        }
    }
}
