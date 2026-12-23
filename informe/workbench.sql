USE albumes_db;
-- Reemplazar NULL por el albumId obtenido en Postman.
SET @album_id = NULL;
SELECT DATABASE() AS base_actual, VERSION() AS version_mysql;
SELECT id, nombre, total_laminas, creado_en, actualizado_en
FROM albumes WHERE id = @album_id;
SELECT id, album_id, numero, nombre, tipo, foto_url, cantidad,
       GREATEST(cantidad - 1, 0) AS repetidas
FROM laminas WHERE album_id = @album_id ORDER BY numero;
-- Repetir tras la prueba 22. Ambos conteos deben quedar en cero.
SELECT (SELECT COUNT(*) FROM albumes WHERE id = @album_id) AS albumes,
       (SELECT COUNT(*) FROM laminas WHERE album_id = @album_id) AS laminas;

-- WB04: conserva las bajas incluso después de la prueba 22.
SELECT id, fecha, entidad, registro_id, operacion, anterior, nuevo
FROM auditoria WHERE album_id = @album_id ORDER BY id;
