package com.reyzie.hymns.data

import com.reyzie.hymns.data.ChristmasForcePushOutcome.AdoptVersion
import com.reyzie.hymns.data.ChristmasForcePushOutcome.ForceApply
import com.reyzie.hymns.data.ChristmasForcePushOutcome.NoOp
import org.junit.Assert.assertEquals
import org.junit.Test

class ChristmasForcePushTest {
    @Test
    fun `missing server version does nothing`() {
        assertEquals(NoOp, decideChristmasForcePush(null, null, true))
        assertEquals(NoOp, decideChristmasForcePush(null, 3L, false))
    }

    @Test
    fun `first run adopts the server version without forcing`() {
        assertEquals(AdoptVersion(0L), decideChristmasForcePush(0L, null, true))
        assertEquals(AdoptVersion(7L), decideChristmasForcePush(7L, null, null))
    }

    @Test
    fun `newer push forces the server value`() {
        assertEquals(ForceApply(2L, true), decideChristmasForcePush(2L, 1L, true))
        assertEquals(ForceApply(2L, false), decideChristmasForcePush(2L, 1L, false))
    }

    @Test
    fun `same version is a no-op`() {
        assertEquals(NoOp, decideChristmasForcePush(4L, 4L, true))
    }

    @Test
    fun `push is not consumed when the server christmas value is null`() {
        assertEquals(NoOp, decideChristmasForcePush(2L, 1L, null))
    }

    @Test
    fun `after a force the next equal-version fetch is a no-op`() {
        val first = decideChristmasForcePush(2L, 1L, true) as ForceApply
        assertEquals(NoOp, decideChristmasForcePush(2L, first.version, true))
    }
}
