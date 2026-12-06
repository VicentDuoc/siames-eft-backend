-- Sustituye AMBOS marcadores por claves distintas antes de ejecutar.
-- Usa una instancia de desarrollo nueva. No guardes la copia con claves en Git.
CREATE DATABASE siames_identidad CHARACTER SET utf8mb4;
CREATE DATABASE siames_tienda CHARACTER SET utf8mb4;
CREATE USER 'siames_identidad'@'localhost' IDENTIFIED BY 'CAMBIAR_CLAVE_IDENTIDAD';
CREATE USER 'siames_tienda'@'localhost' IDENTIFIED BY 'CAMBIAR_CLAVE_TIENDA';
GRANT ALL ON siames_identidad.* TO 'siames_identidad'@'localhost';
GRANT ALL ON siames_tienda.* TO 'siames_tienda'@'localhost';
