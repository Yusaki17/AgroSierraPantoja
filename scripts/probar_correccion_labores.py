"""Prueba corrección y eliminación en datos temporales exclusivos de esta ejecución."""
import secrets
import subprocess
import probar_labores
import probar_sesion as api

inicial = api.comprobaciones
marca = "prueba-edicion-" + secrets.token_hex(12)
codigo = "PR-" + secrets.token_hex(12)
lote_id = None

def sql(consulta):
    resultado = subprocess.run(["docker", "compose", "exec", "-T", "postgresql", "psql", "-U", "agrosierra",
        "-d", "agrosierra_pantoja", "-v", "ON_ERROR_STOP=1", "-qAt", "-c", consulta],
        capture_output=True, text=True, check=True)
    return resultado.stdout.strip()

def pedir(ruta, estado=200, metodo="GET", datos=None, usuario="tecnico1"):
    return api.pedir(ruta, estado, metodo, datos, api.sesiones[usuario] if usuario else None)

try:
    lote_id = int(sql("INSERT INTO lotes(codigo,nombre,hectareas,cultivo,valle,campania_cerrada,dosis_maxima_por_hectarea) "
        + "VALUES ('" + codigo + "','Lote temporal de prueba',2.0,'Maíz','Prueba',FALSE,1.5) RETURNING id;"))
    assert lote_id > 0
    ruta_lote = f"/lotes/{lote_id}/labores"
    cuerpo = {"loteId": lote_id, "tipo": "RIEGO", "fecha": "2026-01-01", "cantidad": 1.0, "observacion": marca}
    propia = pedir("/labores", 201, "POST", cuerpo)
    ajena = pedir("/labores", 201, "POST", cuerpo, usuario="jefe1")
    ruta = f"/labores/{propia['id']}"
    cambios = {"tipo": "FUMIGACION", "fecha": "2026-02-01", "cantidad": 3.0, "observacion": marca}
    hora_original = sql(f"SELECT extract(epoch FROM registrada_en) FROM labores WHERE id={propia['id']};")
    pedir(ruta, 401, "PUT", cambios, usuario=None)
    pedir(ruta, 401, "DELETE", usuario=None)
    pedir(ruta, 403, "PUT", cambios, usuario="admin")
    pedir(ruta, 403, "DELETE", usuario="admin")
    pedir(ruta, 403, "DELETE")
    corregida = pedir(ruta, 200, "PUT", dict(cambios, loteId=999999999, responsable="jefe1", id=-10,
                                            pendiente=True, registradaEn="2099-01-01T00:00:00Z"))
    assert corregida["id"] == propia["id"] and corregida["loteId"] == lote_id
    assert corregida["responsable"] == "tecnico1" and corregida["pendiente"] is False
    assert corregida["tipo"] == "FUMIGACION" and corregida["cantidad"] == 3.0
    assert corregida["fecha"] == "2026-02-01"
    assert sql(f"SELECT extract(epoch FROM registrada_en) FROM labores WHERE id={propia['id']};") == hora_original
    pedir(f"/labores/{ajena['id']}", 403, "PUT", dict(cambios, edicionLaboresGlobal=True))
    assert pedir("/usuarios/me")["usuario"] == "tecnico1"

    error = pedir(ruta, 400, "PUT", dict(cambios, cantidad=3.01))
    assert "cantidad" in error["validationErrors"]
    for campo, valor in [("cantidad", 0), ("fecha", None), ("tipo", None), ("observacion", "x" * 2001)]:
        error = pedir(ruta, 400, "PUT", dict(cambios, **{campo: valor}))
        assert campo in error["validationErrors"]
    assert "fecha" in pedir(ruta, 400, "PUT", dict(cambios, fecha="2026-02-30"))["validationErrors"]
    assert "tipo" in pedir(ruta, 400, "PUT", dict(cambios, tipo="PODA"))["validationErrors"]
    despues_error = next(fila for fila in pedir(ruta_lote)["contenido"] if fila["id"] == propia["id"])
    assert despues_error == corregida

    sql(f"UPDATE labores SET registrada_en=CURRENT_TIMESTAMP - INTERVAL '25 hours' WHERE id={propia['id']} AND observacion='{marca}';")
    hora_antigua = sql(f"SELECT extract(epoch FROM registrada_en) FROM labores WHERE id={propia['id']};")
    pedir(ruta, 403, "PUT", dict(cambios, registradaEn="2099-01-01T00:00:00Z"))
    por_jefe = pedir(ruta, 200, "PUT", dict(cambios, tipo="COSECHA", cantidad=10), usuario="jefe1")
    assert por_jefe["responsable"] == "tecnico1" and por_jefe["tipo"] == "COSECHA"
    assert sql(f"SELECT extract(epoch FROM registrada_en) FROM labores WHERE id={propia['id']};") == hora_antigua
    pedir(ruta, 403, "PUT", cambios)
    assert pedir("/usuarios/me")["usuario"] == "tecnico1"
    pedir("/labores/999999999", 404, "PUT", cambios, usuario="jefe1")
    pedir("/labores/999999999", 404, "DELETE", usuario="jefe1")
    sql(f"UPDATE lotes SET campania_cerrada=TRUE WHERE id={lote_id} AND codigo='{codigo}';")
    pedir(ruta, 409, "PUT", dict(cambios, loteId=1), usuario="jefe1")
    assert pedir(ruta, 204, "DELETE", usuario="jefe1") is None
    pedir(ruta, 404, "DELETE", usuario="jefe1")
    pedir(ruta, 404, "PUT", cambios, usuario="jefe1")
    assert pedir(f"/labores/{ajena['id']}", 204, "DELETE", usuario="jefe1") is None
    assert pedir(ruta_lote)["totalElementos"] == 0
    print(f"Correcto: {api.comprobaciones - inicial} comprobaciones HTTP de corrección y eliminación.")
finally:
    sql("DELETE FROM labores WHERE observacion='" + marca + "';")
    if lote_id is not None:
        sql(f"DELETE FROM lotes WHERE id={lote_id} AND codigo='{codigo}';")
    print("Datos temporales de corrección eliminados; la semilla se conserva.")
