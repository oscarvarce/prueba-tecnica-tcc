# ADR-002: Apache Kafka como Broker

## Contexto
Temporadas pico generan picos de eventos. Necesitamos orden por guia, replay y alta throughput.

## Opciones
1. RabbitMQ: excelente routing, throughput menor.
2. Apache Kafka: particiones, replay, throughput masivo.
3. AWS SNS/SQS: serverless, vendor lock-in.

## Decision
Kafka. Particionamos por numeroGuia para garantizar orden.

## Estado
Aceptada.
