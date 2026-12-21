package com.reyzie.hymns.carols.domain

import com.reyzie.hymns.carols.data.model.CarolChurch
import com.reyzie.hymns.carols.data.model.CarolSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class CarolShareLinkTest {
    private val church = "8c153afc-65f5-46ea-96fe-0b0952882e46"
    private val song = "03b3291e-0f45-4c57-ab49-86866cfbeea5"
    private val web = "https://projects.reyziehomelab.com/app-redirection/carols/"

    @Test
    fun `no ids links to all carols`() {
        assertEquals(web, CarolShareLink.webUrl())
    }

    @Test
    fun `a church link names the church`() {
        assertEquals("$web?church=$church", CarolShareLink.webUrl(churchId = church))
    }

    @Test
    fun `a song link names the church and the song`() {
        assertEquals("$web?church=$church&song=$song", CarolShareLink.webUrl(churchId = church, songId = song))
    }

    @Test
    fun `a web link reads back to what it was made from`() {
        assertEquals(CarolShareTarget(church, song), CarolShareLink.parse(CarolShareLink.webUrl(church, song)))
        assertEquals(CarolShareTarget(), CarolShareLink.parse(web))
    }

    @Test
    fun `the open-in-app link from the web page is understood`() {
        assertEquals(CarolShareTarget(church, null), CarolShareLink.parse("csihymns://carol_share?church=$church"))
        assertEquals(CarolShareTarget(), CarolShareLink.parse("csihymns://carol_share?"))
    }

    @Test
    fun `ids that are not ids are dropped`() {
        assertEquals(CarolShareTarget(), CarolShareLink.parse("$web?church=abc&song=%27%20or%201=1"))
    }

    @Test
    fun `other links are ignored`() {
        assertNull(CarolShareLink.parse(null))
        assertNull(CarolShareLink.parse("csihymns://carols"))
        assertNull(CarolShareLink.parse("com.reyzie.hymns://callback#access_token=x"))
        assertNull(CarolShareLink.parse("https://example.com/app-redirection/carols/?church=$church"))
        assertNull(CarolShareLink.parse("https://projects.reyziehomelab.com/app-redirection/hymns/"))
        assertNull(CarolShareLink.parse("not a link"))
    }

    private val churches = listOf(CarolChurch(id = church, name = "Church", createdByUserId = "u", createdAt = "now"))
    private val songs = listOf(CarolSong(id = song, churchId = church, title = "Carol", lyrics = "la", createdByUserId = "u", createdAt = "now"))

    @Test
    fun `a song link opens the song inside its church`() {
        val target = CarolShareTarget(songId = song)

        assertEquals(CarolShareTarget(church, song), target.resolve(churches, songs))
    }

    @Test
    fun `a deleted song falls back to its church`() {
        val target = CarolShareTarget(church, "11111111-1111-1111-1111-111111111111")

        assertFalse(target.isIn(churches, songs))
        assertEquals(CarolShareTarget(church), target.resolve(churches, songs))
    }

    @Test
    fun `an unknown church falls back to the church list`() {
        assertEquals(CarolShareTarget(), CarolShareTarget(church).resolve(emptyList(), emptyList()))
    }
}
