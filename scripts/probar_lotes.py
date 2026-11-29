"""Pruebas HTTP reales de lotes; ejecutar con datos de desarrollo habilitados."""
from urllib.parse import quote
import probar_sesion as api

inicial = api.comprobaciones
token = api.sesiones["tecnico1"]
def consultar(ruta, estado=200, autenticar=True):
    return api.pedir(ruta, estado, token=token if autenticar else None)

consultar("/lotes", 401, False)
consultar("/lotes/1", 401, False)
listado = consultar("/lotes")
assert set(listado) == {"contenido", "pagina", "tamanio", "totalElementos", "totalPaginas", "ultima"}
assert listado["pagina"] == 0 and listado["tamanio"] == 20
assert listado["totalElementos"] >= 8
campos = {"id", "codigo", "nombre", "hectareas", "cultivo", "valle", "campaniaCerrada", "dosisMaximaPorHectarea"}
for lote in listado["contenido"]:
    assert set(lote) == campos
    assert lote["id"] > 0 and lote["hectareas"] > 0 and lote["dosisMaximaPorHectarea"] > 0
    assert isinstance(lote["campaniaCerrada"], bool)
primera = consultar("/lotes?pagina=0&tamanio=3")
recorrido = []
for numero in range(primera["totalPaginas"]):
    pagina = consultar(f"/lotes?pagina={numero}&tamanio=3")
    assert pagina["pagina"] == numero and pagina["tamanio"] == 3
    assert pagina["totalElementos"] == primera["totalElementos"]
    assert pagina["ultima"] == (numero == primera["totalPaginas"] - 1)
    recorrido.extend(pagina["contenido"])
assert len(recorrido) == primera["totalElementos"]
assert len({lote["id"] for lote in recorrido}) == len(recorrido)
assert [lote["codigo"] for lote in recorrido] == sorted(lote["codigo"] for lote in recorrido)
assert len({lote["valle"] for lote in recorrido}) >= 3
cerradas = consultar("/lotes?campaniaCerrada=true")
abiertas = consultar("/lotes?campaniaCerrada=false")
assert cerradas["totalElementos"] >= 2
assert all(lote["campaniaCerrada"] for lote in cerradas["contenido"])
assert all(not lote["campaniaCerrada"] for lote in abiertas["contenido"])
assert cerradas["totalElementos"] + abiertas["totalElementos"] == listado["totalElementos"]
valle = consultar("/lotes?valle=" + quote(" mOcHe "))
assert valle["contenido"] and all(lote["valle"] == "Moche" for lote in valle["contenido"])
combinada = consultar("/lotes?valle=Moche&campaniaCerrada=false")
assert combinada["contenido"] and all(lote["valle"] == "Moche" and not lote["campaniaCerrada"] for lote in combinada["contenido"])
vacia = consultar("/lotes?valle=" + quote("Moche' OR 1=1 --"))
assert vacia["contenido"] == [] and vacia["totalElementos"] == 0
fuera = consultar("/lotes?pagina=99&tamanio=20")
assert fuera["contenido"] == [] and fuera["totalElementos"] == listado["totalElementos"]
lote = listado["contenido"][0]
assert consultar(f"/lotes/{lote['id']}") == lote
consultar("/lotes/999999999", 404)
for consulta, campo in [("pagina=-1", "pagina"), ("tamanio=0", "tamanio"),
                        ("tamanio=101", "tamanio"), ("pagina=abc", "pagina"),
                        ("campaniaCerrada=abc", "campaniaCerrada")]:
    error = consultar("/lotes?" + consulta, 400)
    assert campo in error["validationErrors"]
error = consultar("/lotes?pagina=-1&tamanio=0", 400)
assert set(error["validationErrors"]) == {"pagina", "tamanio"}
error = consultar("/lotes/abc", 400)
assert "id" in error["validationErrors"]
for nombre in ("jefe1", "admin"):
    resultado = api.pedir("/lotes", 200, token=api.sesiones[nombre])
    assert resultado["totalElementos"] == listado["totalElementos"]
print(f"Correcto: {api.comprobaciones - inicial} comprobaciones HTTP de lotes contra PostgreSQL real.")
