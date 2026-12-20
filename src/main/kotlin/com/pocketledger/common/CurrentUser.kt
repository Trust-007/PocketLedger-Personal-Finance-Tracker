package com.pocketledger.common

import org.springframework.security.oauth2.jwt.Jwt

/** The authenticated user's id, which the token carries as its subject. */
fun Jwt.userId(): Long =
    subject?.toLongOrNull() ?: throw InvalidCredentialsException()
