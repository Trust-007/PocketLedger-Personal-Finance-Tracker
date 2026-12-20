package com.pocketledger.category

import com.pocketledger.transaction.TransactionType
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class CreateCategoryRequest(
    @field:NotBlank
    @field:Size(max = 50)
    val name: String?,

    @field:NotNull
    val type: TransactionType?,
)

/** Only the name can change: switching type would leave existing transactions under a mismatched category. */
data class UpdateCategoryRequest(
    @field:NotBlank
    @field:Size(max = 50)
    val name: String?,
)

data class CategoryResponse(val id: Long, val name: String, val type: TransactionType) {
    companion object {
        fun from(category: Category) = CategoryResponse(requireNotNull(category.id), category.name, category.type)
    }
}
