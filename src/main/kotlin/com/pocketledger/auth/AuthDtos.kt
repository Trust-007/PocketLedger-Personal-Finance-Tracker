package com.pocketledger.auth

import com.pocketledger.user.UserResponse
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class RegisterRequest(
    @field:NotBlank
    @field:Email
    @field:Size(max = 255)
    val email: String?,

    // BCrypt only uses the first 72 bytes of a password.
    @field:NotNull
    @field:Size(min = 8, max = 72, message = "must be between 8 and 72 characters")
    val password: String?,

    @field:NotBlank
    @field:Size(max = 100)
    val displayName: String?,

    @field:Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter ISO 4217 code such as USD")
    val currency: String? = null,
)

data class LoginRequest(
    @field:NotBlank
    val email: String?,

    @field:NotBlank
    val password: String?,
)

data class AuthResponse(
    val accessToken: String,
    val tokenType: String = "Bearer",
    /** Seconds until the token expires. */
    val expiresIn: Long,
    val user: UserResponse,
)
