# Escenarios de Liderazgo y Gestion del Cambio

## Escenario 1: Resolucion de un Desacuerdo Tecnico

### Contexto
El equipo debe decidir entre usar **Redis** (rapido, en memoria) o **PostgreSQL** (persistente, transaccional) como unico mecanismo de idempotencia.

- **Dev Senior (Carlos)**: "Redis es 100x mas rapido. En pico necesitamos velocidad. PostgreSQL se va a morir con 50K escrituras/segundo."
- **Dev Junior (Ana)**: "Redis puede perder datos si se reinicia. Yo prefiero PostgreSQL, es mas seguro."
- **Arquitecto (yo)**: Debo decidir.

### Mi Proceso de Resolucion

**Paso 1: Escuchar (5 minutos cada uno)**
- Carlos: "En Black Friday pasado, el sistema de pedidos cayo porque PostgreSQL no daba abasto."
- Ana: "Si perdemos un evento de guia en pico, el cliente no recibe notificacion y llama al call center."

**Paso 2: Datos y PoC (1 dia)**
- Implementamos ambas opciones en branches separadas.
- Benchmark: Redis = 2ms/op, PostgreSQL = 45ms/op.
- Pero: PostgreSQL con batching + connection pool = 12ms/op.
- Redis sin AOF (config por defecto) = riesgo de perder 1s de datos en caida.

**Paso 3: Decidir con criterio**
> "Vamos con una arquitectura hibrida: Redis como camino rapido (primary), PostgreSQL como fallback (secondary). Si Redis cae, automaticamente enrutamos a PostgreSQL. Si ambos fallan, devolvemos 503 y el cliente reintenta."

**Paso 4: Comprometer metricas**
- Revisamos en 2 semanas: latencia p99, tasa de fallover a PostgreSQL, incidentes de perdida de datos.
- Si PostgreSQL recibe > 20% del trafico, escalarlo (read replicas, sharding).

**Paso 5: Documentar**
- ADR-003 actualizado con la decision hibrida.
- Carlos y Ana ambos firmaron el ADR (ownership compartido).

### Principio aplicado
> "No busco que todos esten de acuerdo. Busco que todos entiendan por que se decidio asi y se sientan escuchados."

---

## Escenario 2: Conversacion con Lider de Producto

### Persona
Maria, Lider de Producto. No tiene background tecnico. Le preocupa el tiempo de entrega.

### Escena
Maria: "Necesitamos la solucion de eventos lista en 2 semanas para el pico de navidad. Pueden?"

### Mi Respuesta

**No digo**: "Kafka requiere configurar ZooKeeper, particiones, consumer groups... eso toma 3 semanas minimo."

**Digo**:
> "Maria, entiendo la urgencia. Te presento 3 opciones con sus trade-offs:
>
> **Opcion A (2 semanas)**: Usamos RabbitMQ en lugar de Kafka. Es mas rapido de configurar, pero en pico soporta 5K eventos/segundo. Si superamos eso, tendremos latencia de 10-15 segundos y los clientes empezaran a llamar al call center. Riesgo: alto en pico.
>
> **Opcion B (3 semanas)**: Kafka con configuracion basica. Soporta 50K eventos/segundo. Riesgo medio: si hay un bug en la configuracion de particiones, perdemos orden de eventos.
>
> **Opcion C (4 semanas)**: Kafka con idempotencia, DLQ, observabilidad completa y canary deployment. Soporta 150K eventos/segundo. Riesgo bajo: si algo falla, lo detectamos en 30 segundos y hacemos rollback automatico.
>
> Mi recomendacion es la Opcion B si el pico de navidad es moderado, o la C si esperamos volumen record. Tu decides consciente del riesgo."

### Resultado
Maria elige Opcion B con un compromiso: "Si vemos que el volumen va a superar 50K, inmediatamente invertimos 1 semana extra para pasar a C."

---

## Escenario 3: Conversacion con Desarrollador Junior

### Persona
Luis, 6 meses de experiencia. Nunca trabajo con arquitectura hexagonal ni Kafka.

### Escena
Luis esta revisando el codigo de `PublicarEventoService` y no entiende por que hay una interfaz `EventoPublisher` en lugar de llamar directamente a `KafkaTemplate`.

### Mi Enfoque

**No digo**: "Porque asi es la arquitectura hexagonal. Lee el libro de Alistair Cockburn."

**Hago**:

1. **Dibujo en la pizarra (5 min)**:
   ```
   [Controlador REST] ---> [Caso de Uso] ---> [??]
                                              |
                                              v
                                    [Kafka] o [RabbitMQ] o [Mock]
   ```
   "Luis, imagina que manana el equipo de operacion dice: 'No queremos Kafka, queremos RabbitMQ porque ya lo pagan.' Si el Caso de Uso depende de KafkaTemplate, cuantos archivos hay que cambiar?"

   Luis: "Pues... el servicio, los tests, la configuracion..."

   "Exacto. Ahora mira: si el Caso de Uso solo conoce la interfaz `EventoPublisher`, solo cambiamos la implementacion. El servicio y los tests ni se enteran. Eso es independencia."

2. **Analogia**:
   "Es como tener un enchufe universal. Tu laptop no sabe si la corriente viene de una hidroelectrica, solar o diesel. Solo necesita 110V. La interfaz es el enchufe, la implementacion es la planta de energia."

3. **Pregunta de vuelta**:
   "Ahora tu: si manana te piden cambiar H2 por PostgreSQL en los tests, donde tocarías?"

   Luis: "En... la configuracion de Spring?"

   "Casi. En la implementacion del repositorio. El test del servicio ni se entera. Eso es lo que buscamos."

4. **Tarea de practica**:
   "Te dejo un ejercicio: crea una implementacion `SnsEventoPublisher` que publique a AWS SNS en lugar de Kafka. No toques `PublicarEventoService`. Si pasas el test, lo entendiste."

### Resultado
Luis entiende el concepto en 20 minutos, no en 2 dias leyendo teoria. A la semana siguiente propone una mejora en el manejo de excepciones del publisher.

---

## Escenario 4: Primeros 90 Dias - Integrar y Empoderar al Equipo

### Semana 1: Mapeo de Fortalezas

| Persona | Fortaleza | Gap | Plan |
|---------|-----------|-----|------|
| Carlos (Senior) | Kafka, performance | Documentacion | Liderar ADRs |
| Ana (Mid) | Testing, calidad | Arquitectura distribuida | Pair con Carlos en Kafka |
| Luis (Junior) | Entusiasmo, aprende rapido | Experiencia | Ownership del modulo de validacion |

### Semana 4: Definir Estadares

**Definition of Done** (todos los devs votaron y aprobaron):
1. Codigo compila sin warnings
2. Tests unitarios con > 70% cobertura de branches
3. Test de integracion para cada endpoint nuevo
4. Code review de al menos 1 dev senior
5. ADR si hay decision arquitectonica
6. README actualizado
7. Sin secrets en el codigo (verificado con `git-secrets`)

### Semana 8: Mentorias Estructuradas

- **Carlos -> Ana**: 2 horas/semana. Tema: tuning de Kafka (particiones, replicas, consumer lag).
- **Ana -> Luis**: 2 horas/semana. Tema: testing con Mockito y AssertJ.
- **Yo -> Carlos**: 1 hora/semana. Tema: liderazgo tecnico, como dar feedback constructivo.

### Semana 12: Primer Experimento con IA

**Hipotesis**: "Usar Copilot para generar tests de regresion reduce el tiempo de testing en 25% sin bajar calidad."

**Experimento**:
- Semana 1-2: Luis genera tests manualmente. Tiempo: 8 horas. Bugs encontrados en staging: 3.
- Semana 3-4: Luis usa Copilot + revision humana. Tiempo: 6 horas. Bugs encontrados en staging: 2.

**Resultado**: 25% de ahorro de tiempo, calidad igual o mejor. Decision: adoptar Copilot para tests de regresion.

**Leccion aprendida**: La IA acelera, pero la revision humana es obligatoria. Luis encontro 2 falsos positivos que la IA no detecto.
