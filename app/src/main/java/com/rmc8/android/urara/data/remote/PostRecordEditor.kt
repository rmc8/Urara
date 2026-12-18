package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.Facet
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement

/**
 * Returns a copy of a post record with only `text` and `facets` replaced,
 * preserving every other field (reply, embed, langs, labels, etc.).
 */
internal fun buildEditedPostRecord(
    original: JsonObject,
    text: String,
    facets: List<Facet>,
    json: Json,
): JsonObject =
    buildJsonObject {
        original.forEach { (key, value) ->
            if (key != "text" && key != "facets") {
                put(key, value)
            }
        }
        put("text", JsonPrimitive(text))
        if (facets.isNotEmpty()) {
            put(
                "facets",
                json.encodeToJsonElement(ListSerializer(Facet.serializer()), facets),
            )
        }
    }
