package com.guilhermefaleiros.observability.app.metrics

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import kotlin.random.Random

@Component
@ConditionalOnProperty(prefix = "lab.simulator", name = ["enabled"], havingValue = "true", matchIfMissing = true)
class FakeBusinessMetricsSimulator(private val appMetrics: AppMetrics) {

    private val logger = LoggerFactory.getLogger(FakeBusinessMetricsSimulator::class.java)
    private val random = Random(System.currentTimeMillis())

    @Scheduled(fixedDelayString = "\${lab.simulator.delay-ms:5000}")
    fun tick() {
        val channels = listOf("web", "mobile")
        val paymentMethods = listOf("pix", "credit_card", "boleto")

        val channel = channels.random(random)
        val paymentMethod = paymentMethods.random(random)

        val approved = random.nextDouble() < 0.90
        val status = if (approved) "approved" else "rejected"
        val ticket = random.nextDouble(25.0, 280.0)

        appMetrics.incrementCounter(
            name = "business_checkouts_total",
            tags = mapOf("channel" to channel, "status" to status),
        )
        appMetrics.incrementCounter(
            name = "business_payments_total",
            tags = mapOf("method" to paymentMethod, "status" to status),
        )
        if (approved) {
            appMetrics.incrementCounter(
                name = "business_revenue_brl_total",
                amount = ticket,
                tags = mapOf("channel" to channel),
            )
        }

        appMetrics.setGauge("business_active_users", random.nextInt(60, 260).toDouble())
        appMetrics.setGauge("business_orders_in_queue", random.nextInt(0, 45).toDouble())
        appMetrics.setGauge(
            name = "business_conversion_rate",
            value = random.nextDouble(1.0, 4.0),
            tags = mapOf("channel" to channel),
        )

        logger.info(
            "business_simulation_tick channel={} payment_method={} status={} ticket={}",
            channel,
            paymentMethod,
            status,
            String.format("%.2f", ticket),
        )
    }
}
