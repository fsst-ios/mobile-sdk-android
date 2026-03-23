package com.linkforty.sdk.models

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.time.Instant

/**
 * Deep link data from `POST /api/sdk/v1/install` (`deepLinkData`), `GET /api/sdk/v1/resolve/...`, or local parsing.
 */
@JsonClass(generateAdapter = true)
data class DeepLinkData(
    /** The short code of the link (e.g., "abc123") */
    val shortCode: String,

    /** iOS-specific URL (Universal Link or custom scheme) */
    @Json(name = "iosUrl") val iosURL: String? = null,

    /** Android-specific URL (App Link or custom scheme) */
    @Json(name = "androidUrl") val androidURL: String? = null,

    /** Web fallback URL from resolve API (`webUrl`) */
    @Json(name = "webUrl") val webURL: String? = null,

    /** Web fallback from install attribution payload (`webFallbackUrl`) */
    @Json(name = "webFallbackUrl") val webFallbackURL: String? = null,

    /** Original long URL (install attribution) */
    val originalUrl: String? = null,

    /** UTM parameters from the link */
    val utmParameters: UTMParameters? = null,

    /** Custom parameters from resolve (`customParameters`) */
    val customParameters: Map<String, String>? = null,

    /** Deep link parameters from install attribution (`deepLinkParameters`) */
    val deepLinkParameters: Map<String, @JvmSuppressWildcards Any>? = null,

    /** Deep link path for in-app routing (e.g., "/product/123") */
    val deepLinkPath: String? = null,

    /** App URI scheme (e.g., "myapp") */
    val appScheme: String? = null,

    /**
     * Click time: Unix milliseconds from the server (`clickedAt`), or null.
     * Resolve and install payloads use numeric epoch millis per OpenAPI.
     */
    @Json(name = "clickedAt") val clickedAtMillis: Long? = null,

    /** The link ID from the backend */
    val linkId: String? = null,

    /** Attribution confidence from install `deepLinkData` */
    val confidenceScore: Double? = null,

    /** Matched fingerprint factors from install `deepLinkData` */
    val matchedFactors: List<String>? = null
) {
    /** Prefer `webUrl` (resolve) then `webFallbackUrl` (install). */
    fun resolvedWebURL(): String? = webURL ?: webFallbackURL

    /**
     * Parses [clickedAtMillis] as an [Instant], or null if absent.
     * Legacy ISO-8601 strings are no longer used by the server for this field.
     */
    fun clickedAtDate(): Instant? = clickedAtMillis?.let { Instant.ofEpochMilli(it) }
}
