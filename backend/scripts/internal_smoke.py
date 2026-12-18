"""Run in the Compose tests profile. Requires INTERNAL_SECRET, local demo only."""
import os
import secrets
from seven_smoke import call,new_user,login

gateway="http://gateway:8080"
secret=os.environ["INTERNAL_SECRET"]
inventory="http://inventory-service:8085"
cart="http://cart-service:8083"
promotion="http://promotion-service:8086"

def request(base,method,path,body=None,expect=200):
    return call(base,method,path,body,expect=expect,internal=secret)

for name,port,path in [("catalog",8082,"/internal/catalog/books"),("inventory",8085,"/internal/inventory/stocks"),("cart",8083,"/internal/cart/1"),("order",8084,"/internal/orders/bought?bookId=1&userId=1"),("review",8087,"/internal/reviews/ratings")]:
    method="POST" if name=="review" else "GET"
    call("http://"+name+"-service:"+str(port),method,path,[] if method=="POST" else None,expect=403)

stocks=request(inventory,"GET","/internal/inventory/stocks")
book=next(s for s in stocks if s["stock"]>=2)
book_id=book["bookId"]
original=book["stock"]
key="internal-"+secrets.token_hex(12)
body=dict(key=key,items=[dict(bookId=book_id,quantity=1)])
request(inventory,"POST","/internal/inventory/reserve",body)
request(inventory,"POST","/internal/inventory/reserve",body)
def quantity():
    return next(s["stock"] for s in request(inventory,"GET","/internal/inventory/stocks") if s["bookId"]==book_id)
assert quantity()==original-1
request(inventory,"POST","/internal/inventory/reserve",dict(key=key,items=[dict(bookId=book_id,quantity=2)]),expect=409)
request(inventory,"POST","/internal/inventory/release",dict(key=key))
request(inventory,"POST","/internal/inventory/release",dict(key=key))
assert quantity()==original
late="late-"+secrets.token_hex(12)
request(inventory,"POST","/internal/inventory/release",dict(key=late))
request(inventory,"POST","/internal/inventory/reserve",dict(body,key=late),expect=409)

token=new_user(gateway);user=call(gateway,"GET","/api/v1/me",token=token)["id"]
call(gateway,"POST","/api/v1/cart/items",dict(bookId=book_id,quantity=1),token)
session=dict(userId=user,key="freeze-"+secrets.token_hex(12))
request(cart,"POST","/internal/cart/freeze",session)
request(cart,"POST","/internal/cart/freeze",session)
call(gateway,"PUT","/api/v1/cart/items/"+str(book_id),dict(quantity=2),token,expect=409)
request(cart,"POST","/internal/cart/release",session)
request(cart,"POST","/internal/cart/consume",session)
assert call(gateway,"GET","/api/v1/cart",token=token)["totalQuantity"]==1

admin=login(gateway,os.environ["ADMIN_EMAIL"],os.environ["ADMIN_PASSWORD"])
code="INTERNAL"+secrets.token_hex(4)
p=call(gateway,"POST","/api/v1/admin/promotions",dict(code=code,name="Internal idempotency",discountType="fixed",amount=10000,usageLimit=1,startsAt="2020-01-01T00:00:00Z",endsAt="2099-01-01T00:00:00Z"),admin)
use=dict(key="promo-"+secrets.token_hex(12),code=code,subtotal=100000)
request(promotion,"POST","/internal/promotions/reserve",use)
request(promotion,"POST","/internal/promotions/reserve",use)
def uses():
    return call(gateway,"GET","/api/v1/admin/promotions?q="+code,token=admin)["content"][0]["usedCount"]
assert uses()==1
request(promotion,"POST","/internal/promotions/release",dict(key=use["key"]))
request(promotion,"POST","/internal/promotions/release",dict(key=use["key"]))
assert uses()==0
deleted=call(gateway,"DELETE","/api/v1/admin/promotions/"+str(p["id"]),token=admin)
assert deleted["deleted"] is False
print("Internal authentication, reservation replay, late reserve, cart freeze and voucher compensation OK",flush=True)
