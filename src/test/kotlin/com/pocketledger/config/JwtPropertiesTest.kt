package com.pocketledger.config

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Duration
import kotlin.test.assertEquals

class JwtPropertiesTest {

    @Test
    fun `rejects a missing secret`() {
        assertThrows<IllegalArgumentException> { JwtProperties(secret = "") }
    }

    @Test
    fun `rejects a secret shorter than 32 bytes`() {
        assertThrows<IllegalArgumentException> { JwtProperties(secret = "a".repeat(31)) }
    }

    @Test
    fun `rejects a non-positive expiration`() {
        assertThrows<IllegalArgumentException> { JwtProperties(secret = "a".repeat(32), expiration = Duration.ZERO) }
    }

    @Test
    fun `accepts a 32-byte secret`() {
        assertEquals(Duration.ofHours(1), JwtProperties(secret = "a".repeat(32)).expiration)
    }
}
