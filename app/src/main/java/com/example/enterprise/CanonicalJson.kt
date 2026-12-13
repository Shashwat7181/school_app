/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.enterprise

/**
 * Pure-Kotlin deterministic JSON tokenizer, canonical sorted-key serializer,
 * and structural diff utility shared across Enterprise Core engines.
 */
object CanonicalJson {

    fun canonicalize(value: Any?): String = when (value) {
        null -> "null"
        is Boolean -> if (value) "true" else "false"
        is Int, is Long -> value.toString()
        is Double -> {
            val l = value.toLong()
            if (value == l.toDouble()) l.toString() else value.toString()
        }
        is Float -> {
            val l = value.toLong()
            if (value == l.toFloat()) l.toString() else value.toString()
        }
        is Number -> value.toString()
        is Map<*, *> -> {
            val sortedEntries = value.entries
                .mapNotNull { (k, v) -> k?.toString()?.let { it to v } }
                .sortedBy { it.first }
            sortedEntries.joinToString(",", "{", "}") { (k, v) ->
                "${quote(k)}:${canonicalize(v)}"
            }
        }
        is Iterable<*> -> value.joinToString(",", "[", "]") { canonicalize(it) }
        is Array<*> -> value.joinToString(",", "[", "]") { canonicalize(it) }
        else -> quote(value.toString())
    }

    fun canonicalizeRawJson(rawJson: String): String {
        val parsed = runCatching { parseValue(rawJson) }.getOrNull() ?: return rawJson.trim()
        return canonicalize(parsed)
    }

    fun parseObject(rawJson: String): Map<String, Any?> {
        val parsed = runCatching { parseValue(rawJson) }.getOrNull()
        @Suppress("UNCHECKED_CAST")
        return (parsed as? Map<String, Any?>) ?: emptyMap()
    }

    fun parseArrayOfObjects(rawJson: String): List<Map<String, Any?>> {
        val parsed = runCatching { parseValue(rawJson) }.getOrNull()
        val list = parsed as? List<*> ?: return emptyList()
        @Suppress("UNCHECKED_CAST")
        return list.mapNotNull { it as? Map<String, Any?> }
    }

    fun quote(s: String): String = buildString(s.length + 2) {
        append('"')
        for (ch in s) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        append("\\u")
                        append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }

    fun parseValue(input: String): Any? {
        val parser = Parser(input)
        val res = parser.readValue()
        parser.skipWs()
        return res
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun readValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (val ch = src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> {
                    if (src.startsWith("true", pos)) {
                        pos += 4
                        true
                    } else error("Invalid literal at $pos")
                }
                'f' -> {
                    if (src.startsWith("false", pos)) {
                        pos += 5
                        false
                    } else error("Invalid literal at $pos")
                }
                'n' -> {
                    if (src.startsWith("null", pos)) {
                        pos += 4
                        null
                    } else error("Invalid literal at $pos")
                }
                '-', in '0'..'9' -> readNumber()
                else -> error("Unexpected char '$ch' at $pos")
            }
        }

        private fun readObject(): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWs()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                val key = readString()
                skipWs()
                if (pos < src.length && src[pos] == ':') pos++
                val value = readValue()
                map[key] = value
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == '}') {
                    pos++
                    break
                } else break
            }
            return map
        }

        private fun readArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWs()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(readValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == ']') {
                    pos++
                    break
                } else break
            }
            return list
        }

        private fun readString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') break
                if (ch == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun readNumber(): Number {
            val start = pos
            while (pos < src.length) {
                val ch = src[pos]
                if (ch in '0'..'9' || ch == '-' || ch == '+' || ch == '.' || ch == 'e' || ch == 'E') {
                    pos++
                } else break
            }
            val token = src.substring(start, pos)
            return if (token.contains('.') || token.contains('e', true)) {
                token.toDoubleOrNull() ?: 0.0
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0L
            }
        }
    }
}
