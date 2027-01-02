package com.shizq.bika.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Single source of truth for "does the device currently have usable internet?".
 * Screens use this after a request fails to replace low-level exceptions such as
 * "Failed to connect to ..." with the same friendly offline message.
 */
object UnifiedConnectivity {
    const val OFFLINE_MESSAGE = "当前网络不可用，请检查网络连接后重试。"
    const val OFFLINE_KEEP_MESSAGE = "当前网络不可用，请检查网络连接后重试。已保留上次加载的内容。"

    fun isOnline(context: Context): Boolean {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        // NET_CAPABILITY_VALIDATED is based on Android's own validation
        // probe. A partial-connectivity network can still reach the app's
        // hosts; treating that as offline hides the real error and skips
        // the reader's host-switch/retry path.
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

/**
 * Picks the message shown after a failed request. Kept pure so the behavior
 * is unit-testable without Android networking stubs.
 */
internal fun networkErrorMessage(
    online: Boolean,
    raw: String?,
    fallback: String,
    offlineText: String = UnifiedConnectivity.OFFLINE_MESSAGE,
): String {
    if (!online) return offlineText
    return raw?.trim()?.takeIf { it.isNotEmpty() }?.take(180) ?: fallback
}
