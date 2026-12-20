package com.pocketledger.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class ClockConfig {
    /** Injected wherever "now" matters, so tests can fix the time. */
    @Bean
    fun clock(): Clock = Clock.systemUTC()
}
