# Servicio de Eventos de Guia TCC

API REST de alta concurrencia para capturar y publicar eventos de estado de guias logisticas.

## Tecnologias

- Java 17 + Spring Boot 3.2
- Arquitectura Hexagonal (Ports & Adapters)
- Apache Kafka (mensajeria)
- H2 / JPA (idempotencia persistente)
- Prometheus + Grafana (observabilidad)
- Docker + Docker Compose

## Como ejecutar

### Local (sin Docker)
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Con Docker Compose (Kafka real)
```bash
docker-compose up --build
```

## Tests
```bash
./mvnw test
./mvnw verify  # con cobertura Jacoco
```

## Endpoints

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| POST | /api/v1/eventos-guia | Recibir y publicar evento |
| GET | /actuator/health | Health check |
| GET | /actuator/prometheus | Metricas |

### Ejemplo de peticion
```bash
curl -X POST http://localhost:8080/api/v1/eventos-guia \
  -H "Content-Type: application/json" \
  -d '{
    "eventId": "11111111-1111-1111-1111-111111111111",
    "numeroGuia": "GUIA-123456",
    "estado": "EN_RUTA",
    "fechaEvento": "2026-07-03T10:30:00",
    "ubicacion": "Bogota"
  }'
```
Enviar el mismo `eventId` por segunda vez responde `409 Conflict` (`"publicado": false`).
