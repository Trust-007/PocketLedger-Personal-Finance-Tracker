package com.pocketledger.category

import com.pocketledger.common.ConflictException
import com.pocketledger.common.NotFoundException
import com.pocketledger.transaction.TransactionType
import com.pocketledger.user.User
import com.pocketledger.user.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CategoryService(
    private val categoryRepository: CategoryRepository,
    private val userRepository: UserRepository,
) {
    @Transactional(readOnly = true)
    fun list(userId: Long, type: TransactionType?): List<CategoryResponse> {
        val categories = if (type == null) {
            categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId)
        } else {
            categoryRepository.findAllByUserIdAndTypeOrderByNameAsc(userId, type)
        }
        return categories.map(CategoryResponse::from)
    }

    @Transactional(readOnly = true)
    fun get(userId: Long, id: Long): CategoryResponse = CategoryResponse.from(findOwned(userId, id))

    @Transactional
    fun create(userId: Long, request: CreateCategoryRequest): CategoryResponse {
        val name = request.name!!.trim()
        val type = request.type!!
        ensureNameFree(userId, type, name)
        val category = Category(user = userRepository.getReferenceById(userId), name = name, type = type)
        return CategoryResponse.from(categoryRepository.save(category))
    }

    @Transactional
    fun rename(userId: Long, id: Long, request: UpdateCategoryRequest): CategoryResponse {
        val category = findOwned(userId, id)
        val name = request.name!!.trim()
        if (!name.equals(category.name, ignoreCase = true)) {
            ensureNameFree(userId, category.type, name)
        }
        category.name = name
        return CategoryResponse.from(category)
    }

    /** Transactions in the deleted category stay, and become uncategorized (the database sets their category to null). */
    @Transactional
    fun delete(userId: Long, id: Long) {
        categoryRepository.delete(findOwned(userId, id))
    }

    @Transactional
    fun createDefaults(user: User) {
        categoryRepository.saveAll(DefaultCategories.all().map { (name, type) -> Category(user, name, type) })
    }

    /** Loads a category the user owns; another user's category is reported as not found. */
    @Transactional(readOnly = true)
    fun findOwned(userId: Long, id: Long): Category =
        categoryRepository.findByIdAndUserId(id, userId) ?: throw NotFoundException("Category $id not found")

    private fun ensureNameFree(userId: Long, type: TransactionType, name: String) {
        if (categoryRepository.existsByUserIdAndTypeAndNameIgnoreCase(userId, type, name)) {
            throw ConflictException("You already have a ${type.name.lowercase()} category named '$name'")
        }
    }
}
