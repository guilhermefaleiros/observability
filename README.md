# Observability Lab with Spring Boot, Prometheus, Grafana, and Alertmanager

This project is an observability lab that runs a two-instance HTTP application and collects metrics with Prometheus, visualizes them in Grafana, and evaluates availability alerts with Alertmanager.

## Experiment Goal

Demonstrate an end-to-end observability flow with:

- Spring Boot instrumentation (`/actuator/prometheus`)
- Application and business metrics collection
- Dashboard panels for latency, errors, CPU, memory, threads, and business KPIs
- Availability alerting for a multi-instance deployment
- Traffic generation and outage simulation

## Components

- `app/`: Spring Boot application (Kotlin, Java 21, Actuator + Micrometer Prometheus)
- `docker-compose.yaml`: full local stack
- `monitoring/prometheus/prometheus.yml`: scrape and alerting configuration
- `monitoring/prometheus/rules.yml`: Prometheus alert rules
- `monitoring/alertmanager/alertmanager.yml`: alert routing
- `monitoring/grafana/provisioning/`: datasource and dashboard provisioning
- `monitoring/grafana/dashboards/golden-signals-dashboard.json`: provisioned dashboard
- `simulate-traffic.sh`: simple traffic generator (1 req/s)

## Architecture

- `app1` exposes `localhost:8080`
- `app2` exposes `localhost:8081`
- Prometheus scrapes `app1:8080/actuator/prometheus` and `app2:8080/actuator/prometheus` (job `app`)
- Grafana uses Prometheus as default datasource
- Alertmanager receives alerts from Prometheus

## Prerequisites

- Docker + Docker Compose plugin
- `curl`

## Start the Stack

```bash
docker compose -f docker-compose.yaml up -d --build
```

## Main Endpoints

- Application instance 1: `http://localhost:8080`
- Application instance 2: `http://localhost:8081`
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000` (`admin` / `admin`)
- Alertmanager: `http://localhost:9093`

## Dashboard

The dashboard is loaded automatically on Grafana startup through provisioning:

- `monitoring/grafana/provisioning/dashboards/dashboard.yml`
- `monitoring/grafana/dashboards/golden-signals-dashboard.json`

## Dashboard Coverage

- Golden signals:
  - p99/p95/p50 latency
  - HTTP errors by status code
  - number of UP instances
- Application infrastructure:
  - application and system CPU
  - JVM heap usage
  - live threads
  - GC pause
  - executor active/queued threads
- Business:
  - checkout throughput by channel/status
  - payments by method/status
  - revenue by channel
  - active users and orders queue
  - conversion rate

## Traffic Simulation

Simple script, one request per second, rotating endpoints:

```bash
./simulate-traffic.sh --base-url http://localhost:8080
```

You can run a second terminal for instance 2:

```bash
./simulate-traffic.sh --base-url http://localhost:8081
```

## Availability Alerts Implemented

Defined in `monitoring/prometheus/rules.yml`:

- `AppInstanceDown`: one specific instance down for 1 minute
- `AppPartialOutage`: at least one instance down and another still up for 2 minutes
- `AppTotalOutage`: all instances down for 1 minute

Routing is configured in `monitoring/alertmanager/alertmanager.yml` to receiver `availability`.

## How to Simulate Outage (Step by Step)

1. Check current state:

```bash
docker ps
```

2. Simulate partial outage (1 instance down):

```bash
docker stop app1
```

3. Simulate total outage:

```bash
docker stop app1 app2
```

4. Recover environment:

```bash
docker start app1 app2
```

5. Validate alerts:

- Prometheus targets: `http://localhost:9090/targets`
- Prometheus alerts: `http://localhost:9090/alerts`
- Alertmanager: `http://localhost:9093`

## Reload Config After Changes

Reload Prometheus rules:

```bash
curl -X POST http://localhost:9090/-/reload
```

Restart Alertmanager for new config:

```bash
docker compose -f docker-compose.yaml restart alertmanager
```

## Recommended Structure

```text
.
├── app/
├── monitoring/
│   ├── alertmanager/
│   ├── grafana/
│   │   ├── dashboards/
│   │   └── provisioning/
│   └── prometheus/
├── docker-compose.yaml
├── simulate-traffic.sh
└── README.md
```
