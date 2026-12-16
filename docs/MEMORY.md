# Memory — Laminas

## Contexto

Laminas es el Proyecto Final de Desarrollo Web II: Sistema de Gestión de Coleccionistas de Láminas. El producto es una API REST Spring Boot + Maven + MySQL para gestionar álbumes y láminas, con listados de faltantes y repetidas, validaciones, auditoría, documentación y pruebas; no incluye frontend ni vistas.

Documentos de referencia:

- [`AGENTS.md`](AGENTS.md): reglas operativas del repositorio.
- [`docs/BRIEF.md`](docs/BRIEF.md): alcance, requisitos y reglas de negocio.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md): arquitectura, modelo, endpoints y decisiones técnicas.
- [`docs/PLAN.md`](docs/PLAN.md): etapas, dependencias, matriz de pruebas y evidencia para el informe.

## Estado inicial registrado

- El proyecto se generó con Spring Initializr (Spring Web, Data JPA, MySQL Driver, Validation y los starters de prueba). Lombok no se incorporó.
- La versión publicada en Maven Central es `4.0.10`. Initializr etiqueta esa misma versión como `4.0.10.RELEASE`, pero ese artefacto no existe: el parent del `pom.xml` es `4.0.10`.
- Java `21.0.12`. Hibernate `7.2.25` y Jackson 2 `2.21.8` para la columna `changes`, porque ese Hibernate mapea JSON con `com.fasterxml.jackson`. La API HTTP sigue usando el Jackson 3 de Spring Boot.
- Nombre del proyecto: Laminas. Base de datos: `laminas`. Paquete raíz: `com.laminas`.

## Decisiones definitivas de la Etapa 0

- Arquitectura monolítica por capas: `Controller`, `Service`, `Repository`, `Entity` y `DTO`.
- MySQL local es la única base de datos del dominio y de la auditoría; la base se llama `laminas`.
- La conexión se declara en `application.properties` y usa `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` desde variables de entorno; cada persona usa sus valores locales.
- No se incluyen credenciales en GitHub y no se usan Docker ni Docker Compose.
- **Excluidos explícitamente:** Spring Security, roles, autenticación, MongoDB, frontend, entidad de coleccionista, Swagger, H2, paginación y resumen de avance del álbum.
- Modelo: `Album` 1—N `Sticker`, único `(albumId, number)`, cantidad por lámina (`quantity`) para un coleccionista implícito; `AuditRecord` sin claves foráneas.
- Contrato: `/api/v1/albums`, `/api/v1/stickers` y `/api/v1/audit-records`; códigos `200/201/204` y errores `400/404/409/413/415/500` con `ErrorResponse` uniforme.
- Faltantes: números 1..`totalStickers` sin lámina o con cantidad 0. Repetidas: cantidad mayor que 1, con `quantity − 1` por lámina.
- Carga por lote: validación por elemento, rechazos con motivo, cantidades que se suman, una sola transacción.
- Auditoría: MySQL, `changes` JSON con `field`, `before` y `after`, desde los services y en la misma transacción; actor por header opcional `X-User` (por defecto `system`); consultable por API.
- Eliminación física; la auditoría permanece. Eliminar un álbum audita un `DELETE` por lámina y uno por el álbum.
- Fotos en disco local (`uploads/`), JPG o PNG, máximo 5 MB, solo el nombre del archivo en la base.
- Pruebas: unitarias (Mockito), MVC (MockMvc) e integración con MySQL condicionada por variables de entorno; Postman con la matriz T-01 a T-53 y una captura por caso. Los nombres de álbum de la colección llevan el sufijo `runId`.
- Código y nombres técnicos en inglés; documentación, Javadoc y mensajes de error de la API en español.

## Decisiones tomadas al implementar

- `AuditRecord.changes` se persiste con `AuditChangesConverter` (Jackson 2) y `columnDefinition = json`. No se usa el mapeo JSON automático de Hibernate, que en esta versión exige Jackson 2 de otra forma y no cubre la lista `field/before/after` con el mismo control.
- Se agregó `spring.jpa.properties.hibernate.jdbc.time_zone=UTC` para que `createdAt` y `updatedAt` se guarden en UTC. No cambia el contrato.
- `HttpStatus.PAYLOAD_TOO_LARGE` está deprecado en Spring Framework 7. El estado HTTP es `413` (`CONTENT_TOO_LARGE`) y el campo `error` sigue diciendo `Payload Too Large`, como fija `ARCHITECTURE.md`.
- La colección Postman ejecuta `T-11` después de `T-12` a `T-29`. El plan lista `T-11` antes, pero borrar el álbum A en ese punto deja sin datos las pruebas de láminas. Los identificadores de la matriz no cambian.
- `T-46` no es una petición HTTP: la cubre `AuditRollbackIntegrationTest`.
- `Album.totalStickers` no supera 10.000 (`@Max` en `AlbumRequest`, RN-003). Por encima de eso, el listado de faltantes reservaría una lista enorme.
- `Sticker.quantity` no supera 999. En el alta y la actualización lo corta `@Max`. En el lote, `StickerBatchItem` declara el mismo `@Max`, pero la lista no se valida en cascada: `StickerCollectionService` suma con `Math.addExact` y, si el total pasaría de 999 o el entero desbordara, rechaza solo ese elemento. `BusinessRuleException` sigue respondiendo 400 si nadie la captura.
- `HttpMessageNotReadableException` ya respondía 400. Se agregaron manejadores para ruta inexistente (404), método no permitido (405) y `Content-Type` no soportado (415). El `Exception` genérico queda para fallos imprevistos.
- La atomicidad del lote se prueba espiando `AuditService`, no `StickerRepository`: el repositorio es una interfaz y `callRealMethod()` no puede ejecutar un método abstracto.
- `mvnw` queda con bit de ejecución en el índice de Git (`100755`).

## Estado histórico de la auditoría anterior

Etapas 1 a 7 estaban implementadas en código. La Etapa 8 tenía README, Javadoc y colección Postman, pero todavía faltaban el informe y las capturas.

`./mvnw test` el 2026-12-15, sin `DB_URL`, `DB_USERNAME` ni `DB_PASSWORD`: BUILD SUCCESS. 60 pruebas, 55 pasaron, 0 fallos, 5 omitidas. Se omitieron `LaminasApplicationTests`, `PersistenceIntegrationTest`, `AuditRollbackIntegrationTest`, `BatchIntegrationTest` y `AuditQueryIntegrationTest`.

La misma orden, con las tres variables apuntando a MySQL local 8.0.46 (base `laminas`): 60 pruebas, 60 pasaron, 0 fallos, 0 omitidas. Los informes de Surefire de esa ejecución quedaron en cero fallos para las diecisiete clases, incluidas las cinco de integración.

La aplicación arrancó con esas variables (Hikari conectado, Tomcat en el puerto 8080). Newman 6.2.3, ejecutado aparte del proyecto porque no estaba en el PATH, corrió `postman/Laminas.postman_collection.json`: 65 solicitudes, 95 aserciones, 0 fallos. `T-28` adjuntó un archivo local de más de 5 MB que no se versiona. En ese corte aún no existían las capturas ni el informe final.

## Estado final

- Etapas 1 a 8 implementadas y cerradas documentalmente.
- Java `21.0.12.1` quedó configurado permanentemente: `JAVA_HOME=D:\Program Files\Java` y `D:\Program Files\Java\bin` como única entrada Java efectiva del PATH.
- La validación final del 2026-12-16 ejecutó `mvnw.cmd clean test` con Java 21 y MySQL 8.4.13, usando la base aislada `laminas_test` y las variables `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`: 60 pruebas, 0 fallos, 0 errores y 0 omitidas.
- Las cinco pruebas de integración (`LaminasApplicationTests`, `PersistenceIntegrationTest`, `AuditRollbackIntegrationTest`, `BatchIntegrationTest` y `AuditQueryIntegrationTest`) se ejecutaron correctamente. `T-46` corresponde a `AuditRollbackIntegrationTest`; no es una petición HTTP.
- La colección Postman pasó con 65 solicitudes, 95 aserciones y 0 fallos. `T-11` se ejecuta después de T-12 a T-29; los sufijos `b` de las capturas son comprobaciones auxiliares y no nuevos IDs de la matriz.
- Las capturas oficiales `T-01` a `T-53` están en `evidencias/`, junto con las capturas auxiliares y las evidencias de arranque, MySQL y pruebas automatizadas.
- El informe académico corregido está en `docs/EVU3_GRUPO17_ESCOBAR_KEVIN_CERDA_KIMBERLY_HERNANDEZ_LUIS.pdf`. La descripción de T-43 y la diferencia entre los puertos 8080 y 8090 quedaron aclaradas allí.
- No se agregó una captura adicional de Spring Initializr; se conserva la evidencia de configuración existente.
- La aplicación usa 8080 por defecto y la captura de arranque usa temporalmente 8090 mediante configuración explícita.

## Cierre documental

La matriz T-01 a T-53, la colección Postman, las capturas de `evidencias/`, el informe corregido y la documentación técnica quedan alineados. No se modificaron el código fuente, el informe académico, las bases `laminas` o `practigest`, ni se realizaron commits o push.

## Dudas abiertas (supuesto por defecto)

- ¿Se necesita una entidad de coleccionista o usuario? Por defecto no.
- ¿Se espera Swagger/OpenAPI? Por defecto no; el README y Postman documentan la API.
- ¿Debe haber un resumen del álbum con porcentaje de avance? Por defecto no.
- ¿Se prefiere H2 para correr las pruebas sin MySQL? Por defecto no; se usan integraciones condicionadas a MySQL local.

## Límites permanentes

No incorporar frontend, Spring Security, MongoDB, microservicios, reportes, notificaciones, colas, intercambio de láminas ni optimizaciones empresariales no exigidas. Aplicar KISS y verificar cada cambio con pruebas o evidencia funcional proporcional al riesgo.
