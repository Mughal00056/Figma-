package com.example.ai

import com.example.core.model.ColorToken
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.filemanager.EditorPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AiProviderPreset(
    val name: String,
    val baseUrl: String,
    val defaultModel: String,
    val requiresKey: Boolean = true
)

object AiProviderPresets {
    val all = listOf(
        AiProviderPreset("OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini"),
        AiProviderPreset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
        AiProviderPreset("Gemini", "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash"),
        AiProviderPreset("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
        AiProviderPreset("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
        AiProviderPreset("Mistral", "https://api.mistral.ai/v1", "mistral-small-latest"),
        AiProviderPreset("xAI Grok", "https://api.x.ai/v1", "grok-2-latest"),
        AiProviderPreset("Together", "https://api.together.xyz/v1", "meta-llama/Llama-3.3-70B-Instruct-Turbo"),
        AiProviderPreset("Ollama Local", "http://10.0.2.2:11434/v1", "llama3.2", requiresKey = false),
        AiProviderPreset("LM Studio", "http://10.0.2.2:1234/v1", "local-model", requiresKey = false),
        AiProviderPreset("Custom", "", "")
    )
}

data class AiConnectionTestResult(
    val ok: Boolean,
    val latencyMs: Long,
    val message: String
)

/**
 * Lightweight, zero-dependency HTTP client for any user-configured OpenAI-compatible AI endpoint.
 * Supports fetching available models (GET /models with /v1 and Ollama /api/tags fallbacks)
 * and chat completions (POST /chat/completions) with optional temperature & max_tokens.
 */
object CustomAiClient {

    suspend fun fetchAvailableModels(baseUrl: String, apiKey: String): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanBase = baseUrl.trim().trimEnd('/')
                require(cleanBase.startsWith("http://") || cleanBase.startsWith("https://")) {
                    "Base URL must start with http:// or https://"
                }

                val candidates = buildList {
                    if (cleanBase.endsWith("/models") || cleanBase.endsWith("/api/tags")) {
                        add(cleanBase)
                    } else {
                        add("$cleanBase/models")
                        if (!cleanBase.endsWith("/v1") && !cleanBase.contains("/openai")) {
                            add("$cleanBase/v1/models")
                        }
                        if (cleanBase.contains(":11434") || cleanBase.contains("ollama", ignoreCase = true)) {
                            val root = cleanBase.removeSuffix("/v1")
                            add("$root/api/tags")
                        }
                    }
                }.distinct()

                var lastError: String? = null
                for (endpoint in candidates) {
                    val result = tryFetchFromUrl(endpoint, apiKey)
                    if (result.isSuccess) {
                        return@runCatching result.getOrThrow()
                    }
                    lastError = result.exceptionOrNull()?.message
                    // Only try fallback endpoints on 404 / 405
                    val isNotFound = lastError?.startsWith("HTTP 404") == true || lastError?.startsWith("HTTP 405") == true
                    if (!isNotFound && endpoint == candidates.first() && candidates.size > 1) {
                        // Still fall through for non-auth errors only on localhost/Ollama
                        val isAuthErr = lastError?.startsWith("HTTP 401") == true || lastError?.startsWith("HTTP 403") == true
                        if (isAuthErr) break
                    }
                }
                error(lastError ?: "Could not fetch models from $cleanBase")
            }
        }

    private fun tryFetchFromUrl(endpoint: String, apiKey: String): Result<List<String>> = runCatching {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            if (endpoint.contains("openrouter.ai", ignoreCase = true)) {
                setRequestProperty("HTTP-Referer", "https://pixelforge.studio")
                setRequestProperty("X-Title", "PixelForge Studio")
            }
            if (apiKey.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            }
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            if (code !in 200..299) {
                error("HTTP $code: ${extractErrorMessage(body).ifBlank { conn.responseMessage ?: "Request failed" }}")
            }
            val models = parseModelIds(body)
            if (models.isEmpty()) {
                error("Connected to $endpoint, but no models were returned")
            }
            models.distinct().sorted()
        } finally {
            conn.disconnect()
        }
    }

    private fun parseModelIds(rawBody: String): List<String> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return emptyList()
        val out = mutableListOf<String>()

        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                val item = arr.opt(i)
                when (item) {
                    is JSONObject -> {
                        val id = item.optString("id").ifBlank { item.optString("name") }.ifBlank { item.optString("model") }
                        if (id.isNotBlank()) out.add(id)
                    }
                    is String -> if (item.isNotBlank()) out.add(item)
                }
            }
            return out
        }

        val root = JSONObject(trimmed)
        // OpenAI / OpenRouter / Groq / Gemini-OpenAI format: { "data": [{ "id": "..." }] }
        root.optJSONArray("data")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i)
                val id = obj?.optString("id").orEmpty().ifBlank { obj?.optString("name").orEmpty() }
                if (id.isNotBlank()) out.add(id)
            }
        }
        // Ollama format: { "models": [{ "name": "..." }] }
        if (out.isEmpty()) {
            root.optJSONArray("models")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i)
                    val id = obj?.optString("name").orEmpty()
                        .ifBlank { obj?.optString("id").orEmpty() }
                        .ifBlank { obj?.optString("model").orEmpty() }
                    if (id.isNotBlank()) out.add(id)
                }
            }
        }
        return out
    }

    suspend fun chatCompletion(
        baseUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        temperature: Float? = null,
        maxTokens: Int? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = baseUrl.trim().trimEnd('/')
            require(cleanBase.startsWith("http://") || cleanBase.startsWith("https://")) {
                "Base URL must start with http:// or https://"
            }
            require(model.isNotBlank()) { "Please enter or fetch a model name" }
            val endpoint = when {
                cleanBase.endsWith("/chat/completions") -> cleanBase
                cleanBase.endsWith("/models") -> cleanBase.removeSuffix("/models") + "/chat/completions"
                else -> "$cleanBase/chat/completions"
            }

            val messages = JSONArray().apply {
                if (systemPrompt.isNotBlank()) {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                }
                put(JSONObject().put("role", "user").put("content", userPrompt))
            }
            val payload = JSONObject().apply {
                put("model", model.trim())
                put("messages", messages)
                // Only send temperature / max_tokens when explicitly enabled so reasoning & strict models never reject them
                if (temperature != null) {
                    put("temperature", temperature.toDouble().coerceIn(0.0, 2.0))
                }
                if (maxTokens != null) {
                    put("max_tokens", maxTokens.coerceIn(64, 8192))
                }
            }

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 12_000
                readTimeout = 40_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                if (endpoint.contains("openrouter.ai", ignoreCase = true)) {
                    setRequestProperty("HTTP-Referer", "https://pixelforge.studio")
                    setRequestProperty("X-Title", "PixelForge Studio")
                }
                if (apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                }
            }
            try {
                OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
                if (code !in 200..299) {
                    error("HTTP $code: ${extractErrorMessage(body).ifBlank { conn.responseMessage ?: "Request failed" }}")
                }
                val root = JSONObject(body)
                val choice = root.optJSONArray("choices")?.optJSONObject(0)
                val msgObj = choice?.optJSONObject("message")
                val rawContent = msgObj?.opt("content")
                val content = when (rawContent) {
                    is String -> rawContent
                    is JSONArray -> buildString {
                        for (i in 0 until rawContent.length()) {
                            rawContent.optJSONObject(i)?.optString("text")?.let(::append)
                        }
                    }
                    else -> ""
                }.ifBlank { choice?.optString("text").orEmpty() }
                if (content.isBlank()) error("Empty response from model $model")
                content.trim()
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun testConnection(baseUrl: String, apiKey: String, model: String): AiConnectionTestResult {
        val start = System.currentTimeMillis()
        // Never force temperature or tiny max_tokens during ping so reasoning/custom models succeed
        val res = chatCompletion(
            baseUrl = baseUrl,
            apiKey = apiKey,
            model = model,
            systemPrompt = "Reply with only OK.",
            userPrompt = "Ping",
            temperature = null,
            maxTokens = null
        )
        val elapsed = System.currentTimeMillis() - start
        return res.fold(
            onSuccess = { reply -> AiConnectionTestResult(true, elapsed, "Connected · ${reply.take(28)}") },
            onFailure = { err -> AiConnectionTestResult(false, elapsed, err.message ?: "Connection failed") }
        )
    }

    private fun extractErrorMessage(body: String): String {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val obj = JSONObject(trimmed)
            val errObj = obj.optJSONObject("error")
            errObj?.optString("message").orEmpty()
                .ifBlank { obj.optString("message").orEmpty() }
                .ifBlank { obj.optString("detail").orEmpty() }
                .ifBlank { trimmed.take(180) }
        }.getOrElse { trimmed.take(180) }
    }
}

/**
 * Routes AI actions to the user's configured custom OpenAI-compatible model when enabled,
 * and falls back cleanly to PlaceholderAiStudioRepository (with real local WCAG audits).
 */
class DynamicAiStudioRepository(
    private val prefsProvider: () -> EditorPreferences,
    private val fallback: PlaceholderAiStudioRepository = PlaceholderAiStudioRepository()
) : AiStudioRepository {

    override val isLiveCloudAi: Boolean
        get() {
            val p = prefsProvider()
            return p.aiMode == "CUSTOM_OPENAI" && p.aiBaseUrl.isNotBlank() && p.aiModel.isNotBlank()
        }

    override val activeBadgeLabel: String
        get() {
            val p = prefsProvider()
            return if (isLiveCloudAi) p.aiModel.substringAfterLast('/').take(12).uppercase() else "PREVIEW"
        }

    override suspend fun generateScreenLayout(prompt: String, xOffset: Float): Pair<DesignNode, List<DesignNode>> {
        val (baseFrame, baseChildren) = fallback.generateScreenLayout(prompt, xOffset)
        val p = prefsProvider()
        if (!isLiveCloudAi) return baseFrame to baseChildren

        val titleRes = CustomAiClient.chatCompletion(
            baseUrl = p.aiBaseUrl,
            apiKey = p.aiApiKey,
            model = p.aiModel,
            systemPrompt = "Return a short 2-3 word UI screen title only, no quotes.",
            userPrompt = prompt,
            temperature = if (p.aiUseTemperature) p.aiTemperature else null,
            maxTokens = if (p.aiUseMaxTokens) p.aiMaxTokens.coerceAtMost(64) else null
        )
        val smartTitle = titleRes.getOrNull()?.trim()?.removeSurrounding("\"")?.take(24)
        return if (!smartTitle.isNullOrBlank()) {
            baseFrame.copy(name = smartTitle) to baseChildren
        } else {
            baseFrame to baseChildren
        }
    }

    override suspend fun rewriteUxCopy(currentText: String, tone: String): String {
        val p = prefsProvider()
        if (!isLiveCloudAi) return fallback.rewriteUxCopy(currentText, tone)
        return CustomAiClient.chatCompletion(
            baseUrl = p.aiBaseUrl,
            apiKey = p.aiApiKey,
            model = p.aiModel,
            systemPrompt = "You are a UX microcopy writer. Return only the rewritten text, no quotes or commentary.",
            userPrompt = "Rewrite this UI text in a $tone tone: \"$currentText\"",
            temperature = if (p.aiUseTemperature) p.aiTemperature else null,
            maxTokens = if (p.aiUseMaxTokens) p.aiMaxTokens.coerceAtMost(256) else null
        ).getOrElse { "[Fallback · ${it.message?.take(48)}] ${fallback.rewriteUxCopy(currentText, tone)}" }
    }

    override suspend fun generatePalette(themePrompt: String): AiPaletteSuggestion {
        val p = prefsProvider()
        if (!isLiveCloudAi) return fallback.generatePalette(themePrompt)
        val raw = CustomAiClient.chatCompletion(
            baseUrl = p.aiBaseUrl,
            apiKey = p.aiApiKey,
            model = p.aiModel,
            systemPrompt = "Return ONLY a JSON object: {\"name\":\"...\",\"colors\":[{\"name\":\"Primary\",\"hex\":\"#8B5CF6\"},...]} with 6 dark-mode UI hex colors.",
            userPrompt = "Create a cohesive dark UI color palette for: $themePrompt",
            temperature = if (p.aiUseTemperature) p.aiTemperature else null,
            maxTokens = if (p.aiUseMaxTokens) p.aiMaxTokens else null
        ).getOrNull() ?: return fallback.generatePalette(themePrompt)

        return runCatching {
            val jsonStr = raw.substringAfter('{', "").let { if (it.isBlank()) raw else "{$it" }
                .substringBeforeLast('}', "").let { if (it.isBlank()) raw else "$it}" }
            val obj = JSONObject(jsonStr)
            val arr = obj.getJSONArray("colors")
            val tokens = buildList {
                for (i in 0 until arr.length()) {
                    val c = arr.getJSONObject(i)
                    val hex = c.optString("hex", "#8B5CF6")
                    if (Regex("^#[0-9A-Fa-f]{6,8}$").matches(hex)) {
                        add(ColorToken(name = c.optString("name", "Token ${i + 1}"), hex = hex))
                    }
                }
            }
            if (tokens.size >= 3) {
                AiPaletteSuggestion(
                    name = obj.optString("name", themePrompt.take(20)),
                    description = "Generated by ${p.aiModel}",
                    colors = tokens
                )
            } else {
                fallback.generatePalette(themePrompt)
            }
        }.getOrElse { fallback.generatePalette(themePrompt) }
    }

    override suspend fun auditDesign(doc: DesignDocument): List<AiCritiqueItem> = fallback.auditDesign(doc)

    override suspend fun chat(message: String, doc: DesignDocument): String {
        val p = prefsProvider()
        if (!isLiveCloudAi) return fallback.chat(message, doc)
        val page = doc.activePage
        val contextSummary = "Project: ${doc.name} | Frames: ${page.rootIds.size} | Layers: ${page.nodes.size}"
        return CustomAiClient.chatCompletion(
            baseUrl = p.aiBaseUrl,
            apiKey = p.aiApiKey,
            model = p.aiModel,
            systemPrompt = p.aiSystemPrompt,
            userPrompt = "$contextSummary\n\nUser: $message",
            temperature = if (p.aiUseTemperature) p.aiTemperature else null,
            maxTokens = if (p.aiUseMaxTokens) p.aiMaxTokens else null
        ).getOrElse { "Error from ${p.aiModel}: ${it.message ?: "Request failed"}" }
    }
}
