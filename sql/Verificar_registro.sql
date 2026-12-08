-- Solo lectura. Cambia el correo por el que usaste en TU registro de prueba.
SELECT id, email, `role` AS perfil
FROM siames_identidad.usuario
WHERE email='siames.demo.lectura26@gmail.com';
