-- =========================================================================
-- Script 02: Consultas de verificacion de datos en MySQL (albumes_db)
-- Util para evidencias SQL en el informe final y pruebas de Parte B.
-- =========================================================================

USE albumes_db;

SHOW TABLES;
DESCRIBE albumes;
DESCRIBE laminas;

-- Listado general de albumes
SELECT id, nombre, editorial, fecha_lanzamiento, total_laminas, creado_en, actualizado_en
FROM albumes
ORDER BY id;

-- Listado de laminas con calculo de repetidas
SELECT l.id,
       l.album_id,
       a.nombre AS album,
       l.numero,
       l.nombre,
       l.tipo,
       l.cantidad,
       GREATEST(l.cantidad - 1, 0) AS repetidas
FROM laminas l
INNER JOIN albumes a ON a.id = l.album_id
ORDER BY l.album_id, l.numero;

-- Laminas registradas como faltantes (cantidad = 0) para el album 1
SELECT id, numero, nombre, tipo, cantidad
FROM laminas
WHERE album_id = 1 AND cantidad = 0
ORDER BY numero;

-- Laminas repetidas (cantidad > 1) con su cantidad de copias extra para el album 1
SELECT id, numero, nombre, tipo, cantidad, (cantidad - 1) AS repetidas
FROM laminas
WHERE album_id = 1 AND cantidad > 1
ORDER BY numero;

-- Resumen rapido por album
SELECT a.id,
       a.nombre,
       a.total_laminas,
       COUNT(l.id) AS registradas,
       SUM(CASE WHEN l.cantidad >= 1 THEN 1 ELSE 0 END) AS obtenidas,
       SUM(CASE WHEN l.cantidad = 0 THEN 1 ELSE 0 END) AS faltantes_registradas,
       SUM(CASE WHEN l.cantidad > 1 THEN l.cantidad - 1 ELSE 0 END) AS copias_repetidas
FROM albumes a
LEFT JOIN laminas l ON l.album_id = a.id
GROUP BY a.id, a.nombre, a.total_laminas
ORDER BY a.id;
