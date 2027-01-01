package com.reyzie.hymns.data

import android.util.Log
import com.reyzie.hymns.BuildConfig
import io.github.jan.supabase.auth.auth
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

data class JiraTicketResult(
    val success: Boolean,
    val ticketKey: String? = null,
    val ticketUrl: String? = null,
    val errorMessage: String? = null
)

/** Lyric tickets. Jira itself is only reached through the server, so the app holds no Jira token. */
class JiraService {

    private val api = JiraTicketsApi(
        client = httpClient,
        supabaseUrl = BuildConfig.SUPABASE_URL,
        anonKey = BuildConfig.SUPABASE_ANON_KEY,
        accessToken = { auth()?.currentSessionOrNull()?.accessToken },
        refreshAccessToken = {
            auth()?.let {
                it.refreshCurrentSession()
                it.currentSessionOrNull()?.accessToken
            }
        }
    )

    private fun auth() = SupabaseService.getInstance().takeIf { it.isInitialized }?.client?.auth

    suspend fun createTicket(
        songType: String,
        songNumber: Int,
        songTitle: String,
        description: String?,
        appVersion: String,
        guestDeviceId: String,
        isAudioContribution: Boolean = false
    ): JiraTicketResult = withContext(Dispatchers.IO) {
        try {
            val ticket = api.create(
                deviceId = guestDeviceId,
                songType = songType,
                songNumber = songNumber,
                songTitle = songTitle,
                description = description,
                appVersion = appVersion,
                isAudioContribution = isAudioContribution
            )
            JiraTicketResult(true, ticket.key, ticket.url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: JiraTicketsException) {
            Log.w(TAG, "Ticket refused: ${e.message}")
            JiraTicketResult(false, errorMessage = e.message)
        } catch (e: Exception) {
            Log.e(TAG, "Error creating ticket", e)
            JiraTicketResult(false, errorMessage = "Please check your internet connection and try again.")
        }
    }

    /** Refreshes the status and replies of these tickets in Supabase. */
    suspend fun syncTickets(ticketKeys: List<String>, guestDeviceId: String): Unit = withContext(Dispatchers.IO) {
        if (ticketKeys.isEmpty()) return@withContext
        attempt("sync tickets") { api.sync(guestDeviceId, ticketKeys) }
    }

    /** Sends a reply. Null when the server did not confirm it. */
    suspend fun addComment(ticketKey: String, message: String, guestDeviceId: String): TicketMessage? =
        withContext(Dispatchers.IO) {
            attempt("add a comment to $ticketKey") { api.comment(guestDeviceId, ticketKey, message) }
        }

    suspend fun uploadAttachment(
        ticketKey: String,
        fileBytes: ByteArray,
        fileName: String,
        guestDeviceId: String
    ): Boolean = withContext(Dispatchers.IO) {
        attempt("attach a file to $ticketKey") { api.attach(guestDeviceId, ticketKey, fileBytes, fileName) } != null
    }

    private suspend fun <T> attempt(what: String, block: suspend () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Could not $what", e)
            null
        }

    private companion object {
        const val TAG = "JiraService"

        // Shared, because screens create a JiraService each time they open.
        val httpClient by lazy {
            HttpClient(OkHttp) {
                engine {
                    config {
                        connectTimeout(30, TimeUnit.SECONDS)
                        readTimeout(90, TimeUnit.SECONDS) // the server answers an upload only after Jira has stored it
                        writeTimeout(90, TimeUnit.SECONDS)
                    }
                }
            }
        }
    }
}
