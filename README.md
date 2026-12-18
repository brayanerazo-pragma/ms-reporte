# ms-reporte

El servidor HTTP escucha en `8085` por defecto y se puede cambiar con
`SERVER_PORT`. Este puerto es independiente del puerto de MongoDB.

La HU-008 expone tres operaciones internas de ingesta, sin autenticación: crear un
reporte, registrar una inscripción y eliminar el reporte. MongoDB conserva el
primer reporte por `bootcampId`; una inscripción repetida por `personaId` no
modifica la persona ni el contador. OpenAPI está en `/v3/api-docs` y Swagger UI
en `/swagger-ui.html`.

Los errores HTTP se traducen en `ErrorResponseTranslator` y se escriben como
JSON desde `GlobalErrorWebExceptionHandler`. La respuesta conserva el
identificador de la solicitud si se envía la cabecera `X-Message-Id`.

La entrega asíncrona de las notificaciones, sus tiempos de espera y sus
reintentos pertenecen a `ms-bootcamp` y `ms-persona`.

## HU-009: bootcamps con mayor inscripción

`GET /reportes/bootcamps/mayor-inscripcion` devuelve `200` con una lista de los
bootcamps que comparten el máximo de `cantidadInscritos`, incluso si el máximo
es cero. Incluye los datos del bootcamp, sus capacidades y tecnologías, y el
nombre y correo de cada persona inscrita. El orden entre bootcamps empatados
no forma parte del contrato. La consulta usa únicamente los reportes de MongoDB;
no modifica documentos ni llama a otros microservicios.

Envía una sola cabecera `X-Role: ADMIN`. Si falta o no coincide, se devuelve
`403`. La cabecera no autentica al consumidor. Si no hay reportes, se devuelve
`404` con el formato de error habitual.

## Desarrollo local

Con JDK 17 y Docker, inicia MongoDB con `docker compose up -d mongodb` y la
aplicación con `.\gradlew.bat bootRun`. Usa `MONGODB_URI` si cambias la conexión
local que aparece en `.env.example`.

`.\gradlew.bat test` ejecuta la suite. Para incluir las pruebas HTTP de ingesta
concurrente y de ranking con MongoDB real, define `REPORT_TEST_MONGODB_URI`
apuntando a una instancia de pruebas. La prueba de ingesta usa un `bootcampId`
aleatorio en la base de la URI; la de ranking usa una base aislada con nombre
aleatorio para verificar el caso vacío y elimina solo sus reportes de prueba.
