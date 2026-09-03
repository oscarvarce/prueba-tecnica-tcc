# Arquitectura de la Solucion - Eventos de Guia TCC

## 1. Vision General

Sistema de alta concurrencia para capturar, procesar y notificar eventos de estado de guias logisticas durante temporadas pico.

## 2. Diagrama de Componentes (Nivel C4 - Contenedores)

```mermaid
graph TB
    subgraph Clientes
        TMS[Sistema TMS]
        Transporte[Sistema de Transporte]
        ClienteApp[App Cliente]
    end

    subgraph Plataforma_Eventos
        GW[API Gateway<br/>Kong/AWS API GW]
        Ingesta[Servicio de Ingesta<br/>Spring Boot - 3 pods]
        Kafka[Apache Kafka<br/>3 brokers - 9 particiones]
        Procesador[Servicio Procesador<br/>Consumer Group - 6 pods]
        Notificador[Servicio Notificaciones<br/>Node.js - 2 pods]
        DLQ[Dead Letter Queue<br/>topic: eventos-guia-error]
    end

    subgraph Almacenamiento
        Redis[(Redis Cluster<br/>Idempotencia + Cache)]
        Postgres[(PostgreSQL<br/>Estado actual guias)]
        S3[(S3 / Object Storage<br/>Eventos historicos)]
    end

    subgraph Observabilidad
        Prom[Prometheus]
        Graf[Grafana]
        ELK[ELK Stack<br/>Logs centralizados]
        Jaeger[Jaeger<br/>Distributed Tracing]
    end

    TMS -->|HTTPS + JWT| GW
    Transporte -->|HTTPS + JWT| GW
    GW -->|Rate Limit: 10K req/s| Ingesta
    Ingesta -->|Verificar UUID| Redis
    Ingesta -->|Publicar| Kafka
    Kafka -->|Consumir| Procesador
    Procesador -->|Actualizar estado| Postgres
    Procesador -->|Cachear| Redis
    Procesador -->|Evento notificable| Notificador
    Notificador -->|Push/SMS/Email| ClienteApp
    Kafka -->|Fallos > 3 reintentos| DLQ
    Ingesta -->|Metricas| Prom
    Procesador -->|Metricas| Prom
    Notificador -->|Metricas| Prom
    Prom -->|Visualizar| Graf
    Ingesta -->|Logs| ELK
    Procesador -->|Logs| ELK
    Ingesta -->|Traces| Jaeger
    Procesador -->|Traces| Jaeger
```

## 3. Flujo de Datos de un Evento

```
1. Cliente (TMS)  --POST /api/v1/eventos-guia-->  API Gateway
2. API Gateway valida JWT + Rate Limit
3. Gateway enruta a Servicio de Ingesta (pod disponible)
4. Ingesta valida payload (Jakarta Validation)
5. Ingesta genera eventId (UUID v4)
6. Ingesta consulta Redis: "eventId ya procesado?"
   - SI (TTL aun vigente) --> HTTP 409 CONFLICT, fin
   - NO --> continua
7. Ingesta marca eventId en Redis (SET NX EX 86400)
8. Ingesta publica a Kafka (topic: eventos-guia, key: numeroGuia)
   - acks=all, retries=3, enable.idempotence=true
9. Kafka persiste en disco (replicacion factor 3)
10. Consumer (Servicio Procesador) lee del topic
11. Procesador actualiza estado en PostgreSQL (UPSERT)
12. Procesador emite evento al Servicio de Notificaciones
13. Notificador envia Push/SMS al cliente final
14. Toda la cadena genera trazas en Jaeger + logs en ELK
```

## 4. Garantias Tecnicas

### 4.1 Idempotencia (No perder ni duplicar)

| Capa | Mecanismo | Detalle |
|------|-----------|---------|
| Aplicacion | UUID v4 por evento | Generado en el productor, no en el servidor |
| Cache | Redis SET NX EX | Operacion atomica. TTL 24h limpia automaticamente |
| Persistente | PostgreSQL UNIQUE(eventId) | Fallback si Redis cae. Indice unico garantiza atomicidad |
| Broker | Kafka enable.idempotence | Previene duplicados por reintentos del producer |

**Escenario de fallo**: Redis cae en medio de una temporada pico.
**Respuesta**: El servicio detecta la caida de Redis, automaticamente enruta a PostgreSQL (ligeramente mas lento pero 100% seguro). No se pierde ni se duplica ningun evento.

### 4.2 Orden de Eventos

Kafka particiona por `numeroGuia` (clave). Todos los eventos de la guia "GUIA-123" van a la Particion X, garantizando orden cronologico dentro de esa guia.

**Trade-off**: El orden global entre guias diferentes NO es necesario ni deseable (permite paralelismo masivo).

### 4.3 Reintentos y Resiliencia

```
Intento 1: Inmediato
Intento 2: Espera 1 segundo (backoff lineal)
Intento 3: Espera 2 segundos
Intento 4+: Dead Letter Queue (DLQ)
```

- **Circuit Breaker** (Resilience4j): Si Kafka responde con error > 50% en 60s, abrimos el circuito por 30s. Las peticiones nuevas devuelven 503 inmediatamente, sin saturar el broker.
- **Bulkhead**: Separamos recursos para ingestion vs. consulta. Si la consulta de guia se satura, la ingesta sigue funcionando.

### 4.4 Escalabilidad Horizontal

| Componente | Estrategia de Escalado | Trigger |
|------------|------------------------|---------|
| Servicio Ingesta | HPA Kubernetes: 3-30 pods | CPU > 70% o Latencia p95 > 500ms |
| Kafka Consumers | Aumentar particiones + consumers | Lag del consumer group > 10K mensajes |
| Redis | Cluster mode (3 masters + 3 replicas) | Memoria > 80% |
| PostgreSQL | Read replicas (3) + connection pooling (PgBouncer) | Conexiones activas > 200 |

**Capacidad estimada**:
- 3 pods Ingesta: ~15K eventos/segundo
- 30 pods Ingesta: ~150K eventos/segundo
- Con batching en Kafka producer: hasta 300K eventos/segundo

## 5. Observabilidad

### 5.1 Metricas (Prometheus + Grafana)

| Metrica | Tipo | Alerta |
|---------|------|--------|
| eventos_guia_recibidos_total | Counter | - |
| eventos_guia_publicados_total | Counter | - |
| eventos_guia_duplicados_total | Counter | > 5% del total en 5min |
| eventos_guia_error_total | Counter | > 10 en 1min |
| kafka_consumer_lag | Gauge | > 50K mensajes |
| http_server_requests_seconds | Histogram | p99 > 2s |
| jvm_memory_used_bytes | Gauge | > 80% heap |

### 5.2 Logging (ELK)

Formato JSON estructurado:
```json
{
  "timestamp": "2026-07-03T10:30:00.123Z",
  "level": "INFO",
  "traceId": "abc123",
  "spanId": "def456",
  "service": "eventos-ingesta",
  "message": "Evento publicado",
  "eventId": "uuid-aqui",
  "numeroGuia": "GUIA-123",
  "estado": "EN_RUTA"
}
```

### 5.3 Distributed Tracing (Jaeger)

Cada peticion HTTP genera un traceId que se propaga por:
- API Gateway -> Ingesta -> Kafka -> Procesador -> PostgreSQL

Permite ver la latencia de cada salto en una sola vista.

## 6. Seguridad

| Capa | Medida |
|------|--------|
| Transporte | TLS 1.3 en todas las comunicaciones (HTTP, Kafka, BD) |
| Autenticacion | OAuth2 + JWT en API Gateway. Scope: `eventos:write` |
| Autorizacion | RBAC: solo TMS y Sistema de Transporte pueden publicar |
| Datos | PII enmascarada en logs (numeroGuia: GUIA-***456) |
| Red | Network Policies en K8s: solo pods del namespace pueden hablar con Kafka |
| Secretos | HashiCorp Vault o AWS Secrets Manager. Nunca hardcodeados |

## 7. CI/CD y Ruta a Produccion

### 7.1 Pipeline (GitHub Actions)

```yaml
name: CI/CD Eventos Guia

on: [push, pull_request]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { java-version: '17', distribution: 'temurin' }
      - run: ./mvnw verify  # compile + test + coverage
      - run: sonar-scanner  # analisis estatico
      - run: ./mvnw spring-boot:build-image  # imagen OCI
      - run: docker push $ECR_REGISTRY/eventos-guia:$GITHUB_SHA

  deploy-staging:
    needs: build
    steps:
      - run: kubectl set image deployment/eventos-guia app=$ECR_REGISTRY/eventos-guia:$GITHUB_SHA -n staging
      - run: kubectl rollout status deployment/eventos-guia -n staging --timeout=300s
      - run: ./run-smoke-tests.sh  # pruebas de humo en staging

  deploy-production:
    needs: deploy-staging
    steps:
      - run: kubectl apply -f k8s/canary/  # 5% trafico a nueva version
      - run: sleep 900  # 15 min observacion
      - run: ./check-metrics.sh  # error rate < 0.1% ?
      - run: kubectl apply -f k8s/production/  # 100% trafico
```

### 7.2 Estrategia de Despliegue: Canary

```
Minuto 0:   100% v1.2.3  |  0% v1.2.4
Minuto 1:   95%  v1.2.3  |  5% v1.2.4  (monitoreo)
Minuto 15:  50%  v1.2.3  |  50% v1.2.4  (si metricas OK)
Minuto 20:  0%   v1.2.3  |  100% v1.2.4 (promocion)
```

Si en cualquier momento error rate > 0.5% o latencia p99 > 3s: **rollback automatico** a v1.2.3 en 30 segundos.

### 7.3 Plan de Capacidad

| Escenario | Eventos/hora | Pods Ingesta | Pods Consumer | Kafka Particiones |
|-----------|--------------|--------------|---------------|-------------------|
| Normal | 100K | 3 | 3 | 9 |
| Pico (Black Friday) | 1M | 10 | 10 | 27 |
| Pico extremo | 10M | 30 | 30 | 81 |

## 8. Ventajas y Desventajas de las Decisiones

| Decision | Ventaja | Desventaja | Mitigacion |
|----------|---------|------------|------------|
| Kafka | Throughput masivo, replay, orden por clave | Operacion compleja (ZooKeeper) | Managed Kafka (Confluent Cloud) o KRaft mode |
| Arquitectura Hexagonal | Testabilidad, sustituibilidad | Mas clases que CRUD tradicional | Templates de proyecto, documentacion clara |
| Redis + PostgreSQL | Velocidad + persistencia | Doble escritura (2ms extra) | Async, fallback automatico |
| Spring Boot | Ecosistema maduro, equipo familiarizado | Memoria (JVM ~512MB) | Native image (GraalVM) en roadmap |
| Canary Deployment | Minimiza riesgo en produccion | Requiere infraestructura avanzada (Istio/Flagger) | Empezar con Blue-Green si no hay service mesh |
