package com.reyzie.hymns.interop

import android.content.Intent
import com.reyzie.hymns.carols.domain.CarolShareLink
import com.reyzie.hymns.carols.domain.CarolShareTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Holds a shared carol link until the Carols screen has opened it. Kept in memory only. */
object CarolShareHandoff {
    private val _pending = MutableStateFlow<CarolShareTarget?>(null)
    val pending: StateFlow<CarolShareTarget?> = _pending.asStateFlow()

    fun handle(intent: Intent) {
        CarolShareLink.parse(intent.dataString)?.let { _pending.value = it }
    }

    fun handled() {
        _pending.value = null
    }
}
