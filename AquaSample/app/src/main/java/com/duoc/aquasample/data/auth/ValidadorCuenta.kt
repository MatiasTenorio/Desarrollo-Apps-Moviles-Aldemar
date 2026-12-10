package com.duoc.aquasample.data.auth

/** Reglas de los formularios de cuenta (las mismas que exige el backend). */
object ValidadorCuenta {
    const val MIN_CONTRASENA = 8
    private val CORREO = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun nombre(valor: String): String? = when {
        valor.isBlank() -> "Escribe tu nombre"
        valor.trim().length > 100 -> "El nombre no puede superar 100 caracteres"
        else -> null
    }

    fun correo(valor: String): String? = when {
        valor.isBlank() -> "Escribe tu correo"
        !CORREO.matches(valor.trim()) -> "El correo no es válido"
        else -> null
    }

    fun contrasena(valor: String): String? =
        if (valor.length < MIN_CONTRASENA) "Usa al menos $MIN_CONTRASENA caracteres" else null

    fun confirmacion(contrasena: String, confirmacion: String): String? =
        if (confirmacion != contrasena) "Las contraseñas no coinciden" else null

    fun codigo(valor: String): String? =
        if (!Regex("^\\d{6}$").matches(valor.trim())) "El código tiene 6 dígitos" else null
}
