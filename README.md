::: {align="center"}
# Torin

**Distributed Telegram Data Collection & Analytics Platform**

An event-driven system for collecting Telegram data, processing it
asynchronously, and making it available for search and analytics.

![ReactorService
CI](https://github.com/remantadin/Torin/actions/workflows/reactor.yml/badge.svg)
![GuiService
CI](https://github.com/remantadin/Torin/actions/workflows/gui.yml/badge.svg)
![ManagerService
CI](https://github.com/remantadin/Torin/actions/workflows/manager.yml/badge.svg)
![WriterService
CI](https://github.com/remantadin/Torin/actions/workflows/writer.yml/badge.svg)
![TelegramService
CI](https://github.com/remantadin/Torin/actions/workflows/telegram.yml/badge.svg)
:::

------------------------------------------------------------------------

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

  -----------------------------------------------------------------------
  Component                           Responsibility
  ----------------------------------- -----------------------------------
  **Telegram Workers**                Collect data from Telegram and
                                      publish payloads and events to
                                      Kafka. Multiple worker instances
                                      can run independently.

  **Writer Workers**                  Consume messages from Kafka and
                                      persist the resulting data to
                                      PostgreSQL.

  **Manager Service**                 Coordinates system components and
                                      provides orchestration
                                      functionality.

  **GUI Service**                     Provides an interface for managing
                                      parsers, viewing logs, and
                                      monitoring system status.

  **Reactor Service**                 Reactive HTTP API gateway for
                                      application and analytical queries.
                                      Uses PostgreSQL, Elasticsearch, and
                                      Redis as data sources.
  -----------------------------------------------------------------------

### Infrastructure

  -----------------------------------------------------------------------
  Technology                          Purpose
  ----------------------------------- -----------------------------------
  **Apache Kafka**                    Event streaming and asynchronous
                                      communication between services.

  **PostgreSQL**                      Primary database and source of
                                      truth.

  **Debezium**                        Captures PostgreSQL changes through
                                      Change Data Capture (CDC).

  **Kafka Connect**                   Runs and manages CDC connectors.

  **Logstash**                        Processes database change events
                                      and updates Elasticsearch
                                      documents.

  **Elasticsearch**                   Search and analytical queries.

  **Redis**                           In-memory storage and caching for
                                      the API layer.

  **Kubernetes**                      Deployment and orchestration of
                                      application workloads.

  **Prometheus**                      Metrics collection.

  **Grafana**                         Metrics visualization and
                                      dashboards.

  **Loki**                            Centralized log aggregation.

  **Tempo**                           Distributed tracing backend.

  **OpenTelemetry**                   Instrumentation and telemetry
                                      export across services.
  -----------------------------------------------------------------------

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

## 📊 Current Operating Scale

The system currently operates with **189 concurrently running Telegram parsers** and a PostgreSQL storage capacity of **up to 6 TB**.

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

Torin uses an OpenTelemetry-based observability stack to collect
telemetry from distributed services.

  -----------------------------------------------------------------------
  Component                           Role
  ----------------------------------- -----------------------------------
  **OpenTelemetry**                   Application instrumentation and
                                      telemetry export.

  **Prometheus**                      Scrapes and stores metrics.

  **Grafana**                         Dashboards and visualization.

  **Loki**                            Centralized application logs.

  **Tempo**                           Distributed traces.
  -----------------------------------------------------------------------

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
│	├── gui/              # Interface for managing parsers
│	├── managerservice/   # Orchestrator
│   ├── writerservice/    # Kafka consumers and PostgreSQL persistence
│   └── telegramservice/  # Telegram data collection workers
├── k8s/                  # Kubernetes manifests and overlays
└── ...
```

> The tree above highlights the main application areas; infrastructure
> and supporting files are omitted for readability.

## Getting started

### Prerequisites

The exact requirements depend on which services you want to run. The
main infrastructure components include:

-   Docker
-   Kubernetes cluster
-   kubectl
-   Kustomize
-   Java 21 for Java services
-   .NET SDK compatible with the Telegram service

### Clone the repository

``` bash
git clone https://github.com/remantadin/Torin.git
cd Torin
```

### Configure the environment Infrastructure

Copy the environment variables template:

```bash
cp .example.env .env
```

Then open `.env` and fill in the required values.

> The application will not start correctly until all required environment variables are configured.

### Start the infrastructure

Start all infrastructure services required by the application:

```bash
docker compose -p torin -f docker-compose.infra.yml up -d --build
```

### Deploy to Kubernetes

Kubernetes manifests are maintained in the `k8s/` directory and organized into a base configuration and environment-specific overlays.

Deploy the application to the configured Kubernetes cluster:

```bash
make install
```

The command applies the Kubernetes manifests using the configured overlay.

> **Note:** Make sure your Kubernetes cluster is running, the required infrastructure services are available, and the target context and namespace are configured correctly before deployment.

### Stop the system

Remove the application resources from Kubernetes and stop the infrastructure containers:

```bash
make uninstall

docker compose \
  -p torin \
  -f docker-compose.infra.yml \
  down
```

> **Note:** Docker Compose volumes are preserved. To remove them as well, use `docker compose down -v`.

## Project status

Torin is an actively evolving pet project focused on practical
distributed systems and backend engineering.

The architecture and infrastructure are developed incrementally, with
emphasis on reliability, independent scalability, data processing, and
observability.
