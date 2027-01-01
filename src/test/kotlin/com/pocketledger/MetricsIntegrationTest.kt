package com.pocketledger

import org.junit.jupiter.api.Test
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics
import org.springframework.http.MediaType
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** Runs with the Prometheus endpoint exposed, as the Kubernetes deployment does. */
@AutoConfigureMetrics
@TestPropertySource(properties = ["management.endpoints.web.exposure.include=health,info,prometheus"])
class MetricsIntegrationTest : IntegrationTest() {

    private fun scrape(): String = mockMvc.get("/actuator/prometheus")
        .andExpect { status { isOk() } }.andReturn().response.contentAsString

    private fun counter(scrape: String, name: String, label: String = ""): Double =
        scrape.lineSequence().first { it.startsWith("$name{") && label in it }.substringAfterLast(' ').toDouble()

    @Test
    fun `business events are counted`() {
        val before = scrape()

        val email = uniqueEmail()
        val token = registerUser(email)
        createTransaction(token, "EXPENSE", "12.00", "2026-12-01")
        mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = json(mapOf("email" to email, "password" to "wrong-password"))
        }.andExpect { status { isUnauthorized() } }

        val after = scrape()
        fun increase(name: String, label: String = "") = counter(after, name, label) - counter(before, name, label)
        assertEquals(1.0, increase("pocketledger_registrations_total"))
        assertEquals(1.0, increase("pocketledger_logins_total", "outcome=\"failure\""))
        assertEquals(0.0, increase("pocketledger_logins_total", "outcome=\"success\""))
        assertEquals(1.0, increase("pocketledger_transactions_recorded_total", "type=\"expense\""))
        assertEquals(0.0, increase("pocketledger_transactions_recorded_total", "type=\"income\""))
        assertContains(after, "http_server_requests_seconds_bucket")
    }
}
