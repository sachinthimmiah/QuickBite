# QuickBite — Food Ordering Platform

QuickBite is a full-stack food ordering application built using Java, Spring Boot microservices and Angular. It demonstrates distributed backend architecture, event-driven communication, secure authentication, inventory management, payment processing and containerized deployment.

## Technology Stack

| Layer | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Cloud Gateway, Spring Data JPA |
| Frontend | Angular, TypeScript, HTML, CSS |
| Database | PostgreSQL 18 |
| Messaging | Apache Kafka 4.1 |
| Cache and security | Redis, JWT, BCrypt, HMAC-SHA256 |
| Resilience | Resilience4j, rate limiting, circuit breakers |
| Payments | Razorpay |
| Object storage | Supabase Storage |
| Notifications | Gmail SMTP |
| Containerization | Docker, Docker Compose, Nginx |
| Version control | Git, GitHub |

## System Architecture

```mermaid
flowchart TD
    UI[Angular / Nginx] --> GW[API Gateway]
    GW --> US[User Service]
    GW --> RS[Restaurant Service]
    GW --> OS[Order Service]
    GW --> NS[Notification Service]
    GW --> IS[Inventory Service]
    GW --> PS[Payment Service]
    GW --> Redis[(Redis)]
    US --> Redis
    US --> UDB[(Users DB)]
    RS --> RDB[(Restaurants DB)]
    OS --> ODB[(Orders DB)]
    NS --> NDB[(Notifications DB)]
    IS --> IDB[(Inventory DB)]
    PS --> PDB[(Payments DB)]
    OS --> RS
    OS --> IS
    OS --> PS
    PS --> Razorpay[Razorpay]
    RS --> Storage[Supabase Storage]
    OS --> Kafka[Apache Kafka]
    PS --> Kafka
    Kafka --> NS
    Kafka --> OS
    NS --> SMTP[Email / SMTP]
```

Each business service maintains its own logical PostgreSQL database. The API Gateway provides a unified entry point, while REST APIs and Kafka support synchronous and asynchronous communication.

## Microservices

| Service | Port | Responsibility |
|---|---:|---|
| API Gateway | 8080 | Routing, authentication, rate limiting and circuit breakers |
| User Service | 8081 | Registration, login, profiles, password management and user roles |
| Restaurant Service | 8082 | Restaurant and menu management, filtering and image storage |
| Order Service | 8083 | Order creation, lifecycle management and Saga coordination |
| Notification Service | 8084 | Kafka event consumption, email notifications and dead-letter event management |
| Inventory Service | 8085 | Stock management, reservations, confirmation and release |
| Payment Service | 8086 | Razorpay integration, payment processing, refunds and payment events |
| Angular Frontend | 4200 | Customer, restaurant owner and administrator interfaces |

## Key Features

### Customer
- Account registration, login and profile management.
- Browse restaurants and available menu items.
- Add food items to the cart and place orders.
- Razorpay payment integration and order status tracking.

### Restaurant Owner
- Manage restaurant information and menu items.
- Upload restaurant and food images using Supabase Storage.
- Manage inventory and restaurant orders.

### Administrator
- Dedicated administration dashboard.
- Manage users, restaurants and platform data.
- Review operational records and dead-letter events through backend APIs.

## Engineering Highlights

- **Microservices architecture:** independently structured Spring Boot applications with separate logical databases.
- **Event-driven communication:** Kafka-based order and payment events.
- **Saga coordination:** order, inventory and payment operations coordinated across service boundaries.
- **Inventory consistency:** stock reservation, confirmation, release and atomic quantity updates.
- **Payment reliability:** payment idempotency mechanisms and a payment outbox.
- **Failure recovery:** dead-letter event persistence, status tracking and replay APIs.
- **API resilience:** Redis-backed rate limiting, circuit breakers and gateway fallback responses.
- **Authentication:** JWT-based authentication, BCrypt password hashing, Redis token blacklisting and token invalidation.
- **Authorization:** role-based access and signed gateway identity for protected restaurant operations.
- **Containerization:** multi-stage Docker builds for seven backend applications and the Angular frontend.

## Project Structure

```text
QuickBite/
├── api-gateway/
├── user-service/
├── restaurant-service/
├── order-service/
├── notification-service/
├── inventory-service/
├── payment-service/
├── quickbite-frontend/
├── kafka/
├── compose.yaml
├── Dockerfile.backend
├── backend.dockerignore
├── .env.example
├── .gitignore
└── README.md
```

## Getting Started

### Prerequisites

- Git
- Docker Desktop with Docker Compose
- Java 21 and Node.js 24 for local development outside Docker
- Supabase project and storage bucket
- Razorpay test credentials
- Gmail SMTP credentials for email notifications

### 1. Clone the repository

```bash
git clone https://github.com/sachinthimmiah/QuickBite.git
cd QuickBite
```

### 2. Configure environment variables

Windows CMD:

```cmd
copy .env.example .env
```

Linux / macOS:

```bash
cp .env.example .env
```

Populate `.env` with your own configuration. Never commit real credentials.

| Environment variable | Purpose |
|---|---|
| `POSTGRES_PASSWORD` | PostgreSQL password |
| `JWT_SECRET` | JWT signing secret |
| `GATEWAY_IDENTITY_SECRET` | Gateway identity signing secret |
| `INTERNAL_API_KEY` | Internal service authentication |
| `ORDER_PAYMENT_INTERNAL_API_KEY` | Order and payment service authentication |
| `USER_MAIL_USERNAME`, `USER_MAIL_APP_PASSWORD` | User service SMTP credentials |
| `NOTIFICATION_MAIL_USERNAME`, `NOTIFICATION_MAIL_APP_PASSWORD` | Notification service SMTP credentials |
| `MAIL_USERNAME`, `MAIL_APP_PASSWORD` | Generic SMTP configuration where required |
| `QUICKBITE_FRONTEND_URL` | Frontend URL, typically `http://localhost:4200` |
| `SUPABASE_URL`, `SUPABASE_SECRET_KEY`, `SUPABASE_BUCKET` | Object storage configuration |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` | Payment gateway credentials |
| `RAZORPAY_WEBHOOK_SECRET` | Webhook signature verification |

### 3. Prepare infrastructure and build images

The current Compose configuration was developed using existing PostgreSQL, Redis and Kafka volumes. For a fresh installation, review `compose.yaml`, provision or adapt any external volume mappings, and initialize the six application databases:

- `quickbite_users`
- `quickbite_restaurants`
- `quickbite_orders`
- `quickbite_notifications`
- `quickbite_inventory`
- `quickbite_payments`

Build the application images using the included Dockerfiles. The local development image tag is `2.0`.

```bash
docker build -t quickbite-api-gateway:2.0 ./api-gateway
docker build -t quickbite-user-service:2.0 ./user-service
docker build -t quickbite-restaurant-service:2.0 ./restaurant-service
docker build -t quickbite-order-service:2.0 ./order-service
docker build -t quickbite-notification-service:2.0 ./notification-service
docker build -t quickbite-inventory-service:2.0 ./inventory-service
docker build -t quickbite-payment-service:2.0 ./payment-service
docker build -t quickbite-frontend:2.0 ./quickbite-frontend
```

Ensure these image names match the `image` entries in `compose.yaml`.

### 4. Start the application

```bash
docker compose config --quiet
docker compose up -d
docker compose ps
```

Once the services are ready, access the frontend at **http://localhost:4200** and the API Gateway at **http://localhost:8080**.

View logs or stop the application:

```bash
docker compose logs -f
docker compose down
```

### Frontend development

With the backend running locally:

```bash
cd quickbite-frontend
npm ci
npx ng serve --proxy-config proxy.conf.json
```

## Development Status

- Backend and frontend implemented.
- Eight application images built and the eleven-container Docker Compose stack started locally.
- GitHub repository initialized and source code uploaded.
- Notification SMTP authentication requires configuration or troubleshooting.
- Fresh-install portability, complete regression testing and production security hardening remain pending.

This project is intended as a development and portfolio application. It is not yet a production-ready public deployment.

## Author

**Sachin M T**

GitHub: [sachinthimmiah](https://github.com/sachinthimmiah)
