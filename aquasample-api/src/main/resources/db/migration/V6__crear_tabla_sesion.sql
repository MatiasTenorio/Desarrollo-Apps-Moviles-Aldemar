-- Sesiones de la API. Se guarda solo el hash SHA-256 del token: si alguien
-- lee la tabla, no puede usar los tokens. Al borrar el usuario se borran sus sesiones.
CREATE TABLE sesion (
    token_hash  CHAR(64)  NOT NULL,
    usuario_id  BIGINT    NOT NULL,
    creado_en   DATETIME  NOT NULL,
    expira_en   DATETIME  NOT NULL,
    PRIMARY KEY (token_hash),
    CONSTRAINT fk_sesion_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE
);
