package com.pocketledger.summary

import com.pocketledger.IntegrationTest
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.Test

class SummaryIntegrationTest : IntegrationTest() {

    @Test
    fun `monthly summary totals one month of the user's transactions`() {
        val token = registerUser(currency = "EUR")
        val housing = categoryId(token, "Housing")
        val groceries = categoryId(token, "Groceries")
        val salary = categoryId(token, "Salary")
        createTransaction(token, "INCOME", "3000.00", "2026-12-01", salary)
        createTransaction(token, "EXPENSE", "1200.00", "2026-12-01", housing)
        createTransaction(token, "EXPENSE", "120.50", "2026-12-07", groceries)
        createTransaction(token, "EXPENSE", "179.50", "2026-12-31", groceries)
        createTransaction(token, "EXPENSE", "100.00", "2026-12-15") // uncategorized
        // outside December: must not count
        createTransaction(token, "EXPENSE", "999.00", "2026-11-30", groceries)
        createTransaction(token, "EXPENSE", "999.00", "2027-01-01", groceries)
        // another user's spending: must not count
        createTransaction(registerUser(), "EXPENSE", "5000.00", "2026-12-10")

        getAs(token, "/api/summary/monthly?month=2026-12").andExpect {
            status { isOk() }
            jsonPath("$.month") { value("2026-12") }
            jsonPath("$.currency") { value("EUR") }
            jsonPath("$.totalIncome") { value(3000.00) }
            jsonPath("$.totalExpenses") { value(1600.00) }
            jsonPath("$.net") { value(1400.00) }
            jsonPath("$.transactionCount") { value(5) }
            jsonPath("$.expensesByCategory", hasSize<Any>(3))
            jsonPath("$.expensesByCategory[0].categoryName") { value("Housing") }
            jsonPath("$.expensesByCategory[0].percentage") { value(75.00) }
            jsonPath("$.expensesByCategory[1].categoryName") { value("Groceries") }
            jsonPath("$.expensesByCategory[1].total") { value(300.00) }
            jsonPath("$.expensesByCategory[1].transactionCount") { value(2) }
            jsonPath("$.expensesByCategory[2].categoryName") { value("Uncategorized") }
            jsonPath("$.expensesByCategory[2].categoryId") { doesNotExist() }
            jsonPath("$.incomeByCategory[0].categoryName") { value("Salary") }
        }
    }

    @Test
    fun `a month without transactions is all zeros`() {
        val token = registerUser()

        getAs(token, "/api/summary/monthly?month=2020-02").andExpect {
            status { isOk() }
            jsonPath("$.totalIncome") { value(0) }
            jsonPath("$.totalExpenses") { value(0) }
            jsonPath("$.expensesByCategory", hasSize<Any>(0))
        }
    }

    @Test
    fun `defaults to the current month`() {
        val token = registerUser()

        getAs(token, "/api/summary/monthly").andExpect {
            status { isOk() }
            jsonPath("$.month") { value(java.time.YearMonth.now(java.time.ZoneOffset.UTC).toString()) }
        }
    }

    @Test
    fun `rejects a badly formatted month`() {
        val token = registerUser()

        getAs(token, "/api/summary/monthly?month=12-2026").andExpect { status { isBadRequest() } }
        getAs(token, "/api/summary/monthly?month=2026-13").andExpect { status { isBadRequest() } }
    }
}
