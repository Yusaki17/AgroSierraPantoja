"""Comprueba reintentos de creación en datos temporales de la base local."""
import json
import secrets
import threading
from concurrent.futures import ThreadPoolExecutor
from urllib.request import Request, urlopen
from urllib.error import HTTPError
import probar_cierre_campania as anterior

api = anterior.api
sql = anterior.sql
pedir = anterior.pedir
inicial = api.comprobaciones
marca = "idem-" + secrets.token_hex(12)
lotes_temporales = []

def crear_lote():
    codigo = "PR-" + secrets.token_hex(12)
    identificador = int(sql("INSERT INTO lotes(codigo,nombre,hectareas,cultivo,valle,campania_cerrada,dosis_maxima_por_hectarea) "
        + f"VALUES ('{codigo}','Prueba de reintentos',2.0,'Maíz','Prueba',FALSE,1.5) RETURNING id;"))
    lotes_temporales.append((identificador, codigo))
    return identificador

def registrar(cuerpo, clave, estado=201, usuario="tecnico1"):
    return api.pedir("/labores", estado, "POST", cuerpo, api.sesiones[usuario], {"Idempotency-Key": clave})

def concurrentes(cuerpos, clave):
    barrera = threading.Barrier(2)
    def enviar(cuerpo):
        barrera.wait(timeout=10)
        solicitud = Request(api.base + "/labores", method="POST", data=json.dumps(cuerpo).encode(), headers={
            "Content-Type":"application/json", "Authorization":"Bearer " + api.sesiones["tecnico1"], "Idempotency-Key":clave})
        try: respuesta = urlopen(solicitud, timeout=15)
        except HTTPError as error: respuesta = error
        with respuesta: return respuesta.code, json.loads(respuesta.read())
    with ThreadPoolExecutor(max_workers=2) as ejecutor:
        resultados = list(ejecutor.map(enviar, cuerpos))
    api.comprobaciones += len(resultados)
    return resultados

try:
    lote_id = crear_lote()
    cuerpo = {"loteId":lote_id,"tipo":"COSECHA","fecha":"2026-11-29","cantidad":1.0,"observacion":marca}
    for invalida in ("", "clave invalida", "x" * 101):
        assert "claveSolicitud" in registrar(cuerpo, invalida, 400)["validationErrors"]
    clave = marca + "-a"
    original = registrar(cuerpo, clave)
    repetida = registrar(cuerpo, clave)
    assert repetida == original
    assert pedir(f"/lotes/{lote_id}/labores")["totalElementos"] == 1
    registrar(dict(cuerpo,cantidad=2.0), clave, 409)
    otro_usuario = registrar(cuerpo, clave, usuario="jefe1")
    assert otro_usuario["id"] != original["id"] and otro_usuario["responsable"] == "jefe1"
    otra_clave = registrar(cuerpo, marca + "-b")
    assert otra_clave["id"] not in (original["id"], otro_usuario["id"])
    corregida = pedir(f"/labores/{original['id']}", 200, "PUT", dict(cuerpo,cantidad=3.0), usuario="jefe1")
    assert registrar(cuerpo, clave) == corregida
    pedir(f"/lotes/{lote_id}/cerrar-campania", 200, "POST", usuario="jefe1")
    assert registrar(cuerpo, clave)["id"] == original["id"]
    registrar(cuerpo, marca + "-c", 409)
    assert pedir(f"/lotes/{lote_id}/labores")["totalElementos"] == 3
    pedir(f"/labores/{original['id']}", 204, "DELETE", usuario="jefe1")
    registrar(cuerpo, clave, 409)
    assert pedir(f"/lotes/{lote_id}/labores")["totalElementos"] == 2
    assert registrar(cuerpo, clave, usuario="jefe1")["id"] == otro_usuario["id"]
    registrar(cuerpo, clave, 403, usuario="admin")

    segundo = crear_lote()
    cuerpo_race = dict(cuerpo,loteId=segundo,tipo="RIEGO")
    resultados = concurrentes([cuerpo_race, cuerpo_race], marca + "-d")
    assert all(estado == 201 for estado, _ in resultados)
    assert resultados[0][1]["id"] == resultados[1][1]["id"]
    assert pedir(f"/lotes/{segundo}/labores")["totalElementos"] == 1
    assert sql(f"SELECT count(*) FROM solicitud_labor WHERE clave='{marca}-d';") == "1"
    tercero = crear_lote()
    resultados = concurrentes([cuerpo_race, dict(cuerpo_race,loteId=tercero)], marca + "-e")
    assert sorted(estado for estado, _ in resultados) == [201,409]
    assert sql(f"SELECT count(*) FROM solicitud_labor WHERE clave='{marca}-e';") == "1"
    assert int(sql(f"SELECT count(*) FROM labores WHERE lote_id IN ({segundo},{tercero});")) == 2
    print(f"Correcto: {api.comprobaciones - inicial} comprobaciones HTTP de idempotencia.")
finally:
    sql(f"DELETE FROM solicitud_labor WHERE clave LIKE '{marca}%' OR labor_id IN (SELECT id FROM labores WHERE observacion='{marca}');")
    sql(f"DELETE FROM labores WHERE observacion='{marca}';")
    for identificador, codigo in lotes_temporales:
        sql(f"DELETE FROM lotes WHERE id={identificador} AND codigo='{codigo}';")
    print("Solicitudes y registros temporales eliminados; datos existentes conservados.")
