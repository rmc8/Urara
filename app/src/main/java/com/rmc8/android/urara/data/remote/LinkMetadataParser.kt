package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.LinkPreview
import java.net.URI

object LinkMetadataParser {
    private val metaTagRegex = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val attrRegex = Regex("""([a-zA-Z_:.-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
    private val titleTagRegex =
        Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val linkTagRegex = Regex("""<link\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val standardSiteRelRegex = Regex("""^site\.standard\.(document|publication)$""", RegexOption.IGNORE_CASE)

    fun parse(
        url: String,
        html: String,
    ): LinkPreview {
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

        val fallbackTitle =
            titleTagRegex
                .find(html)
                ?.groupValues
                ?.getOrNull(1)
                ?.let(::decodeHtmlEntities)
                ?.replace(Regex("\\s+"), " ")
                ?.trim()
                .orEmpty()

        val title =
            metas["og:title"]
                ?: metas["twitter:title"]
                ?: fallbackTitle.ifEmpty { url }
        val description =
            metas["og:description"]
                ?: metas["twitter:description"]
                ?: metas["description"]
                ?: ""
        val rawImage = metas["og:image"] ?: metas["twitter:image"]
        val resolvedThumb = rawImage?.let { resolveUrl(url, it) }

        val standardSiteUris = mutableListOf<String>()
        for (tag in linkTagRegex.findAll(html)) {
            val attrs = mutableMapOf<String, String>()
            for (attr in attrRegex.findAll(tag.value)) {
                val key = attr.groupValues[1].lowercase()
                attrs[key] = attr.groupValues[2].ifEmpty { attr.groupValues[3] }
            }
            val rel = attrs["rel"]?.trim()?.lowercase() ?: continue
            if (!standardSiteRelRegex.matches(rel)) continue
            val href = attrs["href"]?.trim().orEmpty()
            if (href.startsWith("at://") && href !in standardSiteUris) {
                standardSiteUris += href
            }
        }

        return LinkPreview(
            uri = url,
            title = title,
            description = description,
            thumbUrl = resolvedThumb,
            standardSiteUris = standardSiteUris,
        )
    }

    private fun resolveUrl(
        baseUrl: String,
        candidate: String,
    ): String? =
        runCatching {
            val resolved = URI(baseUrl).resolve(candidate).toString()
            resolved.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        }.getOrNull()

    private fun decodeHtmlEntities(input: String): String =
        input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
}
