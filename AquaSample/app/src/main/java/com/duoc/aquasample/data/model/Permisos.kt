package com.duoc.aquasample.data.model

/**
 * Qué puede hacer cada rol (pauta EFT: cuatro roles con privilegios distintos).
 * - Operador: crea muestras (foto y conteo), las envía y las corrige mientras no estén validadas.
 * - Supervisor: observa con un comentario, corrige y valida.
 * - Analista: consulta y filtra lo validado de todos, y exporta reportes.
 * - Administrador: gestiona cuentas y permisos; consulta todo y elimina muestras.
 * Sin sesión (rol null) no se permite nada. El backend aplica las mismas reglas.
 */
object Permisos {

    fun puedeRegistrarMuestras(rol: Rol?): Boolean = rol == Rol.OPERADOR

    fun puedeCambiarEstado(rol: Rol?): Boolean = rol == Rol.SUPERVISOR

    /** Operador y Supervisor editan; una muestra validada queda cerrada hasta que el Supervisor la reabra. */
    fun puedeEditar(rol: Rol?, estado: EstadoRevision): Boolean =
        (rol == Rol.OPERADOR || rol == Rol.SUPERVISOR) && estado != EstadoRevision.VALIDADO

    /** El Analista revisa los registros validados de todos los operadores. */
    fun veSoloValidadas(rol: Rol?): Boolean = rol == Rol.ANALISTA

    /** Supervisor, Analista y Administrador revisan el trabajo de todos los operadores. */
    fun veTodosLosOperadores(rol: Rol?): Boolean =
        rol == Rol.SUPERVISOR || rol == Rol.ANALISTA || rol == Rol.ADMINISTRADOR

    /** Reporte PDF de muestras validadas: Analista y Administrador. */
    fun puedeExportarReporte(rol: Rol?): Boolean = rol == Rol.ANALISTA || rol == Rol.ADMINISTRADOR

    fun puedeAdministrarUsuarios(rol: Rol?): Boolean = rol == Rol.ADMINISTRADOR

    /** Limpieza de registros (por ejemplo, muestras de prueba): solo el Administrador. */
    fun puedeEliminarMuestras(rol: Rol?): Boolean = rol == Rol.ADMINISTRADOR
}
