package com.pocketledger.auth

import com.pocketledger.category.CategoryService
import com.pocketledger.common.BadRequestException
import com.pocketledger.common.ConflictException
import com.pocketledger.common.InvalidCredentialsException
import com.pocketledger.user.User
import com.pocketledger.user.UserRepository
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class AuthServiceTest {

    private val userRepository = mockk<UserRepository>()
    private val categoryService = mockk<CategoryService>()
    private val tokenService = mockk<JwtTokenService>()
    private val passwordEncoder = BCryptPasswordEncoder(4) // low cost keeps the tests fast
    private val service = AuthService(userRepository, categoryService, passwordEncoder, tokenService)

    init {
        every { tokenService.issue(any()) } returns IssuedToken("token", 3600)
        every { categoryService.createDefaults(any()) } just runs
    }

    @Test
    fun `register normalizes the email, hashes the password and seeds categories`() {
        val saved = slot<User>()
        every { userRepository.existsByEmailIgnoreCase("ada@example.com") } returns false
        every { userRepository.save(capture(saved)) } answers { saved.captured.apply { id = 1 } }

        val response = service.register(RegisterRequest("  Ada@Example.com ", "s3cret-pass", " Ada ", "EUR"))

        assertEquals("ada@example.com", saved.captured.email)
        assertEquals("Ada", saved.captured.displayName)
        assertEquals("EUR", saved.captured.currency)
        assertNotEquals("s3cret-pass", saved.captured.passwordHash)
        assert(passwordEncoder.matches("s3cret-pass", saved.captured.passwordHash))
        assertEquals("token", response.accessToken)
        verify { categoryService.createDefaults(saved.captured) }
    }

    @Test
    fun `register defaults the currency to USD`() {
        val saved = slot<User>()
        every { userRepository.existsByEmailIgnoreCase(any()) } returns false
        every { userRepository.save(capture(saved)) } answers { saved.captured.apply { id = 1 } }

        service.register(RegisterRequest("ada@example.com", "s3cret-pass", "Ada"))

        assertEquals("USD", saved.captured.currency)
    }

    @Test
    fun `register rejects a duplicate email`() {
        every { userRepository.existsByEmailIgnoreCase("ada@example.com") } returns true

        assertThrows<ConflictException> { service.register(RegisterRequest("ada@example.com", "s3cret-pass", "Ada")) }
        verify(exactly = 0) { userRepository.save(any()) }
    }

    @Test
    fun `register rejects an unknown currency code`() {
        every { userRepository.existsByEmailIgnoreCase(any()) } returns false

        assertThrows<BadRequestException> {
            service.register(RegisterRequest("ada@example.com", "s3cret-pass", "Ada", "XYZ"))
        }
    }

    @Test
    fun `login succeeds with the right password`() {
        val user = User("ada@example.com", passwordEncoder.encode("s3cret-pass")!!, "Ada").apply { id = 7 }
        every { userRepository.findByEmailIgnoreCase("ada@example.com") } returns user

        val response = service.login(LoginRequest("ADA@example.com", "s3cret-pass"))

        assertEquals(7, response.user.id)
    }

    @Test
    fun `login fails with the wrong password`() {
        val user = User("ada@example.com", passwordEncoder.encode("s3cret-pass")!!, "Ada").apply { id = 7 }
        every { userRepository.findByEmailIgnoreCase(any()) } returns user

        assertThrows<InvalidCredentialsException> { service.login(LoginRequest("ada@example.com", "wrong-pass")) }
    }

    @Test
    fun `login fails the same way for an unknown email`() {
        every { userRepository.findByEmailIgnoreCase(any()) } returns null

        assertThrows<InvalidCredentialsException> { service.login(LoginRequest("nobody@example.com", "whatever")) }
    }
}
