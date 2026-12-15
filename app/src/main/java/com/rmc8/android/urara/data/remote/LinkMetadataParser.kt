package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.LinkPreview
import java.net.URI

object LinkMetadataParser {
    private val metaTagRegex = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val attrRegex = Regex("""([a-zA-Z_:.-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
    private val titleTagRegex = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    fun parse(url: String, html: String): LinkPreview {
        val metas = mutableMapOf<String, String>()
        for (tag in metaTagRegex.findAll(html)) {
            val attrs = mutableMapOf<String, String>()
            for (attr in attrRegex.findAll(tag.value)) {
                val key = attr.groupValues[1].lowercase()
                val value = attr.groupValues[2].ifEmpty { attr.groupValues[3] }
                attrs[key] = value
            }
            val metaKey = (attrs["property"] ?: attrs["name"])?.lowercase() ?: continue
            val content = attrs["content"]?.trim().orEmpty()
            if (content.isNotEmpty() && metaKey !in metas) {
                metas[metaKey] = decodeHtmlEntities(content)
            }
        }

        val fallbackTitle = titleTagRegex.find(html)?.groupValues?.getOrNull(1)
            ?.let(::decodeHtmlEntities)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()

        val title = metas["og:title"]
            ?: metas["twitter:title"]
            ?: fallbackTitle.ifEmpty { url }
        val description = metas["og:description"]
            ?: metas["twitter:description"]
            ?: metas["description"]
            ?: ""
        val rawImage = metas["og:image"] ?: metas["twitter:image"]
        val resolvedThumb = rawImage?.let { resolveUrl(url, it) }

        return LinkPreview(
            uri = url,
            title = title,
            description = description,
            thumbUrl = resolvedThumb,
        )
    }

    private fun resolveUrl(baseUrl: String, candidate: String): String? {
        return runCatching {
            val resolved = URI(baseUrl).resolve(candidate).toString()
            resolved.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        }.getOrNull()
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
    }
}
