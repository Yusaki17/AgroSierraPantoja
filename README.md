# AgroSierraPantoja Backend

## Primera parte
Aplicación Spring Boot 4.0.7 con Java 21, JPA, PostgreSQL, validación, seguridad y Flyway. Ya incluye autenticación JWT de una hora y privilegios almacenados en PostgreSQL. Ya permite consultar lotes con paginación, filtros y detalle. Incluye consulta y registro de labores; la corrección, eliminación y cierre de campaña siguen pendientes.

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

La protección de las rutas de lotes y labores está declarada. Las consultas de lotes y el login de Android están implementados; la consulta/creación de labores y RN-01 para registrar y RN-04 están implementadas. La corrección, eliminación y cierre de campaña con RN-02/RN-03 siguen pendientes. Un 403 prueba la barrera de permisos; no significa que el CRUD esté terminado.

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
El servicio asigna el identificador positivo, el responsable a partir del JWT y `pendiente=false`. El cliente no puede imponer otro responsable, un identificador provisional ni la marca pendiente. El cuerpo de respuesta tiene los ocho campos de `Labor` de Android. La fecha de labor es ISO `AAAA-MM-DD`; la fecha/hora real de registro se guarda internamente desde el reloj del servidor para aplicar después RN-02 sin depender de una fecha enviada por el cliente.

RN-01: campaña cerrada rechaza el registro con 409. RN-04: solo en fumigación, la cantidad no puede superar `dosisMaximaPorHectarea × hectareas`; el exceso devuelve 400 en `validationErrors.cantidad`. La comparación decimal acepta exactamente el límite sin errores de multiplicación binaria. Las cantidades deben ser positivas y finitas; lote, tipo, fecha y cantidad son obligatorios. La observación es opcional y admite hasta 2000 caracteres. Los errores de formato que identifican un campo, incluidos tipo y fecha, se devuelven también por campo.

La autorización vive en seguridad HTTP y en el servicio. No se comparan nombres de rol en controladores. El lote se bloquea dentro de la transacción de registro para coordinar esta regla con el futuro cierre de campaña. El administrador tiene lectura de labores pero no su creación.

Con `DATOS_PRUEBA=true` y los usuarios de prueba disponibles, si la tabla labores está vacía se cargan 20 registros históricos: cada lote abierto recibe tres; cada uno de los dos cerrados recibe una cosecha histórica. Hay lotes abiertos con cosecha y otros sin ella. Los cargadores de usuarios, lotes y labores se ejecutan en ese orden. Si ya hay labores se conservan, sin volver a cargar la semilla. No se habilitan estos datos de demostración al publicar en producción.

Prueba contra la base local de desarrollo, con backend, PostgreSQL y Docker Desktop encendidos:
```powershell
python scripts/probar_labores.py
```
El script incluye las pruebas anteriores de sesión y lotes. Crea tres registros temporales identificados por una marca aleatoria y elimina únicamente esos registros al finalizar mediante el contenedor PostgreSQL del proyecto. No usar este script contra una base de producción.

Esta parte no incluye todavía PUT, DELETE, cierre de campaña ni formularios de labores de Android. Los puertos y el código Android se conservan.

Resultado de esta etapa: 9 pruebas unitarias correctas (4 JWT y 5 de reglas de labor), más 72 comprobaciones HTTP reales (16 sesión, 24 lotes y 32 labores). Se comprobaron los límites de fumigación, campañas cerradas, permisos, responsable asignado desde JWT, fecha ISO, paginación/orden y mensajes por campo. Los registros temporales fueron eliminados; permanecen las 20 labores de demostración, también después de reiniciar. El backend temporal de prueba se detuvo al terminar y PostgreSQL permanece encendido.
