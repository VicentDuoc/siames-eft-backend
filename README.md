# Librería Siamés · API EFT
Vicente Pino · Duoc UC · DSY1104

Java 21, Maven 3.9, Spring Boot, JPA, Security y OpenAPI. Ejecuta mvn test y mvn package desde la raíz. La API escucha en 127.0.0.1:8080. El repositorio frontend se inicia aparte.

## Desarrollo local en PowerShell
```powershell
$b = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
$env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($b)
$env:SEED_ADMIN_PASSWORD = Read-Host 'Clave local admin (8 a 10 caracteres)'
$env:SEED_SELLER_PASSWORD = Read-Host 'Clave local vendedor'
$env:SEED_CUSTOMER_PASSWORD = Read-Host 'Clave local cliente'
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

Las cuentas son admin, vendedor y cliente con sufijo @siames.local. Se crean solo si faltan y hay clave de al menos ocho caracteres. Cambiar la variable no restablece cuentas existentes. H2 guarda datos en data/. Usa información ficticia.

Abre http://127.0.0.1:8080/swagger-ui/index.html o importa /v3/api-docs en Postman. Ejecuta POST /api/v1/auth/login con email y password. Copia accessToken en Authorize sin el prefijo Bearer. Prueba GET /api/v1/orders. No grabes tokens ni contraseñas.

## PostgreSQL y despliegue
Sin perfil local, define DB_URL (jdbc:postgresql://HOST/BASE?sslmode=require), DB_USER, DB_PASSWORD, JWT_SECRET_BASE64 aleatoria y estable y COOKIE_SECURE=true detrás de HTTPS. Mantén secretos fuera de Git. Respalda la base antes de probar cambios. Hibernate usa update y agrega columnas. Ensaya en una rama o copia de la base. IMPORT_BOOKS=true añade las fichas LIB ausentes al catálogo existente. Retira esa variable tras la carga.

Para reproducir el JAR unificado, copia el contenido de dist del frontend en src/main/resources/static dentro de una copia limpia de esta API y ejecuta mvn clean package. El archivo queda en target/siames-api-1.0.0.jar. Sin esa copia usa Vite o Nginx para la interfaz. No expongas el perfil local a Internet.

## Implementación
Los controladores reciben DTO y validan entradas. AuthService rota la cookie, CatalogService mantiene productos y OrderService registra la venta en una transacción con bloqueo de stock. ManagementController coordina usuarios, categorías y consultas. SecurityConfig comprueba rol e identidad vigentes. La clave se almacena con BCrypt. El cierre revoca la renovación. Un JWT copiado puede seguir vigente hasta su vencimiento de 20 minutos si el usuario y rol siguen activos.
