package com.duoc.aquasample_api.model;

/** Mismos roles que la app (Rol en Kotlin). */
public enum Rol {
    OPERADOR,
    /** Revisa las muestras de los operadores: comenta, corrige y valida. */
    SUPERVISOR,
    ANALISTA,
    /** Da de alta usuarios, les pone nombre y les cambia el rol desde la app. */
    ADMINISTRADOR
}
