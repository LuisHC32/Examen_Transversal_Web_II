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
- Pruebas: unitarias (Mockito), MVC (MockMvc) e integración con MySQL condicionada por variables de entorno; Postman con la matriz T-01 a T-47 y una captura por caso.
- Código y nombres técnicos en inglés; documentación, Javadoc y mensajes de error de la API en español.

## Decisiones tomadas al implementar

- `AuditRecord.changes` se persiste con `AuditChangesConverter` (Jackson 2) y `columnDefinition = json`. No se usa el mapeo JSON automático de Hibernate, que en esta versión exige Jackson 2 de otra forma y no cubre la lista `field/before/after` con el mismo control.
- Se agregó `spring.jpa.properties.hibernate.jdbc.time_zone=UTC` para que `createdAt` y `updatedAt` se guarden en UTC. No cambia el contrato.
- `HttpStatus.PAYLOAD_TOO_LARGE` está deprecado en Spring Framework 7. El estado HTTP es `413` (`CONTENT_TOO_LARGE`) y el campo `error` sigue diciendo `Payload Too Large`, como fija `ARCHITECTURE.md`.
- La colección Postman ejecuta `T-11` después de `T-12` a `T-29`. El plan lista `T-11` antes, pero borrar el álbum A en ese punto deja sin datos las pruebas de láminas. Los identificadores de la matriz no cambian.
- `T-46` no es una petición HTTP: la cubre `AuditRollbackIntegrationTest`.

## Estado

Etapas 1 a 7 implementadas en código. Etapa 8 parcial (README, Javadoc y colección Postman). Sin capturas ni informe.

`mvnw test` el 2026-12-15: 54 pruebas, 49 pasaron, 5 omitidas. Omitidas por variables de entorno ausentes: `LaminasApplicationTests`, `PersistenceIntegrationTest`, `AuditRollbackIntegrationTest`, `BatchIntegrationTest` y `AuditQueryIntegrationTest`. En esa ejecución no había MySQL en el `PATH` ni `DB_URL` / `DB_USERNAME` / `DB_PASSWORD`, así que no se verificó el arranque ni las tablas.

## Próximo paso

Definir `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`, crear la base `laminas` y comprobar `mvnw spring-boot:run` y `mvnw test` sin omisiones. Después ejecutar `postman/Laminas.postman_collection.json` en orden y guardar las capturas `T-01` a `T-47` en `docs/evidencia/`.

## Dudas abiertas (supuesto por defecto)

- ¿Se necesita una entidad de coleccionista o usuario? Por defecto no.
- ¿Se espera Swagger/OpenAPI? Por defecto no; el README y Postman documentan la API.
- ¿Debe haber un resumen del álbum con porcentaje de avance? Por defecto no.
- ¿Se prefiere H2 para correr las pruebas sin MySQL? Por defecto no; se usan integraciones condicionadas a MySQL local.

## Límites permanentes

No incorporar frontend, Spring Security, MongoDB, microservicios, reportes, notificaciones, colas, intercambio de láminas ni optimizaciones empresariales no exigidas. Aplicar KISS y verificar cada cambio con pruebas o evidencia funcional proporcional al riesgo.
