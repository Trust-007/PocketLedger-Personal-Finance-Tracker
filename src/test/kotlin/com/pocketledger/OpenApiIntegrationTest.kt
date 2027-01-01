package com.pocketledger

import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get

class OpenApiIntegrationTest : IntegrationTest() {

    @Test
    fun `API docs and actuator health are public`() {
        mockMvc.get("/v3/api-docs").andExpect {
            status { isOk() }
            jsonPath("$.info.title") { value("PocketLedger API") }
            jsonPath("$.paths['/api/transactions']") { exists() }
            jsonPath("$.paths['/api/summary/monthly']") { exists() }
        }
        mockMvc.get("/actuator/health").andExpect { status { isOk() } }
    }

    @Test
    fun `the Prometheus endpoint is not exposed by default`() {
        mockMvc.get("/actuator/prometheus").andExpect { status { isNotFound() } }
    }
}
