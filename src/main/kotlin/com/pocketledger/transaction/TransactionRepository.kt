package com.pocketledger.transaction

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import java.time.LocalDate

interface TransactionRepository : JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    @Query("select t from Transaction t left join fetch t.category where t.id = :id and t.user.id = :userId")
    fun findOwned(id: Long, userId: Long): Transaction?

    /** One row per (type, category) with the sum and count of the user's transactions in the date range. */
    @Query(
        """
        select new com.pocketledger.transaction.CategoryTotal(t.type, c.id, c.name, sum(t.amount), count(t))
        from Transaction t left join t.category c
        where t.user.id = :userId and t.occurredOn between :start and :end
        group by t.type, c.id, c.name
        """,
    )
    fun totalsByCategory(userId: Long, start: LocalDate, end: LocalDate): List<CategoryTotal>
}

data class CategoryTotal(
    val type: TransactionType,
    val categoryId: Long?,
    val categoryName: String?,
    val total: java.math.BigDecimal,
    val count: Long,
)
