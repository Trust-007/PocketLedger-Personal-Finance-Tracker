package com.pocketledger.transaction

import com.pocketledger.category.Category
import com.pocketledger.category.CategoryService
import com.pocketledger.common.BadRequestException
import com.pocketledger.common.NotFoundException
import com.pocketledger.user.UserRepository
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class TransactionService(
    private val transactionRepository: TransactionRepository,
    private val categoryService: CategoryService,
    private val userRepository: UserRepository,
) {
    @Transactional(readOnly = true)
    fun list(userId: Long, filter: TransactionFilter): List<TransactionResponse> {
        if (filter.from != null && filter.to != null && filter.from.isAfter(filter.to)) {
            throw BadRequestException("'from' must be on or before 'to'")
        }
        return transactionRepository
            .findAll(TransactionSpecifications.matching(userId, filter), NEWEST_FIRST)
            .map(TransactionResponse::from)
    }

    @Transactional(readOnly = true)
    fun get(userId: Long, id: Long): TransactionResponse = TransactionResponse.from(findOwned(userId, id))

    @Transactional
    fun create(userId: Long, request: TransactionRequest): TransactionResponse {
        val type = request.type!!
        val transaction = Transaction(
            user = userRepository.getReferenceById(userId),
            category = resolveCategory(userId, request.categoryId, type),
            type = type,
            amount = request.amount!!,
            description = request.description?.trim()?.ifEmpty { null },
            occurredOn = request.occurredOn!!,
        )
        return TransactionResponse.from(transactionRepository.saveAndFlush(transaction))
    }

    @Transactional
    fun update(userId: Long, id: Long, request: TransactionRequest): TransactionResponse {
        val transaction = findOwned(userId, id)
        val type = request.type!!
        transaction.type = type
        transaction.category = resolveCategory(userId, request.categoryId, type)
        transaction.amount = request.amount!!
        transaction.description = request.description?.trim()?.ifEmpty { null }
        transaction.occurredOn = request.occurredOn!!
        return TransactionResponse.from(transactionRepository.saveAndFlush(transaction))
    }

    @Transactional
    fun delete(userId: Long, id: Long) {
        transactionRepository.delete(findOwned(userId, id))
    }

    private fun findOwned(userId: Long, id: Long): Transaction =
        transactionRepository.findOwned(id, userId) ?: throw NotFoundException("Transaction $id not found")

    private fun resolveCategory(userId: Long, categoryId: Long?, type: TransactionType): Category? {
        if (categoryId == null) return null
        val category = categoryService.findOwned(userId, categoryId)
        if (category.type != type) {
            throw BadRequestException(
                "Category '${category.name}' is for ${category.type.name.lowercase()} transactions, " +
                    "not ${type.name.lowercase()}",
            )
        }
        return category
    }

    private companion object {
        val NEWEST_FIRST: Sort = Sort.by(Sort.Order.desc("occurredOn"), Sort.Order.desc("id"))
    }
}
