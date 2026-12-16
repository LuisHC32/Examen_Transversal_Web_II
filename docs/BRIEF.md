# BRIEF — Laminas

## 1. Identificación del proyecto

- **Nombre:** Laminas (Sistema de Gestión de Coleccionistas de Láminas).
- **Tipo:** Proyecto Final de Desarrollo Web II.
- **Propósito:** gestionar álbumes de láminas y las láminas que reúne un coleccionista, con listados de láminas faltantes y repetidas, validaciones, auditoría de cambios, documentación de la API y pruebas.
- **Producto:** API REST demostrable mediante Postman, sin frontend ni vistas web.
- **Línea base implementada:** Spring Boot `4.0.10`, Java `21` y Maven, igual que el proyecto anterior (PractiGest). El proyecto se generó con Spring Initializr en la Etapa 1 y se completó conforme a las etapas de este documento.
- **Nombres técnicos:** base de datos `laminas`, paquete raíz `com.laminas`, clase de arranque `LaminasApplication`.

## 2. Contexto y problemática

Un coleccionista de láminas necesita saber qué láminas de cada álbum ya tiene, cuáles le faltan y cuáles tiene repetidas (para intercambiarlas). Registrar las láminas una por una es lento. La solución debe permitir administrar álbumes y láminas, cargar muchas láminas de una vez, consultar faltantes y repetidas con su cantidad, y dejar trazabilidad de cada cambio hecho en la base de datos.

## 3. Objetivo general

Desarrollar una API REST monolítica por capas, con Spring Boot, Maven y MySQL, que permita gestionar álbumes y láminas de colección, entregar los listados de faltantes y repetidas, aplicar validaciones de integridad y registrar una auditoría detallada de los cambios en la base de datos.

## 4. Objetivos específicos

1. Crear el proyecto Maven con Spring Initializr y conectarlo a MySQL mediante archivos de propiedades, con las dependencias necesarias en `pom.xml`.
2. Modelar las entidades `Album` y `Sticker` (lámina) con sus relaciones e integridad referencial.
3. Implementar el CRUD completo de álbumes y de láminas mediante una API REST versionada.
4. Permitir cargar de forma opcional una foto por lámina.
5. Permitir ingresar un listado de láminas en una sola solicitud (carga por lote).
6. Devolver el listado de láminas faltantes y el de láminas repetidas, con la cantidad de repetidas de cada una.
7. Aplicar Jakarta Bean Validation, reglas de negocio en los servicios y manejo centralizado de excepciones.
8. Registrar auditoría de creación, modificación y eliminación, con usuario, fecha y cambios, consultable por API.
9. Documentar los métodos de la API (request, response y datos para consumirla) y probar todos los endpoints con Postman y pruebas automatizadas, con evidencia para el informe.

## 5. Alcance y exclusiones

### Incluido

- API REST para álbumes y láminas bajo `/api/v1`.
- CRUD de álbumes y CRUD de láminas.
- Carga opcional de una foto por lámina.
- Carga por lote de láminas.
- Listados de láminas faltantes y repetidas de un álbum.
- MySQL como única base de datos, con acceso mediante Spring Data JPA e Hibernate.
- Validaciones, reglas de negocio, transacciones, auditoría y excepciones centralizadas.
- Consulta de la auditoría por API (necesaria para demostrar el indicador de auditoría).
- Documentación de la API en `README.md`, Javadoc, colección Postman y pruebas automatizadas esenciales.

### Excluido

- Frontend, vistas web y aplicaciones cliente propias.
- **Spring Security, autenticación, autorización y roles.** El enunciado no los pide; la API es abierta.
- **MongoDB y cualquier base no relacional.** El enunciado no lo pide.
- Usuarios, cuentas o una entidad «coleccionista»; se asume un coleccionista implícito por cada álbum (ver `12).
- Intercambio de láminas entre coleccionistas, reportes, notificaciones, paginación, filtros avanzados y administración de usuarios.
- Microservicios, colas y almacenamiento de archivos en la nube.
- Docker y Docker Compose; el desarrollo usa la instalación local de MySQL.

## 6. Actores

| Actor | Capacidades dentro del alcance |
|---|---|
| **Cliente de la API** (Postman, evaluador, futuro frontend) | Ejecutar todas las operaciones de la API sin autenticarse. Puede informar quién actúa con el header opcional `X-User` para que quede en la auditoría. |
| **Sistema** | Validar, persistir en MySQL, auditar, almacenar fotos en disco local y gestionar errores. |

El header `X-User` **no autentica**: solo identifica al actor en la auditoría. Si falta, el actor es `system`.

## 7. Requerimientos funcionales

Los siguientes requerimientos son obligatorios según el enunciado y el alcance definido.

| ID | Requerimiento | Origen |
|---|---|---|
| **RF-001** | El sistema debe permitir crear álbumes con nombre, imagen, fecha de lanzamiento, tipo de láminas y total de láminas. | Enunciado, punto 2 |
| **RF-002** | El sistema debe permitir listar álbumes y consultar el detalle de uno. | Enunciado, punto 2 |
| **RF-003** | El sistema debe permitir actualizar un álbum. | Enunciado, punto 2 |
| **RF-004** | El sistema debe permitir eliminar un álbum junto con sus láminas. | Enunciado, punto 2 |
| **RF-005** | El sistema debe permitir crear una lámina dentro de un álbum, con número, nombre, tipo y cantidad. | Enunciado, punto 2 |
| **RF-006** | El sistema debe permitir listar las láminas de un álbum y consultar el detalle de una lámina. | Enunciado, punto 2 |
| **RF-007** | El sistema debe permitir actualizar una lámina. | Enunciado, punto 2 |
| **RF-008** | El sistema debe permitir eliminar una lámina. | Enunciado, punto 2 |
| **RF-009** | El sistema debe permitir cargar de forma opcional una foto por lámina y descargarla. | Enunciado, punto 2 |
| **RF-010** | El sistema debe permitir ingresar un listado de láminas en una sola solicitud, creando las nuevas y sumando cantidad a las existentes. | Enunciado, punto 3 |
| **RF-011** | El sistema debe devolver el listado de láminas faltantes de un álbum. | Enunciado, punto 3 |
| **RF-012** | El sistema debe devolver el listado de láminas repetidas de un álbum, con la cantidad de repetidas de cada una. | Enunciado, punto 3 |
| **RF-013** | El sistema debe validar los datos de entrada y aplicar las reglas de negocio y de integridad. | Rúbrica (validaciones) |
| **RF-014** | El sistema debe registrar auditoría de creación, modificación y eliminación, con actor, fecha y cambios. | Rúbrica (auditoría) |
| **RF-015** | El sistema debe permitir consultar la auditoría por API, con filtros por entidad, identificador, acción y rango de fechas. | Rúbrica (auditoría en tiempo real) |
| **RF-016** | El proyecto debe documentar cada método de la API con request, response y datos para consumirla. | Enunciado, punto 4 |

## 8. Requerimientos no funcionales

La clasificación distingue obligaciones académicas de decisiones técnicas propuestas para implementarlas.

| ID | Requerimiento | Clasificación |
|---|---|---|
| **RNF-001** | La solución debe exponerse como API REST con Spring Boot y no debe incluir frontend ni vistas web. | Obligatorio académico |
| **RNF-002** | La aplicación debe usar una arquitectura monolítica por capas con Controller, Service, Repository, Entity y DTO. | Obligatorio académico (IL4) |
| **RNF-003** | La información debe persistirse en MySQL mediante Spring Data JPA e Hibernate. | Obligatorio académico |
| **RNF-004** | La conexión con MySQL debe configurarse mediante archivos de propiedades, con las credenciales en variables de entorno y sin credenciales en el código. | Obligatorio académico (IL3) |
| **RNF-005** | Las entradas deben validarse con Jakarta Bean Validation y las reglas que requieren consultas deben validarse en el servicio. | Obligatorio académico (IL2) |
| **RNF-006** | Las operaciones de escritura deben usar límites transaccionales, y la auditoría debe confirmarse o revertirse junto con la operación. | Obligatorio académico |
| **RNF-007** | Los errores deben responder con un formato JSON uniforme y códigos HTTP correctos. | Decisión técnica |
| **RNF-008** | Todos los endpoints deben probarse y la lógica de negocio debe verificarse, con captura de pantalla de cada prueba en el informe. | Obligatorio académico |
| **RNF-009** | El código debe tener Javadoc en controllers y services y comentarios en la lógica no obvia; la documentación técnica debe mantenerse organizada. | Obligatorio académico (informe y documentación) |
| **RNF-010** | La API debe estar versionada bajo `/api/v1`. | Decisión técnica |

No se agregan requisitos de disponibilidad, escalabilidad, rendimiento empresarial, seguridad, notificaciones o integración externa.

## 9. Reglas de negocio

### 9.1 Reglas de integridad del dominio

| ID | Regla |
|---|---|
| **RN-001** | El nombre del álbum es obligatorio y único (sin distinguir mayúsculas). |
| **RN-002** | La fecha de lanzamiento del álbum no puede ser futura. |
| **RN-003** | El total de láminas del álbum debe ser mayor que 0 y no puede superar 10.000. Por encima de ese tope, el listado de faltantes recorrería números suficientes para agotar la memoria. |
| **RN-004** | El número de una lámina debe estar entre 1 y el total de láminas de su álbum. |
| **RN-005** | No pueden existir dos láminas con el mismo número en el mismo álbum. |
| **RN-006** | La cantidad de una lámina no puede ser negativa ni superar 999. Una lámina con cantidad 0 está registrada pero cuenta como faltante. |
| **RN-007** | Si el tipo del álbum no es `MIXED`, el tipo de cada lámina debe ser el mismo del álbum. |
| **RN-008** | No se puede reducir el total de láminas de un álbum por debajo del mayor número de lámina ya registrado. |
| **RN-009** | No se puede cambiar el tipo de un álbum a uno distinto de `MIXED` si tiene láminas de otro tipo. |
| **RN-010** | Una lámina pertenece siempre a un álbum existente. Al eliminar un álbum se eliminan sus láminas. |

### 9.2 Reglas de las funcionalidades especiales

| ID | Regla |
|---|---|
| **RN-011** | Carga por lote: cada elemento se valida por separado. Los válidos se aplican en una sola transacción; los inválidos se devuelven como rechazados con su motivo y no impiden aplicar los válidos. |
| **RN-012** | Carga por lote: si la lámina ya existe en el álbum, su cantidad aumenta en la cantidad del elemento (por defecto 1); si no existe, se crea. Un número repetido dentro del mismo lote se aplica en orden. Si la suma superaría 999, o desbordaría el entero, ese elemento se rechaza con motivo y no se aplica; el resto del lote sí. |
| **RN-013** | Una lámina es **faltante** si su número entre 1 y el total del álbum no tiene registro o su cantidad es 0. |
| **RN-014** | Una lámina es **repetida** si su cantidad es mayor que 1. La cantidad de repetidas es `quantity − 1`. |
| **RN-015** | La foto de una lámina es opcional, debe ser JPG o PNG y no puede superar 5 MB. Subir una nueva reemplaza la anterior. |

### 9.3 Reglas de auditoría

| ID | Regla |
|---|---|
| **RN-016** | Toda creación, modificación y eliminación de álbumes y láminas, incluida la carga por lote, la subida de foto y la eliminación en cascada, genera un `AuditRecord` con actor, fecha, acción, entidad y cambios. |
| **RN-017** | El `AuditRecord` se guarda en la misma transacción que la operación; si falla uno, se revierte el otro. |
| **RN-018** | Una actualización que no cambia ningún valor no genera `AuditRecord`. |

### 9.4 Reglas operativas cerradas

No se agregan reglas fuera del enunciado y la rúbrica. Como decisiones operativas mínimas:

- Los nombres de lámina no son únicos; lo único por álbum es el número.
- `DELETE` elimina físicamente; los `AuditRecord` permanecen en MySQL porque no tienen clave foránea a las entidades auditadas.
- La auditoría se conserva sin plazo de retención definido.
- El archivo de foto se elimina del disco cuando se elimina su lámina o su álbum, o cuando se reemplaza.

## 10. Requerimientos técnicos

### 10.1 Obligatorios por el enunciado

- Proyecto Maven creado con Spring Initializr, con Spring Boot.
- Conexión a MySQL y dependencias de Spring Data JPA y MySQL en `pom.xml`.
- Entidades de álbum y lámina con campos como nombre, imagen, fecha de lanzamiento y tipo de láminas.
- API REST con CRUD de álbumes y láminas, y carga opcional de una foto por lámina.
- Carga de un listado de láminas, y listados de faltantes y repetidas con cantidad.
- Documentación sencilla de los métodos de la API: request, response y datos para consumirla.
- Pruebas de todos los endpoints y de la lógica de negocio, con captura de pantalla de cada prueba.

### 10.2 Línea base prevista

- Spring Boot `4.0.10` y Java `21` como en PractiGest. Si Spring Initializr no ofrece `4.0.10`, usar la versión `4.0.x` estable más reciente y registrarla en `MEMORY.md`.
- Dependencias de Initializr: Spring Web, Spring Data JPA, MySQL Driver, Validation y Lombok (opcional). Más los starters de prueba que Initializr genere.
- `application.properties` con la conexión MySQL mediante `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`, `spring.jpa.hibernate.ddl-auto=update`, `spring.jpa.open-in-view=false`, límites multipart de 5 MB y la carpeta de fotos `app.uploads.dir`.
- No se declara Spring Security ni MongoDB.

### 10.3 Decisiones técnicas de la Etapa 0

- Código, clases, campos y endpoints en inglés; documentación y mensajes de error de la API en español.
- Auditoría explícita desde los services mediante `AuditService`, dentro de la transacción, en lugar de listeners JPA, para controlar el contenido de `changes`.
- `AuditRecord.changes` como columna JSON de MySQL con elementos `field`, `before` y `after`.
- Actor de la auditoría tomado del header opcional `X-User` (por defecto `system`); no es autenticación.
- Fotos guardadas en una carpeta local configurable (`UPLOADS_DIR`, por defecto `uploads`), fuera del control de versiones; en la base solo se guarda el nombre del archivo.
- Sin paginación ni filtros en los listados de álbumes y láminas (KISS).
- Sin Swagger ni OpenAPI: la documentación de la API vive en `README.md` (ver `12).
- Pruebas: unitarias con Mockito, MVC con MockMvc e integraciones contra MySQL local condicionadas por variables de entorno, igual que en PractiGest.
- MySQL local con base `laminas` y variables de entorno; sin Docker ni Docker Compose.

Estas decisiones cierran la Etapa 0 y no agregan funcionalidades al alcance.

## 11. Criterios generales de aceptación

- El proyecto compila y arranca con `mvnw spring-boot:run` contra MySQL local sin errores, con la base `laminas` y las tres variables de entorno.
- Las tablas se crean automáticamente y el `pom.xml` contiene exactamente las dependencias necesarias.
- Todos los endpoints del CRUD de álbumes y láminas responden con los códigos documentados.
- La foto de una lámina se puede subir y descargar; un archivo que no es JPG/PNG o que supera 5 MB se rechaza.
- La carga por lote crea y suma cantidades, y devuelve el resumen con creadas, actualizadas y rechazadas con motivo.
- Los listados de faltantes y repetidas coinciden con los datos registrados, y las repetidas indican su cantidad.
- Las solicitudes con campos inválidos o que rompen reglas de negocio son rechazadas con errores controlados y uniformes.
- Cada creación, modificación y eliminación deja un `AuditRecord` con actor, fecha y cambios, y es consultable por API.
- Un fallo al guardar la auditoría revierte la operación principal.
- Cada endpoint tiene al menos una prueba positiva y una negativa, con evidencia (captura) para el informe.
- El README documenta todos los métodos con request, response y ejemplos.
- Las credenciales no aparecen en el repositorio.

## 12. Supuestos y dudas abiertas

### Supuestos cerrados

- Existe un único coleccionista implícito por álbum: la cantidad de cada lámina vive en `Sticker.quantity`. No hay entidad de coleccionista ni de usuario porque el enunciado solo pide álbum y lámina.
- Quien clona el repositorio dispone de MySQL local y crea la base `laminas`; las variables `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` son propias de cada instalación y no se versionan.
- La documentación de la API se entrega en `README.md` y en la colección Postman; no se usa Swagger.
- Los campos, tipos, cardinalidades, endpoints, códigos HTTP y pruebas mínimas quedan definidos en `docs/ARCHITECTURE.md` y `docs/PLAN.md`.
- Los datos de demostración se cargan por API (carga por lote desde Postman) para que generen auditoría; no hay `script.sql` de datos.

### Dudas para confirmar con el docente o con Luis

1. ¿El enunciado exige una entidad de coleccionista o usuario? Mientras no se confirme, no se crea.
2. ¿Se espera Swagger/OpenAPI como «documentación sencilla»? Se asume que `README.md` y Postman bastan. Agregarlo implicaría verificar la compatibilidad de springdoc con Spring Boot 4.
3. ¿Debe existir un resumen del álbum (porcentaje de avance)? No está en el enunciado y no se incluye.
4. ¿Se prefiere H2 para que `mvn test` corra sin MySQL? Se descartó para mantener la convención de PractiGest y evitar diferencias con la columna JSON.

## 13. Entregables esperados

- Proyecto Spring Boot Maven con API REST funcional.
- Modelo JPA con entidades, relaciones e integridad referencial.
- Persistencia en MySQL configurada por archivos de propiedades.
- Capas Controller, Service, Repository, Entity y DTO.
- Validaciones, reglas de negocio, transacciones, auditoría y manejo centralizado de excepciones.
- Documentación de la API (`README.md`) y colección Postman.
- Pruebas automatizadas esenciales y pruebas funcionales en Postman con captura de cada una.
- Informe con la evidencia, siguiendo la estructura de `docs/PLAN.md`.

## 14. Rúbrica y meta

La meta es el nivel **Sobresaliente** en todos los indicadores (total 100 puntos).

| Indicador | Puntos | Qué debe cumplirse para Sobresaliente |
|---|---:|---|
| Configuración y conexión BD (IL1) | 20 | Proyecto y conexión MySQL sin errores; dependencias correctas. |
| Modelo de datos y API REST de álbumes (IL3: conectar bases relacionales usando archivos de propiedades) | 25 | Entidades y API bien diseñadas; CRUD completo y eficiente. |
| Funcionalidades especiales de láminas (IL4: repositorios CRUD con separación de lógica de negocio y acceso a datos) | 25 | Carga por lote, faltantes y repetidas funcionando, con servicios y repositorios separados. |
| Validaciones de integridad y auditoría (IL2: Controllers y Services) | 20 | Validaciones avanzadas y auditoría detallada que rastrea cambios en tiempo real. |
| Calidad del informe y documentación del código | 10 | Informe claro con capturas de cada prueba; código documentado. |

El mapeo de cada indicador a su implementación está en `docs/ARCHITECTURE.md` (sección 14).

## 15. Decisiones de la Etapa 0

1. **Alcance:** solo álbum y lámina; sin seguridad, sin MongoDB, sin frontend, sin coleccionista como entidad.
2. **Contrato HTTP:** `/api/v1/albums`, `/api/v1/stickers` y `/api/v1/audit-records`, con DTOs, códigos HTTP estándar y errores uniformes definidos en `docs/ARCHITECTURE.md`.
3. **Modelo:** `Album` 1—N `Sticker`, con único `(album_id, number)` y `AuditRecord` independiente sin claves foráneas.
4. **Faltantes y repetidas:** definidas en RN-013 y RN-014; se calculan en el service a partir de las láminas registradas.
5. **Carga por lote:** parcial por elemento, aplicada en una sola transacción (RN-011 y RN-012).
6. **Auditoría:** MySQL, JSON `field/before/after`, misma transacción, actor por `X-User`, consultable por API.
7. **Eliminación:** física; la auditoría permanece.
8. **Fotos:** disco local, JPG/PNG, máximo 5 MB, solo el nombre del archivo en la base.
9. **Persistencia:** MySQL local, base `laminas`, variables de entorno, sin Docker.
10. **Pruebas:** unitarias, MVC e integración MySQL condicionada, más colección Postman con matriz del `PLAN.md`.

La Etapa 0 queda cerrada. Las dudas de la sección 12 no bloquean la Etapa 1.
