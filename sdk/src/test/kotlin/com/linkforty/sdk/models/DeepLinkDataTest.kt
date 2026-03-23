package com.linkforty.sdk.models

import com.squareup.moshi.Moshi
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant

class DeepLinkDataTest {

    private val moshi = Moshi.Builder()
        .add(AnyJsonAdapter())
        .build()
    private val adapter = moshi.adapter(DeepLinkData::class.java)

    @Test
    fun `create deep link data with required fields only`() {
        val data = DeepLinkData(shortCode = "abc123")

        assertEquals("abc123", data.shortCode)
        assertNull(data.iosURL)
        assertNull(data.androidURL)
        assertNull(data.webURL)
        assertNull(data.webFallbackURL)
        assertNull(data.utmParameters)
        assertNull(data.customParameters)
        assertNull(data.deepLinkPath)
        assertNull(data.appScheme)
        assertNull(data.clickedAtMillis)
        assertNull(data.linkId)
    }

    @Test
    fun `create deep link data with all fields`() {
        val data = DeepLinkData(
            shortCode = "test123",
            iosURL = "https://example.com/ios",
            androidURL = "https://example.com/android",
            webURL = "https://example.com/web",
            utmParameters = UTMParameters(source = "google", campaign = "spring"),
            customParameters = mapOf("productId" to "789"),
            deepLinkPath = "/product/123",
            appScheme = "myapp",
            clickedAtMillis = 1_704_067_200_000L,
            linkId = "link-uuid-123"
        )

        assertEquals("test123", data.shortCode)
        assertEquals("https://example.com/ios", data.iosURL)
        assertEquals("https://example.com/android", data.androidURL)
        assertEquals("https://example.com/web", data.webURL)
        assertEquals("google", data.utmParameters?.source)
        assertEquals("789", data.customParameters?.get("productId"))
        assertEquals("/product/123", data.deepLinkPath)
        assertEquals("myapp", data.appScheme)
        assertEquals(1_704_067_200_000L, data.clickedAtMillis)
        assertEquals("link-uuid-123", data.linkId)
    }

    @Test
    fun `clickedAtDate parses millis`() {
        val data = DeepLinkData(
            shortCode = "abc",
            clickedAtMillis = 1_704_067_200_000L
        )

        val instant = data.clickedAtDate()
        assertNotNull(instant)
        assertEquals(Instant.ofEpochMilli(1_704_067_200_000L), instant)
    }

    @Test
    fun `clickedAtDate returns null when clickedAtMillis is null`() {
        val data = DeepLinkData(shortCode = "abc")
        assertNull(data.clickedAtDate())
    }

    @Test
    fun `resolvedWebURL prefers webUrl over webFallbackUrl`() {
        val a = DeepLinkData(shortCode = "a", webURL = "https://w", webFallbackURL = "https://f")
        assertEquals("https://w", a.resolvedWebURL())
        val b = DeepLinkData(shortCode = "b", webFallbackURL = "https://f")
        assertEquals("https://f", b.resolvedWebURL())
    }

    @Test
    fun `JSON encoding uses correct field names`() {
        val data = DeepLinkData(
            shortCode = "abc123",
            iosURL = "https://ios.example.com",
            androidURL = "https://android.example.com",
            webURL = "https://web.example.com"
        )

        val json = adapter.toJson(data)
        assert(json.contains("\"iosUrl\""))
        assert(json.contains("\"androidUrl\""))
        assert(json.contains("\"webUrl\""))
        assert(json.contains("\"shortCode\""))
    }

    @Test
    fun `JSON decoding maps field names correctly`() {
        val json = """
            {
                "shortCode": "abc123",
                "iosUrl": "https://ios.example.com",
                "androidUrl": "https://android.example.com",
                "webUrl": "https://web.example.com",
                "deepLinkPath": "/product/123",
                "appScheme": "myapp",
                "linkId": "uuid-123",
                "clickedAt": 1704067200000
            }
        """.trimIndent()

        val data = adapter.fromJson(json)
        assertNotNull(data)
        assertEquals("abc123", data!!.shortCode)
        assertEquals("https://ios.example.com", data.iosURL)
        assertEquals("https://android.example.com", data.androidURL)
        assertEquals("https://web.example.com", data.webURL)
        assertEquals("/product/123", data.deepLinkPath)
        assertEquals("myapp", data.appScheme)
        assertEquals("uuid-123", data.linkId)
        assertEquals(1_704_067_200_000L, data.clickedAtMillis)
    }

    @Test
    fun `JSON round-trip preserves data`() {
        val original = DeepLinkData(
            shortCode = "round",
            iosURL = "https://ios.example.com",
            androidURL = "https://android.example.com",
            utmParameters = UTMParameters(source = "test", medium = "email"),
            customParameters = mapOf("key" to "value"),
            deepLinkPath = "/test",
            linkId = "id-1"
        )

        val json = adapter.toJson(original)
        val decoded = adapter.fromJson(json)

        assertEquals(original, decoded)
    }

    @Test
    fun `data class equality works`() {
        val data1 = DeepLinkData(shortCode = "abc", linkId = "123")
        val data2 = DeepLinkData(shortCode = "abc", linkId = "123")
        val data3 = DeepLinkData(shortCode = "xyz", linkId = "456")

        assertEquals(data1, data2)
        assert(data1 != data3)
    }
}
