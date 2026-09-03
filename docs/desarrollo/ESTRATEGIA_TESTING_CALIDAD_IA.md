# Estrategia de Testing, Calidad e Inteligencia Artificial

## 1. Piramide de Testing

```
         /\
        /  \     E2E (Selenium/Cypress) - 5%
       /    \    Integracion API (RestAssured) - 15%
      /------\   Unitarios + Mock (JUnit/Mockito) - 80%
     /        \
    /----------\
```

## 2. Tipos de Pruebas Implementadas

### 2.1 Tests Unitarios (80% del esfuerzo)

**Objetivo**: Probar la logica de negocio sin infraestructura externa.

**Herramientas**: JUnit 5 + Mockito + AssertJ

**Ejemplos en el proyecto**:
- `PublicarEventoServiceTest`: verifica idempotencia, publicacion exitosa, manejo de errores
- Cobertura objetivo: > 80% de branches en capa de aplicacion y dominio

**Por que no usamos Spring en unitarios**:
- Velocidad: < 100ms vs > 5s con contexto Spring
- Aislamiento: un bug en KafkaConfig no debe romper el test de idempotencia
- Feedback loop rapido: TDD funciona mejor sin arrancar servidores

### 2.2 Tests de Integracion (15%)

**Objetivo**: Verificar que las capas se conectan correctamente.

**Herramientas**: `@SpringBootTest` + `MockMvc` + `@EmbeddedKafka`

**Ejemplos**:
- `EventoGuiaControllerIntegrationTest`: endpoint REST completo (validacion, serializacion, HTTP status)
- Test con Kafka embebido: publicar y consumir mensaje real

**Estrategia de base de datos en tests**:
- `@DataJpaTest` con H2 en memoria para repositorios
- `@Testcontainers` con PostgreSQL real para tests de migracion (roadmap)

### 2.3 Tests de Contrato (Pact)

**Objetivo**: Garantizar que el API REST no rompe a los consumidores (TMS, Transporte).

**Ejemplo**:
```java
@Pact(consumer = "tms-client")
public RequestResponsePact eventoGuiaPact(PactDslWithProvider builder) {
    return builder
        .given("evento valido")
        .uponReceiving("crear evento de guia")
        .path("/api/v1/eventos-guia")
        .method("POST")
        .body(new PactDslJsonBody()
            .stringType("numeroGuia", "GUIA-123")
            .stringType("estado", "EN_RUTA"))
        .willRespondWith()
        .status(201)
        .body(new PactDslJsonBody()
            .uuid("eventId")
            .booleanType("publicado", true))
        .toPact();
}
```

### 2.4 Tests de Carga (Gatling/k6)

**Objetivo**: Validar que el servicio soporta 10K req/s.

**Escenario con k6**:
```javascript
import http from "k6/http";
import { check } from "k6";

export const options = {
  stages: [
    { duration: "1m", target: 100 },
    { duration: "3m", target: 10000 },
    { duration: "5m", target: 10000 },
  ],
};

export default function () {
  const payload = JSON.stringify({
    numeroGuia: `GUIA-${Math.random()}`,
    estado: "EN_RUTA",
    fechaEvento: "2026-07-03T10:00:00",
  });
  const res = http.post("http://localhost:8080/api/v1/eventos-guia", payload, {
    headers: { "Content-Type": "application/json" },
  });
  check(res, { "status is 201": (r) => r.status === 201 });
}
```

**Metricas de exito**:
- p99 latencia < 500ms
- Error rate < 0.1%
- CPU del pod < 80%
- Sin errores de OutOfMemory

## 3. Calidad de Codigo

### 3.1 Analisis Estatico (SonarQube)

| Regla | Umbral | Accion si se viola |
|-------|--------|-------------------|
| Coverage | > 70% | Bloquea merge |
| Duplicacion | < 3% | Warning |
| Vulnerabilidades | 0 criticas | Bloquea merge |
| Code Smells | < 50 por archivo | Warning |
| Complejidad cognitiva | < 15 por metodo | Warning |

### 3.2 Pre-commit Hooks

```bash
# .git/hooks/pre-commit
./mvnw spotless:apply  # formateo automatico
./mvnw test -pl :eventos-guia  # tests rapidos
```

### 3.3 Revision de Codigo (Code Review)

**Checklist obligatorio** (cada PR debe tener un +1 que verifique):
- [ ] Tests pasan en CI
- [ ] Cobertura no baja
- [ ] No hay secrets hardcodeados
- [ ] PII esta enmascarada en logs
- [ ] ADR actualizado si hay decision arquitectonica
- [ ] README actualizado si cambia la API

## 4. Uso de Inteligencia Artificial en la Construccion

### 4.1 Generacion de Codigo (GitHub Copilot / ChatGPT)

**Donde SI la usamos**:
1. **Boilerplate**: DTOs, mappers, builders repetitivos
2. **Tests unitarios**: "Genera test para PublicarEventoService con Mockito"
3. **Configuracion**: Dockerfiles, YAMLs de K8s, scripts de CI
4. **Documentacion**: Javadoc a partir de firma de metodos

**Ejemplo de prompt efectivo**:
```
Eres un desarrollador senior Java. Genera un test unitario para
PublicarEventoService.publicar() que verifique:
1. Idempotencia (evento duplicado retorna false)
2. Publicacion exitosa (evento nuevo retorna true)
3. Manejo de excepcion (Kafka caido lanza EventoPublicacionException)

Usa JUnit 5, Mockito y AssertJ. No uses Spring en el test.
```

**Donde NO la usamos**:
- Logica de negocio critica (idempotencia, particionamiento)
- Decisiones arquitectonicas
- Configuracion de seguridad (JWT, TLS, secrets)
- Codigo que maneja dinero o datos sensibles sin revision humana

### 4.2 Revision de Codigo con IA (CodeRabbit / PR-Agent)

**Flujo**:
1. Dev abre PR
2. IA analiza automaticamente: sugerencias de mejora, bugs potenciales, cobertura
3. Dev revisa sugerencias y acepta/rechaza
4. Reviewer humano hace la revision final (la IA no reemplaza al humano)

**Metricas de verificacion**:
- Tasa de aceptacion de sugerencias IA: > 60%
- Falsos positivos: < 20%
- Tiempo de review: reduccion del 30%

### 4.3 Generacion de Documentacion

**Prompt usado**:
```
Genera un ADR (Architecture Decision Record) para la decision de
usar Apache Kafka como broker de eventos en lugar de RabbitMQ.
Incluye: contexto, opciones consideradas, decision, ventajas,
desventajas, estado.
```

**Verificacion humana obligatoria**:
- Revisar que las cifras sean reales (la IA inventa benchmarks)
- Revisar que las desventajas sean honestas (la IA tiende a ser optimista)
- Adaptar al contexto especifico de TCC (la IA no sabe de la operacion logistica)

### 4.4 Deteccion de Anomalias en Produccion

**Modelo**: Serie temporal con Isolation Forest

**Entrada**: Metricas de Prometheus (eventos/segundo, latencia, error rate)
**Salida**: Alerta si detecta patron anomalo

**Ejemplo de anomalia detectada**:
- "En las ultimas 5 temporadas pico, el pico maximo fue 50K eventos/min.
  Ahora estamos en 200K/min. Probable DDoS o bug en el productor."

**Verificacion**: Siempre un SRE humano valida antes de actuar.

## 5. Metricas de Calidad del Proyecto

| Metrica | Actual | Objetivo |
|---------|--------|----------|
| Cobertura de tests | 75% | > 80% |
| Bugs en produccion (semanal) | 2 | 0 |
| Tiempo medio de reparacion (MTTR) | 45 min | < 30 min |
| Lead time (commit a produccion) | 4 horas | < 2 horas |
| Deuda tecnica (SonarQube) | 8 horas | < 4 horas |
