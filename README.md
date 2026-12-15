# Laminas

API REST para gestionar álbumes de láminas y las láminas que reúne un coleccionista. Informa qué números faltan y cuáles están repetidos, y deja auditoría de cada cambio. No tiene frontend ni autenticación.

- Java 21
- Spring Boot 4.0.10
- Maven
- MySQL 8, base `laminas`

## Requisitos

- JDK 21
- MySQL en local, con permiso para crear la base si se usa el `DB_URL` por defecto
- Variables de entorno `DB_USERNAME` y `DB_PASSWORD`. No tienen valor por defecto y no se versionan

## Base de datos

```sql
CREATE DATABASE laminas CHARACTER SET utf8mb4;
```

Con el `DB_URL` por defecto la base también se crea al arrancar (`createDatabaseIfNotExist=true`), si el usuario de MySQL tiene permiso para hacerlo.

## Variables de entorno

| Variable | Uso | Por defecto |
|---|---|---|
| `DB_URL` | URL JDBC | `jdbc:mysql://localhost:3306/laminas?createDatabaseIfNotExist=true` |
| `DB_USERNAME` | Usuario de MySQL | ninguno |
| `DB_PASSWORD` | Contraseña de MySQL | ninguno |
| `UPLOADS_DIR` | Carpeta de fotos | `uploads` |

PowerShell:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/laminas?createDatabaseIfNotExist=true"
$env:DB_USERNAME = "tu_usuario"
$env:DB_PASSWORD = "tu_contraseña"
.\mvnw.cmd spring-boot:run
```

cmd.exe:

```bat
set DB_USERNAME=tu_usuario
set DB_PASSWORD=tu_contraseña
mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080`. Al arrancar, Hibernate crea o actualiza las tablas (`ddl-auto=update`). No hay migraciones ni datos de ejemplo: los datos de demostración se cargan por la API para que queden auditados.

## Pruebas

```bat
mvnw.cmd test
```

Las pruebas de integración y la de contexto se omiten si faltan `DB_URL`, `DB_USERNAME` o `DB_PASSWORD`. Con las tres variables definidas se ejecutan contra la MySQL local y borran los datos que crean. La carpeta `uploads/` no se versiona.

## Colección Postman

Importar `postman/Laminas.postman_collection.json`. La variable `baseUrl` es `http://localhost:8080/api/v1`. Al empezar, la colección guarda `runId` (marca de tiempo) y lo agrega a cada nombre de álbum, así se puede volver a ejecutar sobre una base que ya tiene datos.

Ejecutar la colección en orden. `T-11` va después de las pruebas de láminas del álbum A: si se borrara el álbum antes, `T-12` a `T-29` no tendrían datos. `T-24` y `T-27` piden elegir un archivo (`postman/pixel.png` y `postman/not-image.txt`). `T-28` pide un archivo de más de 5 MB, que no se versiona. `T-46` es una prueba de integración, no una petición HTTP. `T-48` a `T-53` cubren el tope de láminas, el tope de cantidad, la suma del lote y los códigos 404, 405 y 415.

## Contrato común

Base: `/api/v1`. Las respuestas de éxito son JSON, salvo la descarga de una foto. Las fechas de calendario usan `YYYY-MM-DD`. Los instantes usan ISO-8601 en UTC.

El header `X-User` es opcional y no autentica. Si viene, se guarda como actor de la auditoría (máximo 100 caracteres). Si falta o está en blanco, el actor es `system`.

Error uniforme:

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

| Situación | Código |
|---|---:|
| Operación válida | 200, 201 o 204 |
| Dato inválido, JSON mal formado, enum inválido, número fuera de rango, cantidad negativa o mayor que 999, total de láminas mayor que 10.000, tipo incoherente, parte `file` ausente, filtro inválido | 400 |
| Álbum, lámina, foto o ruta inexistente | 404 |
| Método HTTP no permitido | 405 |
| Nombre de álbum repetido, número de lámina repetido, total por debajo del mayor número, tipo de álbum incompatible | 409 |
| Foto de más de 5 MB | 413 |
| Foto que no es JPG ni PNG, o `Content-Type` no soportado | 415 |
| Error inesperado, sin detalles internos | 500 |

Un listado vacío responde 200 con una lista vacía, no 404.

## Álbumes

### `POST /api/v1/albums`

Crea un álbum. `201 Created` y cabecera `Location`.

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

`name` es obligatorio, único sin distinguir mayúsculas y de hasta 150 caracteres. `description` hasta 500. `coverImageUrl` hasta 255. `releaseDate` obligatoria y no futura. `stickerType`: `NORMAL`, `SHINY`, `SPECIAL` o `MIXED`. `totalStickers` es mayor que 0 y no supera 10.000. `description` y `coverImageUrl` son opcionales.

Respuesta: `id`, `name`, `description`, `coverImageUrl`, `releaseDate`, `stickerType`, `totalStickers`, `createdAt`, `updatedAt`.

### `GET /api/v1/albums`

`200` con la lista de álbumes ordenada por `id`.

### `GET /api/v1/albums/{id}`

`200` con un álbum. `404` si no existe.

### `PUT /api/v1/albums/{id}`

Reemplaza el álbum con el mismo cuerpo que el alta. `200` con el álbum actualizado.

Además del alta: no se puede bajar `totalStickers` por debajo del mayor número de lámina ya registrado (`409`), ni cambiar a un tipo distinto de `MIXED` si hay láminas de otro tipo (`409`). Si ningún valor cambia, no se escribe auditoría.

### `DELETE /api/v1/albums/{id}`

`204`. Borra el álbum, sus láminas y, al confirmar, las fotos de esas láminas. La auditoría queda.

## Láminas

### `POST /api/v1/albums/{albumId}/stickers`

Crea una lámina. `201`.

```json
{
  "number": 5,
  "name": "Jugador 5",
  "type": "NORMAL",
  "quantity": 1
}
```

`number` entre 1 y el total del álbum, único en ese álbum. `name` obligatorio, hasta 150. `type`: `NORMAL`, `SHINY` o `SPECIAL`. Si el álbum no es `MIXED`, el tipo debe coincidir (`400`). `quantity` opcional, por defecto 0, no puede ser negativa y no puede superar 999 (`400`). Cantidad 0 deja la lámina registrada y faltante. `404` si el álbum no existe. `409` si el número ya existe.

Respuesta: `id`, `albumId`, `number`, `name`, `type`, `quantity`, `hasPhoto`, `photoUrl`, `createdAt`, `updatedAt`. `photoUrl` es `/api/v1/stickers/{id}/photo` o `null`. Nunca es una ruta del disco.

### `GET /api/v1/albums/{albumId}/stickers`

`200` con las láminas del álbum ordenadas por `number`. `404` si el álbum no existe.

### `GET /api/v1/stickers/{id}`

`200` con una lámina. `404` si no existe.

### `PUT /api/v1/stickers/{id}`

Mismo cuerpo que el alta. Si `quantity` no viene, se conserva la actual. Valen las mismas reglas de número, tipo y cantidad. `409` si el número nuevo ya lo usa otra lámina del álbum.

### `DELETE /api/v1/stickers/{id}`

`204`. Borra la lámina y, al confirmar, su foto.

### `POST /api/v1/stickers/{id}/photo`

`multipart/form-data` con la parte `file`. JPG o PNG, máximo 5 MB. Se comprueban extensión, `Content-Type` y la firma del archivo. El nombre guardado se genera; el nombre original no se usa como ruta. Subir otra foto reemplaza la anterior. `200` con la lámina y `hasPhoto` en `true`.

`400` si falta la parte `file`. `413` si supera 5 MB. `415` si no es JPG o PNG. `404` si la lámina no existe.

### `GET /api/v1/stickers/{id}/photo`

`200` con los bytes y `Content-Type` `image/jpeg` o `image/png`. `404` si la lámina no tiene foto o el archivo ya no está.

## Carga por lote, faltantes y repetidas

### `POST /api/v1/albums/{albumId}/stickers/batch`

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

La lista es obligatoria, no vacía y de hasta 500 elementos. Cada elemento se valida solo. Los válidos se aplican en una transacción; los inválidos vuelven en `rejections` y no frenan al resto. Si el número ya existe, se suma la cantidad (por defecto 1). Si no existe, se crea con nombre `Lámina {número}` y el tipo del álbum, o `NORMAL` si el álbum es `MIXED`. Un número repetido dentro del lote se aplica en orden. La cantidad de una lámina no puede superar 999: si un elemento, solo o sumado a lo ya acumulado, se pasa de 999, ese elemento se rechaza y los demás se aplican. Una lámina creada en el lote cuenta solo como creada aunque vuelva a aparecer. Cada lámina creada o modificada deja un único registro de auditoría, del estado inicial al final.

`200`:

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

En el ejemplo, el 5 queda con cantidad 3 y el 7 se crea con cantidad 1. `400` si la lista está vacía o supera 500. `404` si el álbum no existe.

### `GET /api/v1/albums/{albumId}/stickers/missing`

Un número entre 1 y el total falta si no tiene lámina o si su cantidad es 0. `name` es `null` cuando no hay registro.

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

### `GET /api/v1/albums/{albumId}/stickers/duplicates`

Una lámina está repetida si su cantidad es mayor que 1. `duplicates` es `quantity - 1`.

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

`duplicateTypes` es la cantidad de números distintos. `totalDuplicates` es la suma de copias sobrantes. Sin repetidas, `duplicates` es `[]` y los totales son 0.

## Auditoría

### `GET /api/v1/audit-records`

Solo lectura. Orden: `occurredAt` descendente y, a igualdad, `id` descendente.

Filtros opcionales: `entityName` (`Album` o `Sticker`), `entityId`, `action` (`CREATE`, `UPDATE`, `DELETE`), `from` y `to` (ISO-8601 UTC). Si `from` es posterior a `to`, o `action` no es una acción conocida, responde `400`.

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

Cada alta, modificación y baja de álbum o lámina escribe un registro en la misma transacción. Si la auditoría falla, la operación se revierte. Una actualización sin cambios no genera registro. En un alta, `before` es `null`. En una baja, `after` es `null`. En una modificación solo van los campos que cambiaron. Borrar un álbum registra una baja por cada lámina y otra por el álbum. Los registros no se borran con las entidades.
