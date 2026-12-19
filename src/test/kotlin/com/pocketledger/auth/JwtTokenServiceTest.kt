package com.pocketledger.auth

import com.pocketledger.config.JwtProperties
import com.pocketledger.config.SecurityConfig
import com.pocketledger.user.User
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.oauth2.jwt.JwtValidationException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals

class JwtTokenServiceTest {

    private val properties = JwtProperties(secret = "unit-test-secret-0123456789-abcdefghij", expiration = Duration.ofMinutes(30))
    private val config = SecurityConfig(properties)
    private val key = config.jwtSigningKey()
    private val decoder = config.jwtDecoder(key)
    private val user = User(email = "ada@example.com", passwordHash = "x", displayName = "Ada").apply { id = 42 }

    private fun service(clock: Clock) = JwtTokenService(config.jwtEncoder(key), properties, clock)

    @Test
    fun `issued token decodes with the user id as subject`() {
        val token = service(Clock.systemUTC()).issue(user)

        val jwt = decoder.decode(token.value)

        assertEquals("42", jwt.subject)
        assertEquals("ada@example.com", jwt.getClaimAsString("email"))
        assertEquals("pocketledger", jwt.getClaimAsString("iss"))
        assertEquals(1800, token.expiresInSeconds)
    }

    @Test
    fun `expired token is rejected`() {
        val longAgo = Clock.fixed(Instant.now().minus(Duration.ofHours(2)), ZoneOffset.UTC)
        val token = service(longAgo).issue(user)

        assertThrows<JwtValidationException> { decoder.decode(token.value) }
    }

    @Test
    fun `token signed with another key is rejected`() {
        val otherProps = JwtProperties(secret = "a-completely-different-secret-0123456789")
        val otherConfig = SecurityConfig(otherProps)
        val forged = JwtTokenService(otherConfig.jwtEncoder(otherConfig.jwtSigningKey()), otherProps, Clock.systemUTC())
            .issue(user)

        assertThrows<Exception> { decoder.decode(forged.value) }
    }
}
