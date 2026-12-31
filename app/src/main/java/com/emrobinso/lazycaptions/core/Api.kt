package com.emrobinso.lazycaptions.core

import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Chat completions kompatibel OpenAI. */
object Api {
    suspend fun chat(c: Config, messages: List<Pair<String, String>>, extra: Map<String, Any> = emptyMap()): JSONObject =
        withContext(Dispatchers.IO) {
            if (c.base.isBlank() || c.model.isBlank() || c.key.isBlank()) {
                throw IOException("Isi base URL, model, dan API key di Setelan.")
            }
            val body = JSONObject().put("model", c.model).put("messages", JSONArray().also { a ->
                messages.forEach { (role, content) -> a.put(JSONObject().put("role", role).put("content", content)) }
            })
            extra.forEach { (k, v) -> body.put(k, v) }
            val con = URL(c.base.trimEnd('/') + "/chat/completions").openConnection() as HttpURLConnection
            try {
                con.requestMethod = "POST"
                con.connectTimeout = 60_000
                con.readTimeout = 60_000
                con.doOutput = true
                con.setRequestProperty("Content-Type", "application/json")
                con.setRequestProperty("Authorization", "Bearer " + c.key)
                con.outputStream.use { it.write(body.toString().toByteArray()) }
                if (con.responseCode !in 200..299) {
                    val err = con.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    throw IOException("API ${con.responseCode}: ${err.take(200)}")
                }
                JSONObject(con.inputStream.bufferedReader().use { it.readText() })
            } catch (e: SocketTimeoutException) {
                throw IOException("Waktu habis (60 detik).", e)
            } finally {
                con.disconnect()
            }
        }

    fun content(j: JSONObject): String {
        val m = j.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
        return if (m == null || m.isNull("content")) "" else m.optString("content")
    }
}
