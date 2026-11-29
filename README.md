# AgroSierraPantoja Backend

## Primera parte
Aplicación Spring Boot 4.0.7 con Java 21, JPA, PostgreSQL, validación, seguridad y Flyway. Ya incluye autenticación JWT de una hora y privilegios almacenados en PostgreSQL. Ya permite consultar lotes con paginación, filtros y detalle. Incluye consulta, registro, corrección y eliminación de labores; el cierre de campaña con RN-03 también está implementado.

Paquetes: `config`, `seguridad`, `dominio`, `repositorio`, `servicio`, `web/dto`. Se sigue PharmaSoft con Java; las reglas de negocio irán en servicio, nunca en los controladores. Los permisos se comprueban por privilegio, sin comparar nombres de rol en los controladores.

## Ejecutar
Abrir Docker Desktop. El archivo privado `.env` local ya tiene una clave aleatoria de desarrollo. No subirlo a Git. En otra PC copiar `.env.example` a `.env`, reemplazar la contraseña y generar una clave JWT Base64 de al menos 32 bytes.

```powershell
docker compose up -d
.\mvnw.cmd spring-boot:run
```

Ejecutar desde esta carpeta para cargar `.env` tanto en Compose como en Spring. En IntelliJ usar Java 21 y esta carpeta como Working directory. No iniciar a la vez la misma aplicación desde terminal e IntelliJ.

URL: http://localhost:18091. PostgreSQL: localhost:5547, base agrosierra_pantoja, usuario agrosierra. El puerto interno del contenedor sigue siendo 5432, aislado del otro proyecto. Solo se dockeriza la base de datos.

```powershell
.\mvnw.cmd clean package
docker compose ps
docker compose down
```

No usar down -v para conservar datos. No contiene Dockerfile del backend. La migración V1 crea usuarios, roles y privilegios. La migración V2 crea lotes; la migración V3 crea labores con su responsable y fecha interna de registro.

## Segunda parte: sesión y permisos

`POST /api/v1/auth/login` recibe `{"usuario":"tecnico1","contrasena":"Agro2026*"}`.
Devuelve `token`, `usuario`, `rol` y `privilegios`. Usar el token en `Authorization: Bearer <token>`.
`GET /api/v1/usuarios/me` devuelve el usuario autenticado sin contraseña ni hash.

Las contraseñas se guardan con BCrypt. JWT firmado con clave secreta de configuración (no se sube a Git), ID en `sub`, privilegios y vencimiento de una hora; no hay refresh token. Los privilegios se releen de la base en cada solicitud para aplicar cambios inmediatamente.

Con `USUARIOS_PRUEBA=true` se crean, solo si no existen, `tecnico1`, `jefe1` y `admin`, contraseña de desarrollo `Agro2026*`. El archivo de ejemplo lo deja desactivado; el `.env` local lo activa para esta evaluación. No habilitar estas cuentas al publicar el servicio.

Errores de validación: 400 y `validationErrors`; credenciales incorrectas o JWT inválido/vencido: 401; privilegio insuficiente: 403. El cliente debe conservar su sesión ante un 403.

La protección de las rutas de lotes y labores está declarada. Las consultas de lotes y el login de Android están implementados; la consulta/creación de labores y RN-01 para registrar y RN-04 están implementadas. La corrección con RN-02 y la eliminación están implementadas. El cierre de campaña con RN-03 está implementado. La integración de los formularios y la cola offline de labores de Android sigue pendiente.

Verificación:
```powershell
.\mvnw.cmd test
# Con el backend y PostgreSQL encendidos, Python 3:
python scripts/probar_sesion.py
```

Resultado local: 4 pruebas unitarias de JWT y 16 comprobaciones HTTP correctas contra PostgreSQL real. Android no se modifica en esta parte.

## Tercera parte del backend: padrón de lotes

- `GET /api/v1/lotes`: página cero, tamaño 20 por defecto. Tamaño permitido: 1 a 100.
- Parámetros opcionales: `pagina`, `tamanio`, `valle` y `campaniaCerrada` (`true`/`false`). Los filtros se pueden combinar; valle ignora espacios externos y mayúsculas/minúsculas.
- `GET /api/v1/lotes/{id}`: detalle con los mismos ocho campos del modelo Android; devuelve 404 si no existe.
- Ambas consultas requieren JWT y el privilegio `LOTE_LEER`, tanto en seguridad HTTP como en el servicio. No se comparan nombres de rol en el controlador.

Ejemplo: `/api/v1/lotes?pagina=0&tamanio=3&valle=Moche&campaniaCerrada=false`.
El listado devuelve `contenido`, `pagina`, `tamanio`, `totalElementos`, `totalPaginas` y `ultima`. El orden por código e identificador es estable entre páginas. Los filtros y la paginación se ejecutan en PostgreSQL.

La migración V2 mantiene V1 intacta. Con `DATOS_PRUEBA=true` se cargan ocho lotes de desarrollo en Chicama, Moche y Virú, con dos campañas cerradas. El cargador omite códigos existentes, sin reemplazar sus datos. `.env.example` deja esta carga desactivada; el `.env` local la habilita para la evaluación. Los nombres de los lotes son datos de demostración. La etapa V3 incorpora las veinte labores históricas del anexo.

Verificación con backend y PostgreSQL encendidos, y los datos de prueba habilitados:
```powershell
python scripts/probar_lotes.py
```
Este script también ejecuta las comprobaciones de sesión. Resultado: 24 comprobaciones HTTP de lotes y 16 de sesión correctas contra PostgreSQL real, además de las 4 pruebas JWT de Maven. Se verificaron paginación sin duplicados, filtros combinados, detalle, campos del contrato, permisos de lectura de los tres roles y errores 400/401/404.

Android no se modifica en esta etapa. Su padrón observable con SQLDelight se conectará en la siguiente parte. El backend temporal de prueba se detuvo al finalizar; PostgreSQL permanece encendido.

## Registro y consulta de labores

`GET /api/v1/lotes/{loteId}/labores?pagina=0&tamanio=20` requiere `LABOR_LEER`. Usa el mismo envoltorio paginado del padrón, tamaño entre 1 y 100 y orden por fecha descendente e ID descendente en los empates. Un lote inexistente devuelve 404; uno existente sin labores devuelve una página vacía.

`POST /api/v1/labores` requiere `LABOR_CREAR` y devuelve 201. Ejemplo (usar un lote abierto obtenido del padrón):
```json
{"loteId":1,"tipo":"FUMIGACION","fecha":"2026-11-29","cantidad":1.0,"observacion":"Aplicación de prueba"}
```
El servicio asigna el identificador positivo, el responsable a partir del JWT y `pendiente=false`. El cliente no puede imponer otro responsable, un identificador provisional ni la marca pendiente. El cuerpo de respuesta tiene los ocho campos de `Labor` de Android. La fecha de labor es ISO `AAAA-MM-DD`; la fecha/hora real de registro se guarda internamente desde el reloj del servidor para aplicar RN-02 sin depender de una fecha enviada por el cliente.

RN-01: campaña cerrada rechaza el registro con 409. RN-04: solo en fumigación, la cantidad no puede superar `dosisMaximaPorHectarea × hectareas`; el exceso devuelve 400 en `validationErrors.cantidad`. La comparación decimal acepta exactamente el límite sin errores de multiplicación binaria. Las cantidades deben ser positivas y finitas; lote, tipo, fecha y cantidad son obligatorios. La observación es opcional y admite hasta 2000 caracteres. Los errores de formato que identifican un campo, incluidos tipo y fecha, se devuelven también por campo.

La autorización vive en seguridad HTTP y en el servicio. No se comparan nombres de rol en controladores. El lote se bloquea dentro de la transacción de registro para coordinar esta regla con el cierre de campaña. El administrador tiene lectura de labores pero no su creación.

Con `DATOS_PRUEBA=true` y los usuarios de prueba disponibles, si la tabla labores está vacía se cargan 20 registros históricos: cada lote abierto recibe tres; cada uno de los dos cerrados recibe una cosecha histórica. Hay lotes abiertos con cosecha y otros sin ella. Los cargadores de usuarios, lotes y labores se ejecutan en ese orden. Si ya hay labores se conservan, sin volver a cargar la semilla. No se habilitan estos datos de demostración al publicar en producción.

Prueba contra la base local de desarrollo, con backend, PostgreSQL y Docker Desktop encendidos:
```powershell
python scripts/probar_labores.py
```
El script incluye las pruebas anteriores de sesión y lotes. Crea tres registros temporales identificados por una marca aleatoria y elimina únicamente esos registros al finalizar mediante el contenedor PostgreSQL del proyecto. No usar este script contra una base de producción.

Los formularios y la sincronización de labores de Android siguen pendientes. Los puertos y el código Android se conservan.

Resultado de esta etapa: 9 pruebas unitarias correctas (4 JWT y 5 de reglas de labor), más 72 comprobaciones HTTP reales (16 sesión, 24 lotes y 32 labores). Se comprobaron los límites de fumigación, campañas cerradas, permisos, responsable asignado desde JWT, fecha ISO, paginación/orden y mensajes por campo. Los registros temporales fueron eliminados; permanecen las 20 labores de demostración, también después de reiniciar. El backend temporal de prueba se detuvo al terminar y PostgreSQL permanece encendido.

## Corrección y eliminación de labores

`PUT /api/v1/labores/{id}` requiere `LABOR_EDITAR` y devuelve 200 con la labor corregida. Recibe los campos editables:
```json
{"tipo":"RIEGO","fecha":"2026-11-29","cantidad":2.0,"observacion":"Dato corregido"}
```
El lote, el identificador, el responsable y la hora original de registro se conservan. La respuesta mantiene el contrato de ocho campos y `pendiente=false`. La campaña debe estar abierta y una fumigación corregida debe respetar su dosis máxima.

RN-02 se verifica en el servicio: una cuenta con alcance limitado puede corregir únicamente sus registros, hasta 24 horas inclusive desde el registro real del servidor. Después de ese límite recibe 403; también recibe 403 al intentar corregir una labor ajena. Cambiar la fecha de labor o incluir una supuesta nueva hora de registro en el JSON no extiende el plazo.

La migración V4 añade `roles.edicion_labores_global`: el jefe de campo tiene alcance global; el técnico mantiene alcance limitado. La operación exige `LABOR_EDITAR` antes de consultar el alcance configurado del rol. Se conserva la lista de privilegios del contrato. El alcance global permite corregir registros ajenos o antiguos; siguen vigentes la campaña abierta, las validaciones y el límite de dosis. Un rol adicional puede configurarse en la base sin introducir comparaciones de nombres en el controlador.

`DELETE /api/v1/labores/{id}` requiere `LABOR_ELIMINAR` y devuelve 204 sin cuerpo. El jefe de campo posee ese privilegio. Un identificador inexistente devuelve 404. Las respuestas 403 conservan la sesión.

Las escrituras toman primero el bloqueo del lote y después el de la labor dentro de una transacción. Esto coordina registro, corrección y eliminación con el cierre de campaña. No se modifica ninguna migración anterior.

Verificación en la base local de desarrollo (incluye las pruebas anteriores):
```powershell
python scripts/probar_correccion_labores.py
```
Este script crea un lote y labores temporales con marcas aleatorias exclusivas. Simula un registro de más de 24 horas y una campaña cerrada únicamente en esos datos. Al finalizar elimina sus registros temporales y conserva la semilla. Comprueba corrección propia, rechazo por autoría/plazo, alcance global, inmutabilidad de los datos de auditoría, validaciones, 204 sin cuerpo y 404 tras eliminar.

Resultado: 16 pruebas unitarias y 102 comprobaciones HTTP correctas (30 nuevas para corrección/eliminación). Android, los puertos y la lista pública de privilegios se conservan. El backend temporal se detuvo al terminar; PostgreSQL permanece encendido.

## Cierre de campaña

`POST /api/v1/lotes/{id}/cerrar-campania` exige `CAMPANIA_CERRAR` en seguridad HTTP y en el servicio. El jefe de campo posee ese privilegio. La operación no necesita un cuerpo JSON y devuelve 200 con el lote actualizado y `campaniaCerrada=true`.

RN-03 exige al menos una labor de tipo `COSECHA` persistida para ese lote. Si no existe, devuelve 409 y conserva la campaña abierta. Una campaña ya cerrada devuelve 409; un lote inexistente, 404. Un token ausente devuelve 401 y un usuario sin privilegio, 403.

El servicio bloquea el lote, consulta sus cosechas y cambia el estado en la misma transacción. Registro, corrección y eliminación usan ese bloqueo para coordinar escrituras concurrentes. Después del cierre, RN-01 rechaza nuevos registros y correcciones con 409. El estado actualizado se refleja en el detalle y en los filtros del padrón.

Pruebas de esta etapa (incluyen las anteriores y usan datos temporales exclusivos):
```powershell
python scripts/probar_cierre_campania.py
```
Se comprobaron permisos, rechazo sin cosecha, cierre con cosecha, persistencia del estado, filtros, segundo cierre, restricciones posteriores y una petición concurrente de registro. Si el registro completa antes del cierre puede devolver 201; si encuentra la campaña cerrada devuelve 409.

Resultado: 19 pruebas unitarias y 128 comprobaciones HTTP correctas, incluidas 26 nuevas de cierre. Los lotes y labores temporales se eliminaron. Android y los puertos se conservan; su interfaz de labores y cierre se conectará en las siguientes etapas. El backend temporal se detuvo al finalizar y PostgreSQL permanece encendido.

## Protección de reintentos para altas offline

`POST /api/v1/labores` acepta la cabecera opcional `Idempotency-Key`. Debe identificar una única intención de registro: se genera una clave distinta para cada labor nueva y se conserva la misma al reintentar esa alta. Admite de 1 a 100 letras, números, guiones o guiones bajos; un UUID es válido. El uso sin cabecera mantiene el comportamiento anterior.

La clave se vincula al usuario autenticado y a una huella SHA-256 de los datos originales normalizados. Repetir la misma clave con los mismos datos devuelve 201 con el mismo identificador y la representación actual de la labor. Una clave usada con otros datos devuelve 409. Dos usuarios pueden utilizar la misma clave para sus respectivas altas.

La migración V5 crea `solicitud_labor`. Labor y solicitud se guardan en la misma transacción; la unicidad por usuario/clave evita duplicados ante concurrencia. Los reintentos recuperan una creación confirmada aunque después se haya cerrado la campaña. Si la labor original fue eliminada, la solicitud histórica se conserva y el reintento devuelve 409, sin volver a crearla. Los permisos y las validaciones siguen siendo obligatorios.

Pruebas en la base local de desarrollo (incluyen las anteriores y limpian sus datos temporales):
```powershell
python scripts/probar_idempotencia.py
```
Se comprobaron repetición, cambio de datos, claves inválidas, separación por usuario, recuperación tras corrección/cierre, conservación tras eliminación y dos escenarios concurrentes. Resultado: 23 pruebas unitarias y 153 comprobaciones HTTP correctas, incluidas 25 nuevas de idempotencia.

Este ajuste es el requisito previo del envío offline de Android. El formulario y la cola móvil se implementarán en la siguiente etapa y deberán guardar la clave antes del primer envío. Android no se modifica en este commit. La configuración de puertos se conserva; el backend temporal de pruebas se detuvo al terminar y PostgreSQL permanece encendido.
