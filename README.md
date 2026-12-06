# Librería Siamés · Backend de la EFT
Vicente Pino · DSY1104 · Duoc UC

Dos aplicaciones Spring Boot 3.5, Java 21 y Maven 3.9. Cada una tiene sus propios controladores, servicios, repositorios JPA, base H2 en archivo y contrato OpenAPI. Ambas escuchan en la interfaz local. Se necesitan los dos procesos para comprar.

| Módulo | Puerto | Operaciones | Swagger |
| --- | --- | --- | --- |
| identidad | 8081 | Registro, login, renovación, salida, roles y usuarios | [Abrir](http://127.0.0.1:8081/swagger-ui/index.html) |
| tienda | 8080 | Productos, categorías, existencias, pedidos, consultas y acceso desde React | [Abrir](http://127.0.0.1:8080/swagger-ui/index.html) |

## Ejecución desde el código
En la raíz ejecuta `mvn clean package`. Maven prueba ambos módulos y genera dos JAR. Abre dos terminales PowerShell en esta raíz. Usa datos ficticios.

### Terminal 1
```powershell
$b = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
$env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($b)
$env:SEED_ADMIN_PASSWORD = Read-Host 'Clave local admin'
$env:SEED_CUSTOMER_PASSWORD = Read-Host 'Clave local cliente'
$env:SEED_SELLER_PASSWORD = Read-Host 'Clave local vendedor'
java -jar identidad/target/siames-identidad-2.0.0.jar --spring.profiles.active=local
```
Usa claves de 8 a 10 caracteres. Se crean las cuentas admin, cliente y vendedor con sufijo @siames.local si aún no existen. Las variables no cambian claves anteriores.

### Terminal 2
```powershell
java -jar tienda/target/siames-tienda-2.0.0.jar --spring.profiles.active=local
```

Inicia React por separado con Vite. Para servir la compilación desde Tienda, copia el contenido de dist a una carpeta web junto al directorio de ejecución y añade `--spring.web.resources.static-locations=file:./web/` al segundo comando. Conserva juntas las dos bases de data. El formato es nuevo respecto de la versión con una sola base. Usa una carpeta limpia para esta versión. No publiques data ni las claves de demostración.

## Contrato y seguridad
React llama a /api/v1. IdentityBridge reenvía autenticación y administración de usuarios a Identidad conservando la cookie HttpOnly. IdentityClient consulta por HTTP /api/v1/auth/principal con el Bearer para verificar las solicitudes protegidas de Tienda. Solo Identidad firma y verifica el JWT. El identificador estable es el dueño de cada pedido. El correo se guarda como dato histórico. Eliminar un usuario conserva sus pedidos y una cuenta nueva con el mismo correo recibe otro ID.

Para probar Swagger, ejecuta POST /api/v1/auth/login en 8081. Copia solo accessToken en Authorize de 8080. GET /api/v1/orders filtra por comprador o devuelve el conjunto al personal. La orden bloquea existencias y calcula el total en el servidor. El pago es simulado. Los contratos JSON se obtienen en /v3/api-docs de cada puerto.

## Pruebas
`mvn test` ejecuta JUnit y MockMvc. Con ambos procesos activos, `python verificar.py` comprueba permisos y comunicación HTTP usando las cuentas locales. Requiere Python 3.10 o posterior. El catálogo puede consultarse si Identidad se detiene. Las rutas protegidas dependen de su disponibilidad.

## Postman
Importa contratos/Siames.postman_collection.json. Con las bases locales de demostración define la variable clave para la cuenta administradora en tu sesión privada. Ejecuta las peticiones en orden. La cuarta crea una ficha temporal, la sexta modifica su stock y la séptima elimina esa misma ficha por ID. Si falla el alta, detén la secuencia. La última petición limpia las variables de sesión. No exportes claves ni JWT. Los dos archivos OpenAPI contienen el contrato completo de cada servicio.

## MySQL 8 local
En una instancia nueva, abre mysql.sql en Workbench, sustituye los dos marcadores por contraseñas distintas y ejecuta como administrador. Mantén las claves fuera de Git. Cada servicio tiene permisos sobre su propia base. Hibernate crea las tablas al arrancar.

Sigue las instrucciones de las dos terminales, conserva la configuración de JWT y las claves iniciales. Antes de ejecutar cada JAR, configura estas variables cambiando el módulo a tienda en la segunda terminal. En ambos comandos Java omite el argumento del perfil local, que selecciona H2.

```powershell
$modulo = 'identidad'
$env:DB_USER = "siames_$modulo"
$env:DB_URL = "jdbc:mysql://127.0.0.1:3306/siames_${modulo}?sslMode=PREFERRED&serverTimezone=UTC"
$env:DB_PASSWORD = (New-Object PSCredential('local',(Read-Host 'Clave MySQL' -AsSecureString))).GetNetworkCredential().Password
```

Prueba los dos servicios con python verificar.py. Los datos de H2 y MySQL son independientes.

[Frontend React](https://github.com/VicentDuoc/siames-eft-frontend)
