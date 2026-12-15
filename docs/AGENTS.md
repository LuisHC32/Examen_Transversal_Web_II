# AGENTS.md — Laminas

## 1. Fuente de verdad

Antes de modificar el proyecto, leer:

1. [`docs/BRIEF.md`](docs/BRIEF.md): alcance, requisitos y reglas de negocio.
2. [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md): arquitectura, modelo, endpoints, auditoría y decisiones técnicas.
3. [`docs/PLAN.md`](docs/PLAN.md): orden de implementación, matriz de pruebas, verificaciones y criterios de entrega.
4. [`MEMORY.md`](MEMORY.md): estado actual y decisiones registradas.

No duplicar esos documentos aquí. Si existe una contradicción, detener la implementación afectada, registrar la decisión y conservar el alcance más específico del enunciado. Las dudas abiertas del `BRIEF.md` sección 12 se resuelven con el supuesto por defecto hasta que el usuario indique lo contrario.

## 2. Alcance obligatorio

- API REST Spring Boot, sin frontend ni vistas.
- Monolito por capas: `Controller`, `Service`, `Repository`, `Entity` y `DTO`.
- MySQL como única base de datos del dominio y de la auditoría.
- Docker y Docker Compose no se usan.
- **No incorporar Spring Security, roles ni autenticación, ni MongoDB:** el enunciado no los pide.
- No incorporar entidad de coleccionista o usuario, resumen de avance, paginación, Swagger, microservicios, colas, reportes ni funcionalidades no aprobadas.

## 3. Convenciones de código

- Código, nombres de clases, métodos, variables, paquetes y endpoints en inglés (`Album`, `Sticker`, `AlbumService`, `StickerCollectionService`, `/api/v1/albums`).
- Documentación, Javadoc, comentarios técnicos y mensajes de error de la API en español.
- Paquete raíz `com.laminas`; clase de arranque `LaminasApplication`; base de datos `laminas`.
- Mantener la separación de capas definida en `ARCHITECTURE.md`.
- Los `Controller` reciben y devuelven DTOs; no exponer entidades JPA directamente ni rutas del servidor.
- Los `Controller` no usan repositorios ni contienen reglas de negocio ni cálculos.
- Los `Service` contienen casos de uso, reglas de negocio, cálculo de faltantes y repetidas, auditoría y límites transaccionales.
- Los `Repository` solo encapsulan persistencia y las consultas necesarias; no deben quedar repositorios ni consultas sin uso.
- DTOs como `record`; preferir inyección por constructor y clases pequeñas; evitar abstracciones sin uso concreto.
- Javadoc obligatorio en clases públicas de `controller` y `service`; comentarios solo en lógica no obvia.
- No introducir patrones, módulos o dependencias adicionales por anticipación.

## 4. Configuración y datos sensibles

- La conexión usa `application.properties` con `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` desde variables de entorno; `DB_USERNAME` y `DB_PASSWORD` no tienen valor por defecto.
- No incluir credenciales, contraseñas ni URLs con credenciales en código, pruebas, logs, colección Postman ni documentación versionada.
- Las fotos se guardan en `app.uploads.dir` (`UPLOADS_DIR`, por defecto `uploads`); la carpeta se ignora en Git.
- Nunca usar el nombre original del archivo subido como ruta; usar el nombre generado.

## 5. Persistencia, validación y auditoría

- Mantener las entidades y relaciones del modelo aprobado en MySQL; `ddl-auto=update` como estrategia local, sin migraciones.
- Validar DTOs con Jakarta Bean Validation y aplicar en el `Service` las reglas que requieren consultar datos (RN-001 a RN-015).
- Responder siempre con el `ErrorResponse` uniforme y los códigos de `ARCHITECTURE.md` sección 8; `400` para datos inválidos, `409` para conflictos con registros existentes.
- Usar `@Transactional` en toda escritura, incluidos carga por lote, foto y eliminación en cascada; consultas con `readOnly`.
- Toda creación, modificación y eliminación de `Album` y `Sticker` debe llamar a `AuditService` dentro de la misma transacción, con actor (header `X-User` o `system`), acción, entidad, identificador y `changes` (`field`, `before`, `after`).
- No guardar `AuditRecord` cuando una actualización no cambia valores.
- `AuditRecord` no tiene claves foráneas ni endpoints de escritura; solo se consulta con `GET /api/v1/audit-records`.
- El header `X-User` solo identifica; no es autenticación.

## 6. Flujo de trabajo

- Seguir las etapas y dependencias de `docs/PLAN.md`; no saltar una verificación para avanzar.
- Implementar cada operación de escritura junto con su validación y su auditoría.
- Mantener cada cambio pequeño, compilable y verificable.
- Actualizar las pruebas de todos los comportamientos afectados y la fila correspondiente de la matriz T-xx.
- No modificar dependencias o herramientas sin justificar la necesidad y verificar compatibilidad con Spring Boot del `pom.xml`.
- No crear archivos o endpoints fuera del alcance sin una decisión documentada en `BRIEF.md` y `ARCHITECTURE.md`.
- Al terminar una etapa, actualizar el estado real en `PLAN.md` y `MEMORY.md`, sin marcar como exitoso lo que no se ejecutó.

## 7. Verificación mínima

Antes de entregar un cambio:

- Ejecutar `mvnw test` (`mvnw.cmd test` en Windows) y registrar cuántas pruebas se omiten por variables de entorno ausentes.
- Probar el flujo modificado, incluidos los casos inválidos (`400`, `404`, `409`, `413`, `415` según corresponda).
- Verificar que la auditoría se genera en `CREATE`, `UPDATE` y `DELETE` y es consistente con las tablas de MySQL.
- Ejecutar los escenarios correspondientes de Postman cuando cambie la API.
- Confirmar que no se exponen secretos, rutas del servidor ni entidades persistentes directamente.
- Revisar que el cambio mantiene coherencia con `BRIEF.md`, `ARCHITECTURE.md` y `PLAN.md`.

## 8. Definición de terminado

Un cambio está terminado solo cuando:

- Cumple el requisito o etapa que lo motivó.
- Respeta las reglas de negocio, validaciones, auditoría y límites transaccionales.
- Tiene pruebas o evidencia funcional (captura de Postman con su ID de la matriz) proporcional al riesgo.
- Mantiene el proyecto compilable y organizado, con Javadoc en lo público de controllers y services.
- No agrega complejidad ni funcionalidades ajenas al proyecto académico.
