# TeamMaravillaApi

API REST desarrollada con Java 21 y Spring Boot para [TeamMaravillaApp](https://github.com/Cris-2425/TeamMaravillaApp), una aplicación Android de listas de la compra y recetas.

Este backend forma parte de la segunda iteración del proyecto. Se ha desarrollado para sustituir la API anterior por una API propia, con una base de datos relacional, autenticación mediante JWT y acceso a los datos personales de cada usuario.

El núcleo funcional del backend está implementado y probado. La siguiente fase del proyecto es integrar esta API con la aplicación Android, manteniendo Room como fuente local de datos.

## Tecnologías

| Tecnología | Uso |
| --- | --- |
| Java 21 | Lenguaje de programación |
| Spring Boot 3.5.16 | Desarrollo del backend |
| Spring Web | API REST |
| Spring Data JPA y Hibernate | Persistencia de datos |
| JdbcTemplate | Operaciones sobre favoritos |
| MySQL 8 | Base de datos relacional |
| Flyway | Migraciones y control del esquema |
| Spring Security y BCrypt | Autenticación y protección de contraseñas |
| JJWT 0.13.0 | Generación y validación de tokens JWT |
| Jakarta Validation | Validación de peticiones |
| Maven | Dependencias, compilación y ejecución |
| JUnit 5, Spring Boot Test y MockMvc | Pruebas automatizadas |

## Funcionalidades

- Registro de usuarios con validación de datos y comprobación de usuarios y correos duplicados.
- Inicio de sesión mediante JWT y consulta de los datos del usuario autenticado.
- Consulta del catálogo de productos y recetas.
- Creación, consulta, modificación y eliminación de listas de la compra.
- Gestión de los productos de cada lista, su cantidad y su estado de comprado.
- Gestión de recetas favoritas por usuario.
- Aislamiento de los datos personales: cada usuario solo puede acceder a sus propias listas y favoritos.

El catálogo inicial contiene **88 productos, 5 recetas y 18 relaciones entre recetas y productos**, a partir de los datos existentes en la aplicación Android.

## Arquitectura

El código se organiza por funcionalidad. Los controladores reciben las peticiones HTTP, los servicios gestionan la lógica de negocio y los repositorios se encargan del acceso a la base de datos.

```mermaid
flowchart TD
    C[Cliente HTTP / Android] --> S[Spring Security y JWT]
    S --> A[Controladores REST]
    A --> B[Servicios]
    B --> R[Repositorios JPA / JdbcTemplate]
    R --> D[(MySQL)]
    F[Flyway] --> D
```

La integración del cliente Android representada en el diagrama es el objetivo de la siguiente fase; todavía no está completada.

Las entidades de persistencia no se devuelven directamente en las respuestas HTTP. Se utilizan DTOs para separar los datos internos del contrato de la API. Hibernate valida el esquema con `ddl-auto=validate` y se mantiene `open-in-view=false`.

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
| `DELETE` | `/api/lists/{id}` | Eliminar una lista y sus items |
| `PUT` | `/api/lists/{listId}/items/{productId}` | Añadir o actualizar un producto |
| `DELETE` | `/api/lists/{listId}/items/{productId}` | Eliminar un producto de la lista |

### Favoritos

| Método | Ruta | Función |
| --- | --- | --- |
| `GET` | `/api/favorites` | Consultar los IDs de las recetas favoritas |
| `PUT` | `/api/favorites/{recipeId}` | Añadir una receta a favoritos |
| `DELETE` | `/api/favorites/{recipeId}` | Eliminar una receta de favoritos |

Salvo el registro y el inicio de sesión, todos los endpoints requieren un JWT válido en la cabecera `Authorization`:

```http
Authorization: Bearer <accessToken>
```

### Ejemplos de peticiones

Registro (`POST /api/auth/register`):

```json
{
  "username": "usuario_demo",
  "email": "demo@example.com",
  "password": "ContrasenaDemo2026!"
}
```

Inicio de sesión (`POST /api/auth/login`):

```json
{
  "username": "usuario_demo",
  "password": "ContrasenaDemo2026!"
}
```

El login devuelve `accessToken`, `tokenType`, `expiresIn` y `user`. El ejemplo utiliza credenciales ficticias, exclusivamente para pruebas locales.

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

La cantidad debe ser un entero mayor o igual que 1. Cada producto solo puede aparecer una vez por lista. El `PUT` establece su cantidad y estado, en lugar de incrementar la cantidad existente.

Las respuestas de las listas incluyen `id`, `name`, `background`, `items`, `createdAt` y `updatedAt`. Cada item incluye `productId`, `quantity`, `checked`, `position` y `addedAt`. Las fechas se devuelven en UTC.

Añadir una receta a favoritos (`PUT /api/favorites/1`) no requiere cuerpo. La consulta de favoritos devuelve un objeto con los IDs de recetas, por ejemplo:

```json
{
  "recipeIds": [1, 3]
}
```

## Seguridad

Las contraseñas se almacenan mediante hash BCrypt con factor de coste 12. Los JWT se firman con HS256 y su caducidad se configura mediante variables de entorno. La configuración de seguridad es *stateless*, sin sesiones HTTP de servidor.

El propietario de una lista o favorito se obtiene del JWT, no de un identificador de usuario enviado por el cliente. Las consultas y las operaciones sobre listas están limitadas al propietario; una lista ajena devuelve `404`, igual que una inexistente.

Los datos recibidos se validan antes de realizar las operaciones. Según el caso, la API devuelve códigos HTTP como `400` (datos inválidos), `401` (autenticación requerida), `404` (recurso no encontrado) o `409` (conflicto).

No se deben guardar contraseñas, claves JWT ni configuraciones locales con secretos en Git. La comunicación con la API en un despliegue fuera del entorno local debe realizarse mediante HTTPS.

## Base de datos

El esquema se gestiona mediante Flyway. Las tablas principales son:

| Tabla | Contenido |
| --- | --- |
| `users` | Usuarios y hashes de contraseñas |
| `products` | Catálogo de productos |
| `recipes` | Catálogo de recetas |
| `recipe_products` | Relación entre recetas y productos |
| `shopping_lists` | Listas y sus propietarios |
| `list_items` | Productos de cada lista, cantidad, estado y orden |
| `user_favorite_recipes` | Recetas favoritas de cada usuario |

### Migraciones

| Versión | Descripción |
| --- | --- |
| V1 | Inicialización del esquema |
| V2 | Usuarios |
| V3 | Productos |
| V4 | Recetas y relación con productos |
| V5 | Carga del catálogo inicial |
| V6 | Normalización de saltos de línea de las recetas entre Windows y Linux |
| V7 | Listas de la compra |
| V8 | Items de las listas |
| V9 | Recetas favoritas |

Flyway ejecuta las migraciones pendientes al arrancar. Las migraciones ya aplicadas no deben editarse; cualquier cambio posterior se incorpora mediante una nueva versión.

## Puesta en marcha local

### Requisitos

- JDK 21.
- MySQL 8 en ejecución.
- Git y conexión a Internet para descargar las dependencias iniciales.
- Maven Wrapper incluido en el repositorio (`mvnw` y `mvnw.cmd`).

Clonar el repositorio:

```bash
git clone https://github.com/Cris-2425/TeamMaravillaApiSpringBoot.git
cd TeamMaravillaApiSpringBoot
```

Crear las bases de datos de desarrollo y pruebas desde una cuenta de administración de MySQL:

```sql
CREATE DATABASE IF NOT EXISTS teammaravilla CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS teammaravilla_test CHARACTER SET utf8mb4;
```

Utilizar un usuario de MySQL específico para la aplicación, con los permisos necesarios para las migraciones y operaciones sobre ambas bases de datos. No es necesario utilizar `root` para arrancar la API.

### Variables de entorno

| Variable | Descripción |
| --- | --- |
| `DB_URL` | URL JDBC de la base de datos |
| `DB_USERNAME` | Usuario de MySQL |
| `DB_PASSWORD` | Contraseña de MySQL |
| `JWT_SECRET` | Clave de 32 bytes aleatorios codificada en Base64 |
| `JWT_EXPIRATION` | Duración del token en formato ISO-8601, por ejemplo `PT15M` |

Ejemplo de configuración en PowerShell (Windows):

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/teammaravilla'
$env:DB_USERNAME = 'teammaravilla_app'
$credential = Get-Credential -UserName $env:DB_USERNAME -Message 'Credenciales de MySQL'
$env:DB_PASSWORD = $credential.GetNetworkCredential().Password
$env:JWT_EXPIRATION = 'PT15M'

# Generar una clave nueva para un entorno local que todavía no tenga una.
if (-not $env:JWT_SECRET) {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
}

.\mvnw.cmd spring-boot:run
```

El usuario indicado debe existir en MySQL. Si ya se dispone de una clave JWT para el entorno, debe cargarse antes de ejecutar el ejemplo. Cambiarla invalida los tokens emitidos con la anterior. Las variables establecidas de esta manera solo se mantienen en la sesión actual de PowerShell.

En Linux o macOS se pueden configurar las mismas variables con `export` y arrancar mediante `./mvnw spring-boot:run`.

La API estará disponible en `http://localhost:8080` con la configuración por defecto.

## Pruebas

En el estado actual se han superado **97 pruebas automatizadas contra MySQL real**, sin fallos ni errores, en el entorno de desarrollo Windows.

Las pruebas cubren registro, autenticación, validación de JWT, persistencia, catálogo, operaciones HTTP de listas e items, aislamiento entre usuarios, favoritos, integridad relacional y concurrencia.

Para ejecutarlas, utilizar la base de datos de pruebas, nunca la de desarrollo. Con las variables anteriores cargadas y el servidor de desarrollo detenido:

```powershell
$developmentDbUrl = $env:DB_URL
try {
    $env:DB_URL = 'jdbc:mysql://localhost:3306/teammaravilla_test'
    .\mvnw.cmd clean test
} finally {
    $env:DB_URL = $developmentDbUrl
}
```

Resultado obtenido en la última validación:

```text
Tests run: 97, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## Estructura del proyecto

```text
src/
├── main/
│   ├── java/com/teammaravilla/api/
│   │   ├── auth/          # Registro, login, JWT y seguridad
│   │   ├── user/          # Usuarios
│   │   ├── product/       # Productos
│   │   ├── recipe/        # Recetas
│   │   ├── shoppinglist/  # Listas e items
│   │   └── favorite/      # Favoritos
│   └── resources/
│       ├── application.properties
│       └── db/migration/  # Migraciones Flyway V1–V9
└── test/
    ├── java/             # Pruebas automatizadas
    └── resources/        # Datos de referencia para pruebas
```

## Integración con Android

El cliente móvil se desarrolla en un repositorio separado: [TeamMaravillaApp](https://github.com/Cris-2425/TeamMaravillaApp).

La API permite que el cliente genere los UUID de las listas y realice operaciones sobre recursos individuales. Estas decisiones facilitan la futura integración con Room y el trabajo sin conexión. Las fechas y las operaciones idempotentes de items y favoritos ayudan a la sincronización, pero no constituyen por sí solas un sistema de resolución de conflictos.

La sustitución de la API anterior en Android, la sincronización offline-first y la configuración de Docker y OpenAPI/Swagger quedan para las siguientes etapas. No forman parte de la versión actual del backend.

---

Proyecto académico del módulo de Proyecto de Desarrollo de Aplicaciones Multiplataforma (DAM), IES de Teis.
