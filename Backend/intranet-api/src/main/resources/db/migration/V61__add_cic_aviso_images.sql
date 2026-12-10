-- Permite publicar avisos gráficos con una única imagen.
ALTER TABLE cic_aviso
    ADD COLUMN imagen_archivo VARCHAR(255),
    ADD COLUMN imagen_mime VARCHAR(100),
    ADD COLUMN imagen_tamano_bytes BIGINT;
