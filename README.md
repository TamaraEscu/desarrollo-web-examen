# API REST — Gestión de Coleccionistas de Láminas de Álbumes

Proyecto del **Examen Transversal** de **Desarrollo de Software Web II (`IF205IINF`)** — Instituto Profesional San Sebastián (IPSS), **Grupo 19**.

> **Estado actual:** **Parte A completada** (bases, configuración, modelo JPA completo, repositorios, manejo global de errores, slice vertical completo de `/api/albumes`, pruebas automatizadas y verificación HTTP). La **Parte B** (`/api/albumes/{albumId}/laminas`, carga por lote, faltantes, repetidas, archivos `peticiones.http`/Postman/JSON) está pendiente según la guía de traspaso.

## Stack Tecnológico

- **Java:** 21 LTS (Temurin OpenJDK `21.0.13.1`)
- **Framework:** Spring Boot `4.2.0` (Spring Web MVC, Spring Data JPA, Hibernate ORM `7.4.15.Final`, Jakarta Bean Validation, Jackson 3)
- **Base de datos principal:** MySQL 8+ (`mysql-connector-j`)
- **Base de datos portátil para `dev`/`test`:** H2 `2.5.252` (`MODE=MySQL`)
- **Utilidades:** Lombok (excluido del JAR final)
- **Build:** Maven Wrapper (`.\mvnw.cmd` / `./mvnw`, Maven `3.10.2`)

## Estructura de Paquetes (`cl.ipss.examen`)

```text
src/main/java/cl/ipss/examen/
├── ExamenApplication.java
├── controller/
│   └── AlbumController.java             # Implementado en Parte A (/api/albumes)
├── dto/
│   ├── AlbumRequestDTO.java             # Implementado en Parte A
│   ├── AlbumResponseDTO.java            # Implementado en Parte A
│   └── ErrorResponseDTO.java            # Implementado en Parte A
├── exception/
│   ├── BadRequestException.java         # HTTP 400
│   ├── ConflictoDatosException.java     # HTTP 409
│   ├── GlobalExceptionHandler.java      # @RestControllerAdvice unificado
│   └── RecursoNoEncontradoException.java# HTTP 404
├── model/
│   ├── Album.java                       # Tabla albumes (Parte A)
│   ├── Lamina.java                      # Tabla laminas (Parte A)
│   └── enums/
│       └── TipoLamina.java              # NORMAL, ESPECIAL, BRILLANTE, DORADA, HOLOGRAFICA
├── repository/
│   ├── AlbumRepository.java             # Parte A
│   └── LaminaRepository.java            # Parte A (incluye queries listas para Parte B)
└── service/
    └── AlbumService.java                # Parte A (slice vertical de referencia)

sql/
├── 01_preparar_mysql.sql                # Creacion de BD albumes_db y tablas InnoDB utf8mb4
└── 02_verificar_datos.sql               # Consultas de inspeccion (incluye faltantes/repetidas)
```

## Requisitos y Variables de Entorno

Nunca subas contraseñas reales a Git. `src/main/resources/application.properties` usa variables de entorno con respaldo vacío en la clave:

| Variable | Por defecto | Descripción |
|---|---|---|
| `SERVER_PORT` | `8080` | Puerto HTTP |
| `DB_URL` | `jdbc:mysql://localhost:3306/albumes_db?...` | URL JDBC de MySQL |
| `DB_USERNAME` | `root` | Usuario de MySQL |
| `DB_PASSWORD` | *(vacío)* | Contraseña de MySQL |
| `DB_SSL_MODE` | `PREFERRED` | Modo SSL JDBC |
| `JPA_DDL_AUTO` | `update` | Estrategia DDL Hibernate |
| `SHOW_SQL` | `false` | Mostrar SQL en consola |

También puedes copiar `src/main/resources/application-example.properties` como `application-local.properties` (ignorado por `.gitignore`) y ejecutar con perfil `local`.

## Cómo Levantar y Probar

### 1. Ejecutar pruebas automatizadas (no requiere MySQL)
```powershell
.\mvnw.cmd -B clean test
```
Usa perfil `test` (`src/test/resources/application-test.properties`, H2 en memoria `MODE=MySQL`).

### 2. Empaquetar JAR ejecutable
```powershell
.\mvnw.cmd -B clean package
```

### 3. Ejecutar con MySQL real (perfil por defecto)
1. Ejecuta `sql/01_preparar_mysql.sql` en tu servidor MySQL 8+.
2. Exporta credenciales y levanta:
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="tu_clave_mysql"
.\mvnw.cmd spring-boot:run
```
O usando `application-local.properties`:
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

### 4. Ejecutar sin MySQL local (perfil `dev`, H2 en archivo)
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```
Los datos se persisten en `target/dev-db/albumes_dev` (con `WRITE_DELAY=0` para evitar pérdidas en cierres rápidos; `mvn clean` lo limpia).

## Endpoints Disponibles (Parte A)

| Método | Ruta | Código éxito | Descripción |
|---|---|---|---|
| `GET` | `/api/albumes` | `200 OK` | Lista álbumes ordenados por `id` |
| `GET` | `/api/albumes/{id}` | `200 OK` | Obtiene un álbum por `id` (`404` si no existe, `400` si no es entero) |
| `POST` | `/api/albumes` | `201 Created` | Crea álbum y devuelve `Location` (`400` validación/tipo, `409` nombre duplicado) |
| `PUT` | `/api/albumes/{id}` | `200 OK` | Actualiza álbum (`409` si reduce `totalLaminas` bajo lámina existente) |
| `DELETE` | `/api/albumes/{id}` | `204 No Content` | Elimina álbum y sus láminas hijas en transacción |

## Pendiente para Parte B

- DTOs, `LaminaService` y `LaminaController` bajo `/api/albumes/{albumId}/laminas` (`GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`).
- `POST /api/albumes/{albumId}/laminas/lote` (carga masiva atómica).
- `GET /api/albumes/{albumId}/laminas/faltantes` (láminas con `cantidad = 0` + números ausentes `1..totalLaminas`).
- `GET /api/albumes/{albumId}/laminas/repetidos` (láminas con `cantidad > 1` + conteo `repetidas = cantidad - 1`).
- Carga opcional de foto física (si se decide añadir `multipart/form-data` además de `fotoUrl`).
- `LaminaApiIntegrationTest`, `peticiones.http`, colección Postman y `ejemplos_request_response.json`.
- Verificación final contra MySQL 8+ real (cuando esté disponible).

## Ramas Git

- `main`: commit base `b1ff898` con el esqueleto virgen entregado por el profesor (`Coleccion`/`Videojuego`).
- `feat/parte-a-bases`: implementación completa de la Parte A.
