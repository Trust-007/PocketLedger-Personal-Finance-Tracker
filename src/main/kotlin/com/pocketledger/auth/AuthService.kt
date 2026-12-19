package com.pocketledger.auth

import com.pocketledger.category.CategoryService
import com.pocketledger.common.BadRequestException
import com.pocketledger.common.ConflictException
import com.pocketledger.common.InvalidCredentialsException
import com.pocketledger.user.User
import com.pocketledger.user.UserRepository
import com.pocketledger.user.UserResponse
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Currency

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val categoryService: CategoryService,
    private val passwordEncoder: PasswordEncoder,
    private val tokenService: JwtTokenService,
) {
    /** A real BCrypt hash, so a login for an unknown email costs as much time as one with a wrong password. */
    private val dummyHash: String by lazy { passwordEncoder.encode("dummy-password-for-timing")!! }

    @Transactional
    fun register(request: RegisterRequest): AuthResponse {
        val email = normalizeEmail(request.email!!)
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ConflictException("An account with this email already exists")
        }
        val currency = request.currency ?: DEFAULT_CURRENCY
        if (Currency.getAvailableCurrencies().none { it.currencyCode == currency }) {
            throw BadRequestException("Unknown currency code: $currency")
        }
        val user = userRepository.save(
            User(
                email = email,
                passwordHash = passwordEncoder.encode(request.password!!)!!,
                displayName = request.displayName!!.trim(),
                currency = currency,
            ),
        )
        categoryService.createDefaults(user)
        return authResponse(user)
    }

    @Transactional(readOnly = true)
    fun login(request: LoginRequest): AuthResponse {
        val user = userRepository.findByEmailIgnoreCase(normalizeEmail(request.email!!))
        if (user == null) {
            passwordEncoder.matches(request.password!!, dummyHash)
            throw InvalidCredentialsException()
        }
        if (!passwordEncoder.matches(request.password!!, user.passwordHash)) {
            throw InvalidCredentialsException()
        }
        return authResponse(user)
    }

    private fun authResponse(user: User): AuthResponse {
        val token = tokenService.issue(user)
        return AuthResponse(
            accessToken = token.value,
            expiresIn = token.expiresInSeconds,
            user = UserResponse.from(user),
        )
    }

    private fun normalizeEmail(email: String) = email.trim().lowercase()

    private companion object {
        const val DEFAULT_CURRENCY = "USD"
    }
}
