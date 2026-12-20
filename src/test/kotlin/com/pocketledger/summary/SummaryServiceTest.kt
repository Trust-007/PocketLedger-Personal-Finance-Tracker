package com.pocketledger.summary

import com.pocketledger.transaction.CategoryTotal
import com.pocketledger.transaction.TransactionRepository
import com.pocketledger.transaction.TransactionType.EXPENSE
import com.pocketledger.transaction.TransactionType.INCOME
import com.pocketledger.user.User
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.util.Optional
import kotlin.test.assertEquals

class SummaryServiceTest {

    private val transactionRepository = mockk<TransactionRepository>()
    private val userRepository = mockk<com.pocketledger.user.UserRepository>()
    private val service = SummaryService(transactionRepository, userRepository)

    init {
        every { userRepository.findById(1) } returns Optional.of(User("ada@example.com", "hash", "Ada", "EUR").apply { id = 1 })
    }

    @Test
    fun `adds up income and expenses and breaks expenses down by category`() {
        every { transactionRepository.totalsByCategory(1, any(), any()) } returns listOf(
            CategoryTotal(INCOME, 10, "Salary", BigDecimal("3000.00"), 1),
            CategoryTotal(EXPENSE, 1, "Rent", BigDecimal("1200.00"), 1),
            CategoryTotal(EXPENSE, 2, "Groceries", BigDecimal("300.00"), 4),
            CategoryTotal(EXPENSE, null, null, BigDecimal("100.00"), 2),
        )

        val summary = service.monthly(1, YearMonth.of(2026, 12))

        assertEquals("2026-12", summary.month)
        assertEquals("EUR", summary.currency)
        assertEquals(BigDecimal("3000.00"), summary.totalIncome)
        assertEquals(BigDecimal("1600.00"), summary.totalExpenses)
        assertEquals(BigDecimal("1400.00"), summary.net)
        assertEquals(8, summary.transactionCount)
        assertEquals(listOf("Rent", "Groceries", "Uncategorized"), summary.expensesByCategory.map { it.categoryName })
        assertEquals(
            listOf(BigDecimal("75.00"), BigDecimal("18.75"), BigDecimal("6.25")),
            summary.expensesByCategory.map { it.percentage },
        )
        assertEquals(BigDecimal("100.00"), summary.incomeByCategory.single().percentage)
    }

    @Test
    fun `queries exactly the calendar month, including the last day of February`() {
        every { transactionRepository.totalsByCategory(any(), any(), any()) } returns emptyList()

        service.monthly(1, YearMonth.of(2028, 2))

        verify { transactionRepository.totalsByCategory(1, LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29)) }
    }

    @Test
    fun `an empty month has zero totals and no breakdown`() {
        every { transactionRepository.totalsByCategory(any(), any(), any()) } returns emptyList()

        val summary = service.monthly(1, YearMonth.of(2026, 1))

        assertEquals(BigDecimal("0.00"), summary.totalIncome)
        assertEquals(BigDecimal("0.00"), summary.totalExpenses)
        assertEquals(BigDecimal("0.00"), summary.net)
        assertEquals(0, summary.transactionCount)
        assertEquals(emptyList(), summary.expensesByCategory)
    }

    @Test
    fun `net is negative when spending exceeds income`() {
        every { transactionRepository.totalsByCategory(any(), any(), any()) } returns listOf(
            CategoryTotal(INCOME, 10, "Salary", BigDecimal("500.00"), 1),
            CategoryTotal(EXPENSE, 1, "Rent", BigDecimal("800.00"), 1),
        )

        assertEquals(BigDecimal("-300.00"), service.monthly(1, YearMonth.of(2026, 12)).net)
    }
}
