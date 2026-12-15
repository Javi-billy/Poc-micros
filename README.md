# Ecosistema de Microservicios Event-Driven & Spring AI (Spring Boot, Kafka, Avro & Ollama)

Arquitectura de microservicios basada en **Arquitectura Hexagonal**, comunicación síncrona con **OpenFeign**, mensajería asíncrona tolerante a fallos con **Apache Kafka**, **Confluent Schema Registry (Apache Avro)**, **Patrón Outbox**, **Patrón Saga** y un **Agente Conversacional con Spring AI y Ollama (*Tool Calling*)**.

---

## Arquitectura y Flujo de Eventos

```mermaid
flowchart LR
    %% ==========================================
    %% CLIENTES Y ENTRADA
    %% ==========================================
    subgraph Clientes["Clientes y Puerta de Entrada"]
        Usuario["Usuario / Navegador"] -->|HTTP :4200| Frontend["frontend-angular<br/>(Angular 19 + Nginx)"]
        Swagger["Swagger UI<br/>(:8089/swagger-ui.html)"] -->|HTTP| Gateway["ms-api-gateway<br/>(:8089)"]
        Frontend -->|/api/**| Gateway
    end

    %% ==========================================
    %% MICROSERVICIOS CORE (ESCALADOS)
    %% ==========================================
    subgraph Core["Microservicios Core (Escalado Horizontal)"]
        subgraph PedidosGroup["ms-pedidos (:8083) - @CircuitBreaker"]
            Ped1["Instancia 1"]
            Ped2["Instancia 2"]
        end

        subgraph InventarioGroup["ms-inventario (:8084)"]
            Inv1["Instancia 1"]
            Inv2["Instancia 2"]
        end

        Productor["servicio-pedidos (:8081)<br/>(Patrón Outbox + OutboxRelay)"]
    end

    %% ==========================================
    %% INTELIGENCIA ARTIFICIAL
    %% ==========================================
    subgraph IA["Inteligencia Artificial Local"]
        AsistenteIA["ms-asistente-ia (:8086)<br/>(Spring AI + Tool Calling)"]
        Ollama["Ollama (:11434)<br/>llama3.2"]
    end

    %% ==========================================
    %% PERSISTENCIA (POSTGRESQL)
    %% ==========================================
    subgraph Persistencia["PostgreSQL (postgres-local :5432)"]
        DB_Pedidos[("db_pedidos")]
        DB_Inv[("db_inventario")]
        DB_Outbox[("db_outbox")]
    end

    %% ==========================================
    %% MENSAJERIA (KAFKA + AVRO)
    %% ==========================================
    subgraph Mensajeria["Apache Kafka (:9092) + Schema Registry (:8085)"]
        TopicPedidos(["pedidos-avro-topic"])
        TopicRetries(["retry-1000 / retry-2000 / dlt"])
        TopicCancel(["pedidos-cancelados-avro-topic"])
        TopicResponses(["order-saga-responses"])
    end

    %% ==========================================
    %% CONSUMIDORES (SAGA WORKERS)
    %% ==========================================
    subgraph Consumidores["Consumidores (Consumer Group)"]
        Notif1["servicio-notificaciones<br/>(Instancia 1)"]
        Notif2["servicio-notificaciones<br/>(Instancia 2)"]
    end

    %% ==========================================
    %% CONEXIONES SÍNCRONAS (HTTP / OPENFEIGN)
    %% ==========================================
    Gateway -->|/api/orders/**| PedidosGroup
    Gateway -->|/api/inventory/**| InventarioGroup
    Gateway -->|/pedidos/**| Productor
    Gateway -->|/api/ai/**| AsistenteIA

    AsistenteIA <-->|ChatClient| Ollama
    AsistenteIA -.->|OpenFeign @Tool| InventarioGroup
    AsistenteIA -.->|OpenFeign @Tool| PedidosGroup

    PedidosGroup -.->|OpenFeign + @CircuitBreaker<br/>Validar Stock| InventarioGroup
    PedidosGroup -.->|OpenFeign<br/>Crear / Cancelar| Productor

    %% ==========================================
    %% CONEXIONES A BASE DE DATOS
    %% ==========================================
    PedidosGroup <--> DB_Pedidos
    InventarioGroup <--> DB_Inv
    Productor <--> DB_Outbox

    %% ==========================================
    %% CONEXIONES ASÍNCRONAS (KAFKA / SAGA)
    %% ==========================================
    Productor -->|OutboxRelay Avro| TopicPedidos
    Productor -->|OutboxRelay Avro| TopicCancel

    TopicPedidos -->|Consume| Notif1 & Notif2
    TopicPedidos -.->|Si falla| TopicRetries
    TopicCancel -->|Consume| Notif1 & Notif2

    Notif1 & Notif2 -.->|OpenFeign<br/>Decrease / Increase Stock| InventarioGroup
    Notif1 & Notif2 -->|Publica CONFIRMED / CANCELLED| TopicResponses

    TopicResponses -->|Cierra Saga| PedidosGroup
```

---

## Patrones y Tecnologías Implementadas

* **Frontend SPA (frontend-angular):** Interfaz reactiva desarrollada con Angular 19, TypeScript y Tailwind CSS, servida mediante Nginx con proxy inverso hacia el API Gateway para evitar conflictos de CORS y visualizar la evolución de la Saga en tiempo real.
* **Arquitectura Hexagonal (Ports & Adapters):** Separación estricta entre dominio, casos de uso e infraestructura en cada microservicio.
* **Agente Conversacional con Spring AI (`ms-asistente-ia` + `Ollama`):** Implementación del patrón **Tool Calling / Function Calling** usando el modelo local `llama3.2`. El asistente interpreta peticiones en lenguaje natural e invoca dinámicamente herramientas Java (`@Tool`) conectadas por OpenFeign a `ms-inventario` y `ms-pedidos`.
* **Patrón Outbox (`servicio-pedidos`):** Persistencia atómica en base de datos (`OutboxEvent`) y publicación asíncrona garantizada mediante `OutboxRelay` hacia Kafka.
* **Patrón Saga (Coreografía / Orquestación ligera):** Creación de órdenes en estado `PENDING` que se confirman (`CONFIRMED`) o compensan (`CANCELLED`) tras la respuesta del consumidor.
* **Contratos con Apache Avro:** Serialización binaria y validación de esquemas (`PedidoAvro` y `PedidoCanceladoAvro`) gestionada por **Confluent Schema Registry**.
* **Resiliencia e Idempotencia (`servicio-notificaciones`):** Reintentos exponenciales (`@RetryableTopic`), cola de mensajes fallidos (*Dead Letter Topic* - DLT), confirmación manual de *offsets* y control de duplicados.
* **Persistencia Compartida con PostgreSQL:** Migración desde H2 hacia un contenedor `postgres-local` con tres bases de datos lógicas independientes (`db_pedidos`, `db_inventario` y `db_outbox`), permitiendo escalar horizontalmente a múltiples réplicas sin pérdida ni división de datos (*Split-Brain*).
* **Trazabilidad Distribuida (`Zipkin` + `Micrometer`):** Seguimiento visual de peticiones de extremo a extremo desde el API Gateway hasta los consumidores de Kafka, propagando el `traceId` tanto en llamadas HTTP/OpenFeign como en los tópicos Avro.
* **Protección de Recursos (`Redis` Rate Limiter + Límites JVM):** Control de tasa de peticiones en `ms-api-gateway` sobre `/api/ai/**` para proteger la CPU/RAM local frente a ráfagas hacia Ollama, acompañado de topes de memoria (`JAVA_TOOL_OPTIONS`) por contenedor.
* **Tolerancia a Fallos Síncrona (`Resilience4j`):** Implementación de `@CircuitBreaker` en las consultas de stock entre pedidos e inventario para evitar bloqueos en cascada.
* **Tests de Arquitectura (`ArchUnit`):** Validación automatizada de las reglas de la **Arquitectura Hexagonal** en cada compilación. Garantiza que la capa de dominio permanezca pura y aislada de frameworks externos (Spring, JPA, Jackson) y que se respete estrictamente la dirección de las dependencias entre capas (`infrastructure` $\rightarrow$ `application` $\rightarrow$ `domain`).

---

## Arranque del Entorno

1. **Construir las imágenes y levantar todos los contenedores:**
   ```bash
   docker compose up -d --build
   ```
   *(Nota: En el primer arranque, el contenedor `ollama` descargará automáticamente el modelo `llama3.2` (~2 GB) y lo guardará en el volumen persistente `ollama_data`).*

2. **Accesos principales:**
   * **FRONT:** `http://localhost:4200/`
   * **API Gateway (Punto único de entrada):** `http://localhost:8089`
   * **Swagger UI Unificado (Pruebas REST e IA):** `http://localhost:8089/swagger-ui.html`
   * **Kafka UI (Tópicos, Consumidores y Schema Registry):** `http://localhost:8080`
   * **Ollama API (LLM Local):** `http://localhost:11434`
   * **Zipkin UI (Trazas distribuidas y latencias):** `http://localhost:9411`
   * **PostgreSQL (Puerto local para clientes SQL):** `localhost:5432` (Usuario: `admin` / Contraseña: `password`)
   * **Redis (Caché y Rate Limiting):** `localhost:6379`

---

## Flujo de Prueba Rápido (Desde Swagger UI)

### 1. Flujo REST y Eventos (Pedidos, Saga y Cancelaciones)
1. **Crear Stock Inicial (`2. Inventario`):** Ejecutar `POST /api/inventory` (ej. `PROD-100`, cantidad `50`).
2. **Crear Pedido (`1. Pedidos`):** Ejecutar `POST /api/orders` con `PROD-100` y cantidad `3`. El pedido nace como `PENDING`, viaja por Kafka en formato Avro, descuenta stock (queda en `47`) y pasa a `CONFIRMED`.
3. **Cancelar Pedido (`1. Pedidos`):** Ejecutar `PUT /api/orders/{orderId}/cancel`. El pedido pasa a `CANCELLED`, se publica `PedidoCanceladoAvro` en `pedidos-cancelados-avro-topic` y el stock se repone automáticamente a `50`.

### 2. Flujo Conversacional con IA (`4. Asistente IA`)
Selecciona **4. Asistente IA (Spring AI)** en el desplegable de Swagger UI y ejecuta `POST /api/ai/chat` con instrucciones en lenguaje natural:
* **Consultar stock:** `"¿Cuántas unidades quedan del producto PROD-100?"`
* **Crear pedido:** `"Compra 2 unidades de PROD-100 para juan@email.com por 40 euros"`
* **Consultar pedidos:** `"Muéstrame el listado de todos los pedidos"`
* **Anular pedido:** `"Cancela el pedido con ID <UUID>"`
