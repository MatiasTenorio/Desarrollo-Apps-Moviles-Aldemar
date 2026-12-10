package com.duoc.aquasample.data.model

enum class Rol {
    OPERADOR,
    /** Revisa las muestras de los operadores: comenta, corrige y valida. */
    SUPERVISOR,
    ANALISTA,
    /** Da de alta usuarios (también en Insforge), les pone nombre y les cambia el rol. */
    ADMINISTRADOR
}