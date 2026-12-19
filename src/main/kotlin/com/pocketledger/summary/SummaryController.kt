package com.pocketledger.summary

import com.pocketledger.common.BadRequestException
import com.pocketledger.common.userId
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Clock
import java.time.YearMonth
import java.time.format.DateTimeParseException

@RestController
@RequestMapping("/api/summary")
@Tag(name = "Summary")
class SummaryController(private val summaryService: SummaryService, private val clock: Clock) {

    @GetMapping("/monthly")
    @Operation(summary = "Income, expenses, net and per-category totals for one month")
    fun monthly(
        @AuthenticationPrincipal jwt: Jwt,
        @Parameter(description = "Month as yyyy-MM, for example 2026-12. Defaults to the current month (UTC).")
        @RequestParam(required = false) month: String?,
    ): MonthlySummaryResponse = summaryService.monthly(jwt.userId(), parseMonth(month))

    private fun parseMonth(value: String?): YearMonth {
        if (value.isNullOrBlank()) return YearMonth.now(clock)
        return try {
            YearMonth.parse(value)
        } catch (e: DateTimeParseException) {
            throw BadRequestException("'month' must be in yyyy-MM format, for example 2026-12")
        }
    }
}
