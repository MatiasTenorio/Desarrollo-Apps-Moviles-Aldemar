-- La longitud del tramo se registra en centímetros (antes en metros).
ALTER TABLE muestra RENAME COLUMN longitud_tramo_m TO longitud_tramo_cm;
UPDATE muestra SET longitud_tramo_cm = longitud_tramo_cm * 100;
