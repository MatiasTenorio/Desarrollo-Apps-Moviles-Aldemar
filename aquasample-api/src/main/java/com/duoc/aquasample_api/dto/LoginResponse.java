package com.duoc.aquasample_api.dto;

import com.duoc.aquasample_api.model.Rol;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** El token va en cada petición siguiente: Authorization: Bearer token. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String correo;
    private String nombre;
    private Rol rol;
}
