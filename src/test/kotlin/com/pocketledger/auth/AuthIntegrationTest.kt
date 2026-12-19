package com.pocketledger.auth

import com.pocketledger.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.assertEquals

class AuthIntegrationTest : IntegrationTest() {

    private fun register(body: Map<String, Any?>) = mockMvc.post("/api/auth/register") {
        contentType = MediaType.APPLICATION_JSON
        content = json(body)
    }

    private fun login(email: String, password: String) = mockMvc.post("/api/auth/login") {
        contentType = MediaType.APPLICATION_JSON
        content = json(mapOf("email" to email, "password" to password))
    }

    @Test
    fun `register returns a token that works on protected endpoints`() {
        val email = uniqueEmail()
        val token = register(mapOf("email" to email, "password" to "correct-horse", "displayName" to "Ada", "currency" to "GBP"))
            .andExpect {
                status { isCreated() }
                jsonPath("$.tokenType") { value("Bearer") }
                jsonPath("$.expiresIn") { value(3600) }
                jsonPath("$.user.email") { value(email) }
                jsonPath("$.user.currency") { value("GBP") }
            }.body()["accessToken"].asString()

        getAs(token, "/api/users/me").andExpect {
            status { isOk() }
            jsonPath("$.email") { value(email) }
            jsonPath("$.displayName") { value("Ada") }
        }
    }

    @Test
    fun `register rejects an email that is already taken, whatever its case`() {
        val email = uniqueEmail()
        registerUser(email)

        register(mapOf("email" to email.uppercase(), "password" to "another-pass", "displayName" to "Copy"))
            .andExpect {
                status { isConflict() }
                jsonPath("$.detail") { value("An account with this email already exists") }
            }
    }

    @Test
    fun `register reports each invalid field`() {
        register(mapOf("email" to "not-an-email", "password" to "short", "displayName" to "", "currency" to "usd"))
            .andExpect {
                status { isBadRequest() }
                jsonPath("$.errors.email") { exists() }
                jsonPath("$.errors.password") { exists() }
                jsonPath("$.errors.displayName") { exists() }
                jsonPath("$.errors.currency") { exists() }
            }
    }

    @Test
    fun `login returns a token for the right password`() {
        val email = uniqueEmail()
        registerUser(email)

        val token = login(email, "correct-horse").andExpect { status { isOk() } }.body()["accessToken"].asString()

        getAs(token, "/api/users/me").andExpect { status { isOk() } }
    }

    @Test
    fun `login fails with the same message for a wrong password and an unknown email`() {
        val email = uniqueEmail()
        registerUser(email)

        val wrongPassword = login(email, "wrong-password").andExpect { status { isUnauthorized() } }.body()
        val unknownEmail = login(uniqueEmail(), "correct-horse").andExpect { status { isUnauthorized() } }.body()

        assertEquals(wrongPassword["detail"], unknownEmail["detail"])
    }

    @Test
    fun `protected endpoints need a valid token`() {
        mockMvc.get("/api/transactions").andExpect { status { isUnauthorized() } }
        getAs("not-a-real-token", "/api/transactions").andExpect { status { isUnauthorized() } }
    }
}
