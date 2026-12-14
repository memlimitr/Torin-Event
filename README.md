# Torin

**Distributed Telegram Data Collection & Analytics Platform**

An event-driven system for collecting Telegram data, processing it
asynchronously, and making it available for search and analytics.

![Reactor CD](https://github.com/memlimitr/Torin-Event/actions/workflows/reactor.yml/badge.svg)
![GUI CI](https://github.com/memlimitr/Torin-Event/actions/workflows/gui.yml/badge.svg)
![Manager CI](https://github.com/memlimitr/Torin-Event/actions/workflows/manager.yml/badge.svg)
![Writer CI](https://github.com/memlimitr/Torin-Event/actions/workflows/writer.yml/badge.svg)
![Telegram CI](https://github.com/memlimitr/Torin-Event/actions/workflows/telegram.yml/badge.svg)

## Overview

Torin is a distributed, event-driven platform built to collect, process,
store, and analyze data from Telegram.

The system is designed around independently deployable services and
asynchronous communication through **Apache Kafka**. Telegram workers
focus on data collection, writer workers consume events and persist data
to **PostgreSQL**, and downstream components keep the analytical data
model synchronized for search and analytics.

Services run as workloads in **Kubernetes**, allowing worker instances
to be deployed and scaled independently.

The project explores practical backend engineering challenges:
event-driven architecture, distributed processing, data consistency,
change data capture, reactive APIs, container orchestration, and
observability.

## Architecture

![Torin system architecture](docs/architecture.png)

### Core services

| Component | Responsibility |
|---|---|
| **Telegram Workers** | Collect data from Telegram and publish events and payloads to Apache Kafka. Multiple worker instances operate independently. |
| **Writer Workers** | Consume messages from Kafka and persist collected data to PostgreSQL using batch processing. |
| **Manager Service** | Coordinates application components and manages system-level orchestration. |
| **GUI Service** | Provides a web interface for managing parsers, viewing logs, and monitoring system status. |
| **Reactor Service** | Provides a reactive HTTP API for application and analytical queries, integrating PostgreSQL, Elasticsearch, and Redis. |

### Infrastructure

| Technology | Purpose |
|---|---|
| **Apache Kafka** | Event streaming and asynchronous communication between services. |
| **PostgreSQL** | Primary relational database and source of truth. |
| **Debezium** | Captures PostgreSQL changes through Change Data Capture (CDC). |
| **Kafka Connect** | Runs and manages CDC connectors. |
| **Logstash** | Processes database change events and updates Elasticsearch documents. |
| **Elasticsearch** | Provides search and analytical capabilities. |
| **Redis** | In-memory data store used for caching in the API layer. |
| **Kubernetes** | Container orchestration and deployment of application workloads. |
| **Prometheus** | Metrics collection and storage. |
| **Grafana** | Metrics visualization and monitoring dashboards. |
| **Loki** | Centralized log aggregation. |
| **Tempo** | Distributed tracing backend. |
| **OpenTelemetry** | Instrumentation and telemetry collection and export across services. |

## Event-driven data flow

The main data pipeline separates collection from persistence:

``` text
                    ┌────────────────────┐
                    │  Telegram Workers  │
                    └─────────┬──────────┘
                              │
                         publish events
                              │
                              ▼
                    ┌────────────────────┐
                    │       Kafka        │
                    │   payload topics   │
                    └─────────┬──────────┘
                              │
                         consume events
                              │
                              ▼
                    ┌────────────────────┐
                    │    Writer Workers  │
                    └─────────┬──────────┘
                              │
                         batch writes
                              │
                              ▼
                    ┌────────────────────┐
                    │    PostgreSQL      │
                    │  source of truth   │
                    └─────────┬──────────┘
                              │
                         CDC / WAL
                              │
                              ▼
                    ┌────────────────────┐
                    │     Debezium       │
                    └─────────┬──────────┘
                              │
                       CDC events to Kafka
                              │
                              ▼
                    ┌────────────────────┐
                    │     Logstash       │
                    └─────────┬──────────┘
                              │
                              ▼
                    ┌────────────────────┐
                    │   Elasticsearch    │
                    └─────────┬──────────┘
                              │
                              ▼
                    ┌────────────────────┐
                    │  Reactor Service   │
                    └────────────────────┘
```

### Why this architecture?

-   **Loose coupling:** Telegram collection and database persistence are
    separate workloads connected through Kafka.
-   **Independent scaling:** Telegram and writer workers can be scaled
    separately according to workload.
-   **Asynchronous processing:** Producers do not need to wait for
    database writes to complete.
-   **Durable event streaming:** Kafka acts as the communication layer
    between distributed components.
-   **CDC-based synchronization:** Debezium captures committed
    PostgreSQL changes and publishes them for downstream processing.
-   **Separation of workloads:** PostgreSQL remains the source of truth,
    while Elasticsearch serves search and analytical use cases.

## Current Operating Scale

The system currently operates with **189 concurrently running Telegram parsers** and a PostgreSQL storage capacity of **up to 7 TB**.

| Metric | Current Value |
| --- | ---: |
| Concurrent parsers | **189** |
| PostgreSQL storage capacity | **7 TB** |
| Data processing | Continuous |
| Primary database | PostgreSQL |
| Event streaming | Apache Kafka |
| Search & analytics | Elasticsearch |

> These values represent the current operating scale of the system and are not synthetic benchmark results.

## Technology stack

### Backend

-   Java 21
-   Spring Boot
-   Spring WebFlux
-   C# / .NET
-   REST API

### Messaging and data processing

-   Apache Kafka
-   Kafka Connect
-   Debezium
-   Logstash

### Storage and search

-   PostgreSQL
-   Elasticsearch
-   Redis

### Infrastructure and deployment

-   Docker
-   Kubernetes
-   Kustomize

### Observability

-   OpenTelemetry
-   Prometheus
-   Grafana
-   Loki
-   Tempo

## Kubernetes and scalability

Application workers are deployed as Kubernetes workloads rather than
being tied to a single application process.

This provides:

-   Independent deployment of Telegram and writer workers.
-   Horizontal scaling by changing the number of worker replicas.
-   Kubernetes-managed process restarts and workload lifecycle.
-   Configuration and resource management at the workload level.
-   A consistent deployment model for local development and further
    environments.

Kafka provides the asynchronous boundary between worker groups. This
allows the number of producers and consumers to evolve independently,
subject to topic partitioning and consumer-group constraints.

## Observability

Torin uses an OpenTelemetry-based observability stack to collect and
analyze telemetry from distributed services.

| Component | Role |
|---|---|
| **OpenTelemetry** | Application instrumentation and telemetry collection and export. |
| **Prometheus** | Scrapes and stores application metrics. |
| **Grafana** | Metrics visualization and monitoring dashboards. |
| **Loki** | Centralized application log aggregation. |
| **Tempo** | Distributed tracing backend for tracking requests across services. |

The goal is to make it possible to investigate service health, resource
usage, application behavior, and requests flowing across service
boundaries.

## Engineering highlights

-   Event-driven microservice architecture.
-   Asynchronous communication through Apache Kafka.
-   Independently scalable producer and consumer workloads.
-   PostgreSQL as the primary source of truth.
-   Change Data Capture with Debezium.
-   Elasticsearch synchronization for search and analytics.
-   Reactive API layer with Spring WebFlux.
-   Redis-based caching.
-   Kubernetes-based deployment and orchestration.
-   Distributed observability with OpenTelemetry, Prometheus, Loki, and
    Tempo.
-   CI pipelines with GitHub Actions.

## Repository structure

The repository is organized as a multi-service project. Each service has
its own application code and build/deployment configuration.

``` text
Torin/
├── services/
│   ├── reactor/          # Reactive API and analytics layer
│   ├── gui/              # Interface for managing parsers
│   ├── managerservice/   # Orchestrator
│   ├── writerservice/    # Kafka consumers and PostgreSQL persistence
│   └── telegramservice/  # Telegram data collection workers
├── k8s/                  # Kubernetes manifests and overlays
└── ...
```

> The tree above highlights the main application areas; infrastructure
> and supporting files are omitted for readability.

## Getting started

### Prerequisites

Make sure the following tools are installed:

- Docker and Docker Compose
- Kubernetes cluster
- kubectl
- Kustomize
- Java 21 (for Java services)
- .NET SDK (for Telegram Workers)

### Clone the repository

```bash
git clone https://github.com/memlimitr/Torin-Event.git
cd Torin-Event
```

### Configure environment

Copy the environment variables template:

```bash
cp .example.env .env
```

Open `.env` and configure the required environment variables.

> Make sure all required variables are configured before starting the infrastructure.

### Start infrastructure

Start the infrastructure services using Docker Compose:

```bash
docker compose -p torin -f docker-compose.infra.yml up -d --build
```

### Deploy application

Make sure your Kubernetes cluster is running and the correct context is selected.

Deploy the application using Make:

```bash
make install
```

This command applies the Kubernetes manifests from the configured overlay in `k8s/`.

Check the deployment status:

```bash
kubectl get pods -n torin
kubectl get services -n torin
```

### Stop the system

Remove the application resources from Kubernetes:

```bash
make uninstall
```

Stop the infrastructure services:

```bash
docker compose -p torin -f docker-compose.infra.yml down
```

> **Note:** Docker Compose volumes are preserved. To remove containers, networks, and volumes, use `docker compose down -v`.

## Service Endpoints

The platform exposes the following application endpoints:

| Service | Port | Description |
| --- | ---: | --- |
| **GUI Service** | `5002` | Web interface for managing Telegram parsers, monitoring worker status, and viewing logs. |
| **Reactor Service** | `5005` | Reactive REST API for accessing collected data and analytical functionality. |

### Access

- GUI: `http://localhost:5002`
- Reactor API: `http://localhost:5005`

> Actual accessibility depends on the Kubernetes Service configuration and the selected deployment environment.

## Project status

Torin is an actively evolving pet project focused on practical
distributed systems and backend engineering.

The architecture and infrastructure are developed incrementally, with
emphasis on reliability, independent scalability, data processing, and
observability.
