package com.pocketledger

import org.springframework.boot.fromApplication
import org.springframework.boot.with


fun main(args: Array<String>) {
	fromApplication<PocketledgerApplication>().with(TestcontainersConfiguration::class).run(*args)
}
