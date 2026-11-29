"""Pruebas de cierre sobre lotes temporales, conservando los datos existentes."""
import json
import secrets
import threading
from concurrent.futures import ThreadPoolExecutor
from urllib.request import Request, urlopen
from urllib.error import HTTPError
import probar_correccion_labores as anterior

api = anterior.api
sql = anterior.sql
pedir = anterior.pedir
inicial = api.comprobaciones
marca = "prueba-cierre-" + secrets.token_hex(12)
temporales = []

def crear_lote():
    codigo = "PR-" + secrets.token_hex(12)
    lote_id = int(sql("INSERT INTO lotes(codigo,nombre,hectareas,cultivo,valle,campania_cerrada,dosis_maxima_por_hectarea) "
        + f"VALUES ('{codigo}','Lote temporal de cierre',2.0,'Maíz','{codigo}',FALSE,1.5) RETURNING id;"))
    assert lote_id > 0
    temporales.append((lote_id, codigo))
    return lote_id, codigo

try:
    lote_id, codigo = crear_lote()
    ruta = f"/lotes/{lote_id}/cerrar-campania"
    antes = pedir(f"/lotes/{lote_id}")
    pedir(ruta, 401, "POST", usuario=None)
    pedir(ruta, 403, "POST")
    pedir(ruta, 403, "POST", usuario="admin")
    pedir(ruta, 409, "POST", usuario="jefe1")
    assert pedir(f"/lotes/{lote_id}")["campaniaCerrada"] is False
    cuerpo = {"loteId": lote_id, "tipo": "RIEGO", "fecha": "2026-11-29", "cantidad": 1.0, "observacion": marca}
    riego = pedir("/labores", 201, "POST", cuerpo)
    pedir(ruta, 409, "POST", {"tieneCosecha": True}, usuario="jefe1")
    assert pedir(f"/lotes/{lote_id}")["campaniaCerrada"] is False
    pedir("/labores", 201, "POST", dict(cuerpo, tipo="COSECHA"))
    cierre = pedir(ruta, 200, "POST", usuario="jefe1")
    assert cierre == dict(antes, campaniaCerrada=True)
    assert pedir(f"/lotes/{lote_id}")["campaniaCerrada"] is True
    cerradas = pedir(f"/lotes?valle={codigo}&campaniaCerrada=true")
    abiertas = pedir(f"/lotes?valle={codigo}&campaniaCerrada=false")
    assert cerradas["contenido"] == [cierre] and abiertas["contenido"] == []
    pedir(ruta, 409, "POST", usuario="jefe1")
    pedir("/labores", 409, "POST", cuerpo)
    pedir(f"/labores/{riego['id']}", 409, "PUT", cuerpo, usuario="jefe1")
    assert pedir(f"/lotes/{lote_id}/labores")["totalElementos"] == 2
    pedir("/lotes/999999999/cerrar-campania", 404, "POST", usuario="jefe1")
    assert "id" in pedir("/lotes/abc/cerrar-campania", 400, "POST", usuario="jefe1")["validationErrors"]
    assert pedir("/usuarios/me")["usuario"] == "tecnico1"

    # Dos peticiones concurrentes: registrar puede completar antes del cierre o recibir 409.
    segundo, _ = crear_lote()
    cuerpo_race = dict(cuerpo, loteId=segundo)
    pedir("/labores", 201, "POST", dict(cuerpo_race, tipo="COSECHA"))
    barrera = threading.Barrier(2)
    def simultanea(ruta_peticion, datos, usuario):
        barrera.wait(timeout=10)
        solicitud = Request(api.base + ruta_peticion, method="POST",
            data=json.dumps(datos).encode() if datos is not None else None,
            headers={"Content-Type": "application/json", "Authorization": "Bearer " + api.sesiones[usuario]})
        try: respuesta = urlopen(solicitud, timeout=15)
        except HTTPError as error: respuesta = error
        with respuesta: return respuesta.code, json.loads(respuesta.read())
    with ThreadPoolExecutor(max_workers=2) as ejecutor:
        cerrar = ejecutor.submit(simultanea, f"/lotes/{segundo}/cerrar-campania", None, "jefe1")
        registrar = ejecutor.submit(simultanea, "/labores", cuerpo_race, "tecnico1")
        estado_cierre, resultado_cierre = cerrar.result()
        estado_registro, resultado_registro = registrar.result()
    api.comprobaciones += 2
    assert estado_cierre == 200 and resultado_cierre["campaniaCerrada"] is True
    assert estado_registro in (201, 409)
    if estado_registro == 409:
        assert resultado_registro["status"] == 409 and resultado_registro["path"] == "/api/v1/labores"
    assert pedir(f"/lotes/{segundo}")["campaniaCerrada"] is True
    assert pedir(f"/lotes/{segundo}/labores")["totalElementos"] == (2 if estado_registro == 201 else 1)
    print(f"Correcto: {api.comprobaciones - inicial} comprobaciones HTTP de cierre, incluida concurrencia.")
finally:
    sql("DELETE FROM labores WHERE observacion='" + marca + "';")
    for lote_id, codigo in temporales:
        sql(f"DELETE FROM lotes WHERE id={lote_id} AND codigo='{codigo}';")
    print("Lotes de cierre temporales eliminados; los datos existentes se conservan.")
