# Texi Picker - Uber Clone Enterprise Architecture

A production-grade, event-driven microservices architecture mimicking Uber's core taxi-booking functionality. The system features service discovery, API gateway routing, dynamic surge pricing, H3 spatial indexing, distributed transactions using Apache Kafka, and a React frontend dashboard.

---

## 🛠️ Technology Stack & Architecture

```
                                  [ Rider Client (Port 3001) ]
                                                |
                                                v
[ Ingress Controller (k8s) ] ----> [ API Gateway (Spring Cloud - Port 8080) ]
                                                |
              +---------------------------------+---------------------------------+
              |                                 |                                 |
              v                                 v                                 v
   [ User Service (8082) ]            [ Trip Service (8084) ]          [ Location Service (8081) ]
              |                                 |                                 |
              v                                 v                                 v
        (PostgreSQL)                       (PostgreSQL)                  (Redis H3 Geofence)
                                                |
                                         (Kafka Streams)
                                                v
                               +----------------+----------------+
                               |                                 |
                               v                                 v
                   [ Dispatch Service (8083) ]       [ Payment Service (8086) ]
                                                                 |
                                                                 v
                                                           (Mock Stripe)
```

### 1. Foundational Infrastructure
*   **Service Discovery (Eureka Server):** `UberProject-ServiceRegistry` (Port `8761`) manages the registry of all microservices, allowing them to dynamic-scale and discover each other without hardcoded network ports.
*   **API Gateway (Spring Cloud Gateway):** `UberProject-Gateway` (Port `8080`) serves as the single ingress point. It routes client requests dynamically (`lb://`), implements token bucket **Request Rate Limiting** using Redis, and hosts configurations for **SSL Termination**.

### 2. Core Microservices
*   **Location Service (`UberProject-LocationService` - Port `8081`):** Tracks real-time coordinates of drivers. Integrates **Uber H3 Spatial Indexing** (Resolution 8: ~700m hexagons) to bucket driver supply locations in Redis for $O(1)$ geospatial lookup.
*   **User & Auth Service (`UberProject-UserService` - Port `8082`):** Manages registrations, security profiles, driver license KYC statuses, and auth logins with custom SHA-256 password hashing and JWT simulation.
*   **Trip/Ride Service (`UberProject-TripService` - Port `8084`):** Manages the booking lifecycle state machine (`REQUESTED` -> `ACCEPTED` -> `ARRIVED` -> `IN_PROGRESS` -> `COMPLETED` -> `CANCELED`). Queries pricing dynamically and broadcasts events to Kafka.
*   **Dispatch Service (`UberProject-DispatchService` - Port `8083`):** Combines ride matching and real-time alerts. Matches Kafka requests with nearby location drivers and broadcasts offers over WebSocket channels.
*   **Pricing Service (`UberProject-PricingService` - Port `8085`):** Calculates base fares + distance costs + duration durations, dynamically multiplying costs by supply metrics (surge pricing) fetched from the Location Service.
*   **Payment Service (`UberProject-PaymentService` - Port `8086`):** Consumes trip completion events from Kafka and simulates a card transaction flow using **Stripe**.
*   **Routing Service (`UberProject-RoutingService` - Port `8087`):** Computes street grid distances and ETA durations between latitude/longitude locations.
*   **Review Service (`UberProject-ReviewService` - Port `8088`):** Handles ratings and reviews for finished trips.

### 3. Messaging & Databases
*   **Apache Kafka:** Acts as the asynchronous backbone. Microservices communicate via topics (`trip-requests`, `trip-updates`, `trip-accepts`, `trip-completed`) avoiding tightly coupled HTTP bottlenecks.
*   **PostgreSQL:** Relational ledger databases for the User, Trip, and Review services to ensure transactional consistency.
*   **Redis:** High-speed in-memory database used for storing real-time geofenced coordinates and API Gateway rate-limiting counters.

### 4. Real-Time Communication
*   **Spring Boot WebSockets:** Open persistent TCP channels between clients and the Dispatch service. Streams immediate `RIDE_OFFER` events to drivers and broadcasts `TRIP_UPDATE` status frames to riders.

### 5. DevOps, Monitoring & Scaling
*   **Docker Compose:** Bundles the 10 microservices and infrastructure dependencies (Kafka, Redis, Postgres, Prometheus, Grafana) for single-command local development.
*   **Prometheus & Grafana:** Scrapes Actuator endpoints (`/actuator/prometheus`) and tracks transaction volume, latency, and CPU metrics.
*   **Kubernetes Manifests (`k8s/`):** Enterprise manifests defining Deployments, services, PersistentVolumeClaims, ingress controllers, ConfigMaps, and **Horizontal Pod Autoscaling (HPA)** metrics to scale critical nodes under high traffic load.

---

## 🎨 Frontend Application (`UberProject-Frontend` - Port `3001`)

Built with **React + TypeScript + Vite + React Router v6**:
*   **Black & White Aesthetics:** Simple minimalist panels utilizing `#ffffff` backgrounds, light black input borders (`#cccccc`), and medium black control buttons (`#222222`).
*   **Visual Simulator:** Simulates real-time coordinate changes using relative canvas mappings, rendering driver, rider, and destination markers shifting live as WebSocket status events progress.
