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

## Desarrollo local

Con JDK 17 y Docker, inicia MongoDB con `docker compose up -d mongodb` y la
aplicación con `.\gradlew.bat bootRun`. Usa `MONGODB_URI` si cambias la conexión
local que aparece en `.env.example`.

`.\gradlew.bat test` ejecuta la suite. Para incluir la prueba HTTP con MongoDB
real y escrituras concurrentes, define `REPORT_TEST_MONGODB_URI` apuntando a una
base desechable de pruebas antes de ejecutar el comando. La prueba usa un
`bootcampId` aleatorio y no borra la base.
