package com.pocketledger.transaction

import com.pocketledger.category.Category
import com.pocketledger.category.CategoryService
import com.pocketledger.common.BadRequestException
import com.pocketledger.common.NotFoundException
import com.pocketledger.user.User
import com.pocketledger.user.UserRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TransactionServiceTest {

    private val transactionRepository = mockk<TransactionRepository>(relaxed = true)
    private val categoryService = mockk<CategoryService>()
    private val userRepository = mockk<UserRepository>()
    private val service = TransactionService(transactionRepository, categoryService, userRepository)

    private val user = User("ada@example.com", "hash", "Ada").apply { id = 1 }
    private val groceries = Category(user, "Groceries", TransactionType.EXPENSE).apply { id = 3 }
    private val salary = Category(user, "Salary", TransactionType.INCOME).apply { id = 4 }

    private fun request(
        type: TransactionType = TransactionType.EXPENSE,
        categoryId: Long? = 3,
        description: String? = "Weekly shop",
    ) = TransactionRequest(type, BigDecimal("42.50"), categoryId, description, LocalDate.of(2026, 12, 5))

    init {
        every { userRepository.getReferenceById(1) } returns user
        every { categoryService.findOwned(1, 3) } returns groceries
        every { categoryService.findOwned(1, 4) } returns salary
    }

    @Test
    fun `create saves a transaction in the user's category`() {
        val saved = slot<Transaction>()
        every { transactionRepository.saveAndFlush(capture(saved)) } answers { saved.captured.apply { id = 100 } }

        val response = service.create(1, request())

        assertEquals(100, response.id)
        assertEquals("Groceries", response.categoryName)
        assertEquals(BigDecimal("42.50"), saved.captured.amount)
        assertEquals(user, saved.captured.user)
    }

    @Test
    fun `create allows an uncategorized transaction and drops a blank description`() {
        val saved = slot<Transaction>()
        every { transactionRepository.saveAndFlush(capture(saved)) } answers { saved.captured.apply { id = 101 } }

        val response = service.create(1, request(categoryId = null, description = "   "))

        assertNull(response.categoryId)
        assertNull(saved.captured.description)
    }

    @Test
    fun `create rejects a category of the other type`() {
        val error = assertThrows<BadRequestException> {
            service.create(1, request(type = TransactionType.EXPENSE, categoryId = 4))
        }
        assert(error.message!!.contains("Salary"))
        verify(exactly = 0) { transactionRepository.saveAndFlush(any()) }
    }

    @Test
    fun `create rejects a category the user does not own`() {
        every { categoryService.findOwned(1, 99) } throws NotFoundException("Category 99 not found")

        assertThrows<NotFoundException> { service.create(1, request(categoryId = 99)) }
    }

    @Test
    fun `update replaces every field`() {
        val existing = Transaction(user, groceries, TransactionType.EXPENSE, BigDecimal.TEN, "old", LocalDate.of(2026, 1, 1))
            .apply { id = 100 }
        every { transactionRepository.findOwned(100, 1) } returns existing
        every { transactionRepository.saveAndFlush(existing) } returns existing

        val response = service.update(
            1, 100,
            TransactionRequest(TransactionType.INCOME, BigDecimal("2500.00"), 4, "December pay", LocalDate.of(2026, 12, 31)),
        )

        assertEquals(TransactionType.INCOME, response.type)
        assertEquals("Salary", response.categoryName)
        assertEquals(BigDecimal("2500.00"), response.amount)
        assertEquals(LocalDate.of(2026, 12, 31), response.occurredOn)
    }

    @Test
    fun `update of another user's transaction is not found`() {
        every { transactionRepository.findOwned(100, 2) } returns null

        assertThrows<NotFoundException> { service.update(2, 100, request()) }
    }

    @Test
    fun `delete of another user's transaction is not found`() {
        every { transactionRepository.findOwned(100, 2) } returns null

        assertThrows<NotFoundException> { service.delete(2, 100) }
        verify(exactly = 0) { transactionRepository.delete(any<Transaction>()) }
    }

    @Test
    fun `list rejects a date range that ends before it starts`() {
        assertThrows<BadRequestException> {
            service.list(1, TransactionFilter(from = LocalDate.of(2026, 12, 31), to = LocalDate.of(2026, 12, 1)))
        }
    }
}
