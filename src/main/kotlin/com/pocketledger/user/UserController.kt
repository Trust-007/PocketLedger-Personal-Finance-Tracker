package com.pocketledger.user

import com.pocketledger.common.NotFoundException
import com.pocketledger.common.userId
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
class UserController(private val userRepository: UserRepository) {

    @GetMapping("/me")
    @Operation(summary = "The signed-in user's profile")
    @Transactional(readOnly = true)
    fun me(@AuthenticationPrincipal jwt: Jwt): UserResponse =
        userRepository.findById(jwt.userId())
            .map(UserResponse::from)
            .orElseThrow { NotFoundException("User not found") }
}
