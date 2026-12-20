package com.pocketledger.summary

import java.math.BigDecimal

data class MonthlySummaryResponse(
    /** The month in ISO format, for example 2026-12. */
    val month: String,
    val currency: String,
    val totalIncome: BigDecimal,
    val totalExpenses: BigDecimal,
    /** Income minus expenses; negative when you spent more than you earned. */
    val net: BigDecimal,
    val transactionCount: Long,
    /** Largest first. */
    val expensesByCategory: List<CategoryBreakdown>,
    /** Largest first. */
    val incomeByCategory: List<CategoryBreakdown>,
)

data class CategoryBreakdown(
    /** Null for uncategorized transactions. */
    val categoryId: Long?,
    val categoryName: String,
    val total: BigDecimal,
    val transactionCount: Long,
    /** Share of the month's income or expense total, 0-100, to two decimal places. */
    val percentage: BigDecimal,
)
