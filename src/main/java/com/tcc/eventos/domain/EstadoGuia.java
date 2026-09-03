package com.tcc.eventos.domain;

/**
 * Enum con los estados posibles de una guía en el ciclo logístico de TCC.
 * 
 * DECISIÓN: Usar enum tipado en lugar de String libre evita errores de tipeo
 * y permite validación en tiempo de compilación.
 */
public enum EstadoGuia {
    RECIBIDO,
    EN_BODEGA_ORIGEN,
    EN_RUTA,
    EN_BODEGA_DESTINO,
    EN_REPARTO,
    ENTREGADO,
    DEVUELTO,
    NOVEDAD
}
