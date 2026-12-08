-- Solo lectura. Ejecutar en Workbench con una cuenta que pueda leer ambas bases.
-- Usar datos ficticios. Ejecutar antes de comprar, despues y tras reiniciar.
SHOW TABLES FROM siames_identidad;
SHOW TABLES FROM siames_tienda;
SELECT id, email, `role` FROM siames_identidad.usuario
WHERE email LIKE '%@siames.local' ORDER BY id DESC LIMIT 10;
SELECT id, title, price, stock FROM siames_tienda.producto ORDER BY id;
SELECT id, total FROM siames_tienda.boleta ORDER BY id DESC LIMIT 5;
