"""Comprobación HTTP sin modificar el catálogo. Ejecutar con ambos servicios activos."""
import json, os, getpass
from urllib.request import Request, urlopen
from urllib.error import HTTPError

def api(path, expected=200, token=None, body=None, port=8080, method=None):
    headers={'Content-Type':'application/json'}
    if token:
        headers['Authorization']='Bearer '+token
    request=Request(f'http://127.0.0.1:{port}/api/v1/'+path,
                    json.dumps(body).encode() if body is not None else None,headers,method=method)
    try:
        response=urlopen(request,timeout=10)
    except HTTPError as error:
        response=error
    assert response.status==expected,(path,response.status,expected)
    print(port, path, response.status)
    return json.loads(response.read() or 'null')

for port in (8080,8081):
    assert api('health',port=port)['status']=='UP'
tokens={}
for role,key in [('cliente','CUSTOMER'),('vendedor','SELLER'),('admin','ADMIN')]:
    password=os.getenv('SEED_'+key+'_PASSWORD') or getpass.getpass('Clave local '+role+' ')
    tokens[role]=api('auth/login',body={'email':role+'@siames.local','password':password})['accessToken']
api('admin/users',403,tokens['cliente'])
api('admin/users',200,tokens['admin'])
api('admin/products',403,tokens['vendedor'],{})
api('orders',401,'invalido')
api('orders',200,tokens['vendedor'])
api('auth/principal',200,tokens['cliente'],port=8081)
orders=api('orders',200,tokens['cliente'])
if os.getenv('CHECK_DEMO'):
    assert orders[0]['total']==12000 and api('products/1')['stock']==49
    print('Persistencia tras reiniciar ambos procesos. Pedido de 12000 y stock 49.')
print('Verificación completada.')
