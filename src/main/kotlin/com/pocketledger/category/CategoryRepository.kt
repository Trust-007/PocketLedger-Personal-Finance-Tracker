package com.pocketledger.category

import com.pocketledger.transaction.TransactionType
import org.springframework.data.jpa.repository.JpaRepository

interface CategoryRepository : JpaRepository<Category, Long> {
    fun findAllByUserIdOrderByTypeAscNameAsc(userId: Long): List<Category>
    fun findAllByUserIdAndTypeOrderByNameAsc(userId: Long, type: TransactionType): List<Category>
    fun findByIdAndUserId(id: Long, userId: Long): Category?
    fun existsByUserIdAndTypeAndNameIgnoreCase(userId: Long, type: TransactionType, name: String): Boolean
}
