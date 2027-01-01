package com.pocketledger.auth

import com.pocketledger.common.InvalidCredentialsException
import com.pocketledger.common.LedgerMetrics
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.security.SecurityRequirements
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
@SecurityRequirements // these endpoints need no token
class AuthController(private val authService: AuthService, private val metrics: LedgerMetrics) {

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an account; returns an access token and seeds default categories")
    fun register(@Valid @RequestBody request: RegisterRequest): AuthResponse =
        authService.register(request).also { metrics.userRegistered() }

    @PostMapping("/login")
    @Operation(summary = "Exchange email and password for an access token")
    fun login(@Valid @RequestBody request: LoginRequest): AuthResponse =
        try {
            authService.login(request).also { metrics.loginSucceeded() }
        } catch (e: InvalidCredentialsException) {
            metrics.loginFailed()
            throw e
        }
}
