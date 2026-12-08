-- Libreria Siames | MySQL 8 | Datos de demostracion.
-- Portada y ficha editorial: https://www.milkywayediciones.com/products/given-vol-1
-- BL-GIVEN-01 es un codigo interno. El precio y stock son de ejemplo.
-- No modifica usuarios, pedidos ni productos existentes. Ejecutar completo.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO siames_tienda.categoria (name)
SELECT 'Manga BL' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM siames_tienda.categoria WHERE name='Manga BL')
AND NOT EXISTS (SELECT 1 FROM siames_tienda.producto WHERE isbn='BL-GIVEN-01' OR (author='Natsuki Kizu' AND title IN ('Given 1','Given, vol. 1','Given, tomo 1')));
INSERT INTO siames_tienda.producto
(title,author,isbn,price,stock,categoria_id,description,image,critical)
SELECT 'Given, tomo 1','Natsuki Kizu','BL-GIVEN-01',12990,12,c.id,
'Ritsuka toca la guitarra. Mafuyu lleva una que todavía no sabe tocar. Cuando empiezan a ensayar juntos, la música les permite expresar lo que les cuesta decir. Primer tomo de este manga BL de Natsuki Kizu.',
'https://www.milkywayediciones.com/cdn/shop/products/Given_1_C.png?v=1570628335',3
FROM siames_tienda.categoria c
WHERE c.name='Manga BL'
AND NOT EXISTS (SELECT 1 FROM siames_tienda.producto WHERE isbn='BL-GIVEN-01' OR (author='Natsuki Kizu' AND title IN ('Given 1','Given, vol. 1','Given, tomo 1')));
COMMIT;
SELECT p.id,p.title,p.author,p.isbn,c.name AS categoria,p.price,p.stock
FROM siames_tienda.producto p JOIN siames_tienda.categoria c ON c.id=p.categoria_id
WHERE p.isbn='BL-GIVEN-01' OR (p.author='Natsuki Kizu' AND p.title LIKE 'Given%');
