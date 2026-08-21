package com.adnoise.app.work

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Hands a foreground noise session off to the UI layer, which owns the WebView
 * instance (#5: one WebView per session, sequential navigations). The
 * Compose screens that consume this (#15) and the ad-click simulation that
 * hooks into the WebView's shouldInterceptRequest (#23) aren't built yet —
 * this is the extension point they attach to.
 */
object ForegroundSessionBus {

    data class NoiseSessionRequest(val category: String, val urls: List<String>)

    private val _requests = MutableSharedFlow<NoiseSessionRequest>(extraBufferCapacity = 1)
    val requests: SharedFlow<NoiseSessionRequest> = _requests

    suspend fun request(category: String, urls: List<String>) {
        _requests.emit(NoiseSessionRequest(category, urls))
    }
}
