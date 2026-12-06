package com.pcxx.bus

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class FoodBusServerApplication

fun main(args: Array<String>) {
    runApplication<FoodBusServerApplication>(*args)
}
