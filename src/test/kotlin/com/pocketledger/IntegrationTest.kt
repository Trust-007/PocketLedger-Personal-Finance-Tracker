package com.pocketledger

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.util.UUID

/**
 * Base for tests that run the whole application over HTTP against a real PostgreSQL in Docker.
 * All subclasses share one Spring context and so one database container. Each test registers
 * fresh users with unique emails, so tests do not need to clean up after each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration::class)
abstract class IntegrationTest {

    @Autowired
    protected lateinit var mockMvc: MockMvc

    @Autowired
    protected lateinit var jsonMapper: JsonMapper

    protected fun uniqueEmail() = "user-${UUID.randomUUID()}@example.com"

    protected fun json(body: Any): String = jsonMapper.writeValueAsString(body)

    protected fun ResultActionsDsl.body(): JsonNode = jsonMapper.readTree(andReturn().response.contentAsString)

    /** Registers a new user and returns their access token. */
    protected fun registerUser(email: String = uniqueEmail(), currency: String = "USD"): String =
        mockMvc.post("/api/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = json(mapOf("email" to email, "password" to "correct-horse", "displayName" to "Test User", "currency" to currency))
        }.andExpect { status { isCreated() } }.body()["accessToken"].asString()

    protected fun getAs(token: String, url: String) = mockMvc.get(url) { bearer(token) }

    protected fun postAs(token: String, url: String, body: Any) = mockMvc.post(url) {
        bearer(token)
        contentType = MediaType.APPLICATION_JSON
        content = json(body)
    }

    protected fun putAs(token: String, url: String, body: Any) = mockMvc.put(url) {
        bearer(token)
        contentType = MediaType.APPLICATION_JSON
        content = json(body)
    }

    protected fun deleteAs(token: String, url: String) = mockMvc.delete(url) { bearer(token) }

    /** The id of the user's category with this name. */
    protected fun categoryId(token: String, name: String): Long =
        getAs(token, "/api/categories").body().first { it["name"].asString() == name }["id"].asLong()

    /** Creates a transaction and returns its id. */
    protected fun createTransaction(
        token: String,
        type: String,
        amount: String,
        occurredOn: String,
        categoryId: Long? = null,
        description: String? = null,
    ): Long = postAs(
        token, "/api/transactions",
        mapOf(
            "type" to type, "amount" to amount, "occurredOn" to occurredOn,
            "categoryId" to categoryId, "description" to description,
        ),
    ).andExpect { status { isCreated() } }.body()["id"].asLong()

    private fun org.springframework.test.web.servlet.MockHttpServletRequestDsl.bearer(token: String) {
        header("Authorization", "Bearer $token")
    }
}
