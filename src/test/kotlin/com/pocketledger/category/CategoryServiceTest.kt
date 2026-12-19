package com.pocketledger.category

import com.pocketledger.common.ConflictException
import com.pocketledger.common.NotFoundException
import com.pocketledger.transaction.TransactionType
import com.pocketledger.user.User
import com.pocketledger.user.UserRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class CategoryServiceTest {

    private val categoryRepository = mockk<CategoryRepository>(relaxed = true)
    private val userRepository = mockk<UserRepository>()
    private val service = CategoryService(categoryRepository, userRepository)
    private val user = User("ada@example.com", "hash", "Ada").apply { id = 1 }

    @Test
    fun `create trims the name and saves it for the user`() {
        val saved = slot<Category>()
        every { categoryRepository.existsByUserIdAndTypeAndNameIgnoreCase(1, TransactionType.EXPENSE, "Pets") } returns false
        every { userRepository.getReferenceById(1) } returns user
        every { categoryRepository.save(capture(saved)) } answers { saved.captured.apply { id = 10 } }

        val response = service.create(1, CreateCategoryRequest("  Pets ", TransactionType.EXPENSE))

        assertEquals(CategoryResponse(10, "Pets", TransactionType.EXPENSE), response)
    }

    @Test
    fun `create rejects a name already used for the same type`() {
        every { categoryRepository.existsByUserIdAndTypeAndNameIgnoreCase(1, TransactionType.EXPENSE, "Rent") } returns true

        assertThrows<ConflictException> { service.create(1, CreateCategoryRequest("Rent", TransactionType.EXPENSE)) }
    }

    @Test
    fun `rename allows changing only the letter case`() {
        val category = Category(user, "groceries", TransactionType.EXPENSE).apply { id = 5 }
        every { categoryRepository.findByIdAndUserId(5, 1) } returns category

        val response = service.rename(1, 5, UpdateCategoryRequest("Groceries"))

        assertEquals("Groceries", response.name)
        verify(exactly = 0) { categoryRepository.existsByUserIdAndTypeAndNameIgnoreCase(any(), any(), any()) }
    }

    @Test
    fun `rename rejects a name taken by another category`() {
        val category = Category(user, "Food", TransactionType.EXPENSE).apply { id = 5 }
        every { categoryRepository.findByIdAndUserId(5, 1) } returns category
        every { categoryRepository.existsByUserIdAndTypeAndNameIgnoreCase(1, TransactionType.EXPENSE, "Rent") } returns true

        assertThrows<ConflictException> { service.rename(1, 5, UpdateCategoryRequest("Rent")) }
    }

    @Test
    fun `another user's category is not found`() {
        every { categoryRepository.findByIdAndUserId(5, 2) } returns null

        assertThrows<NotFoundException> { service.delete(2, 5) }
    }

    @Test
    fun `createDefaults saves every default category`() {
        val saved = slot<Iterable<Category>>()
        every { categoryRepository.saveAll(capture(saved)) } answers { saved.captured.toList() }

        service.createDefaults(user)

        val categories = saved.captured.toList()
        assertEquals(DefaultCategories.EXPENSE.size + DefaultCategories.INCOME.size, categories.size)
        assert(categories.all { it.user === user })
    }
}
