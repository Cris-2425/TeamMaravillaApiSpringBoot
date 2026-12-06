# MichiCesta — API REST

Backend de [MichiCesta (TeamMaravillaApp)](https://github.com/Cris-2425/TeamMaravillaApp), una aplicación Android de listas de la compra y recetas. Desarrollado con Java 21, Spring Boot y MySQL como parte del módulo de Proyecto de DAM del IES de Teis.

La API sustituye al servicio de almacenamiento utilizado en la primera versión de la aplicación. Esta segunda iteración incorpora una base de datos relacional, autenticación mediante JWT, protección de contraseñas y control de acceso a los datos de cada usuario. Se encuentra integrada con el cliente Android y puede ejecutarse tanto de forma local como mediante Docker Compose.

## Funcionalidades

- Registro de usuarios e inicio de sesión.
- Consulta del catálogo de productos y recetas.
- Creación, consulta, modificación y eliminación de listas de la compra.
- Gestión de productos de una lista, cantidades y estado de comprado.
- Gestión de recetas favoritas por usuario.
- Aislamiento de los datos personales y validación de las peticiones.

El catálogo inicial contiene **88 productos, 5 recetas y 18 relaciones entre recetas y productos**. La API ofrece 16 operaciones REST.

## Tecnologías

| Tecnología | Uso |
| --- | --- |
| Java 21 y Spring Boot 3.5.16 | Desarrollo del backend |
| Spring Web | API REST |
| Spring Data JPA, Hibernate y JdbcTemplate | Acceso a datos |
| MySQL 8 | Base de datos relacional; despliegue validado con MySQL 8.4.13 |
| Flyway | Migraciones del esquema |
| Spring Security y BCrypt | Autenticación, autorización y protección de contraseñas |
| JJWT 0.13.0 | Generación y validación de JWT |
| Jakarta Validation | Validación de peticiones |
| springdoc-openapi 2.10.1 | Documentación OpenAPI y Swagger UI |
| Maven y Maven Wrapper | Dependencias, compilación y ejecución |
| JUnit 5, Spring Boot Test y MockMvc | Pruebas automatizadas |
| Docker y Docker Compose | Construcción, despliegue y entorno aislado de pruebas |

## Arquitectura

El código se organiza por funcionalidad. Los controladores reciben las peticiones HTTP, los servicios gestionan la lógica de negocio y los repositorios se encargan del acceso a los datos. Se utilizan DTOs para separar las entidades de persistencia del contrato REST.

```mermaid
flowchart TD
    A[Android - Kotlin y Compose] --> B[Repositorios Android]
    B <--> C[(Room)]
    B <--> D[Retrofit / HTTPS o HTTP local]
    D --> E[Spring Security y JWT]
    E --> F[Controladores REST]
    F --> G[Servicios]
    G --> H[Repositorios JPA / JdbcTemplate]
    H --> I[(MySQL)]
    J[Flyway] --> I
```

La aplicación mantiene Room como fuente local de datos para poder consultar y gestionar las listas sin conexión. Las operaciones pendientes se sincronizan con el backend cuando se recupera la conectividad. Los UUID de las listas se generan en el cliente, lo que permite crear listas sin depender de una respuesta inmediata del servidor.

Hibernate valida el esquema (`ddl-auto=validate`), Flyway gestiona sus cambios y `open-in-view` permanece desactivado.

## Puesta en marcha con Docker Compose

Es la opción recomendada para reproducir el entorno de la aplicación sin instalar Java ni MySQL directamente en el equipo.

### Requisitos

- Git.
- Docker con Docker Compose y motor Linux en ejecución. En Windows se puede utilizar Docker Desktop con WSL 2.
- Conexión a Internet para descargar las imágenes y dependencias iniciales.
- Puerto 8080 disponible (o configurar otro mediante `API_PORT`).

### 1. Clonar el repositorio

```powershell
git clone https://github.com/Cris-2425/TeamMaravillaApiSpringBoot.git
```

```powershell
cd TeamMaravillaApiSpringBoot
```

### 2. Configurar las variables de entorno

Crear `.env` a partir de `.env.example` y completar los secretos. No sobrescribir el archivo si ya existe un despliegue.

```powershell
Copy-Item .env.example .env
```

| Variable | Descripción |
| --- | --- |
| `DB_USERNAME` | Usuario de la aplicación en MySQL |
| `DB_PASSWORD` | Contraseña del usuario de la aplicación |
| `MYSQL_ROOT_PASSWORD` | Contraseña de administración de MySQL |
| `JWT_SECRET` | Clave aleatoria de 32 bytes codificada en Base64 |
| `JWT_EXPIRATION` | Duración del JWT; por defecto `PT15M` |
| `API_BIND_ADDRESS` | Dirección de publicación; por defecto `127.0.0.1` |
| `API_PORT` | Puerto de la API; por defecto `8080` |
| `API_DOCS_ENABLED` | Habilita OpenAPI y Swagger UI; por defecto `false` |

Para generar un secreto aleatorio desde PowerShell:

```powershell
$bytes = New-Object byte[] 32; $rng = [Security.Cryptography.RandomNumberGenerator]::Create(); try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }; [Convert]::ToBase64String($bytes)
```

Ejecutar el comando por separado para cada uno de los tres secretos y asignar los valores obtenidos en `.env`. Mantenerlos privados y no reutilizarlos entre servicios. El archivo está excluido de Git; conservarlo de forma segura si se quiere reutilizar el volumen existente. Cambiar las variables de inicialización de MySQL no cambia automáticamente las contraseñas de una base de datos ya inicializada.

Docker Compose define `DB_URL` internamente, utilizando `mysql` como nombre del servicio. No debe apuntar a `localhost` dentro del contenedor.

Para la demostración local se puede establecer `API_DOCS_ENABLED=true`. Si se han definido variables con los mismos nombres en la sesión del terminal, estas pueden prevalecer sobre `.env`.

### 3. Construir y arrancar

```powershell
docker compose config --quiet
```

```powershell
docker compose up -d --build
```

```powershell
docker compose ps
```

```powershell
docker compose logs --tail 80 api
```

La API estará disponible en `http://localhost:8080` con la configuración predeterminada. MySQL debe aparecer como `healthy` y los logs de Spring Boot deben confirmar que la aplicación ha arrancado. Flyway crea y carga el esquema automáticamente en el primer arranque.

```mermaid
flowchart LR
    A[Android / cliente HTTP] -->|Puerto 8080| B
    subgraph Docker Compose
        B[API Spring Boot] -->|JDBC / red interna| C[MySQL 8.4]
        C --> D[(mysql_data)]
    end
```

El Dockerfile utiliza varias etapas: compilación con JDK 21, una etapa de pruebas y una imagen de ejecución con JRE 21. El proceso de la API se ejecuta con un usuario sin privilegios de root. MySQL no publica su puerto en el equipo anfitrión; se accede desde la API a través de una red interna. El volumen `mysql_data` conserva la base de datos.

### 4. Documentación interactiva

Con `API_DOCS_ENABLED=true` y la API arrancada:

- Swagger UI: <http://localhost:8080/swagger-ui/index.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

El registro y el inicio de sesión son públicos. Para las demás operaciones se debe utilizar el token de acceso obtenido al iniciar sesión, mediante el botón **Authorize** de Swagger UI o la cabecera `Authorization: Bearer <accessToken>`.

### 5. Detener o recrear los contenedores

```powershell
docker compose down
```

```powershell
docker compose up -d
```

Los datos se mantienen al recrear los contenedores. No utilizar `docker compose down -v` salvo que se quiera eliminar deliberadamente la base de datos del despliegue. El volumen persistente no sustituye a una copia de seguridad.

## Integración con Android

El código del cliente se encuentra en [TeamMaravillaApp](https://github.com/Cris-2425/TeamMaravillaApp). Durante el desarrollo de esta segunda iteración se ha utilizado la rama [`integration/spring-boot-auth-catalog`](https://github.com/Cris-2425/TeamMaravillaApp/tree/integration/spring-boot-auth-catalog).

El emulador Android accede al backend del equipo anfitrión mediante `http://10.0.2.2:8080/`. Si se utiliza otro puerto, debe ajustarse la URL de desarrollo del cliente. No se necesita modificar Android para alternar entre Maven y Docker cuando ambos utilizan el mismo puerto.

Para un dispositivo físico en la red local es necesario configurar la dirección accesible del anfitrión y la publicación del puerto, además de permitir el tráfico en el cortafuegos. La configuración de publicación por defecto solo permite acceso local desde el anfitrión. No exponer la API HTTP de desarrollo a Internet.

La integración incluye autenticación, catálogo, listas, productos de las listas y recetas favoritas. Room mantiene los datos locales y WorkManager ayuda a sincronizar las operaciones pendientes. Una base de datos Docker nueva no contiene las cuentas ni las listas del MySQL instalado anteriormente en el equipo: se debe registrar una cuenta de prueba nueva o realizar una migración de datos explícita.

Las operaciones idempotentes de productos y favoritos facilitan los reintentos, pero no constituyen un sistema completo de resolución de conflictos entre dispositivos.

## Endpoints

### Autenticación

| Método | Ruta | Autenticación | Función |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | No | Registrar usuario |
| `POST` | `/api/auth/login` | No | Iniciar sesión y obtener JWT |
| `GET` | `/api/auth/me` | Sí | Consultar usuario autenticado |

### Productos y recetas

| Método | Ruta | Función |
| --- | --- | --- |
| `GET` | `/api/products` | Listar productos |
| `GET` | `/api/recipes` | Listar recetas |
| `GET` | `/api/recipes/{id}` | Consultar una receta |

### Listas de la compra

| Método | Ruta | Función |
| --- | --- | --- |
| `GET` | `/api/lists` | Listar las listas del usuario |
| `GET` | `/api/lists/{id}` | Consultar una lista y sus productos |
| `POST` | `/api/lists` | Crear una lista |
| `PUT` | `/api/lists/{id}` | Modificar nombre y fondo |
| `DELETE` | `/api/lists/{id}` | Eliminar una lista y sus productos |
| `PUT` | `/api/lists/{listId}/items/{productId}` | Añadir o actualizar un producto |
| `DELETE` | `/api/lists/{listId}/items/{productId}` | Eliminar un producto de la lista |

### Favoritos

| Método | Ruta | Función |
| --- | --- | --- |
| `GET` | `/api/favorites` | Consultar los IDs de las recetas favoritas |
| `PUT` | `/api/favorites/{recipeId}` | Añadir una receta a favoritos |
| `DELETE` | `/api/favorites/{recipeId}` | Eliminar una receta de favoritos |

Salvo el registro y el inicio de sesión, todas las operaciones requieren un JWT válido.

### Ejemplos de peticiones

Registro (`POST /api/auth/register`):

```json
{
  "username": "usuario_demo",
  "email": "demo@example.com",
  "password": "<contraseña de prueba de al menos 12 caracteres>"
}
```

Sustituir el marcador de contraseña por una contraseña de prueba que cumpla las validaciones (máximo 72 bytes para BCrypt).

Inicio de sesión (`POST /api/auth/login`):

```json
{
  "username": "usuario_demo",
  "password": "<contraseña de la cuenta de prueba>"
}
```

El login devuelve `accessToken`, `tokenType`, `expiresIn` y `user`.

Crear lista (`POST /api/lists`):

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Compra semanal",
  "background": "FONDO1"
}
```

El identificador es un UUID generado por el cliente. El nombre es obligatorio y tiene un máximo de 120 caracteres. Los fondos admitidos son `FONDO1`, `FONDO2`, `FONDO3` y `FONDO4`.

Añadir o actualizar un producto (`PUT /api/lists/{listId}/items/manzana`):

```json
{
  "quantity": 3,
  "checked": false
}
```

La cantidad debe ser un entero mayor o igual que 1. Cada producto solo puede aparecer una vez por lista. El `PUT` establece su cantidad y estado, no incrementa la cantidad existente.

Las respuestas de las listas incluyen `id`, `name`, `background`, `items`, `createdAt` y `updatedAt`. Cada elemento incluye `productId`, `quantity`, `checked`, `position` y `addedAt`. Las fechas se devuelven en UTC.

Añadir una receta a favoritos (`PUT /api/favorites/1`) no requiere cuerpo. La consulta de favoritos devuelve, por ejemplo:

```json
{
  "recipeIds": [1, 3]
}
```

## Seguridad

Las contraseñas se almacenan mediante BCrypt con factor de coste 12, no en texto plano. Los JWT se firman con HS256 y tienen una caducidad configurable (15 minutos en la configuración de ejemplo). Spring Security funciona sin sesiones HTTP de servidor. No se han implementado tokens de renovación.

El propietario de una lista o favorito se obtiene del JWT, no de un identificador de usuario enviado por el cliente. Las consultas y las operaciones sobre listas están limitadas al propietario; una lista ajena devuelve `404`, igual que una inexistente.

Los datos recibidos se validan antes de realizar las operaciones. Según el caso, la API devuelve códigos HTTP como `400` (datos inválidos), `401` (autenticación requerida), `404` (recurso no encontrado) o `409` (conflicto).

Los secretos se proporcionan mediante variables de entorno. Swagger está desactivado por defecto y no conserva la autorización entre recargas. El despliegue Docker validado es local, no un servicio público. Antes de publicar la API sería necesario configurar HTTPS, protección frente a intentos de autenticación abusivos, copias de seguridad y gestión segura de secretos. La conexión JDBC del Compose de desarrollo utiliza una red interna y no tiene TLS habilitado.

## Base de datos

| Tabla | Contenido |
| --- | --- |
| `users` | Usuarios y hashes de contraseñas |
| `products` | Catálogo de productos |
| `recipes` | Catálogo de recetas |
| `recipe_products` | Relación entre recetas y productos |
| `shopping_lists` | Listas y sus propietarios |
| `list_items` | Productos de cada lista, cantidad, estado y orden |
| `user_favorite_recipes` | Recetas favoritas de cada usuario |

### Migraciones Flyway

| Versión | Descripción |
| --- | --- |
| V1 | Inicialización del esquema |
| V2 | Usuarios |
| V3 | Productos |
| V4 | Recetas y relación con productos |
| V5 | Carga del catálogo inicial |
| V6 | Normalización de saltos de línea de las recetas entre Windows y Linux |
| V7 | Listas de la compra |
| V8 | Productos de las listas |
| V9 | Recetas favoritas |

Flyway ejecuta las migraciones pendientes al arrancar. Las migraciones ya aplicadas no deben editarse; cualquier cambio posterior se incorpora mediante una nueva versión.

## Ejecución sin Docker

Como alternativa, se puede ejecutar el backend directamente con JDK 21, MySQL 8 y el Maven Wrapper incluido en el repositorio.

Crear las bases de datos desde una cuenta de administración de MySQL:

```sql
CREATE DATABASE IF NOT EXISTS teammaravilla CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS teammaravilla_test CHARACTER SET utf8mb4;
```

Crear un usuario específico de la aplicación y concederle los permisos necesarios sobre las bases de datos de desarrollo y pruebas. No utilizar `root` para ejecutar la API.

Configurar las variables en PowerShell (en una sesión nueva):

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/teammaravilla'
```

```powershell
$env:DB_USERNAME = 'teammaravilla_app'
```

```powershell
$credential = Get-Credential -UserName $env:DB_USERNAME -Message 'Credenciales de MySQL'
```

```powershell
$env:DB_PASSWORD = $credential.GetNetworkCredential().Password
```

```powershell
$env:JWT_EXPIRATION = 'PT15M'
```

```powershell
$env:JWT_SECRET = Read-Host 'Clave JWT Base64 de 32 bytes'
```

```powershell
$env:API_DOCS_ENABLED = 'true'
```

Utilizar una clave existente del entorno o generar una nueva con el comando indicado en la configuración Docker. Cambiarla invalida los tokens anteriores. Con Docker detenido para evitar ocupar el mismo puerto:

```powershell
.\mvnw.cmd spring-boot:run
```

En Linux o macOS se pueden establecer las mismas variables con `export` y ejecutar `./mvnw spring-boot:run`.

## Pruebas automatizadas

El backend cuenta con **105 pruebas automatizadas**, que cubren registro, autenticación, JWT, persistencia, catálogo, operaciones HTTP de listas y productos, aislamiento entre usuarios, favoritos, integridad relacional y concurrencia.

### Pruebas con Docker

Desde la raíz del repositorio en Windows:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\scripts\Test-Containers.ps1"
```

El script utiliza `compose.test.yaml`, crea un proyecto de Compose con nombre único, genera credenciales aleatorias y ejecuta Maven contra una instancia real de MySQL con un volumen independiente. Al finalizar elimina los contenedores y volúmenes del proyecto temporal, sin utilizar la base de datos de desarrollo.

### Pruebas sin Docker

Con las variables de entorno de la sección anterior configuradas, el servidor local detenido y la base de datos de pruebas preparada:

```powershell
$developmentDbUrl = $env:DB_URL
```

```powershell
try { $env:DB_URL = 'jdbc:mysql://localhost:3306/teammaravilla_test'; .\mvnw.cmd clean test } finally { $env:DB_URL = $developmentDbUrl }
```

No ejecutar las pruebas contra una base de datos con datos de usuarios.

### Resultados de la validación del 6 de diciembre de 2026

Backend de referencia: `7368ea8a82fca54f7c5e8b088f0ab44a09260206`.

Entorno: Windows, Docker 29.10.1, Docker Compose 5.8.1, Java 21.0.13.1 y MySQL 8.4.13 en contenedores Linux.

```text
Tests run: 105, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: 28.783 s
```

| Comprobación | Resultado |
| --- | --- |
| Construcción y arranque de los contenedores | Correcto |
| MySQL en estado healthy | Correcto |
| Migraciones Flyway en una base de datos nueva | 9 de 9 |
| Validación de esquema Hibernate | Correcta |
| Swagger UI | HTTP 200 |
| Pruebas de integración en MySQL dentro de Docker | 105 superadas |
| Conexión y sincronización desde Android | Correcta |
| Recreación de los contenedores | Correcta |
| Persistencia de datos tras recrear los contenedores | Correcta |

La comprobación de persistencia se realizó mediante consultas directas a MySQL después de recrear los contenedores, verificando un usuario, una lista, tres productos asociados a la lista y una receta favorita. También se confirmó la conservación del catálogo inicial y que Flyway reconocía la versión 9 sin volver a aplicar las migraciones.

La versión de Flyway utilizada emite una advertencia indicando que MySQL 8.4 es posterior a las versiones que ha validado oficialmente. No se produjeron errores al migrar, arrancar ni ejecutar las 105 pruebas en el entorno indicado. Esta validación no equivale a certificar la compatibilidad con todas las versiones de MySQL ni a un despliegue de producción.

## Estructura del proyecto

```text
.
├── Dockerfile
├── compose.yaml
├── compose.test.yaml
├── .env.example
├── pom.xml
├── mvnw / mvnw.cmd
├── scripts/
│   └── Test-Containers.ps1
└── src/
    ├── main/
    │   ├── java/com/teammaravilla/api/
    │   │   ├── auth/
    │   │   ├── user/
    │   │   ├── product/
    │   │   ├── recipe/
    │   │   ├── shoppinglist/
    │   │   └── favorite/
    │   └── resources/
    │       ├── application.properties
    │       └── db/migration/
    └── test/
        ├── java/
        └── resources/
```

## Posibles mejoras

- Despliegue público con HTTPS, copias de seguridad y monitorización.
- Limitación de intentos de autenticación y renovación de sesión.
- Resolución de conflictos de sincronización entre varios dispositivos.

---

Proyecto académico del módulo de Proyecto de Desarrollo de Aplicaciones Multiplataforma (DAM), IES de Teis. El nombre comercial de la aplicación es MichiCesta; se mantienen los nombres técnicos originales de los repositorios y paquetes para conservar la continuidad del proyecto.
