# 🛒 E-Commerce Event-Driven Microservices Ecosystem

Sistema distribuido de gestión de **Catálogo, Órdenes e Inventario** diseñado bajo una arquitectura **orientada a eventos (EDA)** y principios *Cloud-Native*. Este proyecto demuestra cómo resolver problemas reales de sistemas distribuidos —como consistencia eventual, condiciones de carrera, idempotencia, tolerancia a fallos y búsquedas de alto rendimiento— utilizando **Java 21**, **Spring Boot**, **Spring Cloud**, **RabbitMQ** y **Elasticsearch**.

---

## 🏗️ Arquitectura General

```text
                                      [ CLIENTE / FRONTEND ]
                                                │
                                                ▼
                                   ┌─────────────────────────┐
                                   │     API GATEWAY         │
                                   │ (Spring Cloud Gateway)  │
                                   └────────────┬────────────┘
                                                │
                 ┌──────────────────────────────┼──────────────────────────────┐
                 │                              │                              │
                 ▼                              ▼                              ▼
   ┌───────────────────────────┐  ┌───────────────────────────┐  ┌───────────────────────────┐
   │  CATALOG-SERVICE (:8083)  │  │   ORDER-SERVICE (:8081)   │  │ INVENTORY-SERVICE (:8082) │
   │                           │  │                           │  │                           │
   │  • H2 DB (Fuente verdad)  │  │  • H2 DB (Órdenes)        │  │  • H2 DB (Stock/Reservas) │
   │  • Outbox Table           │  │  • Idempotency Keys       │  │  • Outbox Table           │
   │  • Processed Events       │  │  • Outbox Table           │  │  • Processed Events       │
   │            │              │  │  • Processed Events       │  │                           │
   │            ▼              │  └─────────────┬─────────────┘  └─────────────┬─────────────┘
   │  [ ELASTICSEARCH (:9200) ]│                │                              │
   │    Índice: `products`     │                │                              │
   └─────────────┬─────────────┘                │                              │
                 │                              │                              │
                 └──────────────────────────────┼──────────────────────────────┘
                                                │
                                                ▼
                  ┌───────────────────────────────────────────────────────────┐
                  │                   RABBITMQ BROKER (:5672)                 │
                  │                                                           │
                  │   • catalog.exchange   ──► ProductCreated / Updated       │
                  │   • orders.exchange    ──► OrderCreated / Cancelled       │
                  │   • inventory.exchange ──► StockReserved / Rejected       │
                  │   • Dead Letter Queues (DLX / DLQ) + Exponential Backoff  │
                  └───────────────────────────────────────────────────────────┘

   ┌─────────────────────────────────────────────────────────────────────────────────────────┐
   │ INFRAESTRUCTURA TRANSVERSAL:  Eureka Server (:8761)  │  Config Server (:8888) + Git Repo │
   └─────────────────────────────────────────────────────────────────────────────────────────┘
```

---

## 🧩 Estructura del Repositorio (Componentes)

| Carpeta / Servicio | Puerto | Responsabilidad Principal | Almacenamiento |
| :--- | :---: | :--- | :--- |
| **`api-gateway`** | `8080` | Punto de entrada único, enrutamiento dinámico e integración con Service Discovery. | N/A |
| **`eureka-server`** | `8761` | Registro y descubrimiento dinámico de instancias de microservicios. | En memoria |
| **`config-server`** | `8888` | Servidor de configuración centralizada respaldado por **`config-repo`**. | Git / Local |
| **`catalog-service`** | `8083` | Gestión maestra de productos, carga inicial por lotes (`seed/*.json`) y motor de búsqueda avanzada. | H2 + **Elasticsearch** |
| **`order-service`** | `8081` | Ciclo de vida de órdenes (`PENDING` → `CONFIRMED` / `REJECTED` / `CANCELLED`) e idempotencia HTTP. | H2 |
| **`inventory-service`** | `8082` | Control de stock disponible/reservado, reservas atómicas y liberación ante cancelaciones. | H2 |
| **`docker-compose`** | — | Orquestación de infraestructura local (**RabbitMQ**, **Elasticsearch** y **Kibana**). | Volúmenes Docker |

---

## ⚙️ Patrones de Arquitectura e Ingeniería Aplicados

### 1. Transactional Outbox Pattern
* **Problema que resuelve:** Evita inconsistencias entre la base de datos y el broker de mensajes si RabbitMQ falla durante una transacción.
* **Implementación:** Cada cambio de estado de negocio y su evento de dominio se persisten en la tabla `outbox_event` dentro de la **misma transacción local**. Un publicador programado (`OutboxPublisher`) despacha los eventos en orden cronológico utilizando *Publisher Confirms* antes de marcarlos como publicados.

### 2. Idempotencia de Extremo a Extremo (HTTP y Mensajería)
* **Nivel API (`order-service`):** La creación de órdenes exige la cabecera `Idempotency-Key` y calcula un hash `SHA-256` del cuerpo de la petición. Reintentos idénticos devuelven la orden original (`201`) sin duplicar registros; payloads distintos con la misma clave responden `422 Unprocessable Entity`.
* **Nivel Consumidores:** Ante entregas *at-least-once* de RabbitMQ, cada servicio registra el `eventId` en la tabla `processed_events` dentro de la misma transacción de negocio, descartando mensajes duplicados de forma segura.

### 3. CQRS Ligero y Búsqueda Avanzada con Elasticsearch
* **`catalog-service`** mantiene su base relacional como fuente única de verdad y sincroniza de forma asíncrona (vía Outbox + RabbitMQ) el índice `products` en **Elasticsearch**.
* Permite consultas combinadas de alta velocidad: búsqueda *full-text* con tolerancia a errores tipográficos (*Fuzzy Search*), filtros exactos por categoría y rangos de precio.

### 4. Control de Concurrencia y Consistencia Eventual (Saga Coreografiada)
* **Prevención de sobreventa:** `inventory-service` ejecuta actualizaciones atómicas condicionales (`available_quantity >= quantity`) y bloqueo optimista (`@Version`) para evitar saldos negativos bajo alta concurrencia.
* **Coreografía de eventos:** El flujo de compra coordina `OrderCreated` → `StockReserved` / `StockRejected` y maneja escenarios borde como cancelaciones en vuelo o eventos desordenados.

### 5. Resiliencia en Mensajería y Contratos Explícitos
* **Desacoplamiento de tipos:** Los servicios no comparten clases Java; intercambian JSON plano validado por *routing keys* (`<agregado>.<evento>.rtk`) bajo contratos.
* **Manejo de fallos:** Reintentos con *backoff* exponencial para errores transitorios y enrutamiento inmediato hacia *Dead Letter Queues* (`*.dlq`) para mensajes malformados.
* **Errores estandarizados:** Respuestas HTTP estructuradas siguiendo el estándar **RFC 9457 (`ProblemDetail`)**.

---

## 🛠️ Stack Tecnológico

* **Lenguaje y Framework:** Java 21, Spring Boot 4.1.x, Spring Cloud 2025.1.x
* **Persistencia y Búsqueda:** Spring Data JPA, H2 Database, Spring Data Elasticsearch 6.1.x, Elasticsearch 9.x, Kibana
* **Mensajería:** RabbitMQ (`spring-boot-starter-amqp`)
* **Serialización y Documentación:** Jackson 3 (`tools.jackson.*`), SpringDoc OpenAPI (Swagger UI)
* **Build y Contenedores:** Maven, Docker, Docker Compose, Jib Maven Plugin

---

## 🔍 URLs de Exploración y Monitoreo

* **Eureka Dashboard:** `http://localhost:8761`
* **Swagger UI — Catalog Service:** `http://localhost:8083/swagger-ui.html`
* **Swagger UI — Order Service:** `http://localhost:8081/swagger-ui.html`
* **Swagger UI — Inventory Service:** `http://localhost:8082/swagger-ui.html`
* **Kibana (Dev Tools & Índices):** `http://localhost:5601`
* **RabbitMQ Management:** `http://localhost:15672` *(usuario/clave por defecto: `guest` / `guest`)*

---
