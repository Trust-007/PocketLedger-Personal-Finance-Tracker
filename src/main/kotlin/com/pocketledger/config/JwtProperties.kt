package com.pocketledger.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "pocketledger.jwt")
data class JwtProperties(
    /** HMAC-SHA256 signing key. Must be at least 32 bytes (256 bits). */
    val secret: String,
    val issuer: String = "pocketledger",
    val expiration: Duration = Duration.ofHours(1),
) {
    init {
        require(secret.toByteArray().size >= MIN_SECRET_BYTES) {
            "pocketledger.jwt.secret (JWT_SECRET) must be set and at least $MIN_SECRET_BYTES bytes long"
        }
        require(!expiration.isNegative && !expiration.isZero) { "pocketledger.jwt.expiration must be positive" }
    }

    companion object {
        const val MIN_SECRET_BYTES = 32
    }
}
