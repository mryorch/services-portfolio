# Portfolio: APIs y microservicios con Java + Spring Boot

Dos microservicios de ejemplo que demuestran diseño de APIs REST, persistencia con PostgreSQL y Redis,
comunicación entre servicios y despliegue con Docker.

| Servicio | Puerto | Almacenamiento | Descripción |
|---|---|---|---|
| [`customer-service`](customer-service) | 8081 | PostgreSQL (+ caché en Redis) | CRUD de datos de cliente |
| [`notification-service`](notification-service) | 8082 | Redis (hashes con TTL) | Envío y consulta de notificaciones por canal (EMAIL / SMS / PUSH) |

```
 cliente HTTP ──► notification-service ──REST──► customer-service ──► PostgreSQL
                         │                              │
                         └────────► Redis ◄─────────────┘ (caché)
```

## Stack
Java 21 · Spring Boot 3.3 · Spring Web · Spring Data JPA · Flyway · Spring Data Redis · Bean Validation ·
springdoc-openapi (Swagger UI) · Actuator · JUnit 5 + Mockito · Docker / Docker Compose

## Decisiones de diseño destacadas
- **Migraciones versionadas** con Flyway; Hibernate solo valida (`ddl-auto: validate`).
- **Caché con Redis** (`@Cacheable` / `@CachePut` / `@CacheEvict`) en la lectura de clientes, TTL de 10 min.
- **Errores RFC 7807** (`ProblemDetail`) con detalle de validación.
- **Patrón Strategy** para los canales de notificación: añadir un canal = añadir un `@Component`.
- **Redis como almacén primario** de notificaciones: `@RedisHash` con índice secundario por cliente y TTL de 7 días.
- **Integración entre servicios** con `RestClient`; gestión de 404 (cliente inexistente), 422 (cliente no activo) y 503 (servicio caído).

## Arranque rápido
```bash
docker compose up --build
```
- Swagger customer-service: http://localhost:8081/swagger-ui.html
- Swagger notification-service: http://localhost:8082/swagger-ui.html

### Ejemplo de uso
```bash
# 1. Crear cliente
curl -X POST localhost:8081/api/v1/customers -H 'Content-Type: application/json' \
  -d '{"firstName":"Ada","lastName":"Lovelace","email":"ada@example.com","phone":"+353 1 234567"}'

# 2. Enviar una notificación (usa el id devuelto)
curl -X POST localhost:8082/api/v1/notifications -H 'Content-Type: application/json' \
  -d '{"customerId":"<ID>","channel":"EMAIL","subject":"Bienvenida","message":"Hola Ada"}'

# 3. Listar notificaciones del cliente y marcar una como leída
curl localhost:8082/api/v1/customers/<ID>/notifications
curl -X PATCH localhost:8082/api/v1/notifications/<NOTIFICATION_ID>/read
```

## Desarrollo local sin Docker para los servicios
```bash
docker compose up postgres redis -d
cd customer-service && mvn spring-boot:run      # en otra terminal:
cd notification-service && mvn spring-boot:run
mvn test   # dentro de cada servicio
```

## API
**customer-service** — `POST/GET/PUT/DELETE /api/v1/customers[/{id}]` (listado paginado: `?page=0&size=20&sort=lastName`)

**notification-service** — `POST /api/v1/notifications`, `GET /api/v1/customers/{id}/notifications`, `PATCH /api/v1/notifications/{id}/read`

## Posibles mejoras
Seguridad (OAuth2/JWT), mensajería asíncrona (Kafka/RabbitMQ) en lugar de llamada síncrona, resiliencia con Resilience4j,
tests de integración con Testcontainers, observabilidad (Micrometer + OpenTelemetry), CI con GitHub Actions.
