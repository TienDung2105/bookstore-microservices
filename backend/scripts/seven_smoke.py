"""Local integration checks. Uses demo data and creates test users/orders; never point at production."""
import argparse
import concurrent.futures
import json
import secrets
import time
import os
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError

def call(base,method,path,body=None,token=None,key=None,expect=200,internal=None):
    base=base.replace("://localhost:","://127.0.0.1:")
    headers={"Content-Type":"application/json"}
    if token: headers["Authorization"]="Bearer "+token
    if key: headers["Idempotency-Key"]=key
    if internal: headers["X-Bookstore-Internal-Key"]=internal
    request=Request(base+path,headers=headers,method=method,data=None if body is None else json.dumps(body).encode())
    try:
        with urlopen(request,timeout=45) as response: status,data=response.status,response.read()
    except HTTPError as error: status,data=error.code,error.read()
    assert status==expect,(method,path,status,data[:600])
    if expect>=400: return None
    result=json.loads(data) if data else None
    return result.get("data",result) if isinstance(result,dict) else result

def login(base,email,password):
    return call(base,"POST","/api/v1/auth/login",{"identifier":email,"password":password})["accessToken"]

def new_user(base):
    email="seven-"+secrets.token_hex(6)+"@example.test";password="Test9"+secrets.token_hex(10)
    call(base,"POST","/api/v1/auth/register",dict(email=email,password=password,confirmPassword=password),expect=201)
    return login(base,email,password)

def checkout_body(total,code=None):
    return dict(recipientName="Local Test",recipientPhone="0901234567",shippingAddress="10 Pho Sach, Ha Noi",paymentMethod="COD",promotionCode=code,expectedTotal=float(total))

def run(base,settings):
    ready=call(base,"GET","/ready");assert len(ready["services"])==7
    paths={}
    for service in ("identity","catalog","cart","order","inventory","promotion","review"):
        spec=call(base,"GET","/openapi/"+service)
        assert all(p.startswith("/api/v1/") for p in spec["paths"])
        for path,methods in spec["paths"].items(): paths.setdefault(path,{}).update(methods)
    count=sum(m in ("get","post","put","patch","delete") for path in paths.values() for m in path)
    assert count==56,count
    call(base,"GET","/internal/orders/bought",expect=404)
    admin=login(base,settings["ADMIN_EMAIL"],settings["ADMIN_PASSWORD"])
    categories=call(base,"GET","/api/v1/categories")
    def book(stock=1):
        return call(base,"POST","/api/v1/admin/books",dict(title="Integration "+secrets.token_hex(4),author="Local test",price=80000,listPrice=90000,stock=stock,categoryId=categories[0]["id"],status="ACTIVE"),admin)
    def stock(id):
        return call(base,"GET","/api/v1/admin/books/"+str(id),token=admin)["stock"]
    def cancel(order,token):
        return call(base,"POST","/api/v1/orders/"+str(order["id"])+"/cancel",{},token)
    promo="TEST"+secrets.token_hex(5)
    promotion=call(base,"POST","/api/v1/admin/promotions",dict(code=promo,name="Local test",discountType="percent",amount=10,startsAt="2020-01-01T00:00:00Z",endsAt="2099-01-01T00:00:00Z",usageLimit=1),admin)
    b=book();id=b["id"]
    first,second=new_user(base),new_user(base)
    for token in (first,second):call(base,"POST","/api/v1/cart/items",dict(bookId=id,quantity=1),token)
    p=call(base,"POST","/api/v1/orders/preview",dict(promotionCode=promo),first)
    body=checkout_body(p["total"],promo)
    attempts=[secrets.token_hex(12),secrets.token_hex(12)]
    def race(index):
        token=(first,second)[index]
        try:return index,call(base,"POST","/api/v1/orders",body,token,key=attempts[index])
        except AssertionError as error:
            assert error.args[0][2]==409,error
            return index,None
    with concurrent.futures.ThreadPoolExecutor(2) as pool: results=list(pool.map(race,(0,1)))
    winners=[(i,o) for i,o in results if o];assert len(winners)==1,results
    winner,order=winners[0];token=(first,second)[winner]
    assert stock(id)==0
    replay=call(base,"POST","/api/v1/orders",body,token,key=attempts[winner]);assert replay["id"]==order["id"]
    call(base,"POST","/api/v1/orders",dict(body,recipientName="Different"),token,key=attempts[winner],expect=409)
    assert stock(id)==0
    cancel(order,token);cancel(order,token);assert stock(id)==1
    call(base,"GET","/api/v1/admin/users",token=admin)
    call(base,"GET","/api/v1/admin/statistics",token=admin)
    print("Seven services, Swagger, stock race, idempotent checkout/cancel and promotion OK",flush=True)
    # A rejected expectedTotal must compensate inventory and preserve the cart.
    token=new_user(base);call(base,"POST","/api/v1/cart/items",dict(bookId=id,quantity=1),token)
    key=secrets.token_hex(12)
    call(base,"POST","/api/v1/orders",checkout_body(0,promo),token,key=key,expect=409)
    assert stock(id)==1
    assert call(base,"GET","/api/v1/cart",token=token)["totalQuantity"]==1
    preview=call(base,"POST","/api/v1/orders/preview",dict(promotionCode=promo),token)
    assert preview["promotion"]["applied"]
    completed=call(base,"POST","/api/v1/orders",checkout_body(preview["total"],promo),token,key=secrets.token_hex(12))
    for state in ("CONFIRMED","SHIPPING","COMPLETED"):
        call(base,"PATCH","/api/v1/admin/orders/"+str(completed["id"])+"/status",dict(status=state),admin)
    call(base,"POST","/api/v1/reviews",dict(bookId=id,rating=5,content="Đã nhận sách"),token)
    detail=call(base,"GET","/api/v1/books/"+str(id));assert detail["reviewCount"]==1 and detail["averageRating"]==5
    call(base,"GET","/api/v1/books/"+str(id)+"/reviews")
    call(base,"GET","/api/v1/admin/inventory?level=OUT",token=admin)
    # Exhausted voucher must release a newly reserved book.
    other=book();customer=new_user(base)
    call(base,"POST","/api/v1/cart/items",dict(bookId=other["id"],quantity=1),customer)
    call(base,"POST","/api/v1/orders",checkout_body(102000,promo),customer,key=secrets.token_hex(12),expect=400)
    assert stock(other["id"])==1
    # Invalid admin access and persistent account revocation.
    call(base,"GET","/api/v1/admin/books",token=customer,expect=403)
    me=call(base,"GET","/api/v1/me",token=customer)
    call(base,"PATCH","/api/v1/admin/users/"+str(me["id"])+"/status",dict(active=False),admin)
    call(base,"GET","/api/v1/cart",token=customer,expect=401)
    call(base,"PATCH","/api/v1/admin/users/"+str(me["id"])+"/status",dict(active=True),admin)
    print("Price conflict compensation, completed-order review and token revocation OK",flush=True)
    retired=book(0)
    call(base,"DELETE","/api/v1/admin/books/"+str(retired["id"]),token=admin)
    summary=call(base,"GET","/api/v1/admin/inventory/summary",token=admin)
    report=call(base,"GET","/api/v1/admin/statistics",token=admin)
    assert report["lowStock"]==summary["lowStock"] and report["outOfStock"]==summary["outOfStock"]
    print("Statistics and Inventory exclude inactive books consistently",flush=True)

if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("--env",type=Path,required=True)
    parser.add_argument("--base-url",default="http://localhost:8080")
    args=parser.parse_args()
    settings=dict(line.split("=",1) for line in args.env.read_text(encoding="utf-8-sig").splitlines() if "=" in line and not line.startswith("#"))
    run(args.base_url.rstrip("/"),settings)
