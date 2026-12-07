package com.reyzie.hymns.carols.data

import com.reyzie.hymns.carols.data.model.CarolChurch
import com.reyzie.hymns.carols.data.repository.CarolsSyncSnapshot
import com.reyzie.hymns.carols.data.repository.OFFLINE_NO_MEMORY
import com.reyzie.hymns.carols.data.repository.OFFLINE_WITH_MEMORY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CarolsOfflineNoticeTest {
    private val church = CarolChurch(id = "c1", name = "Bethel", createdByUserId = "u", createdAt = "t")

    @Test
    fun `offline with saved songs says they came from memory`() {
        val snapshot = CarolsSyncSnapshot(listOf(church), emptyList(), emptyList(), keptLocalOnly = true, offline = true)
        assertEquals("Loaded songs from memory. Connect to the internet.", snapshot.offlineNotice())
        assertEquals(OFFLINE_WITH_MEMORY, snapshot.offlineNotice())
        assertNull(snapshot.userHint())
    }

    @Test
    fun `offline with nothing saved asks to connect`() {
        val snapshot = CarolsSyncSnapshot(emptyList(), emptyList(), emptyList(), offline = true)
        assertEquals(OFFLINE_NO_MEMORY, snapshot.offlineNotice())
        assertEquals(OFFLINE_NO_MEMORY, snapshot.userHint())
    }

    @Test
    fun `online sync shows no offline notice`() {
        val snapshot = CarolsSyncSnapshot(listOf(church), emptyList(), emptyList())
        assertNull(snapshot.offlineNotice())
    }
}
