package com.pocketledger.user

import java.time.Instant

data class UserResponse(
    val id: Long,
    val email: String,
    val displayName: String,
    val currency: String,
    val createdAt: Instant,
) {
    companion object {
        fun from(user: User) = UserResponse(
            id = requireNotNull(user.id),
            email = user.email,
            displayName = user.displayName,
            currency = user.currency,
            createdAt = user.createdAt,
        )
    }
}
