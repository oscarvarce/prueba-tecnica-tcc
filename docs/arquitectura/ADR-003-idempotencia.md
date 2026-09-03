# ADR-003: Idempotencia con UUID

## Contexto
En sistemas distribuidos, un evento puede llegar 2 veces.

## Decision
Cada evento lleva eventId UUID. Antes de publicar, verificamos si ya fue procesado.

## Implementacion
- Rapida: Redis con TTL (24h).
- Segura: PostgreSQL con indice unico (fallback).
- Local: ConcurrentHashMap (desarrollo).

## Estado
Aceptada.
