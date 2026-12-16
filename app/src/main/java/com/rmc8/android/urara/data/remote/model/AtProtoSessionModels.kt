package com.rmc8.android.urara.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class CreateSessionRequest(
    val identifier: String,
    val password: String,
)

@Serializable
data class SessionResponse(
    val did: String,
    val handle: String,
    val accessJwt: String,
    val refreshJwt: String,
    val didDoc: DidDoc? = null,
)

@Serializable
data class DidDoc(
    val service: List<DidService> = emptyList(),
    val alsoKnownAs: List<String> = emptyList(),
) {
    fun extractPdsUrl(): String? {
        val pds =
            service.firstOrNull {
                it.id == "#atproto_pds" || it.type == "AtprotoPersonalDataServer"
            }
        return pds
            ?.serviceEndpoint
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            ?.removeSuffix("/")
    }
}

@Serializable
data class DidService(
    val id: String = "",
    val type: String = "",
    val serviceEndpoint: String = "",
)

@Serializable
data class AtProtoErrorResponse(
    val error: String? = null,
    val message: String? = null,
)
