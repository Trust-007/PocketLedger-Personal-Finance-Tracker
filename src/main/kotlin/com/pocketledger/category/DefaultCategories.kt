package com.pocketledger.category

import com.pocketledger.transaction.TransactionType

/** Categories every new account starts with. Users can rename or delete them. */
object DefaultCategories {
    val EXPENSE = listOf(
        "Food & Dining", "Groceries", "Housing", "Utilities", "Transportation",
        "Health", "Entertainment", "Shopping", "Education", "Other Expenses",
    )
    val INCOME = listOf("Salary", "Freelance", "Investments", "Gifts", "Other Income")

    fun all(): List<Pair<String, TransactionType>> =
        EXPENSE.map { it to TransactionType.EXPENSE } + INCOME.map { it to TransactionType.INCOME }
}
