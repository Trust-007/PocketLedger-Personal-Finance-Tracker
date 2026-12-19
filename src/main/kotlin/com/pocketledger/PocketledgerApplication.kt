package com.pocketledger

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class PocketledgerApplication

fun main(args: Array<String>) {
    runApplication<PocketledgerApplication>(*args)
}
