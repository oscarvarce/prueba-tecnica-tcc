# ADR-001: Arquitectura Hexagonal

## Contexto
Servicio que captura eventos de guias y los publica a un broker. Debe ser testeable y evolucionable.

## Decision
Usar Arquitectura Hexagonal (Ports & Adapters).

## Ventajas
- Testabilidad: logica de negocio sin Spring, sin Kafka, sin BD.
- Sustituibilidad: cambiar Kafka por RabbitMQ sin tocar el dominio.

## Desventajas
- Mas clases/interfaces que un CRUD tradicional.
- Curva de aprendizaje para devs juniors.

## Estado
Aceptada.
