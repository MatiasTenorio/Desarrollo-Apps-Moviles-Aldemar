-- Cuarto rol: SUPERVISOR (observa, corrige y valida). Comentario de revisión por muestra.
ALTER TABLE usuario DROP CHECK ck_usuario_rol;
ALTER TABLE usuario ADD CONSTRAINT ck_usuario_rol CHECK (rol IN ('OPERADOR', 'SUPERVISOR', 'ANALISTA', 'ADMINISTRADOR'));
ALTER TABLE muestra ADD COLUMN comentario_revision VARCHAR(500) NOT NULL DEFAULT '';
