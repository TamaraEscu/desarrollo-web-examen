# API de álbumes y láminas · Mundial 2026

API REST con Java 21, Spring Boot 4.2.0, Maven Wrapper, Spring MVC, Spring Data JPA y Bean Validation. MySQL 8 es la base principal. H2 permite trabajar localmente sin modificar MySQL.

## Ejecución en VS Code

Abre en VS Code la carpeta que contiene `pom.xml`. En Terminal → Nueva terminal (PowerShell), comprueba `java -version`. Para MySQL, inicia el servicio, abre Workbench y ejecuta [el script de preparación](sql/01_preparar_mysql.sql) con permisos para crear la base y las tablas. El esquema es `albumes_db` en localhost, puerto 3306. Por defecto la aplicación intenta acceder como root sin contraseña.

Cada integrante configura su propio acceso. Spring Boot no hereda las credenciales guardadas en Workbench. Comparte únicamente [la plantilla](src/main/resources/application-example.properties). Ejecuta esto desde la raíz del proyecto para crear una copia privada sin sobrescribir una configuración existente.

```powershell
New-Item -ItemType Directory -Force config | Out-Null
if (-not (Test-Path .\config\application-local.properties)) {
    Copy-Item .\src\main\resources\application-example.properties .\config\application-local.properties
}
```

Edita `config/application-local.properties` con tu cuenta de MySQL y, si corresponde, cambia el host o puerto de la URL. Inicia con el perfil local desde la raíz. Este archivo queda fuera del JAR y Git lo ignora. Excluye config/ y pass-mysql.txt del ZIP manualmente. Nunca pongas credenciales en src/main/resources, en la colección ni en las capturas. Si solo quieres probar la API sin credenciales usa el perfil dev.

```properties
spring.datasource.username=USUARIO_LOCAL
spring.datasource.password=CLAVE_LOCAL
```

### Cuenta local con permisos limitados

En MySQL 8.0.18 o superior, ejecuta primero el script 01 con una cuenta administradora y luego sigue los dos bloques de [03_usuario_local.sql](sql/03_usuario_local.sql) en Workbench. Configura `spring.datasource.username=albumes_app`, la contraseña generada y `spring.jpa.hibernate.ddl-auto=none` en `config/application-local.properties`. Si la clave contiene una barra invertida, escribe dos por cada una para conservarla en el archivo de propiedades. La cuenta puede gestionar álbumes y láminas y consultar e insertar auditorías. Los cambios de estructura se realizan con la cuenta administradora.

### Iniciar la aplicación

Elige un comando según el entorno.

```powershell
# MySQL con valores predeterminados o variables DB_URL, DB_USERNAME, DB_PASSWORD
.\mvnw.cmd spring-boot:run

# MySQL con archivo local
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"

# H2 de desarrollo
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Espera el mensaje Started ExamenApplication. Abre [Swagger UI](http://localhost:8080/swagger-ui/index.html), [OpenAPI](http://localhost:8080/v3/api-docs) o [la lista de álbumes](http://localhost:8080/api/albumes). Si cambias SERVER_PORT, ajusta también baseUrl en Postman. Detén el servidor con Ctrl+C. La base de desarrollo queda en target/dev-db y se elimina con Maven clean.

## Contrato y casos de prueba

[Importar la colección](Examen.postman_collection.json) y seguir [la guía de evidencias](informe/GUIA.md). El [archivo de solicitudes y respuestas](informe/ejemplos_request_response.json) contiene los cuerpos de las 22 pruebas realizadas en H2. Los ID, fechas y nombres de archivo varían por ejecución. Las 16 operaciones combinan método y ruta. Las pruebas 09 y 10 ejercitan un segundo formato y 17 a 20 comprueban errores.

| Nº | Prueba | Método | Ruta | Cuerpo | HTTP |
|---|---|---|---|---|---|
| 01 | Crear álbum | POST | `/api/albumes` | JSON | 201 |
| 02 | Listar álbumes | GET | `/api/albumes` | — | 200 |
| 03 | Buscar álbum | GET | `/api/albumes/{albumId}` | — | 200 |
| 04 | Actualizar álbum | PUT | `/api/albumes/{albumId}` | JSON | 200 |
| 05 | Crear lámina JSON | POST | `/api/albumes/{albumId}/laminas` | JSON | 201 |
| 06 | Buscar lámina | GET | `/api/albumes/{albumId}/laminas/{laminaId}` | — | 200 |
| 07 | Actualizar cantidad JSON | PUT | `/api/albumes/{albumId}/laminas/{laminaId}` | JSON | 200 |
| 08 | Cargar lote | POST | `/api/albumes/{albumId}/laminas/lote` | JSON | 201 |
| 09 | Crear con foto | POST | `/api/albumes/{albumId}/laminas` | multipart | 201 |
| 10 | Actualizar con foto | PUT | `/api/albumes/{albumId}/laminas/{laminaFotoId}` | multipart | 200 |
| 11 | Reemplazar foto | PUT | `/api/albumes/{albumId}/laminas/{laminaFotoId}/foto` | multipart | 200 |
| 12 | Descargar foto | GET | `/api/fotos/{nombreFoto}` | — | 200 |
| 13 | Listar láminas | GET | `/api/albumes/{albumId}/laminas` | — | 200 |
| 14 | Faltantes | GET | `/api/albumes/{albumId}/laminas/faltantes` | — | 200 |
| 15 | Repetidos | GET | `/api/albumes/{albumId}/laminas/repetidos` | — | 200 |
| 16 | Resumen | GET | `/api/albumes/{albumId}/laminas/resumen` | — | 200 |
| 17 | Nombre vacío | POST | `/api/albumes` | JSON | 400 |
| 18 | Número duplicado | POST | `/api/albumes/{albumId}/laminas` | JSON | 409 |
| 19 | Foto inválida | PUT | `/api/albumes/{albumId}/laminas/{laminaFotoId}/foto` | multipart | 400 |
| 20 | Número inexistente de registro | GET | `/api/albumes/{albumId}/laminas/0` | — | 404 |
| 21 | Eliminar lámina | DELETE | `/api/albumes/{albumId}/laminas/{laminaId}` | — | 204 |
| 22 | Eliminar álbum y sus láminas | DELETE | `/api/albumes/{albumId}` | — | 204 |

## Datos y validaciones

- Álbum. Son obligatorios nombre (1 a 100 caracteres), fechaLanzamiento (AAAA-MM-DD, hasta hoy) y totalLaminas (1 a 2000). descripcion admite 255 caracteres, editorial 80 e imagenUrl 500. El nombre es único. El total debe cubrir el número más alto registrado.
- Lámina. Se requieren numero (1 al total del álbum, único por álbum), nombre (hasta 120 caracteres), tipo (NORMAL, ESPECIAL, BRILLANTE, DORADA u HOLOGRAFICA) y cantidad (entero desde cero). fotoUrl es opcional y admite hasta 500 caracteres. Las URL pueden comenzar por http://, https:// o / y deben ir sin espacios.
- Lote. Enviar un objeto con la lista laminas de 1 a 200 elementos. Si un elemento falla, el lote completo se revierte.
- Estado. Cero copias indica FALTANTE, una OBTENIDA y dos o más REPETIDA. Las copias extra equivalen a max(cantidad − 1, 0). Faltantes suma las registradas sin copias y los números ausentes. El avance divide las obtenidas distintas por el total.
- Las respuestas incluyen ID y fechas de creación y actualización. Los errores incluyen timestamp, estado, error, mensaje y, si corresponde, detalles por campo. Los DELETE exitosos devuelven 204 sin cuerpo.

## Fotografías

En Postman selecciona Body → form-data. Para crear o actualizar con foto agrega datos (Text con Content-Type application/json) y foto (File). En el PUT terminado en /foto usa solo foto. Deja que Postman genere el encabezado multipart y su separador. El archivo tiene prioridad sobre una URL externa. El PUT completo reemplaza los datos, incluida la foto. Para conservarla vuelve a enviar su fotoUrl actual. La ruta /api/fotos/ está reservada para archivos gestionados por la API.

Se aceptan JPG, JPEG y PNG de hasta 5 MB. Se comprueban la extensión y la decodificación de la imagen. Un límite de 25 megapíxeles protege la memoria. Los archivos se guardan bajo uploads o FOTOS_DIR, con nombre UUID. El GET devuelve la imagen. Al reemplazarla o borrar el registro se retira el archivo anterior después de confirmar la transacción. Un error de tamaño devuelve 413 y un formato HTTP incorrecto devuelve 415.

## Pruebas y estructura

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

El perfil test utiliza H2 en memoria. Los resultados se generan en target/surefire-reports. En src/main/java/cl/ipss/examen, controller traduce HTTP, dto define entradas y salidas, service aplica reglas y transacciones, repository consulta la base mediante JPA, model define las entidades y exception estandariza errores. AlbumService gestiona el álbum y sus bajas asociadas. LaminaService controla la numeración, el lote y las consultas. FotoService valida y administra los archivos.

## Auditoría de cambios

AuditoriaService registra cada alta, actualización con cambios y baja hecha a través de los servicios de la API. La tabla auditoria almacena el identificador del álbum, la entidad y su ID, fecha, operación y los valores anterior y nuevo como JSON. Las fotos se registran por su ruta. Las altas tienen anterior nulo y las bajas tienen nuevo nulo. El lote genera una fila por lámina y al eliminar el álbum se registran también sus láminas.

La transacción incluye la operación y el historial. Una reversión descarta ambos. El historial permanece tras borrar los registros originales. No se registra el contenido binario, la identidad del usuario ni las consultas de lectura. Los cambios directos por SQL quedan fuera de este mecanismo. Para consultar el historial de un álbum ejecuta [workbench.sql](informe/workbench.sql) con su ID.
