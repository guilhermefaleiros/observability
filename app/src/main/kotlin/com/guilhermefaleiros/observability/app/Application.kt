package com.guilhermefaleiros.observability.app

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.boot.runApplication
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class Application {

    private val logger = LoggerFactory.getLogger(Application::class.java)

    @EventListener(ApplicationReadyEvent::class)
    fun onReady() {
        logger.info("application_started")
    }
}

fun main(args: Array<String>) {
    runApplication<Application>(*args)
}
