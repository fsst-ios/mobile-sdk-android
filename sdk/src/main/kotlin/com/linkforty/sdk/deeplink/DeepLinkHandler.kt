package com.linkforty.sdk.deeplink

import android.net.Uri
import com.linkforty.sdk.LinkFortyLogger
import com.linkforty.sdk.fingerprint.FingerprintCollectorProtocol
import com.linkforty.sdk.models.DeepLinkData
import com.linkforty.sdk.network.HttpMethod
import com.linkforty.sdk.network.NetworkManagerProtocol
import com.linkforty.sdk.network.request
import com.linkforty.sdk.utilities.UrlParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLEncoder

/** Deferred install attribution (organic = null). */
typealias DeferredDeepLinkCallback = (DeepLinkData?) -> Unit

/** App opened via a deep link: `(uri, data)`. */
typealias DeepLinkCallback = (Uri, DeepLinkData?) -> Unit

/** Deep-link entry ([handleDeepLink]) and deferred install payload. */
internal class DeepLinkHandler {

    private val scope = CoroutineScope(Dispatchers.Default)

    private val deferredDeepLinkCallbacks = mutableListOf<DeferredDeepLinkCallback>()
    private val deepLinkCallbacks = mutableListOf<DeepLinkCallback>()

    private var networkManager: NetworkManagerProtocol? = null
    private var fingerprintCollector: FingerprintCollectorProtocol? = null

    private var deferredDeepLinkDelivered = false
    private var cachedDeferredDeepLink: DeepLinkData? = null

    fun configure(
        networkManager: NetworkManagerProtocol,
        fingerprintCollector: FingerprintCollectorProtocol
    ) {
        this.networkManager = networkManager
        this.fingerprintCollector = fingerprintCollector
    }

    fun onDeferredDeepLink(callback: DeferredDeepLinkCallback) {
        synchronized(this) {
            deferredDeepLinkCallbacks.add(callback)

            if (deferredDeepLinkDelivered) {
                val data = cachedDeferredDeepLink
                scope.launch {
                    withContext(Dispatchers.Main) {
                        callback(data)
                    }
                }
            }
        }
    }

    fun deliverDeferredDeepLink(deepLinkData: DeepLinkData?) {
        scope.launch {
            val callbacks = synchronized(this@DeepLinkHandler) {
                cachedDeferredDeepLink = deepLinkData
                deferredDeepLinkDelivered = true

                LinkFortyLogger.log(
                    "Deferred deep link: ${deepLinkData?.shortCode ?: "organic"}"
                )

                deferredDeepLinkCallbacks.toList()
            }

            withContext(Dispatchers.Main) {
                callbacks.forEach { it(deepLinkData) }
            }
        }
    }

    fun onDeepLink(callback: DeepLinkCallback) {
        synchronized(this) {
            deepLinkCallbacks.add(callback)
        }
    }

    /** URI that opened the app (App Link or custom scheme). */
    fun handleDeepLink(uri: Uri) {
        scope.launch {
            LinkFortyLogger.log("Deep link: $uri")

            val localData = UrlParser.parseDeepLink(uri)

            val resolvedData = if (networkManager != null && fingerprintCollector != null) {
                resolveUrl(uri, fallback = localData)
            } else {
                localData
            }

            val callbacks = synchronized(this@DeepLinkHandler) {
                deepLinkCallbacks.toList()
            }

            if (resolvedData != null) {
                LinkFortyLogger.log("Link data: $resolvedData")
            } else {
                LinkFortyLogger.log("No link data for URI")
            }

            withContext(Dispatchers.Main) {
                callbacks.forEach { it(uri, resolvedData) }
            }
        }
    }

    fun clearCallbacks() {
        synchronized(this) {
            deferredDeepLinkCallbacks.clear()
            deepLinkCallbacks.clear()
            deferredDeepLinkDelivered = false
            cachedDeferredDeepLink = null
        }
    }

    /** Maps `/ios|android/{slug}/…` to `GET /api/sdk/v1/resolve/…`. */
    internal fun buildResolvePath(pathSegments: List<String>): String? {
        if (pathSegments.size < 3) return null
        val plat = pathSegments[0]
        if (plat != "ios" && plat != "android") return null
        val rest = pathSegments.drop(2)
        if (rest.isEmpty()) return null
        val base = "/api/sdk/v1/resolve"
        return when {
            rest.size == 1 -> "$base/${rest[0]}"
            rest[0] == "t" && rest.size >= 3 -> "$base/t/${rest[1]}/${rest[2]}"
            else -> null
        }
    }

    private suspend fun resolveUrl(uri: Uri, fallback: DeepLinkData?): DeepLinkData? {
        val networkManager = networkManager ?: return fallback
        val fingerprintCollector = fingerprintCollector ?: return fallback

        val pathSegments = uri.pathSegments ?: return fallback
        val resolvePath = buildResolvePath(pathSegments) ?: return fallback

        val fingerprint = fingerprintCollector.collectFingerprint(
            attributionWindowHours = 168,
            deviceId = null
        )

        val queryString = listOf(
            "fp_tz" to fingerprint.timezone,
            "fp_lang" to fingerprint.language,
            "fp_sw" to fingerprint.screenWidth.toString(),
            "fp_sh" to fingerprint.screenHeight.toString(),
            "fp_platform" to fingerprint.platform,
            "fp_pv" to fingerprint.platformVersion
        ).joinToString("&") { (k, v) ->
            "$k=${URLEncoder.encode(v, Charsets.UTF_8.name())}"
        }

        val endpoint = "$resolvePath?$queryString"

        return try {
            val resolved: DeepLinkData = networkManager.request(
                endpoint = endpoint,
                method = HttpMethod.GET
            )
            LinkFortyLogger.log("Resolve OK: $uri")
            resolved
        } catch (e: Exception) {
            LinkFortyLogger.log("Resolve failed: ${e.message}")
            fallback
        }
    }
}
