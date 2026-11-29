# AgroSierraPantoja Backend

## Primera parte
Aplicación Spring Boot 4.0.7 con Java 21, JPA, PostgreSQL, validación, seguridad y Flyway. Ya incluye autenticación JWT de una hora y privilegios almacenados en PostgreSQL. Ya permite consultar lotes con paginación, filtros y detalle. El CRUD de labores corresponde a la siguiente etapa.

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

No usar down -v para conservar datos. No contiene Dockerfile del backend. La migración V1 crea usuarios, roles y privilegios. La migración V2 crea lotes; las tablas de labores se añadirán con su CRUD.

## Segunda parte: sesión y permisos

`POST /api/v1/auth/login` recibe `{"usuario":"tecnico1","contrasena":"Agro2026*"}`.
Devuelve `token`, `usuario`, `rol` y `privilegios`. Usar el token en `Authorization: Bearer <token>`.
`GET /api/v1/usuarios/me` devuelve el usuario autenticado sin contraseña ni hash.

Las contraseñas se guardan con BCrypt. JWT firmado con clave secreta de configuración (no se sube a Git), ID en `sub`, privilegios y vencimiento de una hora; no hay refresh token. Los privilegios se releen de la base en cada solicitud para aplicar cambios inmediatamente.

Con `USUARIOS_PRUEBA=true` se crean, solo si no existen, `tecnico1`, `jefe1` y `admin`, contraseña de desarrollo `Agro2026*`. El archivo de ejemplo lo deja desactivado; el `.env` local lo activa para esta evaluación. No habilitar estas cuentas al publicar el servicio.

Errores de validación: 400 y `validationErrors`; credenciales incorrectas o JWT inválido/vencido: 401; privilegio insuficiente: 403. El cliente debe conservar su sesión ante un 403.

La protección de las rutas de lotes y labores está declarada. Las consultas de lotes y el login de Android están implementados; los controladores de labores y las reglas RN-01 a RN-04 siguen pendientes. Un 403 prueba la barrera de permisos; no significa que el CRUD esté terminado.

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

La migración V2 mantiene V1 intacta. Con `DATOS_PRUEBA=true` se cargan ocho lotes de desarrollo en Chicama, Moche y Virú, con dos campañas cerradas. El cargador omite códigos existentes, sin reemplazar sus datos. `.env.example` deja esta carga desactivada; el `.env` local la habilita para la evaluación. Los nombres de los lotes son datos de demostración. Las veinte labores del anexo se incorporarán en la etapa de labores.

Verificación con backend y PostgreSQL encendidos, y los datos de prueba habilitados:
```powershell
python scripts/probar_lotes.py
```
Este script también ejecuta las comprobaciones de sesión. Resultado: 24 comprobaciones HTTP de lotes y 16 de sesión correctas contra PostgreSQL real, además de las 4 pruebas JWT de Maven. Se verificaron paginación sin duplicados, filtros combinados, detalle, campos del contrato, permisos de lectura de los tres roles y errores 400/401/404.

Android no se modifica en esta etapa. Su padrón observable con SQLDelight se conectará en la siguiente parte. El backend temporal de prueba se detuvo al finalizar; PostgreSQL permanece encendido.
