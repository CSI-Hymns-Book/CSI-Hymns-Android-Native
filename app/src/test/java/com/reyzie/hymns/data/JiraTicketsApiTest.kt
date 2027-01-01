package com.reyzie.hymns.data

import com.reyzie.hymns.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ServerSocket
import java.util.concurrent.TimeUnit

class JiraTicketsApiTest {

    private class Sent(val url: String, val apikey: String?, val authorization: String?, val body: String)

    private val sent = mutableListOf<Sent>()

    /** Answers the requests with [answers] in order. */
    private fun api(
        vararg answers: Pair<HttpStatusCode, String>,
        token: String? = null,
        refreshed: String? = null
    ): JiraTicketsApi {
        val engine = MockEngine { request ->
            sent += Sent(
                url = request.url.toString(),
                apikey = request.headers["apikey"],
                authorization = request.headers["Authorization"],
                body = request.body.toByteArray().decodeToString()
            )
            val (status, body) = answers[sent.size - 1]
            respond(body, status)
        }
        return JiraTicketsApi(HttpClient(engine), "https://project.test/", "public-key", { token }, { refreshed })
    }

    private suspend fun JiraTicketsApi.report() = create(
        deviceId = "device_1",
        songType = LyricsTicketType.MT_HYMN,
        songNumber = 7,
        songTitle = "ಕರ್ತನೇ \"A\"",
        description = null,
        appVersion = "6.1.5",
        isAudioContribution = false
    )

    private val created = HttpStatusCode.OK to """{"ticketKey":"CHB-9","ticketUrl":"https://jira.test/browse/CHB-9"}"""

    @Test
    fun `no Jira setting is compiled into the app`() {
        assertEquals(emptyList<String>(), BuildConfig::class.java.fields.map { it.name }.filter { "JIRA" in it })
    }

    @Test
    fun `a guest report goes to the server with the device id and no session`() = runBlocking {
        val ticket = api(created).report()

        assertEquals(JiraTicketsApi.CreatedTicket("CHB-9", "https://jira.test/browse/CHB-9"), ticket)
        val request = sent.single()
        assertEquals("https://project.test/functions/v1/jira-tickets", request.url)
        assertEquals("public-key", request.apikey)
        assertNull(request.authorization)
        val body = JSONObject(request.body)
        assertEquals("create", body.getString("action"))
        assertEquals("android", body.getString("platform"))
        assertEquals("device_1", body.getString("deviceId"))
        assertEquals("M.T. Hymn", body.getString("songType"))
        assertEquals(7, body.getInt("songNumber"))
        assertEquals("ಕರ್ತನೇ \"A\"", body.getString("songTitle"))
        assertEquals("", body.getString("description"))
        assertFalse(body.getBoolean("isAudioContribution"))
    }

    @Test
    fun `an expired session is refreshed and the report sent once more`() = runBlocking {
        val expired = HttpStatusCode.Unauthorized to """{"error":"Your sign-in has expired."}"""
        api(expired, created, token = "old", refreshed = "new").report()
        assertEquals(listOf("Bearer old", "Bearer new"), sent.map { it.authorization })
    }

    @Test
    fun `a refusal carries the server's own message`() {
        val limited = HttpStatusCode.TooManyRequests to """{"error":"Too many requests.","code":"rate_limited"}"""
        val error = assertThrows(JiraTicketsException::class.java) { runBlocking { api(limited).report() } }
        assertEquals("Too many requests.", error.message)
    }

    @Test
    fun `an answer that is not JSON still gives a readable message`() {
        val broken = HttpStatusCode.BadGateway to "<html>"
        val error = assertThrows(JiraTicketsException::class.java) { runBlocking { api(broken).report() } }
        assertTrue(error.message!!.startsWith("Reporting is not available"))
    }

    @Test
    fun `no answer in time warns that the report may have been received`() {
        ServerSocket(0).use { silent ->
            val client = HttpClient(OkHttp) { engine { config { readTimeout(200, TimeUnit.MILLISECONDS) } } }
            val api = JiraTicketsApi(client, "http://127.0.0.1:${silent.localPort}", "public-key", { null }, { null })
            val error = assertThrows(JiraTicketsException::class.java) { runBlocking { api.report() } }
            assertTrue(error.message!!.contains("may still have been received"))
        }
    }

    @Test
    fun `a reply returns the stored message`() = runBlocking {
        val stored = HttpStatusCode.OK to
            """{"message":{"id":"m1","ticket_id":"t1","ticket_key":"CHB-5","sender":"user","message":"Hi","extra":1}}"""
        val message = api(stored).comment("device_1", "CHB-5", "Hi")
        assertEquals(TicketMessage("m1", "t1", "CHB-5", "user", "Hi"), message)
    }

    @Test
    fun `all tickets are synced in one request`() = runBlocking {
        api(HttpStatusCode.OK to """{"synced":[]}""").sync("device_1", listOf("CHB-1", "CHB-2"))
        assertEquals("""["CHB-1","CHB-2"]""", JSONObject(sent.single().body).getJSONArray("ticketKeys").toString())
    }

    @Test
    fun `an attachment is sent as a named file part`() = runBlocking {
        api(HttpStatusCode.OK to """{"ok":true}""").attach("device_1", "CHB-5", "MThd".toByteArray(), "my \"tune\".mid")
        val body = sent.single().body
        assertTrue(body, body.contains("name=file; filename=\"my tune.mid\"") || body.contains("name=\"file\"; filename=\"my tune.mid\""))
        assertTrue(body, body.contains("CHB-5") && body.contains("MThd"))
    }

    @Test
    fun `only the audio types the server takes are accepted`() {
        assertTrue(JiraTicketsApi.isAcceptedAudioFile("Tune.MID"))
        assertFalse(JiraTicketsApi.isAcceptedAudioFile("tune.exe"))
        assertFalse(JiraTicketsApi.isAcceptedAudioFile("tune"))
    }
}
