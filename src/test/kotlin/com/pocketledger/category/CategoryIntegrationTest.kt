package com.pocketledger.category

import com.pocketledger.IntegrationTest
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Test

class CategoryIntegrationTest : IntegrationTest() {

    @Test
    fun `a new user starts with the default categories`() {
        val token = registerUser()

        getAs(token, "/api/categories").andExpect {
            status { isOk() }
            jsonPath("$", hasSize<Any>(DefaultCategories.EXPENSE.size + DefaultCategories.INCOME.size))
            jsonPath("$[*].name", hasItem("Groceries"))
            jsonPath("$[*].name", hasItem("Salary"))
        }
        getAs(token, "/api/categories?type=INCOME").andExpect {
            jsonPath("$", hasSize<Any>(DefaultCategories.INCOME.size))
            jsonPath("$[*].type", not(hasItem("EXPENSE")))
        }
    }

    @Test
    fun `create, rename and delete a category`() {
        val token = registerUser()

        val id = postAs(token, "/api/categories", mapOf("name" to "Pets", "type" to "EXPENSE"))
            .andExpect {
                status { isCreated() }
                jsonPath("$.name") { value("Pets") }
            }.body()["id"].asLong()

        putAs(token, "/api/categories/$id", mapOf("name" to "Pet Care")).andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Pet Care") }
            jsonPath("$.type") { value("EXPENSE") }
        }

        deleteAs(token, "/api/categories/$id").andExpect { status { isNoContent() } }
        getAs(token, "/api/categories/$id").andExpect { status { isNotFound() } }
    }

    @Test
    fun `duplicate names are rejected within a type but allowed across types`() {
        val token = registerUser()

        postAs(token, "/api/categories", mapOf("name" to "groceries", "type" to "EXPENSE"))
            .andExpect { status { isConflict() } }
        postAs(token, "/api/categories", mapOf("name" to "Groceries", "type" to "INCOME"))
            .andExpect { status { isCreated() } }
    }

    @Test
    fun `two users can each have a category with the same name`() {
        val alice = registerUser()
        val bob = registerUser()

        postAs(alice, "/api/categories", mapOf("name" to "Hobbies", "type" to "EXPENSE")).andExpect { status { isCreated() } }
        postAs(bob, "/api/categories", mapOf("name" to "Hobbies", "type" to "EXPENSE")).andExpect { status { isCreated() } }
    }

    @Test
    fun `deleting a category leaves its transactions uncategorized`() {
        val token = registerUser()
        val shopping = categoryId(token, "Shopping")
        val txId = createTransaction(token, "EXPENSE", "80.00", "2026-12-10", shopping)

        deleteAs(token, "/api/categories/$shopping").andExpect { status { isNoContent() } }

        getAs(token, "/api/transactions/$txId").andExpect {
            status { isOk() }
            jsonPath("$.categoryId") { doesNotExist() }
            jsonPath("$.amount") { value(80.00) }
        }
    }

    @Test
    fun `users cannot see, rename or delete each other's categories`() {
        val alice = registerUser()
        val bob = registerUser()
        val aliceRent = categoryId(alice, "Housing")

        getAs(bob, "/api/categories/$aliceRent").andExpect { status { isNotFound() } }
        putAs(bob, "/api/categories/$aliceRent", mapOf("name" to "Mine now")).andExpect { status { isNotFound() } }
        deleteAs(bob, "/api/categories/$aliceRent").andExpect { status { isNotFound() } }
        getAs(alice, "/api/categories/$aliceRent").andExpect { jsonPath("$.name") { value("Housing") } }
    }

    @Test
    fun `create validates the request`() {
        val token = registerUser()

        postAs(token, "/api/categories", mapOf("name" to "", "type" to null)).andExpect {
            status { isBadRequest() }
            jsonPath("$.errors.name") { exists() }
            jsonPath("$.errors.type") { exists() }
        }
        postAs(token, "/api/categories", mapOf("name" to "Bad", "type" to "TRANSFER")).andExpect {
            status { isBadRequest() }
        }
    }
}
