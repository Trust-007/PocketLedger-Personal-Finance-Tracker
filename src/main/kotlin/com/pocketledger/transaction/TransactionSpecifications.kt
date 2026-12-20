package com.pocketledger.transaction

import com.pocketledger.category.Category
import jakarta.persistence.criteria.JoinType
import jakarta.persistence.criteria.Predicate
import org.springframework.data.jpa.domain.Specification
import java.time.LocalDate

/** Optional filters for listing transactions. Null means "don't filter on this". */
data class TransactionFilter(
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val categoryId: Long? = null,
    val type: TransactionType? = null,
)

object TransactionSpecifications {

    fun matching(userId: Long, filter: TransactionFilter): Specification<Transaction> =
        Specification { root, query, cb ->
            // Fetch the category in the same query, except when Spring Data runs a count query.
            if (query?.resultType != Long::class.javaObjectType) {
                root.fetch<Transaction, Category>("category", JoinType.LEFT)
            }
            val predicates = mutableListOf<Predicate>(cb.equal(root.get<Any>("user").get<Long>("id"), userId))
            filter.from?.let { predicates += cb.greaterThanOrEqualTo(root.get("occurredOn"), it) }
            filter.to?.let { predicates += cb.lessThanOrEqualTo(root.get("occurredOn"), it) }
            filter.categoryId?.let { predicates += cb.equal(root.get<Any>("category").get<Long>("id"), it) }
            filter.type?.let { predicates += cb.equal(root.get<TransactionType>("type"), it) }
            cb.and(*predicates.toTypedArray())
        }
}
