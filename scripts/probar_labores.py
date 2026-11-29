"""Pruebas de labores en la base local de desarrollo; limpia solo sus registros temporales."""
import datetime
import secrets
import subprocess
import probar_lotes
import probar_sesion as api

inicial = api.comprobaciones
token = api.sesiones["tecnico1"]
marca = "prueba-http-" + secrets.token_hex(12)
lotes = api.pedir("/lotes", 200, token=token)["contenido"]
abierto = next(l for l in lotes if l["codigo"] == "CH-001")
cerrado = next(l for l in lotes if l["campaniaCerrada"])
lote_id = abierto["id"]
ruta = f"/lotes/{lote_id}/labores"
cuerpo = {"loteId": lote_id, "tipo": "RIEGO", "fecha": datetime.date.today().isoformat(),
          "cantidad": 1.0, "observacion": marca}

def pedir(ruta, estado=200, metodo="GET", datos=None, usuario="tecnico1"):
    return api.pedir(ruta, estado, metodo, datos, api.sesiones[usuario] if usuario else None)

try:
    pedir(ruta, 401, usuario=None)
    pedir("/labores", 401, "POST", cuerpo, usuario=None)
    original = pedir(ruta)
    assert original["totalElementos"] >= 2
    campos = {"id", "loteId", "tipo", "fecha", "responsable", "cantidad", "observacion", "pendiente"}
    for labor in original["contenido"]:
        assert set(labor) == campos and labor["pendiente"] is False
    pedir("/lotes/999999999/labores", 404)
    for consulta, campo in [("pagina=-1", "pagina"), ("tamanio=0", "tamanio"), ("tamanio=101", "tamanio")]:
        error = pedir(ruta + "?" + consulta, 400)
        assert campo in error["validationErrors"]
    for usuario in ("jefe1", "admin"):
        assert pedir(ruta, usuario=usuario)["totalElementos"] == original["totalElementos"]
    pedir("/labores", 403, "POST", cuerpo, usuario="admin")
    for usuario in ("tecnico1", "jefe1"):
        pedir("/labores", 409, "POST", dict(cuerpo, loteId=cerrado["id"]), usuario=usuario)
    maxima = abierto["hectareas"] * abierto["dosisMaximaPorHectarea"]
    error = pedir("/labores", 400, "POST", dict(cuerpo, tipo="FUMIGACION", cantidad=maxima + 0.01))
    assert "cantidad" in error["validationErrors"]
    error = pedir("/labores", 400, "POST", {})
    assert {"loteId", "tipo", "fecha", "cantidad"} <= error["validationErrors"].keys()
    for campo, valor in [("cantidad", 0), ("cantidad", -1), ("loteId", -1),
                         ("fecha", None), ("tipo", None), ("observacion", "x" * 2001)]:
        error = pedir("/labores", 400, "POST", dict(cuerpo, **{campo: valor}))
        assert campo in error["validationErrors"]
    assert "tipo" in pedir("/labores", 400, "POST", dict(cuerpo, tipo="PODA"))["validationErrors"]
    assert "fecha" in pedir("/labores", 400, "POST", dict(cuerpo, fecha="2026-02-30"))["validationErrors"]
    pedir("/labores", 404, "POST", dict(cuerpo, loteId=999999999))
    assert pedir(ruta)["totalElementos"] == original["totalElementos"]

    primera = pedir("/labores", 201, "POST", dict(cuerpo, fecha="2026-01-01", cantidad=1000,
                     responsable="admin", id=-123, pendiente=True))
    assert primera["id"] > 0 and primera["pendiente"] is False
    assert primera["responsable"] == "tecnico1" and primera["cantidad"] == 1000
    assert primera["fecha"] == "2026-01-01"
    segunda = pedir("/labores", 201, "POST", dict(cuerpo, tipo="COSECHA", cantidad=10), usuario="jefe1")
    assert segunda["responsable"] == "jefe1"
    tercera = pedir("/labores", 201, "POST", dict(cuerpo, tipo="FUMIGACION", cantidad=maxima))
    assert tercera["cantidad"] == maxima
    assert len({primera["id"], segunda["id"], tercera["id"]}) == 3
    listado = pedir(ruta + "?pagina=0&tamanio=2")
    assert listado["totalElementos"] == original["totalElementos"] + 3
    filas = []
    for numero in range(listado["totalPaginas"]):
        pagina = pedir(ruta + f"?pagina={numero}&tamanio=2")
        assert pagina["pagina"] == numero and pagina["tamanio"] == 2
        filas.extend(pagina["contenido"])
    assert len(filas) == listado["totalElementos"] == len({fila["id"] for fila in filas})
    claves = [(fila["fecha"], fila["id"]) for fila in filas]
    assert claves == sorted(claves, reverse=True)
    assert {primera["id"], segunda["id"], tercera["id"]} <= {fila["id"] for fila in filas}
    for fila in filas:
        assert set(fila) == campos and fila["loteId"] == lote_id and fila["pendiente"] is False
        datetime.date.fromisoformat(fila["fecha"])
    print(f"Correcto: {api.comprobaciones - inicial} comprobaciones HTTP de labores contra PostgreSQL real.")
finally:
    # Marca aleatoria exclusiva de esta ejecución: no borra semilla ni registros de usuario.
    consulta = "DELETE FROM labores WHERE observacion = '" + marca + "';"
    resultado = subprocess.run(["docker", "compose", "exec", "-T", "postgresql", "psql", "-U", "agrosierra",
                               "-d", "agrosierra_pantoja", "-v", "ON_ERROR_STOP=1", "-c", consulta],
                              check=True, capture_output=True, text=True)
    print("Limpieza de registros temporales: " + resultado.stdout.strip())
