# AgroSierraPantoja Backend

## Primera parte
Aplicación Spring Boot 4.0.7 con Java 21, JPA, PostgreSQL, validación, seguridad y Flyway. Ya incluye autenticación JWT de una hora y privilegios almacenados en PostgreSQL. Las consultas de lotes y el CRUD de labores corresponden a la siguiente etapa.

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

No usar down -v para conservar datos. No contiene Dockerfile del backend. La migración V1 crea usuarios, roles y privilegios. Las tablas de lotes y labores se añadirán con el CRUD.

## Segunda parte: sesión y permisos

`POST /api/v1/auth/login` recibe `{"usuario":"tecnico1","contrasena":"Agro2026*"}`.
Devuelve `token`, `usuario`, `rol` y `privilegios`. Usar el token en `Authorization: Bearer <token>`.
`GET /api/v1/usuarios/me` devuelve el usuario autenticado sin contraseña ni hash.

Las contraseñas se guardan con BCrypt. JWT firmado con clave secreta de configuración (no se sube a Git), ID en `sub`, privilegios y vencimiento de una hora; no hay refresh token. Los privilegios se releen de la base en cada solicitud para aplicar cambios inmediatamente.

Con `USUARIOS_PRUEBA=true` se crean, solo si no existen, `tecnico1`, `jefe1` y `admin`, contraseña de desarrollo `Agro2026*`. El archivo de ejemplo lo deja desactivado; el `.env` local lo activa para esta evaluación. No habilitar estas cuentas al publicar el servicio.

Errores de validación: 400 y `validationErrors`; credenciales incorrectas o JWT inválido/vencido: 401; privilegio insuficiente: 403. El cliente debe conservar su sesión ante un 403.

La protección de las rutas de lotes y labores ya está declarada, pero todavía no existen sus controladores ni las reglas RN-01 a RN-04. Un 403 prueba la barrera de permisos; no significa que el CRUD esté terminado. Tampoco se ha conectado el login de Android.

Verificación:
```powershell
.\mvnw.cmd test
# Con el backend y PostgreSQL encendidos, Python 3:
python scripts/probar_sesion.py
```

Resultado local: 4 pruebas unitarias de JWT y 16 comprobaciones HTTP correctas contra PostgreSQL real. Android no se modifica en esta parte.
