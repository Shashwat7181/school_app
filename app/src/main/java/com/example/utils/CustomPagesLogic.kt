package com.example.utils

import com.example.model.CustomPageRecord
import java.util.Locale

sealed class RichBlock {
    data class Heading(val level: Int, val text: String, val align: String = "left") : RichBlock()
    data class Paragraph(val runs: List<RichInlineSpan>, val align: String = "left") : RichBlock()
    data class BulletList(val items: List<List<RichInlineSpan>>) : RichBlock()
    data class NumberedList(val items: List<List<RichInlineSpan>>) : RichBlock()
    data class ImageBlock(val url: String, val caption: String = "") : RichBlock()
    data class ActionButtonBlock(val label: String, val href: String) : RichBlock()
}

data class RichInlineSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val linkUrl: String? = null,
)

sealed class CustomPageAction {
    data class OpenPage(val page: CustomPageRecord) : CustomPageAction()
    data class RedirectExternal(val url: String) : CustomPageAction()
    data class RedirectPortal(val viewKey: String) : CustomPageAction()
    data class RedirectCustomSlug(val slug: String) : CustomPageAction()
}

object CustomPagesLogic {

    val ACCENT_COLOR_PRESETS: List<Pair<String, String>> = listOf(
        "#3730A3" to "Indigo",
        "#D97706" to "Saffron",
        "#059669" to "Emerald",
        "#E11D48" to "Crimson",
        "#0F766E" to "Teal",
        "#1E293B" to "Slate",
    )

    fun sanitizeSlug(raw: String): String {
        return raw.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s-]"), "")
            .replace(Regex("\\s+"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
            .ifBlank { "custom-page" }
    }

    fun resolveCustomPageAction(page: CustomPageRecord): CustomPageAction {
        val redir = page.redirectUrl?.trim().orEmpty()
        if (redir.isNotBlank()) {
            return when {
                redir.startsWith("#portal=", ignoreCase = true) -> {
                    val key = redir.substringAfter("=", "").trim()
                    CustomPageAction.RedirectPortal(key.ifBlank { "dashboard" })
                }
                redir.startsWith("#page/", ignoreCase = true) -> {
                    val targetSlug = sanitizeSlug(redir.removePrefix("#page/"))
                    CustomPageAction.RedirectCustomSlug(targetSlug)
                }
                else -> CustomPageAction.RedirectExternal(redir)
            }
        }
        return CustomPageAction.OpenPage(page)
    }

    fun parseColorHexOrDefault(hex: String?, defaultArgb: Long = 0xFF3730A3): Long {
        val cleaned = hex.orEmpty().trim().removePrefix("#")
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it } ?: defaultArgb
            8 -> cleaned.toLongOrNull(16) ?: defaultArgb
            else -> defaultArgb
        }
    }

    fun stripHtmlTags(raw: String): String {
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .trim()
    }

    fun parseInlineSpans(htmlFragment: String): List<RichInlineSpan> {
        if (htmlFragment.isBlank()) return emptyList()
        val spans = mutableListOf<RichInlineSpan>()
        val tokenRegex = Regex("(<[^>]+>|[^<]+)")
        var bold = false
        var italic = false
        var underline = false
        var activeLink: String? = null

        tokenRegex.findAll(htmlFragment).forEach { match ->
            val token = match.value
            if (token.startsWith("<")) {
                val lower = token.lowercase(Locale.US)
                when {
                    lower.startsWith("<strong") || lower == "<b>" -> bold = true
                    lower == "</strong>" || lower == "</b>" -> bold = false
                    lower.startsWith("<em") || lower == "<i>" -> italic = true
                    lower == "</em>" || lower == "</i>" -> italic = false
                    lower.startsWith("<u") -> underline = true
                    lower == "</u>" -> underline = false
                    lower.startsWith("<a ") -> {
                        val hrefMatch = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(token)
                        activeLink = hrefMatch?.groupValues?.getOrNull(1)
                    }
                    lower == "</a>" -> activeLink = null
                    lower.startsWith("<br") -> spans.add(RichInlineSpan("\n", bold, italic, underline, activeLink))
                }
            } else {
                val decoded = token
                    .replace("&nbsp;", " ")
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                if (decoded.isNotEmpty()) {
                    spans.add(
                        RichInlineSpan(
                            text = decoded,
                            bold = bold,
                            italic = italic,
                            underline = underline,
                            linkUrl = activeLink,
                        )
                    )
                }
            }
        }
        return spans
    }

    fun parseRichBlocks(rawContent: String): List<RichBlock> {
        val text = rawContent.trim()
        if (text.isBlank()) return emptyList()

        // Fast path: if no HTML-like tags at all, split by double newline / markdown-like headings & lists
        val hasHtml = Regex("<[a-zA-Z][^>]*>").containsMatchIn(text)
        if (!hasHtml) {
            return parsePlainOrMarkdown(text)
        }

        val blocks = mutableListOf<RichBlock>()
        // Extract structured block tags cleanly in order
        val blockRegex = Regex(
            """<(h[1-3]|ul|ol|p|div|blockquote)([^>]*)>([\s\S]*?)</\1>|<img\s+([^>]*)/?>|<a\s+([^>]*)>([\s\S]*?)</a>""",
            RegexOption.IGNORE_CASE,
        )
        var cursor = 0
        blockRegex.findAll(text).forEach { match ->
            if (match.range.first > cursor) {
                val between = text.substring(cursor, match.range.first).trim()
                if (between.isNotBlank()) {
                    blocks.addAll(parsePlainOrMarkdown(stripHtmlTags(between)))
                }
            }
            cursor = match.range.last + 1

            val full = match.value
            val tagName = match.groupValues[1].lowercase(Locale.US)
            val attrs = match.groupValues[2]
            val inner = match.groupValues[3]

            when {
                full.startsWith("<img", ignoreCase = true) -> {
                    val imgAttrs = match.groupValues[4]
                    val src = Regex("""src\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                        .find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty()
                    val alt = Regex("""alt\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                        .find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty()
                    if (src.isNotBlank()) blocks.add(RichBlock.ImageBlock(src, alt))
                }
                full.startsWith("<a", ignoreCase = true) -> {
                    val aAttrs = match.groupValues[5]
                    val aLabel = stripHtmlTags(match.groupValues[6]).ifBlank { "Open Link" }
                    val href = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                        .find(aAttrs)?.groupValues?.getOrNull(1).orEmpty()
                    if (href.isNotBlank()) blocks.add(RichBlock.ActionButtonBlock(aLabel, href))
                }
                tagName == "h1" || tagName == "h2" || tagName == "h3" -> {
                    val align = extractAlignment(attrs)
                    val level = tagName.drop(1).toIntOrNull() ?: 2
                    val headingText = stripHtmlTags(inner)
                    if (headingText.isNotBlank()) blocks.add(RichBlock.Heading(level, headingText, align))
                }
                tagName == "ul" -> {
                    val items = Regex("""<li[^>]*>([\s\S]*?)</li>""", RegexOption.IGNORE_CASE)
                        .findAll(inner)
                        .map { parseInlineSpans(it.groupValues[1].trim()) }
                        .filter { it.isNotEmpty() }
                        .toList()
                    if (items.isNotEmpty()) blocks.add(RichBlock.BulletList(items))
                }
                tagName == "ol" -> {
                    val items = Regex("""<li[^>]*>([\s\S]*?)</li>""", RegexOption.IGNORE_CASE)
                        .findAll(inner)
                        .map { parseInlineSpans(it.groupValues[1].trim()) }
                        .filter { it.isNotEmpty() }
                        .toList()
                    if (items.isNotEmpty()) blocks.add(RichBlock.NumberedList(items))
                }
                else -> {
                    // Check if div/p wraps a standalone image or CTA button cleanly
                    val trimmedInner = inner.trim()
                    val standaloneBtn = Regex("""^<a\s+([^>]*)>([\s\S]*?)</a>$""", RegexOption.IGNORE_CASE).find(trimmedInner)
                    val standaloneImg = Regex("""^<img\s+([^>]*)/?>$""", RegexOption.IGNORE_CASE).find(trimmedInner)
                    when {
                        standaloneImg != null -> {
                            val src = Regex("""src\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                                .find(standaloneImg.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
                            val alt = Regex("""alt\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                                .find(standaloneImg.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
                            if (src.isNotBlank()) blocks.add(RichBlock.ImageBlock(src, alt))
                        }
                        standaloneBtn != null -> {
                            val href = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                                .find(standaloneBtn.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
                            val label = stripHtmlTags(standaloneBtn.groupValues[2]).ifBlank { "Open Link" }
                            if (href.isNotBlank()) blocks.add(RichBlock.ActionButtonBlock(label, href))
                        }
                        else -> {
                            val align = extractAlignment(attrs)
                            val spans = parseInlineSpans(trimmedInner)
                            if (spans.isNotEmpty()) blocks.add(RichBlock.Paragraph(spans, align))
                        }
                    }
                }
            }
        }
        if (cursor < text.length) {
            val tail = text.substring(cursor).trim()
            if (tail.isNotBlank()) {
                val cleaned = stripHtmlTags(tail)
                if (cleaned.isNotBlank()) blocks.addAll(parsePlainOrMarkdown(cleaned))
            }
        }
        return blocks
    }

    private fun extractAlignment(attrs: String): String {
        val lower = attrs.lowercase(Locale.US)
        return when {
            lower.contains("text-align: center") || lower.contains("text-align:center") || lower.contains("align=\"center\"") -> "center"
            lower.contains("text-align: right") || lower.contains("text-align:right") || lower.contains("align=\"right\"") -> "right"
            else -> "left"
        }
    }

    private fun parsePlainOrMarkdown(text: String): List<RichBlock> {
        val blocks = mutableListOf<RichBlock>()
        val lines = text.lines()
        val bullets = mutableListOf<List<RichInlineSpan>>()
        val numbers = mutableListOf<List<RichInlineSpan>>()

        fun flushLists() {
            if (bullets.isNotEmpty()) {
                blocks.add(RichBlock.BulletList(bullets.toList()))
                bullets.clear()
            }
            if (numbers.isNotEmpty()) {
                blocks.add(RichBlock.NumberedList(numbers.toList()))
                numbers.clear()
            }
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isBlank()) {
                flushLists()
                continue
            }
            when {
                line.startsWith("### ") -> {
                    flushLists()
                    blocks.add(RichBlock.Heading(3, line.removePrefix("### ").trim()))
                }
                line.startsWith("## ") -> {
                    flushLists()
                    blocks.add(RichBlock.Heading(2, line.removePrefix("## ").trim()))
                }
                line.startsWith("# ") -> {
                    flushLists()
                    blocks.add(RichBlock.Heading(1, line.removePrefix("# ").trim()))
                }
                line.startsWith("- ") || line.startsWith("• ") -> {
                    if (numbers.isNotEmpty()) flushLists()
                    bullets.add(listOf(RichInlineSpan(line.drop(2).trim())))
                }
                Regex("""^\d+\.\s+.*""").matches(line) -> {
                    if (bullets.isNotEmpty()) flushLists()
                    numbers.add(listOf(RichInlineSpan(line.replaceFirst(Regex("""^\d+\.\s+"""), ""))))
                }
                else -> {
                    flushLists()
                    blocks.add(RichBlock.Paragraph(listOf(RichInlineSpan(line))))
                }
            }
        }
        flushLists()
        return blocks
    }
}
