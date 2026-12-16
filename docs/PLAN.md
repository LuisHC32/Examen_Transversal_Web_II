# PLAN — Laminas

## 1. Propósito y punto de partida

Este plan organiza la implementación incremental de Laminas. El detalle de requisitos y la arquitectura se mantienen en [`BRIEF.md`](BRIEF.md) y [`ARCHITECTURE.md`](ARCHITECTURE.md); este documento solo define orden, dependencias, verificaciones, evidencia para el informe y criterios de avance.

- Punto de partida histórico: **no existía código**; solo estaba redactada la documentación base (`docs/`).
- Estado final: etapas 1 a 8 implementadas y verificadas.
- Spring Boot `4.0.10`, Java `21` y Maven.
- MySQL local, sin Docker ni Docker Compose.
- Sin Spring Security ni MongoDB: el enunciado no los pide.
- La meta es el nivel Sobresaliente en todos los indicadores de la rúbrica (100 puntos).

### Estado real

El código de las etapas 1 a 8 está en el repositorio, con el tope de 10.000 láminas por álbum (RN-003), el tope de 999 copias (RN-006 y RN-012) y los códigos 404, 405 y 415 de cliente. La validación final del 2026-12-16 ejecutó `mvnw.cmd clean test` con Java 21 y MySQL local: 60 pruebas, 0 fallos, 0 errores y 0 omitidas, incluidas `LaminasApplicationTests`, `PersistenceIntegrationTest`, `AuditRollbackIntegrationTest`, `BatchIntegrationTest` y `AuditQueryIntegrationTest`. Se usó la base aislada `laminas_test` mediante `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`; no se modificaron `laminas` ni `practigest`. La colección Postman ejecutó 65 solicitudes y 95 aserciones, sin fallos. Las capturas oficiales están en `evidencias/` y el informe académico corregido en `docs/EVU3_GRUPO17_ESCOBAR_KEVIN_CERDA_KIMBERLY_HERNANDEZ_LUIS.pdf`. La Etapa 8 queda cerrada.

## 2. Reglas de ejecución del plan

- Avanzar una etapa solo cuando su checklist y sus verificaciones estén completos.
- Mantener cambios pequeños y compilables; probar cada capa antes de apoyar otra sobre ella.
- No crear funcionalidades fuera de `BRIEF.md`.
- MySQL es la fuente única de datos y de auditoría.
- Cada escritura se implementa **junto con** su auditoría y sus validaciones; no se deja la auditoría para el final.
- Cada etapa termina con evidencia: prueba automatizada, ejecución de la aplicación, consulta SQL o escenario de Postman, con captura cuando corresponda al informe.
- Guardar las capturas en `evidencias/` con el identificador de la matriz (por ejemplo `T-01.png`).
- No versionar credenciales ni la carpeta `uploads/`.

## 3. Dependencias entre etapas

```mermaid
flowchart LR
    E0[0. Decisiones y contrato] --> E1[1. Proyecto y conexión MySQL]
    E1 --> E2[2. Modelo y persistencia]
    E2 --> E3[3. Núcleo: errores y auditoría]
    E3 --> E4[4. API de álbumes]
    E4 --> E5[5. API de láminas y fotos]
    E5 --> E6[6. Lote, faltantes y repetidas]
    E4 --> E7[7. Pruebas y Postman]
    E5 --> E7
    E6 --> E7
    E7 --> E8[8. Documentación, informe y cierre]
```

Todas las decisiones que afectan datos o contrato están cerradas en la Etapa 0.

## 4. Etapa 0 — Decisiones cerradas

**Objetivo:** eliminar ambigüedades antes de crear el proyecto.

### Decisiones definitivas

- [x] Alcance: álbum y lámina; sin seguridad, sin MongoDB, sin frontend y sin entidad de coleccionista.
- [x] Contrato `/api/v1` con `albums`, `stickers` y `audit-records`, DTOs, códigos HTTP y errores uniformes.
- [x] Modelo `Album` 1—N `Sticker` con único `(albumId, number)` y `AuditRecord` sin claves foráneas.
- [x] Definición de faltantes (RN-013) y repetidas (RN-014).
- [x] Carga por lote parcial por elemento y transaccional.
- [x] Auditoría en MySQL con `changes` JSON, desde los services, misma transacción, actor por `X-User`, consultable por API.
- [x] Eliminación física con auditoría conservada.
- [x] Fotos en disco local (JPG/PNG, máx. 5 MB).
- [x] MySQL local, base `laminas`, variables `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`; sin Docker.
- [x] Matriz de pruebas definida en la sección 11.

### Verificación y aceptación

- Las decisiones están registradas en `BRIEF.md`, `ARCHITECTURE.md` y este plan.
- No hay contradicción entre endpoints, entidades, auditoría y pruebas.
- No se introduce una funcionalidad por interpretar de forma expansiva la rúbrica.
- Las dudas del `BRIEF.md` sección 12 quedan con su supuesto por defecto y no bloquean.

**Dependencias:** ninguna. **Salida:** contrato listo para implementación. **Estado:** completada.

## 5. Etapa 1 — Proyecto Maven y conexión a MySQL (IL1, 20 pts)

**Objetivo:** dejar una aplicación ejecutable, con dependencias correctas y conexión a MySQL sin errores, sin lógica de negocio todavía.

### Tareas

- [x] Generar el proyecto con Spring Initializr: Maven, Java 21, Spring Boot `4.0.10` (o la `4.0.x` estable más reciente), grupo `com.laminas`, artefacto `laminas`, empaquetado jar.
- [x] Seleccionar solo estas dependencias: Spring Web, Spring Data JPA, MySQL Driver, Validation y Lombok (opcional).
- [x] Revisar el `pom.xml` generado: parent, versión de Java, dependencias y plugins; eliminar cualquier dependencia que no se use.
- [x] Crear o disponer de la base de ejecución mediante `createDatabaseIfNotExist=true`; la validación final usa la base aislada `laminas_test`.
- [x] Configurar `application.properties` como en `ARCHITECTURE.md` sección 7, con credenciales solo por variables de entorno.
- [x] Agregar a `.gitignore`: `uploads/`, archivos de entorno locales y salidas de IDE.
- [x] Crear `README.md` inicial con requisitos, creación de la base, variables de entorno y comando de arranque.
- [x] Registrar en `MEMORY.md` la versión real de Spring Boot generada.

### Verificación y aceptación

- [x] `mvnw.cmd clean test` pasa con la prueba de contexto y las integraciones incluidas.
- [x] La aplicación inicia con las variables definidas: Hikari conectado, MySQL detectado y Tomcat iniciado.
- [x] Las credenciales no aparecen en código, commits ni logs.
- [x] El `pom.xml` contiene `spring-boot-starter-data-jpa` y `mysql-connector-j`.

### Evidencia para la rúbrica

- Captura del `pom.xml` (dependencias) y de `application.properties`.
- Captura del log de arranque con la conexión Hikari/MySQL.
- Se conserva la evidencia de configuración existente; no se incorpora una captura adicional de Spring Initializr.

**Dependencias:** Etapa 0. **Salida:** aplicación base conectada a MySQL.

## 6. Etapa 2 — Modelo JPA y repositorios (IL3 e IL4)

**Objetivo:** implementar el modelo persistente y sus relaciones antes de exponer HTTP.

### Tareas

- [x] Crear las entidades `Album`, `Sticker` y `AuditRecord` según `ARCHITECTURE.md` sección 6, con los enums `AlbumStickerType` (`NORMAL`, `SHINY`, `SPECIAL`, `MIXED`), `StickerType` (`NORMAL`, `SHINY`, `SPECIAL`) y `AuditAction`.
- [x] Definir claves, nulabilidad, longitudes, `@Column(unique)` de `name` y `@UniqueConstraint` de `(album_id, number)`.
- [x] Relación `Album` 1—N `Sticker` con `cascade` y `orphanRemoval`, cargas `LAZY` y relación bidireccional coherente.
- [x] Mapear `AuditRecord.changes` a la columna `JSON` de MySQL.
- [x] Activar auditoría de Spring Data JPA para `createdAt` y `updatedAt` (`JpaAuditingConfig`).
- [x] Crear `AlbumRepository`, `StickerRepository` y `AuditRecordRepository` solo con las consultas de `ARCHITECTURE.md` sección 7.

### Verificación y aceptación

- [x] El contexto JPA inicia sin errores de mapeo y crea las tablas requeridas en MySQL.
- [x] Se guarda y recupera un álbum con láminas.
- [x] La restricción única `(album_id, number)` y la FK a `album` se verifican con una prueba de integración (`DataIntegrityViolationException`).
- [x] Eliminar un álbum elimina sus láminas.
- [x] No existen repositorios sin uso previsto.

### Evidencia para la rúbrica

- Diagrama ER (de `ARCHITECTURE.md`) y captura de las tablas y claves en MySQL (DBeaver o consola).
- Captura de la prueba de integración de persistencia.

**Dependencias:** Etapa 1. **Salida:** persistencia relacional funcional.

## 7. Etapa 3 — Núcleo transversal: errores y auditoría (IL2)

**Objetivo:** tener listos el manejo de errores y la auditoría antes de implementar los casos de uso, para que cada operación los use desde el inicio.

### Tareas

- [x] Crear `ErrorResponse`, las excepciones `NotFoundException`, `ConflictException` y `BusinessRuleException` y `ApiExceptionHandler` con los códigos de `ARCHITECTURE.md` sección 8.
- [x] Crear `AuditService` con `record(action, entityName, entityId, actor, changes)` y utilidades para construir los cambios `field/before/after` de `CREATE`, `UPDATE` y `DELETE`.
- [x] Resolver el actor desde el header `X-User` (recorte a 100 caracteres, valor por defecto `system`) y pasarlo a los services como parámetro.
- [x] Registrar con SLF4J cada operación auditada.
- [x] Crear `AuditRecordController` y el servicio de consulta con filtros por `entityName`, `entityId`, `action`, `from` y `to` (`Specification`), con respuesta `AuditRecordResponse`.

### Verificación y aceptación

- [x] Pruebas unitarias de `AuditService`: `CREATE` con `before` nulo, `UPDATE` solo con campos modificados, sin registro si no hay cambios, `DELETE` con `after` nulo.
- [x] Pruebas MVC del manejador de errores: formato uniforme, `400`, `404`, `409`, `413`, `415` y `500` sin detalles internos.
- [x] Prueba de integración del filtro de auditoría contra MySQL.
- [x] Un filtro inválido (`action` desconocida o `from` posterior a `to`) responde `400`.

### Evidencia para la rúbrica

- Capturas `T-43`, `T-43b`, `T-45` y `T-47` en `evidencias/`.
- Captura de una fila de `audit_records` con el JSON de `changes`.

**Dependencias:** Etapa 2. **Salida:** infraestructura de errores y auditoría reutilizable.

## 8. Etapa 4 — API de álbumes (IL3, 25 pts)

**Objetivo:** exponer el CRUD completo de álbumes con validaciones y auditoría.

### Tareas

- [x] Crear `AlbumRequest` y `AlbumResponse` con las validaciones de `ARCHITECTURE.md` sección 8.5.
- [x] Implementar `AlbumService` con `create`, `findAll`, `findById`, `update` y `delete`.
- [x] Reglas: nombre único sin distinguir mayúsculas (RN-001), no reducir `totalStickers` bajo el mayor número (RN-008) y no cambiar a un tipo incompatible (RN-009).
- [x] `delete` elimina láminas en cascada, borra sus fotos y audita un `DELETE` por lámina y uno por el álbum.
- [x] `@Transactional` en escrituras y `readOnly` en consultas; auditoría en cada escritura.
- [x] Implementar `AlbumController` con los cinco endpoints de `ARCHITECTURE.md` sección 8.1; el controller solo usa el service.

### Verificación y aceptación

- [x] Pruebas unitarias de `AlbumService` para cada regla y para la auditoría generada.
- [x] Pruebas MVC de `AlbumController` para `201`, `200`, `204`, `400`, `404` y `409`.
- [x] Escenarios Postman T-01 a T-11 con las capturas correspondientes.
- [x] Verificar en MySQL las filas de `albums` y `audit_records` tras crear, modificar y eliminar.

### Evidencia para la rúbrica

- Capturas T-01 a T-11, T-38 (auditoría de creación), T-39 (auditoría de actualización) y T-40 (auditoría de eliminación en cascada).

**Dependencias:** Etapa 3. **Salida:** CRUD de álbumes completo y auditado.

## 9. Etapa 5 — API de láminas y fotos (IL3)

**Objetivo:** exponer el CRUD de láminas y la carga opcional de una foto.

### Tareas

- [x] Crear `StickerRequest` y `StickerResponse` (con `hasPhoto` y `photoUrl`).
- [x] Implementar `StickerService` con `create`, `findByAlbum`, `findById`, `update` y `delete`.
- [x] Reglas: álbum existente, número en rango (RN-004), número único por álbum (RN-005), cantidad no negativa (RN-006) y tipo coherente (RN-007).
- [x] Implementar `FileStorageService` (guardar, leer y borrar) con validación de extensión, tipo, firma binaria y tamaño, y nombre generado `sticker-{id}-{uuid}.{ext}`.
- [x] Implementar `StickerService.uploadPhoto` y `getPhoto` con auditoría `UPDATE` de `photoFileName` y borrado de la foto anterior solo después de confirmar la transacción.
- [x] Implementar `StickerController` con los siete endpoints de `ARCHITECTURE.md` sección 8.2.
- [x] Configurar el límite multipart de 5 MB y el `413` correspondiente.

### Verificación y aceptación

- [x] Pruebas unitarias de `StickerService` y `FileStorageService` (extensión inválida, firma inválida, tamaño, reemplazo y borrado).
- [x] Pruebas MVC de `StickerController` con `MockMultipartFile`.
- [x] Escenarios Postman T-12 a T-29 con capturas.
- [x] La carpeta `uploads/` se verifica durante la carga y eliminación de fotos; no se versiona.

### Evidencia para la rúbrica

- Capturas T-12 a T-29 y captura de la carpeta `uploads/`.

**Dependencias:** Etapa 4. **Salida:** CRUD de láminas y fotos auditados.

## 10. Etapa 6 — Carga por lote, faltantes y repetidas (IL4, 25 pts)

**Objetivo:** implementar las funcionalidades especiales con la lógica de negocio en el service y el acceso a datos en los repositorios.

### Tareas

- [x] Crear `StickerBatchRequest`, `StickerBatchItem`, `BatchResultResponse`, `MissingStickersResponse` y `DuplicateStickersResponse`.
- [x] Implementar `StickerCollectionService.addBatch` según `ARCHITECTURE.md` sección 9: validación por elemento, suma de cantidades, creación con valores por defecto, rechazos con motivo, una transacción y un `AuditRecord` por lámina afectada.
- [x] Implementar `missing` (RN-013) y `duplicates` (RN-014) en el service, con consultas de repositorio mínimas.
- [x] Implementar `StickerCollectionController` con los tres endpoints de `ARCHITECTURE.md` sección 8.3.
- [x] Verificar que el controller no contiene lógica de cálculo.

### Verificación y aceptación

- [x] Pruebas unitarias con datos conocidos: lote con números repetidos, rechazos (fuera de rango, cantidad inválida, tipo incoherente), lote totalmente inválido, álbum sin láminas, lámina con cantidad 0 como faltante y cálculo `quantity − 1`.
- [x] Prueba de integración: un fallo a mitad del lote no deja cambios parciales.
- [x] Escenarios Postman T-30 a T-37 con capturas y auditoría T-41.

### Evidencia para la rúbrica

- Capturas T-30 a T-37 y T-41; fragmentos de código de service y repository que muestran la separación.

**Dependencias:** Etapa 5. **Salida:** funcionalidades especiales completas.

## 11. Etapa 7 — Pruebas automatizadas y Postman

**Objetivo:** convertir cada requisito en evidencia reproducible, con una captura por prueba.

### Pruebas automatizadas mínimas

- [x] Contexto de Spring Boot.
- [x] Unitarias (JUnit 5 + Mockito): `AlbumServiceTest`, `StickerServiceTest`, `StickerCollectionServiceTest`, `AuditServiceTest`, `FileStorageServiceTest`.
- [x] MVC (MockMvc): `AlbumControllerTest`, `StickerControllerTest`, `StickerCollectionControllerTest`, `AuditRecordControllerTest`, `ApiExceptionHandlerTest`.
- [x] Integración contra MySQL local, condicionadas con `@EnabledIfEnvironmentVariable` a `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`: `PersistenceIntegrationTest` (claves y cascada), `AuditRollbackIntegrationTest` (T-46), `BatchIntegrationTest` (atomicidad) y `AuditQueryIntegrationTest`.
- [x] Las pruebas de integración usan nombres únicos y limpian los datos que crean.

### Matriz de pruebas Postman

Orden de ejecución de la colección `postman/Laminas.postman_collection.json`, con variables `baseUrl`, `albumId`, `stickerId`, `albumBId`, `albumCId` y `runId` guardadas por scripts. **Datos:** Álbum A «CRUD» (tipo `MIXED`, 20 láminas) para T-01 a T-29; Álbum B «Colección» (tipo `MIXED`, 20 láminas) para T-30 a T-36; Álbum C «Vacío» (tipo `MIXED`, 20 láminas posibles y ninguna registrada) para T-35 y T-37. Cada nombre de álbum lleva el sufijo `runId` para poder repetir la colección sobre una base con datos. Cada solicitud incluye aserciones `pm.test` de código y campos críticos.

#### Álbumes

| ID | Caso | Request | Esperado | Req. |
|---|---|---|---|---|
| T-01 | Crear álbum válido | `POST /albums` | `201` con `id` y fechas | RF-001 |
| T-02 | Crear con datos inválidos (nombre vacío, total 0) | `POST /albums` | `400` con `details` | RF-001, RF-013 |
| T-03 | Crear con fecha de lanzamiento futura | `POST /albums` | `400` | RF-013 |
| T-04 | Crear con nombre duplicado | `POST /albums` | `409` | RF-001 |
| T-05 | Listar álbumes | `GET /albums` | `200` con lista | RF-002 |
| T-06 | Consultar álbum existente | `GET /albums/{id}` | `200` | RF-002 |
| T-07 | Consultar álbum inexistente | `GET /albums/999999` | `404` | RF-002 |
| T-08 | Actualizar álbum | `PUT /albums/{id}` | `200` con valores nuevos | RF-003 |
| T-09 | Reducir `totalStickers` bajo el mayor número registrado | `PUT /albums/{id}` | `409` | RF-003 |
| T-10 | Cambiar el tipo a uno incompatible con sus láminas | `PUT /albums/{id}` | `409` | RF-003 |
| T-11 | Eliminar álbum con láminas y verificar | `DELETE /albums/{id}`, luego `GET` | `204` y luego `404`; láminas eliminadas | RF-004 |

#### Láminas y fotos

| ID | Caso | Request | Esperado | Req. |
|---|---|---|---|---|
| T-12 | Crear lámina válida | `POST /albums/{albumId}/stickers` | `201` con `quantity` | RF-005 |
| T-13 | Número fuera del rango del álbum | `POST /albums/{albumId}/stickers` | `400` | RF-005 |
| T-14 | Número duplicado en el álbum | `POST /albums/{albumId}/stickers` | `409` | RF-005 |
| T-15 | Cantidad negativa | `POST /albums/{albumId}/stickers` | `400` | RF-005, RF-013 |
| T-16 | Tipo de lámina incoherente con el álbum (álbum no `MIXED`) | `POST /albums/{albumId}/stickers` | `400` | RF-005 |
| T-17 | Álbum inexistente | `POST /albums/999999/stickers` | `404` | RF-005 |
| T-18 | Listar láminas de un álbum | `GET /albums/{albumId}/stickers` | `200` ordenada por `number` | RF-006 |
| T-19 | Consultar lámina existente | `GET /stickers/{id}` | `200` | RF-006 |
| T-20 | Consultar lámina inexistente | `GET /stickers/999999` | `404` | RF-006 |
| T-21 | Actualizar lámina | `PUT /stickers/{id}` | `200` con valores nuevos | RF-007 |
| T-22 | Actualizar con número ya usado en el álbum | `PUT /stickers/{id}` | `409` | RF-007 |
| T-23 | Eliminar lámina y verificar | `DELETE /stickers/{id}`, luego `GET` | `204` y luego `404` | RF-008 |
| T-24 | Subir foto PNG o JPG válida | `POST /stickers/{id}/photo` | `200` con `hasPhoto=true` | RF-009 |
| T-25 | Descargar la foto | `GET /stickers/{id}/photo` | `200` con `Content-Type` de imagen | RF-009 |
| T-26 | Descargar foto de lámina sin foto | `GET /stickers/{id}/photo` | `404` | RF-009 |
| T-27 | Subir un archivo que no es JPG/PNG | `POST /stickers/{id}/photo` | `415` | RF-009 |
| T-28 | Subir una imagen de más de 5 MB | `POST /stickers/{id}/photo` | `413` | RF-009 |
| T-29 | Subir sin la parte `file` | `POST /stickers/{id}/photo` | `400` | RF-009 |

#### Funcionalidades especiales

| ID | Caso | Request | Esperado | Req. |
|---|---|---|---|---|
| T-30 | Lote inicial en el álbum B: números 1, 2, 2, 3, 3, 3, 4, 5, 5 | `POST /albums/{albumB}/stickers/batch` | `200`: `created=5`, `updated=0`, `rejected=0`; cantidades 1:1, 2:2, 3:3, 4:1, 5:2 | RF-010 |
| T-31 | Segundo lote con rechazos: números 3, 6, 25, 0 | `POST /albums/{albumB}/stickers/batch` | `200`: `created=1` (6), `updated=1` (3 pasa a 4), `rejected=2` con motivo | RF-010 |
| T-32 | Lote vacío | `POST /albums/{albumB}/stickers/batch` | `400` | RF-010 |
| T-33 | Lote en álbum inexistente | `POST /albums/999999/stickers/batch` | `404` | RF-010 |
| T-34 | Faltantes del álbum B (tras T-31) | `GET /albums/{albumB}/stickers/missing` | `200`: `missingCount=14` (números 7 a 20) | RF-011 |
| T-35 | Faltantes de álbum inexistente y de álbum vacío | `GET /albums/999999/stickers/missing` y álbum C | `404`; álbum C `200` con los 20 números faltantes | RF-011 |
| T-36 | Repetidas del álbum B (tras T-31) | `GET /albums/{albumB}/stickers/duplicates` | `200`: `duplicateTypes=3`, `totalDuplicates=5` (2→1, 3→3, 5→1) | RF-012 |
| T-37 | Repetidas de álbum sin láminas | `GET /albums/{albumC}/stickers/duplicates` | `200` con `duplicates=[]` y `totalDuplicates=0` | RF-012 |

#### Auditoría y transversales

| ID | Caso | Request | Esperado | Req. |
|---|---|---|---|---|
| T-38 | Auditoría de creación | `GET /audit-records?entityName=Album&entityId={id}&action=CREATE` | `200`: `before` nulo en cada cambio, con el actor | RF-014, RF-015 |
| T-39 | Auditoría de actualización | `GET /audit-records?entityName=Sticker&entityId={id}&action=UPDATE` | `200`: solo campos modificados con `before` y `after` | RF-014 |
| T-40 | Auditoría de eliminación en cascada | `GET /audit-records?action=DELETE` tras T-11 | `200`: `DELETE` del álbum y de cada lámina con `after` nulo | RF-014 |
| T-41 | Auditoría del lote | `GET /audit-records?entityName=Sticker` tras T-30 y T-31 | `200`: un registro por lámina afectada; lámina 3 con `UPDATE quantity 3→4` | RF-014 |
| T-42 | Filtros combinados y rango de fechas | `GET /audit-records?from=...&to=...` | `200` solo con registros del rango | RF-015 |
| T-43 | Acción de auditoría inválida | `GET /audit-records?action=XYZ` | `400` | RF-015 |
| T-44 | Actor por header | cualquier escritura con `X-User: luis` y otra sin header | auditoría con `actor=luis` y `actor=system` | RF-014 |
| T-45 | JSON mal formado y enum inválido | `POST /albums` con cuerpo roto o `stickerType` desconocido | `400` | RF-013 |
| T-46 | Rollback si falla la auditoría | prueba de integración automatizada | la operación principal no queda persistida | RF-014 |
| T-47 | Formato de error uniforme | revisar los errores de T-02, T-07, T-04, T-28 y T-27 | todos con `timestamp`, `status`, `error`, `message` y `path` | RNF-007 |

#### Límites y códigos de cliente

| ID | Caso | Request | Esperado | Req. |
|---|---|---|---|---|
| T-48 | Total de láminas por encima de 10.000 | `POST /albums` con `totalStickers` 10001 | `400` y el detalle menciona el tope | RF-013 |
| T-49 | Cantidad por encima de 999 | `POST /albums/{id}/stickers` con `quantity` 1000 | `400` y el detalle menciona el tope | RF-013 |
| T-50 | Lote cuya suma supera 999 | `POST /albums/{id}/stickers/batch` con 600, 500 sobre el mismo número y un ítem válido | `200`: se crean las válidas y el ítem que se pasa queda en `rejections` con motivo | RF-010, RF-013 |
| T-51 | Ruta inexistente | `GET /ruta-inexistente` | `404` con `ErrorResponse` | RNF-007 |
| T-52 | Método no permitido | `PATCH /albums` | `405` con `ErrorResponse` | RNF-007 |
| T-53 | Content-Type no soportado | `POST /albums` con `text/plain` | `415` con `ErrorResponse` | RNF-007 |
Las capturas auxiliares con sufijo `b` (`T-11b`, `T-23b`, `T-35b`, `T-40b`, `T-43b`, `T-44b` y `T-45b`) complementan la fila principal correspondiente; no agregan identificadores a la matriz T-01 a T-53. `T-46` es una prueba de integración automatizada (`AuditRollbackIntegrationTest`), no una petición HTTP de la colección.


### Criterio de aceptación

Todos los requisitos de la matriz de trazabilidad de `ARCHITECTURE.md` sección 15 tienen una prueba automatizada o un escenario Postman con captura. Un fallo bloquea la etapa de cierre hasta ser corregido o registrado como decisión explícita.

**Dependencias:** Etapas 4, 5 y 6. **Salida:** evidencia reproducible de cumplimiento.

## 12. Etapa 8 — Documentación, informe y cierre

**Objetivo:** dejar el proyecto evaluable, documentado y coherente con los documentos rectores (indicador de informe y documentación, 10 pts).

### Tareas

- [x] Completar `README.md`: requisitos, creación de la base, variables de entorno, ejecución, pruebas y la **documentación de la API**: por cada método, ruta, parámetros, request de ejemplo, response de ejemplo, códigos y errores (RF-016).
- [x] Agregar Javadoc a todas las clases públicas de `controller` y `service` y comentarios solo en la lógica no obvia (lote, faltantes, repetidas, auditoría).
- [x] Exportar la colección Postman con las variables y aserciones, sin credenciales.
- [x] Ejecutar la colección completa en orden y capturar cada solicitud de la matriz.
- [x] Ejecutar `mvnw.cmd clean test` con las variables de MySQL definidas y conservar el resultado.
- [x] Revisar que no existen endpoints, dependencias ni archivos fuera del alcance.
- [x] Escribir el informe con la estructura de la sección 13.
- [x] Actualizar `PLAN.md` y `MEMORY.md` con el estado real.

### Checklist de cierre

- [x] `mvnw.cmd clean test` pasa con integraciones incluidas (no omitidas).
- [x] La aplicación inicia con la configuración documentada; la captura de arranque usa temporalmente el puerto 8090 y la configuración predeterminada/Postman usa 8080.
- [x] La colección Postman completa pasa y sus solicitudes usan `baseUrl=http://localhost:8080/api/v1`.
- [x] Cada fila T-01 a T-53 tiene captura en `evidencias/`; T-46 además tiene resultado automatizado.
- [x] La evidencia de MySQL muestra las tablas y los registros de `audit_records` consistentes con las operaciones.
- [x] El README documenta todos los endpoints.
- [x] No hay credenciales ni `uploads/` en el repositorio.

### Criterio de entrega

El proyecto es entregable cuando:

- La API cumple RF-001 a RF-016 y RN-001 a RN-018.
- El CRUD de álbumes y láminas, las fotos, el lote, los faltantes y las repetidas funcionan sobre MySQL.
- Las validaciones, la auditoría y las transacciones están demostradas.
- El código respeta las capas y los services usan los repositorios.
- Las pruebas automatizadas y Postman cubren casos positivos y negativos con capturas.
- La documentación no promete capacidades no implementadas.

## 13. Estructura del informe y evidencia

El informe se entrega en el formato que pida el docente (no definido en el enunciado). Estructura propuesta:

| Capítulo | Contenido | Evidencia |
|---|---|---|
| 1. Portada e introducción | Nombre del proyecto, propósito y alcance. | — |
| 2. Configuración del proyecto (IL1) | Spring Initializr, `pom.xml`, `application.properties`, conexión a MySQL. | Capturas de Etapa 1. |
| 3. Modelo de datos (IL3) | Entidades, campos, relaciones y diagrama ER. | Diagrama ER; tablas y claves en MySQL. |
| 4. Arquitectura por capas (IL4) | Controller, Service, Repository, Entity y DTO con ejemplos de código. | Fragmentos de código. |
| 5. API de álbumes y láminas | Descripción de cada endpoint con request y response. | Capturas T-01 a T-29. |
| 6. Funcionalidades especiales | Lote, faltantes y repetidas con el conjunto de datos de la matriz. | Capturas T-30 a T-37. |
| 7. Validaciones y auditoría (IL2) | Reglas, errores uniformes, auditoría con `changes` y transacciones. | Capturas T-02 a T-04, T-38 a T-47; filas de `audit_records`. |
| 8. Pruebas | Pruebas automatizadas y Postman; matriz completa. | Resultado de `mvnw test`; capturas T-01 a T-53. |
| 9. Conclusiones | Cumplimiento de la rúbrica y limitaciones. | — |
| Anexos | Enlace al repositorio, variables de entorno (sin valores), README. | — |

Cada captura debe mostrar la solicitud, el cuerpo enviado, el código de estado y el cuerpo de la respuesta, y nombrarse con su identificador de la matriz.

## 14. Correspondencia con la rúbrica

| Indicador de la rúbrica | Etapas principales | Evidencia esperada |
|---|---|---|
| Configuración y conexión BD — IL1 (20) | 1 | Proyecto sin errores, dependencias correctas, conexión MySQL por propiedades. |
| Modelo de datos y API REST de álbumes — IL3 (25) | 2, 4 y 5 | Entidades y relaciones, CRUD completo, fotos, T-01 a T-29. |
| Funcionalidades especiales de láminas — IL4 (25) | 2, 6 y 7 | Lote, faltantes y repetidas; repositorios separados de la lógica; T-30 a T-37. |
| Validaciones de integridad y auditoría — IL2 (20) | 3, 4, 5, 6 y 7 | Validaciones avanzadas, auditoría detallada en tiempo real, rollback; T-02 a T-04, T-38 a T-47. |
| Calidad del informe y documentación del código (10) | 8 | Informe con capturas, README, Javadoc. |

## 15. Riesgos de implementación

| Riesgo | Impacto | Tratamiento en el plan |
|---|---|---|
| Incompatibilidad de dependencias con Spring Boot 4. | Fallo de arranque o de pruebas. | Dependencias mínimas de Initializr; `mvnw test` al cierre de cada etapa. |
| Auditoría añadida tarde o incompleta. | Pérdida de puntos de IL2. | Etapa 3 crea la auditoría antes de los casos de uso y cada etapa la usa. |
| Faltantes o repetidas con datos ambiguos. | Resultados inconsistentes en capturas. | Conjunto de datos fijo en la matriz T-30 a T-37. |
| Pruebas de integración omitidas por falta de variables. | Evidencia de MySQL ausente. | Ejecutar con variables definidas y registrar el conteo de omitidas. |
| Archivos de foto huérfanos o expuestos. | Datos sucios o riesgo de seguridad. | Nombre generado, borrado tras commit y `uploads/` fuera de Git. |
| Falta de alguna captura. | Pérdida de puntos del informe. | Checklist de la Etapa 8 con una fila por identificador. |

### Fuera del plan

No se implementarán frontend, Spring Security, roles, MongoDB, usuarios, coleccionista como entidad, intercambio de láminas, reportes, resumen de avance, paginación, Swagger, microservicios, mensajería ni optimizaciones empresariales no exigidas.
