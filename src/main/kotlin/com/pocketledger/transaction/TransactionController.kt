package com.pocketledger.transaction

import com.pocketledger.common.LedgerMetrics
import com.pocketledger.common.userId
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.format.annotation.DateTimeFormat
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
import java.time.LocalDate

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transactions")
class TransactionController(
    private val transactionService: TransactionService,
    private val metrics: LedgerMetrics,
) {

    @GetMapping
    @Operation(summary = "List your transactions, newest first, filtered by date range, category and type")
    fun list(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
        @RequestParam(required = false) categoryId: Long?,
        @RequestParam(required = false) type: TransactionType?,
    ): List<TransactionResponse> =
        transactionService.list(jwt.userId(), TransactionFilter(from, to, categoryId, type))

    @GetMapping("/{id}")
    fun get(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: Long): TransactionResponse =
        transactionService.get(jwt.userId(), id)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: TransactionRequest,
    ): TransactionResponse =
        transactionService.create(jwt.userId(), request).also { metrics.transactionRecorded(it.type) }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a transaction")
    fun update(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: Long,
        @Valid @RequestBody request: TransactionRequest,
    ): TransactionResponse = transactionService.update(jwt.userId(), id, request)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: Long) =
        transactionService.delete(jwt.userId(), id)
}
