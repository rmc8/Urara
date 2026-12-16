package com.rmc8.android.urara.ui.util

import com.rmc8.android.urara.data.remote.model.ByteSlice
import com.rmc8.android.urara.data.remote.model.Facet
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

data class CustomLinkSpan(
    val startChar: Int,
    val endChar: Int,
    val uri: String,
)

object RichTextFacetBuilder {
    private val urlRegex = Regex("""(?<![\w/])https?://[^\s<>"'\u3000]+""")
    private val mentionRegex =
        Regex("""(?<![\w.])@([a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?(?:\.[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?)+)""")
    private val tagRegex = Regex("""(?<![\w#])#([^\s#.,!?;:()\[\]{}"'<>。、！？「」『』【】]+)""")

    private val trailingUrlPunctuation = setOf('.', ',', ')', ']', '!', '?', ';', ':', '。', '、', '」', '』', '】')

    fun buildSyncFacets(text: String): List<Facet> {
        if (text.isBlank()) return emptyList()
        val byteOffsets = buildUtf8ByteOffsets(text)
        val candidates = mutableListOf<FacetCandidate>()
        appendUrlCandidates(text, candidates)
        for (match in mentionRegex.findAll(text)) {
            val handle = match.groupValues[1]
            val start = match.range.first
            val end = match.range.last + 1
            if (candidates.any { start < it.endChar && end > it.startChar }) continue
            candidates +=
                FacetCandidate(
                    startChar = start,
                    endChar = end,
                    feature =
                        buildJsonObject {
                            put($$"$type", JsonPrimitive("app.bsky.richtext.facet#mention"))
                            put("did", JsonPrimitive(handle))
                        },
                )
        }
        appendTagCandidates(text, candidates)
        return toSortedFacets(candidates, byteOffsets)
    }

    suspend fun buildFacets(
        text: String,
        customLinks: List<CustomLinkSpan> = emptyList(),
        resolveHandle: suspend (String) -> String? = { null },
    ): List<Facet> {
        if (text.isBlank()) return emptyList()

        val byteOffsets = buildUtf8ByteOffsets(text)
        val candidates = mutableListOf<FacetCandidate>()

        for (span in customLinks.sortedBy { it.startChar }) {
            val uri = span.uri.trim()
            if (span.startChar in 0 until span.endChar &&
                span.endChar <= text.length &&
                (uri.startsWith("http://") || uri.startsWith("https://")) &&
                candidates.none { span.startChar < it.endChar && span.endChar > it.startChar }
            ) {
                candidates +=
                    FacetCandidate(
                        startChar = span.startChar,
                        endChar = span.endChar,
                        feature =
                            buildJsonObject {
                                put($$"$type", JsonPrimitive("app.bsky.richtext.facet#link"))
                                put("uri", JsonPrimitive(uri))
                            },
                    )
            }
        }

        appendUrlCandidates(text, candidates)

        val resolvedHandles = mutableMapOf<String, String?>()
        for (match in mentionRegex.findAll(text)) {
            val handle = match.groupValues[1]
            val start = match.range.first
            val end = match.range.last + 1
            if (candidates.any { start < it.endChar && end > it.startChar }) continue
            val did = resolvedHandles.getOrPut(handle) { resolveHandle(handle) } ?: continue
            candidates +=
                FacetCandidate(
                    startChar = start,
                    endChar = end,
                    feature =
                        buildJsonObject {
                            put($$"$type", JsonPrimitive("app.bsky.richtext.facet#mention"))
                            put("did", JsonPrimitive(did))
                        },
                )
        }

        appendTagCandidates(text, candidates)

        return toSortedFacets(candidates, byteOffsets)
    }

    private fun appendUrlCandidates(
        text: String,
        candidates: MutableList<FacetCandidate>,
    ) {
        for (match in urlRegex.findAll(text)) {
            val raw = match.value
            val trimmed = trimTrailingUrlPunctuation(raw)
            if (trimmed.length > "https://".length) {
                val start = match.range.first
                val end = start + trimmed.length
                if (candidates.any { start < it.endChar && end > it.startChar }) continue
                candidates +=
                    FacetCandidate(
                        startChar = start,
                        endChar = end,
                        feature =
                            buildJsonObject {
                                put($$"$type", JsonPrimitive("app.bsky.richtext.facet#link"))
                                put("uri", JsonPrimitive(trimmed))
                            },
                    )
            }
        }
    }

    private fun appendTagCandidates(
        text: String,
        candidates: MutableList<FacetCandidate>,
    ) {
        for (match in tagRegex.findAll(text)) {
            val tag = match.groupValues[1]
            if (tag.isEmpty() || tag.length > 64) continue
            val start = match.range.first
            val end = match.range.last + 1
            if (candidates.any { start < it.endChar && end > it.startChar }) continue
            candidates +=
                FacetCandidate(
                    startChar = start,
                    endChar = end,
                    feature =
                        buildJsonObject {
                            put($$"$type", JsonPrimitive("app.bsky.richtext.facet#tag"))
                            put("tag", JsonPrimitive(tag))
                        },
                )
        }
    }

    private fun toSortedFacets(
        candidates: List<FacetCandidate>,
        byteOffsets: IntArray,
    ): List<Facet> =
        candidates
            .sortedBy { it.startChar }
            .map { candidate ->
                Facet(
                    index =
                        ByteSlice(
                            byteStart = byteOffsets[candidate.startChar],
                            byteEnd = byteOffsets[candidate.endChar],
                        ),
                    features = listOf(candidate.feature),
                )
            }

    fun adjustCustomLinks(
        links: List<CustomLinkSpan>,
        oldText: String,
        newText: String,
    ): List<CustomLinkSpan> {
        if (links.isEmpty() || oldText == newText) return links

        var prefix = 0
        val minLen = minOf(oldText.length, newText.length)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) {
            prefix++
        }

        var oldEnd = oldText.length
        var newEnd = newText.length
        while (oldEnd > prefix && newEnd > prefix && oldText[oldEnd - 1] == newText[newEnd - 1]) {
            oldEnd--
            newEnd--
        }

        val editStart = prefix
        val editEnd = oldEnd
        val delta = (newEnd - prefix) - (oldEnd - prefix)

        return links.mapNotNull { span ->
            when {
                editEnd <= span.startChar -> {
                    val newStart = span.startChar + delta
                    val newSpanEnd = span.endChar + delta
                    if (newStart in 0 until newSpanEnd && newSpanEnd <= newText.length) {
                        span.copy(startChar = newStart, endChar = newSpanEnd)
                    } else {
                        null
                    }
                }

                editStart >= span.endChar -> {
                    span
                }

                editStart >= span.startChar && editEnd <= span.endChar -> {
                    val newSpanEnd = span.endChar + delta
                    if (span.startChar < newSpanEnd && newSpanEnd <= newText.length) {
                        span.copy(endChar = newSpanEnd)
                    } else {
                        null
                    }
                }

                else -> {
                    null
                }
            }
        }
    }

    fun extractFirstUrl(text: String): String? {
        val match = urlRegex.find(text) ?: return null
        val trimmed = trimTrailingUrlPunctuation(match.value)
        return trimmed.takeIf { it.length > "https://".length }
    }

    private fun trimTrailingUrlPunctuation(raw: String): String {
        var end = raw.length
        while (end > 0 && raw[end - 1] in trailingUrlPunctuation) {
            if (raw[end - 1] == ')' && raw.substring(0, end).count { it == '(' } >= raw.substring(0, end).count { it == ')' }) {
                break
            }
            end--
        }
        return raw.substring(0, end)
    }

    private fun buildUtf8ByteOffsets(text: String): IntArray {
        val offsets = IntArray(text.length + 1)
        var byteCount = 0
        var i = 0
        while (i < text.length) {
            offsets[i] = byteCount
            val ch = text[i]
            if (Character.isHighSurrogate(ch) && i + 1 < text.length && Character.isLowSurrogate(text[i + 1])) {
                byteCount += 4
                offsets[i + 1] = byteCount - 2
                i += 2
            } else {
                byteCount +=
                    when {
                        ch.code <= 0x7F -> 1
                        ch.code <= 0x7FF -> 2
                        else -> 3
                    }
                i++
            }
        }
        offsets[text.length] = byteCount
        return offsets
    }

    private data class FacetCandidate(
        val startChar: Int,
        val endChar: Int,
        val feature: JsonObject,
    )
}
