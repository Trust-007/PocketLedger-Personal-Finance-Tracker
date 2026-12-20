package com.pocketledger.category

import com.pocketledger.common.userId
import com.pocketledger.transaction.TransactionType
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories")
class CategoryController(private val categoryService: CategoryService) {

    @GetMapping
    @Operation(summary = "List your categories, optionally only income or only expense ones")
    fun list(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(required = false) type: TransactionType?,
    ): List<CategoryResponse> = categoryService.list(jwt.userId(), type)

    @GetMapping("/{id}")
    fun get(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: Long): CategoryResponse =
        categoryService.get(jwt.userId(), id)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: CreateCategoryRequest,
    ): CategoryResponse = categoryService.create(jwt.userId(), request)

    @PutMapping("/{id}")
    @Operation(summary = "Rename a category")
    fun rename(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateCategoryRequest,
    ): CategoryResponse = categoryService.rename(jwt.userId(), id, request)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a category; its transactions become uncategorized")
    fun delete(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: Long) = categoryService.delete(jwt.userId(), id)
}
