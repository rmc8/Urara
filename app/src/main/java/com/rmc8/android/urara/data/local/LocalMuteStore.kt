package com.rmc8.android.urara.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LocalMuteRule(
    val id: String = UUID.randomUUID().toString(),
    val pattern: String,
    val isRegex: Boolean = false,
    val expiresAtEpochMs: Long? = null,
)

@Singleton
class LocalMuteStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _rulesFlow = MutableStateFlow(loadRules())
    val rulesFlow: StateFlow<List<LocalMuteRule>> = _rulesFlow.asStateFlow()

    fun addRule(
        pattern: String,
        isRegex: Boolean = false,
        durationHours: Int? = null,
    ): Boolean {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty()) return false
        if (isRegex) {
            runCatching { Regex(trimmed, RegexOption.IGNORE_CASE) }.getOrElse { return false }
        }
        val now = System.currentTimeMillis()
        val expiresAt = durationHours?.let { now + it * 3_600_000L }
        val current = _rulesFlow.value.filter { it.expiresAtEpochMs == null || it.expiresAtEpochMs > now }
        if (current.any { it.pattern.equals(trimmed, ignoreCase = true) && it.isRegex == isRegex }) {
            return true
        }
        val updated = current + LocalMuteRule(
            pattern = trimmed,
            isRegex = isRegex,
            expiresAtEpochMs = expiresAt,
        )
        saveRules(updated)
        return true
    }

    fun removeRule(id: String) {
        val updated = _rulesFlow.value.filterNot { it.id == id }
        saveRules(updated)
    }

    fun matches(text: String): Boolean {
        if (text.isEmpty()) return false
        return matches(text, _rulesFlow.value)
    }

    companion object {
        private const val PREFS_NAME = "urara_local_mute_prefs"
        private const val KEY_RULES = "local_mute_rules"

        fun matches(text: String, rules: List<LocalMuteRule>): Boolean {
            if (text.isEmpty() || rules.isEmpty()) return false
            val now = System.currentTimeMillis()
            return rules.any { rule ->
                if (rule.expiresAtEpochMs != null && rule.expiresAtEpochMs <= now) {
                    return@any false
                }
                if (rule.isRegex) {
                    runCatching {
                        Regex(rule.pattern, RegexOption.IGNORE_CASE).containsMatchIn(text)
                    }.getOrDefault(false)
                } else {
                    text.contains(rule.pattern, ignoreCase = true)
                }
            }
        }
    }

    private fun loadRules(): List<LocalMuteRule> {
        val raw = prefs.getString(KEY_RULES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<LocalMuteRule>>(raw) }.getOrDefault(emptyList())
    }

    private fun saveRules(rules: List<LocalMuteRule>) {
        prefs.edit().putString(KEY_RULES, json.encodeToString(rules)).apply()
        _rulesFlow.value = rules
    }
}
