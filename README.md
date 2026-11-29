# AgroSierraPantoja Backend

## Primera parte
Aplicación Spring Boot 4.0.7 con Java 21, JPA, PostgreSQL, validación, seguridad y Flyway. La configuración deniega solicitudes con 401 hasta que se implemente JWT en la siguiente parte. No hay usuarios ni recursos REST de negocio aún.

Paquetes: `config`, `seguridad`, `dominio`, `repositorio`, `servicio`, `web/dto`. Se sigue PharmaSoft con Java; las reglas de negocio irán en servicio, nunca en los controladores. Los permisos se implementarán por privilegio y no por comparación de nombres de rol.

## Ejecutar
Abrir Docker Desktop. El archivo privado `.env` local ya tiene una clave aleatoria de desarrollo. No subirlo a Git. En otra PC copiar `.env.example` a `.env` y reemplazar la contraseña.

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

No usar down -v para conservar datos. No contiene Dockerfile del backend. Las migraciones de negocio y los usuarios del examen se añadirán junto con la autenticación y el CRUD.
