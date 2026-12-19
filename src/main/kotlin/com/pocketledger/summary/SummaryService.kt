package com.pocketledger.summary

import com.pocketledger.common.NotFoundException
import com.pocketledger.transaction.CategoryTotal
import com.pocketledger.transaction.TransactionRepository
import com.pocketledger.transaction.TransactionType
import com.pocketledger.user.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

@Service
class SummaryService(
    private val transactionRepository: TransactionRepository,
    private val userRepository: UserRepository,
) {
    @Transactional(readOnly = true)
    fun monthly(userId: Long, month: YearMonth): MonthlySummaryResponse {
        val user = userRepository.findById(userId).orElseThrow { NotFoundException("User not found") }
        val totals = transactionRepository.totalsByCategory(userId, month.atDay(1), month.atEndOfMonth())

        val income = totals.filter { it.type == TransactionType.INCOME }
        val expenses = totals.filter { it.type == TransactionType.EXPENSE }
        val totalIncome = income.sumOf { it.total }.setScale(2)
        val totalExpenses = expenses.sumOf { it.total }.setScale(2)

        return MonthlySummaryResponse(
            month = month.toString(),
            currency = user.currency,
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            net = totalIncome - totalExpenses,
            transactionCount = totals.sumOf { it.count },
            expensesByCategory = breakdown(expenses, totalExpenses),
            incomeByCategory = breakdown(income, totalIncome),
        )
    }

    private fun breakdown(rows: List<CategoryTotal>, grandTotal: BigDecimal): List<CategoryBreakdown> =
        rows.map {
            CategoryBreakdown(
                categoryId = it.categoryId,
                categoryName = it.categoryName ?: UNCATEGORIZED,
                total = it.total.setScale(2),
                transactionCount = it.count,
                percentage = percentage(it.total, grandTotal),
            )
        }.sortedWith(compareByDescending<CategoryBreakdown> { it.total }.thenBy { it.categoryName })

    private fun percentage(part: BigDecimal, whole: BigDecimal): BigDecimal =
        if (whole.signum() == 0) {
            BigDecimal.ZERO.setScale(2)
        } else {
            part.multiply(HUNDRED).divide(whole, 2, RoundingMode.HALF_UP)
        }

    companion object {
        const val UNCATEGORIZED = "Uncategorized"
        private val HUNDRED = BigDecimal(100)
    }
}
