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

## Inicio asistido en Windows
Para una base existente conserva sus datos y omite mysql.sql. Para una instalación nueva configura primero las dos cuentas como se indica arriba. No subas la copia del SQL que contiene tus claves.

1. Ejecuta `mvn clean package` con JDK 21 desde la raíz.
2. Revisa y ejecuta `.\Diagnostico_Siames.ps1` en PowerShell. El iniciador busca Java 21 y pide primero la contraseña de MySQL para Identidad y después la de Tienda. Si el sistema marca la descarga y confías en su contenido, puedes desbloquear solo ese archivo con `Unblock-File .\Diagnostico_Siames.ps1`.
3. Espera ambos estados UP. Mantén abierta la ventana y pulsa Enter al terminar. Si falla, revisa la carpeta local de registros. El error MySQL 1045 indica que debes comprobar las credenciales de la cuenta indicada.
4. Usa Vite desde el frontend. Como alternativa, copia el contenido compilado de dist dentro de web en la raíz de este repositorio. El iniciador también funciona junto a los JAR renombrados identidad.jar y tienda.jar del paquete local.

En una base nueva, el iniciador crea cuentas de demostración con claves conocidas. Úsalas únicamente en tu equipo local con datos ficticios. En bases existentes se mantienen las contraseñas anteriores. Cada arranque genera una clave de sesión nueva.

## Catálogo y comprobaciones en Workbench
- Ejecuta [Agregar_Given.sql](sql/Agregar_Given.sql) para incorporar la categoría Manga BL y Given, tomo 1. Es opcional y se puede repetir. El precio y stock son de ejemplo. La portada de Milky Way Ediciones necesita Internet. Actualiza el catálogo tras ejecutar el script.
- [Verificar_registro.sql](sql/Verificar_registro.sql) filtra por correo. Sustituye el ejemplo por tu cuenta de prueba. No consulta contraseñas.
- [Verificar_pedidos.sql](sql/Verificar_pedidos.sql) muestra líneas y totales. Si un pedido tiene varios productos, su total se repite por línea. No sumes esa columna.
- [Evidencias_Siames.sql](sql/Evidencias_Siames.sql) permite comparar tablas e inventario antes y después de comprar.
