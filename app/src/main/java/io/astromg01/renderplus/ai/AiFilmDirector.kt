package io.astromg01.renderplus.ai

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Provider connection diagnostics only.
 * Native creation planning and execution live in AiNativeCreator / NativeToolExecutor.
 */
object AiFilmDirector {
    fun testConnection(settings: AiConnectionSettings) {
        require(settings.apiKey.isNotBlank()) { "Add your API key first." }
        val connection = URL(settings.baseUrl.trimEnd('/') + "/models")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Authorization", "Bearer " + settings.apiKey)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code !in 200..299) {
                val message = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException(apiError(code, message))
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun apiError(code: Int, body: String): String {
        val providerMessage = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
        return when (code) {
            401 -> "API key rejected (401). Check the key in AI settings."
            402 -> "The provider account has no available credits (402)."
            404 -> "Model or endpoint not found (404). Check the model ID and API URL."
            429 -> "Rate limit reached (429). Wait or choose another model."
            else -> providerMessage?.takeIf { it.isNotBlank() }?.take(220)
                ?: "AI provider request failed (HTTP $code)."
        }
    }
}
