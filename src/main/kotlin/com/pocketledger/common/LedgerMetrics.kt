package com.pocketledger.common

import com.pocketledger.transaction.TransactionType
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.stereotype.Component

/**
 * Business counters for the dashboards. They count events only: amounts, emails and
 * user ids must never become metrics or labels.
 */
@Component
class LedgerMetrics(registry: MeterRegistry) {

    // Registered up front so every series exists at zero before its first event.
    private val registrations = registry.counter("pocketledger.registrations")
    private val loginSuccesses = registry.counter("pocketledger.logins", "outcome", "success")
    private val loginFailures = registry.counter("pocketledger.logins", "outcome", "failure")
    // Not "transactions.created": Prometheus reserves the "_created" suffix and would drop it.
    private val transactionsRecorded = TransactionType.entries.associateWith {
        registry.counter("pocketledger.transactions.recorded", "type", it.name.lowercase())
    }

    fun userRegistered() = registrations.increment()
    fun loginSucceeded() = loginSuccesses.increment()
    fun loginFailed() = loginFailures.increment()
    fun transactionRecorded(type: TransactionType) = transactionsRecorded.getValue(type).increment()
}
