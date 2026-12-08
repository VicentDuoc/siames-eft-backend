-- Solo lectura. Cada fila corresponde a una linea del pedido.
SELECT b.id AS pedido, b.status AS estado, d.purchased_title AS titulo,
       d.quantity AS cantidad, d.unit_price AS precio_unitario,
       d.quantity * d.unit_price AS subtotal, b.total AS total_pedido
FROM siames_tienda.boleta b
JOIN siames_tienda.detalle_boleta d ON d.boleta_id = b.id
ORDER BY b.id DESC, d.id LIMIT 30;

SELECT id, isbn, title, price, stock FROM siames_tienda.producto ORDER BY id;
