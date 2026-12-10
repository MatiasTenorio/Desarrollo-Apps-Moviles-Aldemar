package com.duoc.aquasample.data.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorCuentaTest {

    @Test
    fun nombre() {
        assertEquals("Escribe tu nombre", ValidadorCuenta.nombre("  "))
        assertEquals("El nombre no puede superar 100 caracteres", ValidadorCuenta.nombre("a".repeat(101)))
        assertNull(ValidadorCuenta.nombre("Ana Pérez"))
    }

    @Test
    fun correo() {
        assertEquals("Escribe tu correo", ValidadorCuenta.correo(""))
        assertEquals("El correo no es válido", ValidadorCuenta.correo("ana@test"))
        assertEquals("El correo no es válido", ValidadorCuenta.correo("ana test@x.cl"))
        assertNull(ValidadorCuenta.correo(" ana@test.cl "))
    }

    @Test
    fun `contrasena, confirmacion y codigo`() {
        assertEquals("Usa al menos 8 caracteres", ValidadorCuenta.contrasena("1234567"))
        assertNull(ValidadorCuenta.contrasena("12345678"))
        assertEquals("Las contraseñas no coinciden", ValidadorCuenta.confirmacion("abcdefgh", "abcdefgx"))
        assertNull(ValidadorCuenta.confirmacion("abcdefgh", "abcdefgh"))
        assertEquals("El código tiene 6 dígitos", ValidadorCuenta.codigo("12345"))
        assertEquals("El código tiene 6 dígitos", ValidadorCuenta.codigo("12a456"))
        assertNull(ValidadorCuenta.codigo("123456"))
    }
}
