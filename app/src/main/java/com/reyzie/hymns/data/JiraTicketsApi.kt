package com.reyzie.hymns.data

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.SocketTimeoutException

/** A refusal from the server. [message] is written for the person using the app. */
class JiraTicketsException(message: String) : Exception(message)

/**
 * Talks to the jira-tickets Edge Function (supabase/functions/jira-tickets), which holds the Jira
 * token. Signed-in people are identified by their session, everyone else by [deviceId].
 */
class JiraTicketsApi(
    private val client: HttpClient,
    private val supabaseUrl: String,
    private val anonKey: String,
    private val accessToken: () -> String?,
    private val refreshAccessToken: suspend () -> String?
) {
    data class CreatedTicket(val key: String, val url: String)

    suspend fun create(
        deviceId: String,
        songType: String,
        songNumber: Int,
        songTitle: String,
        description: String?,
        appVersion: String,
        isAudioContribution: Boolean
    ): CreatedTicket {
        val reply = send("create", deviceId) {
            put("songType", songType)
            put("songNumber", songNumber)
            put("songTitle", songTitle)
            put("description", description.orEmpty())
            put("appVersion", appVersion)
            put("isAudioContribution", isAudioContribution)
        }
        return CreatedTicket(
            key = reply.getValue("ticketKey").jsonPrimitive.content,
            url = reply.getValue("ticketUrl").jsonPrimitive.content
        )
    }

    /** Posts the reply to Jira and returns the message as the server stored it. */
    suspend fun comment(deviceId: String, ticketKey: String, message: String): TicketMessage {
        val reply = send("comment", deviceId) {
            put("ticketKey", ticketKey)
            put("message", message)
        }
        return json.decodeFromJsonElement(TicketMessage.serializer(), reply.getValue("message"))
    }

    /** Asks the server to copy the status and replies of these tickets from Jira into Supabase. */
    suspend fun sync(deviceId: String, ticketKeys: List<String>) {
        send("sync", deviceId) {
            put("ticketKeys", JsonArray(ticketKeys.map(::JsonPrimitive)))
        }
    }

    suspend fun attach(deviceId: String, ticketKey: String, fileBytes: ByteArray, fileName: String) {
        request {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append("deviceId", deviceId)
                        append("ticketKey", ticketKey)
                        append("file", fileBytes, Headers.build {
                            append(HttpHeaders.ContentType, "application/octet-stream")
                            append(HttpHeaders.ContentDisposition, "filename=\"${fileName.replace("\"", "")}\"")
                        })
                    }
                )
            )
        }
    }

    private suspend fun send(
        action: String,
        deviceId: String,
        fields: JsonObjectBuilder.() -> Unit
    ): JsonObject {
        val body = buildJsonObject {
            put("action", action)
            put("platform", "android")
            put("deviceId", deviceId)
            fields()
        }.toString()
        return request {
            contentType(ContentType.Application.Json)
            setBody(body)
        }
    }

    private suspend fun request(content: HttpRequestBuilder.() -> Unit): JsonObject {
        val token = accessToken()
        var response = post(token, content)
        // A session can run out while the app was in the background.
        if (response.first == 401 && token != null) {
            refreshAccessToken()?.let { response = post(it, content) }
        }
        val (status, body) = response
        val reply = runCatching { json.parseToJsonElement(body) as JsonObject }.getOrNull()
        if (status !in 200..299 || reply == null) {
            throw JiraTicketsException(
                (reply?.get("error") as? JsonPrimitive)?.contentOrNull
                    ?: "Reporting is not available right now. Please try again later."
            )
        }
        return reply
    }

    private suspend fun post(token: String?, content: HttpRequestBuilder.() -> Unit): Pair<Int, String> {
        val response = try {
            client.post("${supabaseUrl.trimEnd('/')}/functions/v1/jira-tickets") {
                header("apikey", anonKey)
                if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
                content()
            }
        } catch (e: SocketTimeoutException) {
            // Jira may have stored it already, and sending it again would store it twice.
            throw JiraTicketsException(
                "No answer came back in time. It may still have been received, so please wait before sending it again."
            )
        }
        return response.status.value to response.bodyAsText()
    }

    companion object {
        /** The server refuses more than this. */
        const val MAX_ATTACHMENT_BYTES = 20 * 1024 * 1024

        /** The file types the server accepts. */
        private val AUDIO_EXTENSIONS = setOf("mid", "midi", "mp3", "ogg", "wav", "m4a", "aac", "flac")

        fun isAcceptedAudioFile(fileName: String): Boolean =
            fileName.substringAfterLast('.', "").lowercase() in AUDIO_EXTENSIONS

        private val json = Json { ignoreUnknownKeys = true }
    }
}
