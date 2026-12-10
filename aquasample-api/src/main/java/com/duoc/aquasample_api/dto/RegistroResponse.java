package com.duoc.aquasample_api.dto;

/** verificarCorreo = true si Insforge pide confirmar el correo antes del primer login. */
public record RegistroResponse(String mensaje, boolean verificarCorreo) {
}
