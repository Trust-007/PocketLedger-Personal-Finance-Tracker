package com.pocketledger.transaction

import com.pocketledger.IntegrationTest
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.Test

class TransactionIntegrationTest : IntegrationTest() {

    @Test
    fun `create, read, update and delete a transaction`() {
        val token = registerUser()
        val groceries = categoryId(token, "Groceries")
        val salary = categoryId(token, "Salary")

        val id = postAs(
            token, "/api/transactions",
            mapOf("type" to "EXPENSE", "amount" to "54.30", "categoryId" to groceries, "description" to "Market", "occurredOn" to "2026-12-03"),
        ).andExpect {
            status { isCreated() }
            jsonPath("$.amount") { value(54.30) }
            jsonPath("$.categoryName") { value("Groceries") }
            jsonPath("$.occurredOn") { value("2026-12-03") }
        }.body()["id"].asLong()

        getAs(token, "/api/transactions/$id").andExpect {
            status { isOk() }
            jsonPath("$.description") { value("Market") }
        }

        putAs(
            token, "/api/transactions/$id",
            mapOf("type" to "INCOME", "amount" to "2500", "categoryId" to salary, "description" to "Pay", "occurredOn" to "2026-12-31"),
        ).andExpect {
            status { isOk() }
            jsonPath("$.type") { value("INCOME") }
            jsonPath("$.categoryName") { value("Salary") }
            jsonPath("$.occurredOn") { value("2026-12-31") }
        }

        deleteAs(token, "/api/transactions/$id").andExpect { status { isNoContent() } }
        getAs(token, "/api/transactions/$id").andExpect { status { isNotFound() } }
    }

    @Test
    fun `filters by date range, category and type`() {
        val token = registerUser()
        val groceries = categoryId(token, "Groceries")
        val transport = categoryId(token, "Transportation")
        val salary = categoryId(token, "Salary")
        val novGroceries = createTransaction(token, "EXPENSE", "20.00", "2026-11-28", groceries)
        val decGroceries = createTransaction(token, "EXPENSE", "35.00", "2026-12-02", groceries)
        val decBus = createTransaction(token, "EXPENSE", "2.50", "2026-12-15", transport)
        val decPay = createTransaction(token, "INCOME", "3000.00", "2026-12-31", salary)

        // newest first
        getAs(token, "/api/transactions").andExpect {
            jsonPath("$[*].id", contains(decPay.toInt(), decBus.toInt(), decGroceries.toInt(), novGroceries.toInt()))
        }
        getAs(token, "/api/transactions?from=2026-12-01&to=2026-12-31").andExpect {
            jsonPath("$[*].id", contains(decPay.toInt(), decBus.toInt(), decGroceries.toInt()))
        }
        getAs(token, "/api/transactions?to=2026-12-02").andExpect {
            jsonPath("$[*].id", contains(decGroceries.toInt(), novGroceries.toInt()))
        }
        getAs(token, "/api/transactions?categoryId=$groceries").andExpect {
            jsonPath("$[*].id", contains(decGroceries.toInt(), novGroceries.toInt()))
        }
        getAs(token, "/api/transactions?type=INCOME").andExpect {
            jsonPath("$[*].id", contains(decPay.toInt()))
        }
        getAs(token, "/api/transactions?from=2026-12-01&categoryId=$groceries&type=EXPENSE").andExpect {
            jsonPath("$[*].id", contains(decGroceries.toInt()))
        }
    }

    @Test
    fun `rejects invalid filters`() {
        val token = registerUser()

        getAs(token, "/api/transactions?from=2026-12-31&to=2026-12-01").andExpect { status { isBadRequest() } }
        getAs(token, "/api/transactions?from=31-12-2026").andExpect { status { isBadRequest() } }
        getAs(token, "/api/transactions?type=REFUND").andExpect { status { isBadRequest() } }
    }

    @Test
    fun `rejects invalid amounts and missing fields`() {
        val token = registerUser()

        postAs(token, "/api/transactions", mapOf("type" to "EXPENSE", "amount" to "0", "occurredOn" to "2026-12-01"))
            .andExpect { status { isBadRequest() }; jsonPath("$.errors.amount") { exists() } }
        postAs(token, "/api/transactions", mapOf("type" to "EXPENSE", "amount" to "-5", "occurredOn" to "2026-12-01"))
            .andExpect { status { isBadRequest() }; jsonPath("$.errors.amount") { exists() } }
        postAs(token, "/api/transactions", mapOf("type" to "EXPENSE", "amount" to "1.999", "occurredOn" to "2026-12-01"))
            .andExpect { status { isBadRequest() }; jsonPath("$.errors.amount") { exists() } }
        postAs(token, "/api/transactions", mapOf("amount" to "10"))
            .andExpect {
                status { isBadRequest() }
                jsonPath("$.errors.type") { exists() }
                jsonPath("$.errors.occurredOn") { exists() }
            }
    }

    @Test
    fun `rejects a category of the other type`() {
        val token = registerUser()
        val salary = categoryId(token, "Salary")

        postAs(
            token, "/api/transactions",
            mapOf("type" to "EXPENSE", "amount" to "10", "categoryId" to salary, "occurredOn" to "2026-12-01"),
        ).andExpect { status { isBadRequest() } }
    }

    @Test
    fun `users cannot see or change each other's transactions`() {
        val alice = registerUser()
        val bob = registerUser()
        val aliceTx = createTransaction(alice, "EXPENSE", "99.99", "2026-12-01")
        val aliceGroceries = categoryId(alice, "Groceries")

        getAs(bob, "/api/transactions").andExpect { jsonPath("$", hasSize<Any>(0)) }
        getAs(bob, "/api/transactions/$aliceTx").andExpect { status { isNotFound() } }
        putAs(bob, "/api/transactions/$aliceTx", mapOf("type" to "EXPENSE", "amount" to "1", "occurredOn" to "2026-12-01"))
            .andExpect { status { isNotFound() } }
        deleteAs(bob, "/api/transactions/$aliceTx").andExpect { status { isNotFound() } }
        // nor file their own transactions under someone else's category
        postAs(bob, "/api/transactions", mapOf("type" to "EXPENSE", "amount" to "1", "categoryId" to aliceGroceries, "occurredOn" to "2026-12-01"))
            .andExpect { status { isNotFound() } }

        getAs(alice, "/api/transactions/$aliceTx").andExpect { jsonPath("$.amount") { value(99.99) } }
    }
}
