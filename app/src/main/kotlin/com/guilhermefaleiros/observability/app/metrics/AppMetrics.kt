package com.guilhermefaleiros.observability.app.metrics

import io.micrometer.core.instrument.Counter
import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.MeterRegistry
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

@Component
class AppMetrics(private val meterRegistry: MeterRegistry) {
    private val logger = LoggerFactory.getLogger(AppMetrics::class.java)
    private val counters = ConcurrentHashMap<String, Counter>()
    private val gauges = ConcurrentHashMap<String, AtomicReference<Double>>()

    fun incrementCounter(
        name: String,
        tags: Map<String, String> = emptyMap(),
        description: String? = null,
        amount: Double = 1.0,
    ) {
        val counter = counter(name, tags, description)
        counter.increment(amount)
        logger.info("metric_counter_incremented name={} amount={} tags={}", name, amount, tags)
    }

    fun setGauge(
        name: String,
        value: Double,
        tags: Map<String, String> = emptyMap(),
        description: String? = null,
    ) {
        val key = meterKey(name, tags)
        val gaugeValue = gauges.computeIfAbsent(key) {
            val ref = AtomicReference(0.0)
            val builder = Gauge.builder(name, ref) { it.get() }
            description?.let { builder.description(it) }
            tags.forEach { (tag, tagValue) -> builder.tag(tag, tagValue) }
            builder.register(meterRegistry)
            logger.info("metric_gauge_registered name={} tags={}", name, tags)
            ref
        }
        gaugeValue.set(value)
        logger.info("metric_gauge_updated name={} value={} tags={}", name, value, tags)
    }

    private fun counter(
        name: String,
        tags: Map<String, String>,
        description: String?,
    ): Counter {
        val key = meterKey(name, tags)
        return counters.computeIfAbsent(key) {
            val builder = Counter.builder(name)
            description?.let { builder.description(it) }
            tags.forEach { (tag, value) -> builder.tag(tag, value) }
            logger.info("metric_counter_registered name={} tags={}", name, tags)
            builder.register(meterRegistry)
        }
    }

    private fun meterKey(name: String, tags: Map<String, String>): String {
        if (tags.isEmpty()) return name
        val normalizedTags = tags.toSortedMap().entries.joinToString(",") { "${it.key}=${it.value}" }
        return "$name|$normalizedTags"
    }
}
