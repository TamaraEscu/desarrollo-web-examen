# Insumos del examen transversal

El Word es un borrador editable. Completa los datos de portada, agrega las capturas auténticas y verifica la paginación antes de entregar. El encabezado institucional proviene de la primera página de Examen transversal.pdf. El ejemplo del Mundial 2026 representa una colección didáctica de seis espacios.

## Verificación realizada en MySQL

[Resultados de las 22 solicitudes HTTP y comprobación SQL](resultados_mysql.json). En MySQL 8.0.46 se usó el álbum de prueba 1. Tras el borrado quedaron 14 entradas de auditoría y ningún registro de ese caso en albumes o laminas. Las capturas de Postman y Workbench corresponden a una ejecución nueva. Usa el nuevo ID devuelto en 01, aunque sea distinto de 1.

## Preparación

1. Sigue el [README](../README.md) para iniciar MySQL y la aplicación. Si aparece Access denied, confirma la cuenta en Workbench y configura el perfil local. La ejecución con H2 sirve para practicar, pero sus datos no aparecerán en Workbench.
2. Ejecuta `.\mvnw.cmd test` y captura el resumen con BUILD SUCCESS en capturas/Maven.png. En la verificación realizada pasaron 20 pruebas, sin errores ni omisiones.
3. En Postman pulsa Import y elige [la colección](../Examen.postman_collection.json). Comprueba baseUrl, sin barra final. Ejecuta cada solicitud una sola vez en orden con Send. Los scripts guardan albumId, laminaId, laminaFotoId y nombreFoto. Si falla una creación, detente y revisa las variables antes de continuar.
4. En 09, 10 y 11 selecciona un JPG o PNG válido en Body → form-data → foto → Select Files. Puedes usar [el PNG institucional](encabezado-ipss.png) como archivo técnico de prueba. En 09 y 10 conserva datos como Text y activa la columna Content Type para asignarle application/json. En 11 y 19 solo se necesita foto. En 19 selecciona [invalida.txt](fotos/invalida.txt).
5. Guarda cada captura en capturas/01.png hasta capturas/22.png. En Windows usa Win+Mayús+S. Incluye método, URL, cuerpo cuando exista, código y respuesta. Recorta solo la zona relevante y evita datos personales. En 12 muestra Preview, en 21 y 22 el estado 204 con cuerpo vacío.
6. Antes de 21 comprueba los ID y toma las evidencias de Workbench descritas más abajo. El paso 22 elimina el álbum seleccionado y todas sus láminas.

## Matriz de pruebas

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

Compara con [el registro de las 22 solicitudes HTTP](ejemplos_request_response.json), obtenido con el JAR y H2 en memoria. El archivo contiene cuerpos de referencia, no capturas de Postman. En la descarga se indica el tipo de contenido en lugar de guardar los bytes. Cada respuesta 201 trae los datos creados. En los listados MySQL pueden aparecer otros álbumes.

- 01–04. Verifica el mismo ID y el nuevo nombre del álbum.
- 05–08. La lámina 1 pasa de una a tres copias. El lote añade los números 2 y 3.
- 09–12. El número 4 se crea con foto y cambia a HOLOGRAFICA. Verifica que el reemplazo cambie fotoUrl y que se visualice la nueva imagen.
- 13–16. Deben aparecer cuatro registros. El número 2 tiene cero copias. Faltan también los números 5 y 6. El número 1 tiene dos copias extra. El avance es 3/6, equivalente al 50 %.
- 17–20. Comprueba nombre vacío, número duplicado, archivo inválido y recurso inexistente. Los códigos esperados son 400, 409, 400 y 404. Las solicitudes rechazadas deben conservar los datos previos.
- 21–22. Comprueba que se eliminen la primera lámina y luego el álbum con las demás.

## Evidencias de Workbench

Abre [workbench.sql](workbench.sql) en la misma conexión que usa Spring. Sustituye NULL por el ID numérico de 01 y ejecuta el script después de 20. Guarda WB01.png con la conexión, base y álbum, y WB02.png con las cuatro filas, cantidades y rutas. Después de 22 repite el script y guarda WB03.png con ambos conteos en cero. Guarda WB04.png con el resultado de la consulta de auditoría. En una ejecución completa y sin repetir pasos, el historial contiene 14 filas (3 del álbum y 11 de láminas). Verifica los cambios de cantidad y fotoUrl abriendo las celdas anterior y nuevo. Si los ID cambian, usa el de la solicitud 01 de esta ejecución. No muestres contraseñas. Las consultas se limitan al álbum de prueba.

## Informe y entrega

- Portada con logo, asignatura, profesor y estudiantes. Completa grupo y fecha. Índice, introducción, desarrollo, conclusión y bibliografía. Arial 12, interlineado 1,15, texto justificado, páginas numeradas y entre 5 y 10 páginas.
- Usa las hojas de evidencia del Word para insertar recortes legibles por número. Actualiza el índice si cambian las páginas. Conserva los originales en capturas. Si faltan pruebas, identifica las pendientes sin atribuir resultados de H2 a MySQL.
- La rúbrica distribuye 20 puntos en configuración y MySQL, 25 en modelo y CRUD, 25 en funciones especiales, 20 en validación y auditoría y 10 en informe y documentación. AuditoriaService conserva los valores antes y después de cada cambio confirmado mediante la API. Los errores de las pruebas 17 a 20 no generan cambios ni entradas de auditoría.
- Guarda el Word y el ZIP como EXT_GRUPO_APELLIDO_NOMBRE sustituyendo los campos pendientes. Incluye proyecto, informe y evidencias. Excluye config/, pass-mysql.txt, otras credenciales, target, datos privados y configuraciones locales. Comprueba que se incluyan .mvn y los dos scripts mvnw.
