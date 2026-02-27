package com.guilhermefaleiros.observability.app.controller

import com.guilhermefaleiros.observability.app.metrics.AppMetrics
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import kotlin.random.Random

data class LabResponse(
    val scenario: String,
    val message: String,
    val details: Map<String, Any?> = emptyMap(),
)

@RestController
@RequestMapping("/lab")
class LabController(private val appMetrics: AppMetrics) {

    private val logger = LoggerFactory.getLogger(LabController::class.java)
    private val random = Random(System.currentTimeMillis())

    @GetMapping("/errors")
    fun errors(
        @RequestParam(defaultValue = "random") mode: String,
    ): ResponseEntity<LabResponse> {
        val status = resolveStatus(mode)
        appMetrics.incrementCounter(
            name = "lab_error_responses_total",
            tags = mapOf("status" to status.value().toString()),
            description = "Total responses from lab error endpoint by status",
        )

        if (status.isError) {
            logger.warn("lab_errors_response mode={} status={}", mode, status.value())
        } else {
            logger.info("lab_errors_response mode={} status={}", mode, status.value())
        }

        val payload = LabResponse(
            scenario = "errors",
            message = "Response generated for status ${status.value()}",
            details = mapOf("mode" to mode, "status" to status.value()),
        )
        return ResponseEntity.status(status).body(payload)
    }

    @GetMapping("/latency")
    fun latency(
        @RequestParam(defaultValue = "random") profile: String,
    ): ResponseEntity<LabResponse> {
        val delayMs = resolveDelay(profile)
        Thread.sleep(delayMs)

        appMetrics.incrementCounter(
            name = "lab_latency_requests_total",
            tags = mapOf("profile" to profile.lowercase()),
            description = "Total latency test requests by profile",
        )
        appMetrics.setGauge(
            name = "lab_last_latency_ms",
            value = delayMs.toDouble(),
            tags = mapOf("profile" to profile.lowercase()),
            description = "Last generated latency in milliseconds",
        )

        logger.info("lab_latency_response profile={} delay_ms={}", profile, delayMs)

        val payload = LabResponse(
            scenario = "latency",
            message = "Response delayed by ${delayMs}ms",
            details = mapOf("profile" to profile, "delayMs" to delayMs),
        )
        return ResponseEntity.ok(payload)
    }

    @GetMapping("/business/checkout")
    fun businessCheckout(
        @RequestParam(defaultValue = "web") channel: String,
        @RequestParam(defaultValue = "pix") paymentMethod: String,
    ): ResponseEntity<LabResponse> {
        val normalizedChannel = channel.lowercase()
        val normalizedPaymentMethod = paymentMethod.lowercase()

        val approved = random.nextDouble() < 0.85
        val status = if (approved) "approved" else "rejected"
        val orderValue = random.nextDouble(30.0, 350.0)

        appMetrics.incrementCounter(
            name = "business_checkouts_total",
            tags = mapOf("channel" to normalizedChannel, "status" to status),
            description = "Total fake checkouts by channel and status",
        )
        appMetrics.incrementCounter(
            name = "business_payments_total",
            tags = mapOf("method" to normalizedPaymentMethod, "status" to status),
            description = "Total fake payments by method and status",
        )

        if (approved) {
            appMetrics.incrementCounter(
                name = "business_revenue_brl_total",
                amount = orderValue,
                tags = mapOf("channel" to normalizedChannel),
                description = "Fake accumulated revenue in BRL",
            )
        }

        appMetrics.setGauge(
            name = "business_active_users",
            value = random.nextInt(40, 220).toDouble(),
            description = "Fake active users currently online",
        )
        appMetrics.setGauge(
            name = "business_orders_in_queue",
            value = random.nextInt(0, 35).toDouble(),
            description = "Fake number of orders waiting for processing",
        )
        appMetrics.setGauge(
            name = "business_conversion_rate",
            value = random.nextDouble(0.8, 3.5),
            tags = mapOf("channel" to normalizedChannel),
            description = "Fake checkout conversion rate percent",
        )

        logger.info(
            "lab_business_checkout channel={} payment_method={} status={} order_value={}",
            normalizedChannel,
            normalizedPaymentMethod,
            status,
            String.format("%.2f", orderValue),
        )

        val payload = LabResponse(
            scenario = "business",
            message = "Fake checkout generated",
            details = mapOf(
                "channel" to normalizedChannel,
                "paymentMethod" to normalizedPaymentMethod,
                "status" to status,
                "orderValue" to String.format("%.2f", orderValue),
            ),
        )

        val httpStatus = if (approved) HttpStatus.OK else HttpStatus.PAYMENT_REQUIRED
        return ResponseEntity.status(httpStatus).body(payload)
    }

    private fun resolveStatus(mode: String): HttpStatus {
        return when (mode.lowercase()) {
            "400" -> HttpStatus.BAD_REQUEST
            "401" -> HttpStatus.UNAUTHORIZED
            "500" -> HttpStatus.INTERNAL_SERVER_ERROR
            "503" -> HttpStatus.SERVICE_UNAVAILABLE
            "ok", "200" -> HttpStatus.OK
            else -> {
                val options = listOf(
                    HttpStatus.OK,
                    HttpStatus.BAD_REQUEST,
                    HttpStatus.UNAUTHORIZED,
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    HttpStatus.SERVICE_UNAVAILABLE,
                )
                options.random(random)
            }
        }
    }

    private fun resolveDelay(profile: String): Long {
        return when (profile.lowercase()) {
            "fast" -> random.nextLong(30, 180)
            "slow" -> random.nextLong(1000, 3500)
            else -> {
                val bucket = random.nextInt(100)
                when {
                    bucket < 60 -> random.nextLong(40, 250)
                    bucket < 90 -> random.nextLong(250, 1200)
                    else -> random.nextLong(1200, 4500)
                }
            }
        }
    }
}
