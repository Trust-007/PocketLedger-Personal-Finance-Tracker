package com.pocketledger.common

/** The resource does not exist, or belongs to another user. Mapped to 404. */
class NotFoundException(message: String) : RuntimeException(message)

/** The request clashes with existing data, such as a duplicate email or category name. Mapped to 409. */
class ConflictException(message: String) : RuntimeException(message)

/** The request is well-formed but breaks a business rule. Mapped to 400. */
class BadRequestException(message: String) : RuntimeException(message)

/** Login failed. The message never says whether the email or the password was wrong. Mapped to 401. */
class InvalidCredentialsException : RuntimeException("Invalid email or password")
