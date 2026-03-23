package com.linkforty.sdk.deeplink

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DeepLinkResolvePathTest {

    private val handler = DeepLinkHandler()

    @Test
    fun `ios plain`() {
        assertEquals("/api/sdk/v1/resolve/abc", handler.buildResolvePath(listOf("ios", "myapp", "abc")))
    }

    @Test
    fun `android template`() {
        assertEquals(
            "/api/sdk/v1/resolve/t/tmpl/xyz",
            handler.buildResolvePath(listOf("android", "myapp", "t", "tmpl", "xyz"))
        )
    }

    @Test
    fun `not ios or android`() {
        assertNull(handler.buildResolvePath(listOf("l", "abc")))
        assertNull(handler.buildResolvePath(listOf("abc")))
        assertNull(handler.buildResolvePath(listOf("t", "a", "b")))
    }

    @Test
    fun `ios slug only`() {
        assertNull(handler.buildResolvePath(listOf("ios", "myapp")))
    }

    @Test
    fun `empty`() {
        assertNull(handler.buildResolvePath(emptyList()))
    }
}
