# Observability Lab App (Spring Boot + Prometheus)

Spring Boot application built as an observability playground focused on:

- HTTP error scenarios
- latency scenarios
- fake business metrics for dashboards and alerts

Prometheus/Grafana/Alertmanager infrastructure is not provisioned in this subproject.

## Stack

- Java 21
- Kotlin + Spring Boot
- Spring Actuator
- Micrometer Prometheus Registry

## Run Locally

1. Start the app:

```bash
./gradlew bootRun
```

2. Validate observability endpoints:

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/metrics
curl http://localhost:8080/actuator/prometheus
```

## Lab Endpoints

### 1) HTTP Error Scenarios

Endpoint:

```bash
GET /lab/errors?mode=random|400|401|500|503|ok
```

Examples:

```bash
curl -i "http://localhost:8080/lab/errors?mode=random"
curl -i "http://localhost:8080/lab/errors?mode=503"
curl -i "http://localhost:8080/lab/errors?mode=401"
```

Behavior:

- `mode=random` chooses among `200, 400, 401, 500, 503`
- explicit `mode` forces the corresponding status

### 2) Latency Scenarios

Endpoint:

```bash
GET /lab/latency?profile=random|fast|slow
```

Examples:

```bash
curl "http://localhost:8080/lab/latency?profile=fast"
curl "http://localhost:8080/lab/latency?profile=slow"
curl "http://localhost:8080/lab/latency?profile=random"
```

Behavior:

- `fast`: ~30ms to 180ms
- `slow`: ~1000ms to 3500ms
- `random`: mixed fast, medium, and slow ranges

### 3) Fake Business Scenarios

Endpoint:

```bash
GET /lab/business/checkout?channel=web|mobile&paymentMethod=pix|credit_card|boleto
```

Examples:

```bash
curl -i "http://localhost:8080/lab/business/checkout?channel=web&paymentMethod=pix"
curl -i "http://localhost:8080/lab/business/checkout?channel=mobile&paymentMethod=credit_card"
```

Behavior:

- generates fake checkout with `approved` or `rejected` status
- on approval, increments fake revenue
- updates active users, queue size, and conversion gauges

## Automatic Business Metrics Simulator

A scheduled job continuously generates fake business metrics.

Configuration in `application.yml`:

```yaml
lab:
  simulator:
    enabled: true
    delay-ms: 5000
```

Meaning:

- `enabled=true`: simulator enabled
- `delay-ms=5000`: emits data every 5 seconds

To disable:

```yaml
lab:
  simulator:
    enabled: false
```

## Available Metrics

### Standard Metrics (Spring + JVM + HTTP)

Available through Actuator/Micrometer, for example:

- `http_server_requests_seconds_*`
- JVM metrics: memory, GC, threads, process, etc.

### Custom Lab Metrics

1. `lab_error_responses_total{status}`
2. `lab_latency_requests_total{profile}`
3. `lab_last_latency_ms{profile}` (gauge)
4. `business_checkouts_total{channel,status}`
5. `business_payments_total{method,status}`
6. `business_revenue_brl_total{channel}`
7. `business_active_users` (gauge)
8. `business_orders_in_queue` (gauge)
9. `business_conversion_rate{channel}` (gauge)

## Load Generation Examples

### Mixed errors

```bash
for i in {1..30}; do curl -s -o /dev/null -w "%{http_code}\n" "http://localhost:8080/lab/errors?mode=random"; done
```

### Mixed latency

```bash
for i in {1..30}; do curl -s -o /dev/null "http://localhost:8080/lab/latency?profile=random"; done
```

### Fake business activity

```bash
for i in {1..50}; do curl -s -o /dev/null "http://localhost:8080/lab/business/checkout?channel=web&paymentMethod=pix"; done
```

## Useful PromQL

### Errors

5xx error rate per minute:

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[1m]))
```

Top statuses on `/lab/errors`:

```promql
sum by (status) (rate(lab_error_responses_total[5m]))
```

### Latency

Global p95 for HTTP endpoints:

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

Last generated lab latency:

```promql
lab_last_latency_ms
```

### Business

Approved checkouts by channel:

```promql
sum by (channel) (rate(business_checkouts_total{status="approved"}[5m]))
```

Checkout rejection ratio:

```promql
sum(rate(business_checkouts_total{status="rejected"}[5m])) / sum(rate(business_checkouts_total[5m]))
```

Fake revenue by channel (cumulative):

```promql
sum by (channel) (business_revenue_brl_total)
```

Current orders queue:

```promql
business_orders_in_queue
```

## Alert Ideas (Alertmanager)

1. high 5xx error rate for 5 minutes
2. p95 latency above SLO
3. sudden drop in approved checkouts
4. sustained queue size above threshold

## Main Code Structure

- metrics utility: `src/main/kotlin/com/guilhermefaleiros/observability/app/metrics/AppMetrics.kt`
- lab endpoints: `src/main/kotlin/com/guilhermefaleiros/observability/app/controller/LabController.kt`
- automatic simulator: `src/main/kotlin/com/guilhermefaleiros/observability/app/metrics/FakeBusinessMetricsSimulator.kt`
- observability config: `src/main/resources/application.yml`

## Suggested Next Steps

1. split Grafana dashboard into Infra/API/Business sections
2. version alert rules as files in the repository
3. add integration tests for critical metrics availability
