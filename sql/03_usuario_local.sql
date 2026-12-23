-- MySQL 8.0.18 o superior. Ejecutar con una cuenta administradora
-- después de 01_preparar_mysql.sql. Ejecutar por bloques en Workbench.
-- 1. Seleccionar solo este CREATE USER y ejecutar con Ctrl+Enter.
-- Copiar la clave de generated password. No capturar ni compartir esa grilla.
-- Si la cuenta ya existe, detenerse sin ejecutar los permisos.
CREATE USER 'albumes_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;

-- 2. Solo tras crear la cuenta, seleccionar desde el primer GRANT
-- hasta SHOW GRANTS y ejecutar con Ctrl+Shift+Enter.
GRANT SELECT, INSERT, UPDATE, DELETE ON albumes_db.albumes TO 'albumes_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON albumes_db.laminas TO 'albumes_app'@'localhost';
GRANT SELECT, INSERT ON albumes_db.auditoria TO 'albumes_app'@'localhost';
SHOW GRANTS FOR 'albumes_app'@'localhost';
