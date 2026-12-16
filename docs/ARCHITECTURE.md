# Architecture — Laminas

## 1. Propósito y decisiones base

Este documento define la arquitectura implementada de Laminas a partir de `docs/BRIEF.md`. Está orientado a un proyecto académico: prioriza KISS, aprendizaje, trazabilidad y cumplimiento de la rúbrica sobre capacidades empresariales.

La solución será una **aplicación monolítica por capas** que expone una API REST. MySQL será la única base de datos. No hay seguridad, roles, usuarios ni MongoDB porque el enunciado no los pide; quedan excluidos de forma explícita.

### Línea base implementada

- Spring Boot `4.0.10` como parent Maven y Java `21`, verificados en el proyecto y en el entorno de ejecución.
- Maven Wrapper y `pom.xml` generados por Spring Initializr.
- Starters de Web, Data JPA y Validation, conector MySQL en alcance `runtime`, Lombok opcional y starters de prueba.
- Todo el código de dominio, la API, la auditoría y las pruebas se implementan por etapas según `docs/PLAN.md`.
- Docker y Docker Compose no forman parte del entorno soportado.

## 2. Arquitectura por capas

```mermaid
flowchart LR
    CLIENT[Postman / cliente HTTP] --> CONTROLLER[Controller]
    CONTROLLER --> DTO[DTO + Jakarta Validation]
    DTO --> SERVICE[Service]
    SERVICE --> ENTITY[Entity + reglas de negocio]
    SERVICE --> REPOSITORY[Repository]
    REPOSITORY --> MYSQL[(MySQL laminas)]
    SERVICE --> AUDIT[AuditService]
    AUDIT --> AUDIT_REPOSITORY[AuditRecordRepository]
    AUDIT_REPOSITORY --> MYSQL
    SERVICE --> STORAGE[FileStorageService]
    STORAGE --> DISK[(Carpeta uploads/)]
    CONTROLLER --> ERROR[ApiExceptionHandler]
```

La carpeta de fotos y MySQL son los únicos almacenes. No hay colas, caché ni servicios externos.

### Responsabilidades

| Capa/componente | Responsabilidad | Límite |
|---|---|---|
| `Controller` | Recibir HTTP, leer el header `X-User`, invocar servicios, devolver DTOs y códigos de respuesta. | No contiene reglas de negocio ni accede a repositorios. |
| `DTO` | Definir datos de entrada/salida y aplicar Jakarta Bean Validation. | No reemplaza las validaciones que requieren consultar la base. |
| `Service` | Coordinar casos de uso, reglas de negocio, cálculo de faltantes y repetidas, auditoría y transacciones. | No conoce detalles de serialización HTTP. |
| `Repository` | Persistir y consultar entidades MySQL con Spring Data JPA. | No valida reglas ni construye respuestas HTTP. |
| `Entity` | Representar identidad, atributos, relaciones y restricciones del dominio. | No contiene lógica de transporte. |
| `AuditService` | Calcular los cambios y guardar el `AuditRecord` dentro de la transacción en curso. | No abre transacciones propias ni tiene lógica de dominio. |
| `FileStorageService` | Guardar, leer y borrar archivos de foto en disco. | No conoce entidades ni la base de datos. |
| `ApiExceptionHandler` | Convertir errores de validación, negocio y persistencia en respuestas uniformes. | No oculta fallos inesperados en los logs. |

## 3. Flujo de una operación

Ejemplo: crear una lámina.

1. El `Controller` recibe el DTO y ejecuta las validaciones de estructura (`@Valid`).
2. El `Service` carga el álbum desde MySQL (404 si no existe).
3. El `Service` valida rango del número, tipo, cantidad y unicidad por álbum.
4. El `Service` persiste la lámina y, en la misma transacción, pide a `AuditService` guardar el `AuditRecord` con el actor.
5. El `Controller` devuelve el DTO con `201 Created` o el error uniforme.

## 4. Stack tecnológico y justificación

| Tecnología | Uso | Estado |
|---|---|---|
| Java `21` | Lenguaje y runtime objetivo. | Declarado en `pom.xml` y configurado permanentemente en el entorno. |
| Maven | Gestión del proyecto, dependencias y ciclo de construcción. | Wrapper generado por Initializr y verificado. |
| Spring Boot `4.0.10` | Arranque y composición de la aplicación. | Parent Maven. |
| `spring-boot-starter-webmvc` | API REST, multipart y serialización HTTP (nombre según Initializr para Spring Web). | Declarado en `pom.xml`. |
| `spring-boot-starter-data-jpa` | Repositorios y acceso al modelo relacional. | Declarado en `pom.xml`. |
| Hibernate | Implementación ORM de JPA. | Incluido por JPA. |
| MySQL Connector/J | Conexión con MySQL. | `runtime`. |
| `spring-boot-starter-validation` | Jakarta Bean Validation. | Declarado en `pom.xml`. |
| Lombok | Reducción opcional de código repetitivo en entidades. | Opcional. |
| Starters de prueba | JUnit 5, Mockito, MockMvc y pruebas JPA. | Los que genere Initializr. |
| `spring-boot-maven-plugin` | Empaquetado y ejecución. | Sin versión propia. |

No se agregan dependencias de seguridad, MongoDB, Swagger/OpenAPI, mapeo (MapStruct) ni H2.

### Justificación

- Spring Boot cumple el requerimiento académico y permite mantener una sola aplicación.
- JPA/Hibernate y MySQL cubren relaciones, claves foráneas, restricciones únicas e integridad referencial.
- Jakarta Bean Validation centraliza las validaciones declarativas de entrada.
- Mantener las dependencias al mínimo reduce riesgos de compatibilidad con Spring Boot 4 y facilita la revisión del `pom.xml` (indicador de configuración).

## 5. Estructura de directorios y paquetes

Estructura implementada y documentada; el código de las etapas 1 a 8 se encuentra en el repositorio según `docs/PLAN.md`.

```text
src/
├── main/
│   ├── java/com/laminas/
│   │   ├── LaminasApplication.java
│   │   ├── config/
│   │   │   └── JpaAuditingConfig.java
│   │   ├── controller/
│   │   │   ├── AlbumController.java
│   │   │   ├── StickerController.java
│   │   │   ├── StickerCollectionController.java
│   │   │   └── AuditRecordController.java
│   │   ├── dto/
│   │   │   ├── request/
│   │   │   └── response/
│   │   ├── service/
│   │   │   ├── AlbumService.java
│   │   │   ├── StickerService.java
│   │   │   └── StickerCollectionService.java
│   │   ├── repository/
│   │   ├── entity/
│   │   ├── audit/
│   │   │   ├── AuditService.java
│   │   │   └── AuditAction.java
│   │   ├── storage/
│   │   │   └── FileStorageService.java
│   │   └── exception/
│   └── resources/
│       └── application.properties
└── test/
    └── java/com/laminas/
        ├── controller/
        ├── service/
        ├── audit/
        ├── storage/
        └── integration/
```

Nomenclatura de código en inglés: `Album`, `Sticker`, `AuditRecord`, `AlbumService`, `StickerCollectionService`, `AlbumRepository`. Los `Service` son clases concretas (sin interfaz `Impl`) para mantener KISS. Los DTOs son `record` de Java y las respuestas incluyen un método estático `from(entity)` como mapeo simple.

No se agregan módulos, capas o paquetes sin una responsabilidad concreta.

## 6. Modelo de datos MySQL

MySQL contiene el dominio y la auditoría. Los tipos son conceptuales y se mapean a columnas JPA/MySQL equivalentes. Todos los campos son obligatorios salvo donde se indique.

| Entidad | Campos y tipos | Claves/relaciones |
|---|---|---|
| `Album` | `id BIGINT`, `name VARCHAR(150)`, `description VARCHAR(500)` (opcional), `coverImageUrl VARCHAR(255)` (opcional), `releaseDate DATE`, `stickerType ENUM(NORMAL, SHINY, SPECIAL, MIXED)`, `totalStickers INT`, `createdAt DATETIME(6)`, `updatedAt DATETIME(6)`. | PK `id`; `name` único. |
| `Sticker` | `id BIGINT`, `number INT`, `name VARCHAR(150)`, `type ENUM(NORMAL, SHINY, SPECIAL)`, `quantity INT` (por defecto 0), `photoFileName VARCHAR(255)` (opcional), `albumId BIGINT`, `createdAt DATETIME(6)`, `updatedAt DATETIME(6)`. | PK `id`; FK obligatoria `albumId` a `Album`; único `(albumId, number)`. |
| `AuditRecord` | `id BIGINT`, `action ENUM(CREATE, UPDATE, DELETE)`, `entityName VARCHAR(50)`, `entityId BIGINT`, `actor VARCHAR(100)`, `occurredAt DATETIME(6)` (UTC), `changes JSON`. | PK `id`; sin FK a `Album` ni `Sticker` para conservar la auditoría tras el borrado físico. |

Notas del modelo:

- `Album.stickerType` describe el tipo de las láminas del álbum; `MIXED` permite láminas de cualquier tipo. `Sticker.type` nunca es `MIXED` (RN-007).
- `Album.coverImageUrl` es la «imagen» del álbum, guardada como URL o ruta de texto; no se sube archivo para el álbum porque el enunciado pide foto solo por lámina.
- `Sticker.quantity` cuenta las copias del coleccionista implícito (RN-006). Vale de 0 a 999. Valor 0: registrada pero faltante. Por encima de 999 la solicitud es `400`; en un lote, el elemento que lo superaría se rechaza.
- `Sticker.photoFileName` guarda solo el nombre del archivo; la carpeta viene de `app.uploads.dir`. La API nunca expone rutas del servidor.
- `createdAt` y `updatedAt` se llenan con auditoría de Spring Data JPA (`@CreatedDate`, `@LastModifiedDate`). No se confunde con `AuditRecord`, que es el historial de cambios por operación.
- Las columnas físicas siguen la convención de nombres de Spring (`snake_case`), por ejemplo `album_id`.

### Cardinalidades y reglas estructurales

| Relación | Cardinalidad | Regla |
|---|---:|---|
| `Album` — `Sticker` | `1` a `0..N` | Cada lámina pertenece exactamente a un álbum; eliminar el álbum elimina sus láminas (`cascade` y `orphanRemoval`). |
| `Album` — `AuditRecord` | lógica, sin FK | Los registros de auditoría se identifican por `entityName` y `entityId`. |
| `Sticker` — `AuditRecord` | lógica, sin FK | Igual que el anterior. |

Las FK exigen que el álbum exista. La unicidad `name` y `(albumId, number)` se garantiza con restricciones en MySQL y con verificación previa en el service para devolver `409` con mensaje claro. El rango del número, la coherencia de tipo y la cantidad se validan en el service.

### Diagrama entidad-relación

```mermaid
erDiagram
    ALBUM ||--o{ STICKER : "contains"
    ALBUM {
        bigint id PK
        varchar name UK
        varchar description "opcional"
        varchar coverImageUrl "opcional"
        date releaseDate
        enum stickerType
        int totalStickers
        datetime createdAt
        datetime updatedAt
    }
    STICKER {
        bigint id PK
        int number "UK con albumId"
        varchar name
        enum type
        int quantity
        varchar photoFileName "opcional"
        bigint albumId FK
        datetime createdAt
        datetime updatedAt
    }
    AUDIT_RECORD {
        bigint id PK
        enum action
        varchar entityName
        bigint entityId
        varchar actor
        datetime occurredAt
        json changes
    }
```

`AUDIT_RECORD` aparece sin relación dibujada a propósito: no tiene claves foráneas.

## 7. Configuración y persistencia

MySQL se ejecuta localmente y es la única base de datos. La base se llama `laminas`.

La conexión se declara en `application.properties` (indicador IL3) y toma sus valores de variables de entorno:

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/laminas?createDatabaseIfNotExist=true}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
spring.servlet.multipart.max-file-size=5MB
spring.servlet.multipart.max-request-size=6MB
app.uploads.dir=${UPLOADS_DIR:uploads}
```

- `DB_USERNAME` y `DB_PASSWORD` no tienen valor por defecto: no se versionan credenciales ni siquiera locales.
- `DB_URL` tiene un valor por defecto sin credenciales para que el arranque local funcione sin configurarla; cada instalación puede sobrescribirla.
- `ddl-auto=update` es la estrategia local simple; no se agregan migraciones ni herramientas adicionales.
- `open-in-view=false` evita consultas diferidas fuera de los services.
- Las pruebas de integración usan las mismas variables y limpian los datos que crean.

Los repositorios son interfaces Spring Data JPA con las consultas necesarias:

| Repositorio | Consultas previstas |
|---|---|
| `AlbumRepository` | `existsByNameIgnoreCase`, `existsByNameIgnoreCaseAndIdNot`. |
| `StickerRepository` | `findByAlbumIdOrderByNumberAsc`, `findByAlbumIdAndNumber`, `existsByAlbumIdAndNumber`, `existsByAlbumIdAndNumberAndIdNot`, consulta del mayor número por álbum, `findByAlbumIdAndQuantityGreaterThanOrderByNumberAsc` (con valor 1), consulta de láminas de un álbum con tipo distinto a uno dado. |
| `AuditRecordRepository` | `JpaSpecificationExecutor` para filtros opcionales por `entityName`, `entityId`, `action`, `from` y `to`. |

## 8. Diseño de endpoints REST

Base definitiva: `/api/v1`. Los recursos son `albums`, `stickers` y `audit-records`. No se agregan endpoints de usuarios, reportes, resumen ni paginación.

### 8.1 Álbumes

| Método | Ruta | Respuesta exitosa |
|---|---|---|
| `POST` | `/api/v1/albums` | `201 Created` con `AlbumResponse`. |
| `GET` | `/api/v1/albums` | `200 OK` con lista de `AlbumResponse` ordenada por `id`. |
| `GET` | `/api/v1/albums/{id}` | `200 OK` con `AlbumResponse`. |
| `PUT` | `/api/v1/albums/{id}` | `200 OK` con `AlbumResponse` actualizado. |
| `DELETE` | `/api/v1/albums/{id}` | `204 No Content`; elimina el álbum y sus láminas. |

### 8.2 Láminas

| Método | Ruta | Respuesta exitosa |
|---|---|---|
| `POST` | `/api/v1/albums/{albumId}/stickers` | `201 Created` con `StickerResponse`. |
| `GET` | `/api/v1/albums/{albumId}/stickers` | `200 OK` con lista de `StickerResponse` ordenada por `number`. |
| `GET` | `/api/v1/stickers/{id}` | `200 OK` con `StickerResponse`. |
| `PUT` | `/api/v1/stickers/{id}` | `200 OK` con `StickerResponse` actualizado. |
| `DELETE` | `/api/v1/stickers/{id}` | `204 No Content`. |
| `POST` | `/api/v1/stickers/{id}/photo` | `200 OK` con `StickerResponse`; `multipart/form-data` con la parte `file`. Reemplaza la foto anterior. |
| `GET` | `/api/v1/stickers/{id}/photo` | `200 OK` con los bytes de la imagen y su `Content-Type`. |

### 8.3 Funcionalidades especiales

| Método | Ruta | Respuesta exitosa |
|---|---|---|
| `POST` | `/api/v1/albums/{albumId}/stickers/batch` | `200 OK` con `BatchResultResponse`. |
| `GET` | `/api/v1/albums/{albumId}/stickers/missing` | `200 OK` con `MissingStickersResponse`. |
| `GET` | `/api/v1/albums/{albumId}/stickers/duplicates` | `200 OK` con `DuplicateStickersResponse`. |

### 8.4 Auditoría

| Método | Ruta | Respuesta exitosa |
|---|---|---|
| `GET` | `/api/v1/audit-records` | `200 OK` con lista de `AuditRecordResponse` ordenada por `occurredAt` y `id` descendente. |

Filtros opcionales (query params): `entityName` (`Album` o `Sticker`), `entityId`, `action` (`CREATE`, `UPDATE`, `DELETE`), `from` y `to` (instantes ISO-8601 UTC, por ejemplo `2026-12-01T00:00:00Z`). Si `from` es posterior a `to`, responde `400`. No hay endpoints para crear, modificar ni borrar auditoría.

### 8.5 DTOs

**Entrada**

| DTO | Campos | Validación (Jakarta) |
|---|---|---|
| `AlbumRequest` (POST y PUT) | `name`, `description`, `coverImageUrl`, `releaseDate`, `stickerType`, `totalStickers`. | `name` `@NotBlank` `@Size(max=150)`; `description` `@Size(max=500)`; `coverImageUrl` `@Size(max=255)`; `releaseDate` `@NotNull` `@PastOrPresent`; `stickerType` `@NotNull`; `totalStickers` `@NotNull` `@Positive` `@Max(10000)` (RN-003). |
| `StickerRequest` (POST y PUT) | `number`, `name`, `type`, `quantity`. | `number` `@NotNull` `@Positive`; `name` `@NotBlank` `@Size(max=150)`; `type` `@NotNull`; `quantity` opcional, `@PositiveOrZero` `@Max(999)` (por defecto 0 en POST; en PUT, si falta, se mantiene el valor actual). |
| `StickerBatchRequest` | `stickers`: lista de `StickerBatchItem`. | `@NotEmpty` y `@Size(max=500)`. |
| `StickerBatchItem` | `number`, `name` (opcional), `type` (opcional), `quantity` (opcional, por defecto 1). | `quantity` declara `@Max(999)`. La lista no se valida en cascada: el service rechaza solo el elemento que se pasa de 999, también cuando la suma de varios elementos lo supera (RN-011, RN-012). |

**Salida**

| DTO | Campos |
|---|---|
| `AlbumResponse` | `id`, `name`, `description`, `coverImageUrl`, `releaseDate`, `stickerType`, `totalStickers`, `createdAt`, `updatedAt`. |
| `StickerResponse` | `id`, `albumId`, `number`, `name`, `type`, `quantity`, `hasPhoto`, `photoUrl` (`/api/v1/stickers/{id}/photo` o `null`), `createdAt`, `updatedAt`. |
| `BatchResultResponse` | `albumId`, `received`, `created`, `updated`, `rejected`, `rejections`: lista de `{ index, number, reason }`. |
| `MissingStickersResponse` | `albumId`, `totalStickers`, `missingCount`, `missing`: lista de `{ number, name }` (`name` es `null` si el número no tiene registro). |
| `DuplicateStickersResponse` | `albumId`, `duplicateTypes` (cantidad de láminas distintas repetidas), `totalDuplicates` (suma de repetidas), `duplicates`: lista de `{ stickerId, number, name, quantity, duplicates }`. |
| `AuditRecordResponse` | `id`, `action`, `entityName`, `entityId`, `actor`, `occurredAt`, `changes` (lista de `{ field, before, after }`). |
| `ErrorResponse` | `timestamp`, `status`, `error`, `message`, `path`, `details` (lista opcional de mensajes por campo). |

Las respuestas de éxito usan DTOs y nunca exponen entidades JPA, rutas del servidor ni detalles de persistencia. Las fechas usan ISO (`YYYY-MM-DD` para fechas e instantes ISO-8601 UTC para `createdAt`, `updatedAt` y `occurredAt`).

### 8.6 Ejemplos

`POST /api/v1/albums`

```json
{
  "name": "Álbum Demo",
  "description": "Álbum de prueba",
  "coverImageUrl": "https://example.com/portada.png",
  "releaseDate": "2026-01-15",
  "stickerType": "MIXED",
  "totalStickers": 20
}
```

Respuesta `201`:

```json
{
  "id": 1,
  "name": "Álbum Demo",
  "description": "Álbum de prueba",
  "coverImageUrl": "https://example.com/portada.png",
  "releaseDate": "2026-01-15",
  "stickerType": "MIXED",
  "totalStickers": 20,
  "createdAt": "2026-12-14T23:10:00.123456Z",
  "updatedAt": "2026-12-14T23:10:00.123456Z"
}
```

`POST /api/v1/albums/1/stickers/batch` (el segundo elemento repite el número 5 y el cuarto está fuera de rango):

```json
{
  "stickers": [
    { "number": 5, "name": "Jugador 5", "type": "NORMAL", "quantity": 2 },
    { "number": 5 },
    { "number": 7 },
    { "number": 25 }
  ]
}
```

Respuesta `200`:

```json
{
  "albumId": 1,
  "received": 4,
  "created": 2,
  "updated": 0,
  "rejected": 1,
  "rejections": [
    { "index": 3, "number": 25, "reason": "El número 25 está fuera del rango 1..20 del álbum" }
  ]
}
```

Aquí el número 5 se crea con cantidad 2 y su segunda aparición suma 1 (queda en 3); el número 7 se crea con cantidad 1. `created` cuenta las láminas nuevas y `updated` las que ya existían antes del lote y cambiaron; una lámina creada en el lote cuenta solo como creada, aunque aparezca más de una vez.

`GET /api/v1/albums/1/stickers/missing`:

```json
{
  "albumId": 1,
  "totalStickers": 20,
  "missingCount": 18,
  "missing": [
    { "number": 1, "name": null },
    { "number": 2, "name": null }
  ]
}
```

(en el ejemplo real la lista contiene los 18 números faltantes).

`GET /api/v1/albums/1/stickers/duplicates`:

```json
{
  "albumId": 1,
  "duplicateTypes": 1,
  "totalDuplicates": 2,
  "duplicates": [
    { "stickerId": 3, "number": 5, "name": "Jugador 5", "quantity": 3, "duplicates": 2 }
  ]
}
```

`GET /api/v1/audit-records?entityName=Sticker&entityId=3`:

```json
[
  {
    "id": 12,
    "action": "UPDATE",
    "entityName": "Sticker",
    "entityId": 3,
    "actor": "luis",
    "occurredAt": "2026-12-14T23:15:30.000000Z",
    "changes": [
      { "field": "quantity", "before": 2, "after": 3 }
    ]
  }
]
```

Error `400` de validación:

```json
{
  "timestamp": "2026-12-14T23:20:00.000Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Los datos enviados no son válidos",
  "path": "/api/v1/albums",
  "details": ["name: no debe estar vacío", "totalStickers: debe ser mayor que 0"]
}
```

### Códigos HTTP y errores

| Situación | Código |
|---|---:|
| Solicitud válida | `200 OK`, `201 Created` o `204 No Content`, según la operación. |
| JSON mal formado, tipo o enum inválido, campo obligatorio ausente, fecha futura, número fuera de rango, cantidad negativa o mayor que 999, total de láminas mayor que 10.000, tipo de lámina incoherente con el álbum, parte `file` ausente, filtro inválido | `400 Bad Request`. |
| Álbum, lámina, foto o ruta inexistente | `404 Not Found`. |
| Método HTTP no permitido para esa ruta | `405 Method Not Allowed`. |
| Nombre de álbum duplicado, número de lámina duplicado en el álbum, reducir `totalStickers` por debajo del mayor número, cambiar el tipo del álbum con láminas incompatibles, restricción de base de datos | `409 Conflict`. |
| Foto mayor a 5 MB | `413 Payload Too Large`. |
| Foto que no es JPG ni PNG, o `Content-Type` no soportado | `415 Unsupported Media Type`. |
| Error inesperado | `500 Internal Server Error`, sin detalles internos. El `500` no cubre una ruta inexistente, un método no permitido, un `Content-Type` incorrecto ni un JSON mal formado. |

Criterio: `400` cuando los datos son inválidos por sí mismos o frente a los parámetros del álbum (rango, tipo); `409` cuando chocan con registros existentes. Todos los errores usan `ErrorResponse` con mensajes en español y sin información sensible ni excepciones de infraestructura. Un `GET` de listado que no encuentra elementos devuelve `200` con lista vacía, no `404`.

## 9. Funcionalidades especiales

### Carga por lote (`StickerCollectionService.addBatch`)

1. Busca el álbum (`404` si no existe) y carga en una sola consulta las láminas existentes de los números recibidos.
2. Recorre la lista en orden. Para cada elemento valida: número presente y dentro de 1..`totalStickers`, cantidad ≥ 1 si viene, nombre ≤ 150 caracteres, tipo coherente con el álbum. Si falla, lo agrega a `rejections` con su índice, número y motivo.
3. Si la lámina existe (o se creó antes en el mismo lote), suma la cantidad con `Math.addExact`; si no, la crea con nombre por defecto `Lámina {número}` y tipo por defecto igual al del álbum (o `NORMAL` si el álbum es `MIXED`). Si la suma supera 999 o desborda el entero, ese elemento se rechaza con motivo y no se modifica la cantidad (RN-006, RN-012). El resto del lote sigue.
4. Guarda los cambios y registra un `AuditRecord` por lámina creada (`CREATE`) o modificada (`UPDATE`, con `quantity` antes y después) en la misma transacción. Una lámina tocada varias veces en un lote genera un solo registro con el estado inicial y final.
5. Devuelve el resumen. Si ocurre una excepción de persistencia, toda la transacción se revierte.

### Faltantes (`missing`)

Genera los números de 1 a `totalStickers`, descarta los que tienen una lámina con `quantity ≥ 1` y devuelve el resto en orden, con el nombre cuando la lámina está registrada con cantidad 0 (RN-013). `totalStickers` no supera 10.000 (RN-003): el recorrido queda acotado y no puede reservar una lista del tamaño de `Integer.MAX_VALUE`.

### Repetidas (`duplicates`)

Consulta las láminas del álbum con `quantity > 1` ordenadas por número y calcula `duplicates = quantity − 1` por cada una, además de `duplicateTypes` y `totalDuplicates` (RN-014).

Ambos listados se calculan en el service; el controller solo transforma la respuesta.

## 10. Validaciones

1. **DTO (Jakarta):** campos obligatorios, longitudes, positivos, fecha no futura y enums válidos.
2. **Service (reglas con consulta):** nombre de álbum único; número en rango del álbum; número único por álbum; coherencia de tipo (RN-007); no reducir `totalStickers` bajo el mayor número (RN-008); no cambiar el tipo del álbum a uno incompatible (RN-009); archivo de foto válido (RN-015); filtros de auditoría coherentes.
3. **MySQL:** claves foráneas, nulabilidad, `name` único y `(album_id, number)` único.

Las excepciones de dominio (`NotFoundException`, `ConflictException`, `BusinessRuleException`) y las de framework (`MethodArgumentNotValidException`, `HttpMessageNotReadableException`, `NoResourceFoundException`, `HttpRequestMethodNotSupportedException`, `HttpMediaTypeNotSupportedException`, `MaxUploadSizeExceededException`, `DataIntegrityViolationException`, entre otras) se traducen en `ApiExceptionHandler` (`@RestControllerAdvice`). El manejador de `Exception` queda solo para fallos no previstos.

## 11. Auditoría

Cada creación, modificación y eliminación de `Album` y `Sticker` guarda en MySQL un `AuditRecord` con:

- `actor`: valor del header `X-User` (máx. 100 caracteres; si falta o está en blanco, `system`). **No autentica.**
- `occurredAt`: fecha y hora UTC del momento de la operación.
- `action`: `CREATE`, `UPDATE` o `DELETE`.
- `entityName` y `entityId`: entidad y registro afectados (`Album` o `Sticker`).
- `changes`: columna MySQL `JSON` con una lista de objetos `{ "field": "...", "before": ..., "after": ... }`.

Contenido de `changes`:

- `CREATE`: todos los campos de negocio con `before` `null`.
- `UPDATE`: solo los campos modificados. Si no cambió nada, no se guarda registro (RN-018).
- `DELETE`: todos los campos con `after` `null`.
- Los campos auditados de `Album` son `name`, `description`, `coverImageUrl`, `releaseDate`, `stickerType` y `totalStickers`; los de `Sticker` son `albumId`, `number`, `name`, `type`, `quantity` y `photoFileName`. Los valores conservan su tipo JSON y las fechas se serializan en ISO.

Casos particulares:

- **Carga por lote:** un registro por lámina creada o actualizada.
- **Foto:** subir o reemplazar la foto genera `UPDATE` de `photoFileName`.
- **Eliminar un álbum:** genera un `DELETE` por cada lámina y un `DELETE` del álbum, en la misma transacción.

`AuditService` se invoca explícitamente desde los services (no mediante listeners de JPA) para controlar el contenido de `changes` y garantizar la misma transacción. Se registra además cada operación con SLF4J en nivel `INFO` (acción, entidad, id y actor).

La auditoría se consulta con `GET /api/v1/audit-records` y permanece tras el borrado físico porque no depende de claves foráneas.

Ejemplo de `changes` para una actualización:

```json
[
  {"field": "quantity", "before": 2, "after": 3},
  {"field": "name", "before": "Jugador 5", "after": "Jugador Cinco"}
]
```

## 12. Transacciones

- `@Transactional` en cada método de service que cree, modifique o elimine datos, incluida la carga por lote, la foto y la eliminación en cascada.
- La transacción cubre el cambio de datos y su `AuditRecord`: si falla la auditoría, la operación principal se revierte (RN-017).
- Las consultas usan `@Transactional(readOnly = true)`.
- `AuditService.record` participa en la transacción existente; no usa `REQUIRES_NEW`.
- Los archivos de foto no son transaccionales: se escribe el archivo nuevo antes de confirmar y se borra el anterior solo después de confirmar (`TransactionSynchronization` tras `commit`). Si la transacción se revierte, se borra el archivo nuevo. Un archivo huérfano por un fallo del sistema operativo no se considera un error funcional.

## 13. Fotos de láminas

- Parte multipart `file`; extensiones `.jpg`, `.jpeg` y `.png` y tipos `image/jpeg` e `image/png`; se verifica también la firma binaria del archivo para no confiar solo en el nombre.
- Tamaño máximo 5 MB: se configura en `spring.servlet.multipart.*` y se devuelve como `413`.
- El archivo se guarda como `sticker-{id}-{uuid}.{ext}` en `app.uploads.dir`; el nombre original del cliente nunca se usa como ruta (evita recorrido de directorios).
- `GET /api/v1/stickers/{id}/photo` devuelve `404` si la lámina no tiene foto o el archivo no existe.
- `uploads/` se agrega a `.gitignore`.

## 14. Mapeo de la rúbrica

| Indicador (puntos) | Dónde se cumple | Evidencia en el informe |
|---|---|---|
| **Configuración y conexión BD — IL1 (20)** | Sección 4 (dependencias) y sección 7 (`application.properties`, variables de entorno). Etapa 1 del plan. | `pom.xml` con `spring-boot-starter-data-jpa` y `mysql-connector-j`; captura del arranque con Hikari y MySQL conectados; captura de las tablas creadas en MySQL, disponibles en `evidencias/`. |
| **Modelo de datos y API REST de álbumes — IL3 (25)** | Sección 6 (entidades, relaciones, restricciones), sección 7 (conexión por archivo de propiedades) y secciones 8.1 y 8.2 (CRUD). Etapas 2, 4 y 5. | Diagrama ER; capturas Postman T-01 a T-29 en `evidencias/`; consulta SQL de tablas y claves. |
| **Funcionalidades especiales de láminas — IL4 (25)** | Sección 9 (lote, faltantes, repetidas), sección 5 (capas separadas) y repositorios del capítulo 7. Etapa 6. | Capturas T-30 a T-37 en `evidencias/`; fragmentos de `StickerCollectionService` y `StickerRepository` que muestran la separación servicio/repositorio. |
| **Validaciones de integridad y auditoría — IL2 (20)** | Secciones 10, 11 y 12 (validaciones en DTO, service y MySQL; auditoría con `changes` JSON; transacciones; excepciones uniformes). Etapas 3 a 6. | Capturas de casos 400/404/409 (T-02 a T-04, T-09, T-10, T-13 a T-17, T-22); auditoría T-38 a T-47 en `evidencias/`; prueba de rollback T-46; filas de `audit_records` en MySQL. |
| **Calidad del informe y documentación del código (10)** | `README.md` con la API, Javadoc en controllers y services, estructura de informe de `docs/PLAN.md` sección 13. Etapa 8. | Informe académico corregido; capturas en `evidencias/`; README; muestra de Javadoc. |

## 15. Matriz de trazabilidad requisito–endpoint–prueba

Los identificadores `T-xx` de la matriz final están definidos en `docs/PLAN.md` y se corresponden con la colección Postman y las capturas de `evidencias/`. Cada ID T-01 a T-53 tiene al menos una captura; las capturas con sufijo `b` son comprobaciones auxiliares. `T-46` se cubre mediante `AuditRollbackIntegrationTest` y no es una petición HTTP.

| Requisito | Endpoint/operación | Regla relacionada | Pruebas |
|---|---|---|---|
| RF-001 | `POST /albums` | RN-001 a RN-003 | T-01, T-02, T-03, T-04 |
| RF-002 | `GET /albums` y `GET /albums/{id}` | — | T-05, T-06, T-07 |
| RF-003 | `PUT /albums/{id}` | RN-001, RN-008, RN-009 | T-08, T-09, T-10 |
| RF-004 | `DELETE /albums/{id}` | RN-010 | T-11 |
| RF-005 | `POST /albums/{albumId}/stickers` | RN-004 a RN-007 | T-12 a T-17 |
| RF-006 | `GET /albums/{albumId}/stickers` y `GET /stickers/{id}` | — | T-18, T-19, T-20 |
| RF-007 | `PUT /stickers/{id}` | RN-004 a RN-007 | T-21, T-22 |
| RF-008 | `DELETE /stickers/{id}` | — | T-23 |
| RF-009 | `POST /stickers/{id}/photo` y `GET /stickers/{id}/photo` | RN-015 | T-24 a T-29 |
| RF-010 | `POST /albums/{albumId}/stickers/batch` | RN-011, RN-012 | T-30 a T-33 |
| RF-011 | `GET /albums/{albumId}/stickers/missing` | RN-013 | T-34, T-35 |
| RF-012 | `GET /albums/{albumId}/stickers/duplicates` | RN-014 | T-36, T-37 |
| RF-013 | Validación de todas las escrituras | RN-001 a RN-010 | T-02, T-03, T-13, T-15, T-16, T-45 |
| RF-014 | Toda escritura; transacción | RN-016 a RN-018 | T-38 a T-41, T-44, T-46 |
| RF-015 | `GET /audit-records` | RN-016 | T-42, T-43, T-44 |
| RF-016 | `README.md` y colección Postman | — | Revisión documental (Etapa 8) |

## 16. Patrones y buenas prácticas

- **Arquitectura por capas:** responsabilidades claras (IL4).
- **Repository:** encapsula el acceso a MySQL.
- **DTO:** evita exponer entidades JPA.
- **Service:** coordina casos de uso, reglas y transacciones (IL2).
- **Inyección de dependencias por constructor:** favorece pruebas con Mockito.
- **Manejo centralizado de excepciones:** unifica las respuestas de error.
- **SOLID:** se aplica sin crear abstracciones que no resuelvan una necesidad real.
- **KISS:** no se incorporan CQRS, event sourcing, mensajería, MapStruct, paginación ni frameworks adicionales.

## 17. Decisiones de la Etapa 0 y riesgos

| ID | Decisión definitiva | Motivo |
|---|---|---|
| **AD-001** | Monolito por capas. | Cumple el encargo y reduce complejidad. |
| **AD-002** | MySQL como única base de datos, configurada por propiedades y variables de entorno. | Integridad referencial y requisito de IL3. |
| **AD-003** | Sin seguridad, roles ni MongoDB. | El enunciado no los pide. |
| **AD-004** | `Album` 1—N `Sticker` con único `(albumId, number)`; cantidad en la lámina. | Modelo mínimo que permite faltantes y repetidas. |
| **AD-005** | Auditoría en MySQL con `changes JSON`, desde los services y en la misma transacción; consultable por API. | Trazabilidad detallada sin infraestructura adicional. |
| **AD-006** | Eliminación física; la auditoría permanece sin FK. | Conserva la evidencia histórica. |
| **AD-007** | Carga por lote parcial por elemento y transaccional. | Cumple «listado de láminas» con motivos de rechazo. |
| **AD-008** | Fotos en disco local con solo el nombre en la base. | Simple y suficiente para el enunciado. |
| **AD-009** | Sin Swagger, sin H2, sin paginación, sin resumen de álbum. | KISS y menor riesgo de compatibilidad con Spring Boot 4. |
| **AD-010** | Pruebas unitarias, MVC e integración MySQL condicionada; Postman como evidencia. | Cubre el riesgo real y el requisito de captura por prueba. |

La Etapa 0 queda cerrada. Las dudas abiertas del `BRIEF.md` sección 12 no bloquean la Etapa 1.

### Riesgos académicos

| Riesgo | Consecuencia | Mitigación |
|---|---|---|
| Conexión MySQL o `pom.xml` con errores al revisar. | Pérdida del indicador de configuración (20 pts). | Verificar arranque limpio y capturar la conexión en la Etapa 1; no agregar dependencias sin uso. |
| Auditoría incompleta, sin cambios o fuera de la transacción. | Pérdida del indicador de validaciones y auditoría (20 pts). | `AuditService` en cada escritura, incluidas lote, foto y cascada; prueba de rollback. |
| Faltantes o repetidas mal calculados. | Incumplimiento de RF-011 y RF-012. | Pruebas unitarias con datos conocidos y capturas Postman con el mismo caso. |
| Falta de captura de alguna prueba. | Pérdida de puntos del informe. | Matriz de `PLAN.md` con una captura por ID y checklist de evidencia. |
| Incompatibilidad de alguna dependencia con Spring Boot 4. | Fallo de arranque o de pruebas. | Mantener las dependencias mínimas de Initializr y verificar `mvnw test` en cada etapa. |

La arquitectura queda deliberadamente acotada al alcance del BRIEF. Cualquier funcionalidad adicional requiere actualizar primero ambos documentos.
