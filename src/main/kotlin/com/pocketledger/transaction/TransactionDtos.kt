package com.pocketledger.transaction

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/** Body for both creating (POST) and replacing (PUT) a transaction. */
data class TransactionRequest(
    @field:NotNull
    val type: TransactionType?,

    @field:NotNull
    @field:DecimalMin(value = "0.01", message = "must be at least 0.01")
    @field:Digits(integer = 15, fraction = 2, message = "must have at most 15 digits and 2 decimal places")
    val amount: BigDecimal?,

    /** Optional. Must be a category of the same type that you own. */
    val categoryId: Long? = null,

    @field:Size(max = 255)
    val description: String? = null,

    @field:NotNull
    val occurredOn: LocalDate?,
)

data class TransactionResponse(
    val id: Long,
    val type: TransactionType,
    val amount: BigDecimal,
    val categoryId: Long?,
    val categoryName: String?,
    val description: String?,
    val occurredOn: LocalDate,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    companion object {
        fun from(t: Transaction) = TransactionResponse(
            id = requireNotNull(t.id),
            type = t.type,
            amount = t.amount,
            categoryId = t.category?.id,
            categoryName = t.category?.name,
            description = t.description,
            occurredOn = t.occurredOn,
            createdAt = t.createdAt,
            updatedAt = t.updatedAt,
        )
    }
}
