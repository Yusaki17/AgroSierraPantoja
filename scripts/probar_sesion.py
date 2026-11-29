"""Pruebas HTTP locales de autenticación; no imprime tokens ni contraseñas."""
import json
import sys
from urllib.request import Request, urlopen
from urllib.error import HTTPError

base = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:18091/api/v1"
comprobaciones = 0

def pedir(ruta, estado, metodo="GET", datos=None, token=None, cabeceras_extra=None):
    global comprobaciones
    cabeceras = {"Content-Type": "application/json"}
    if token is not None:
        cabeceras["Authorization"] = "Bearer " + token
    cabeceras.update(cabeceras_extra or {})
    cuerpo = json.dumps(datos).encode() if datos is not None else None
    solicitud = Request(base + ruta, data=cuerpo, headers=cabeceras, method=metodo)
    try:
        respuesta = urlopen(solicitud, timeout=15)
    except HTTPError as error:
        respuesta = error
    with respuesta:
        contenido = respuesta.read()
        if respuesta.code == 204:
            assert contenido == b"", "Una respuesta 204 no debe contener cuerpo"
            resultado = None
        else:
            resultado = json.loads(contenido)
        assert respuesta.code == estado, (ruta, estado, respuesta.code, resultado)
        if estado >= 400:
            assert resultado["status"] == estado
            assert resultado["path"] == "/api/v1" + ruta.split("?")[0]
            assert {"timestamp", "error", "message", "validationErrors"} <= resultado.keys()
    comprobaciones += 1
    return resultado

pedir("/usuarios/me", 401)
pedir("/auth/login", 400, "POST", {})
pedir("/auth/login", 401, "POST", {"usuario": "tecnico1", "contrasena": "incorrecta"})
pedir("/auth/login", 401, "POST", {"usuario": "no-existe", "contrasena": "incorrecta"})
permisos = {
    "tecnico1": {"LOTE_LEER", "LABOR_LEER", "LABOR_CREAR", "LABOR_EDITAR"},
    "jefe1": {"LOTE_LEER", "LABOR_LEER", "LABOR_CREAR", "LABOR_EDITAR", "LABOR_ELIMINAR", "CAMPANIA_CERRAR"},
    "admin": {"LOTE_LEER", "LABOR_LEER", "USUARIO_GESTIONAR"}
}
sesiones = {}
for nombre, esperados in permisos.items():
    sesion = pedir("/auth/login", 200, "POST", {"usuario": nombre, "contrasena": "Agro2026*"})
    assert set(sesion["privilegios"]) == esperados
    perfil = pedir("/usuarios/me", 200, token=sesion["token"])
    assert perfil["usuario"] == nombre and set(perfil["privilegios"]) == esperados
    assert "contrasena" not in perfil
    sesiones[nombre] = sesion["token"]
pedir("/labores/1", 403, "DELETE", token=sesiones["tecnico1"])
pedir("/lotes/1/cerrar-campania", 403, "POST", token=sesiones["tecnico1"])
pedir("/labores", 403, "POST", {}, sesiones["admin"])
pedir("/usuarios/me", 200, token=sesiones["tecnico1"])
token = sesiones["tecnico1"]
posicion = token.rfind(".") + 1
alterado = token[:posicion] + ("B" if token[posicion] == "A" else "A") + token[posicion + 1:]
pedir("/usuarios/me", 401, token=alterado)
pedir("/usuarios/me", 401, token="no-es-un-jwt")
print(f"Correcto: {comprobaciones} comprobaciones HTTP contra PostgreSQL real.")
