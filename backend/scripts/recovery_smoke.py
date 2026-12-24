"""Fault injection for local Compose only. Stops Inventory briefly then verifies durable cancellation."""
import argparse
import subprocess
import time
import secrets
from pathlib import Path
from seven_smoke import call, login, new_user, checkout_body

def run(base,env):
    settings=dict(line.split("=",1) for line in env.read_text(encoding="utf-8-sig").splitlines() if "=" in line and not line.startswith("#"))
    admin=login(base,settings["ADMIN_EMAIL"],settings["ADMIN_PASSWORD"])
    category=call(base,"GET","/api/v1/categories")[0]["id"]
    b=call(base,"POST","/api/v1/admin/books",dict(title="Recovery test "+secrets.token_hex(3),author="Test",stock=2,price=100000,categoryId=category,status="ACTIVE"),admin)
    token=new_user(base);call(base,"POST","/api/v1/cart/items",dict(bookId=b["id"],quantity=1),token)
    preview=call(base,"POST","/api/v1/orders/preview",{},token)
    order=call(base,"POST","/api/v1/orders",checkout_body(preview["total"]),token,key=secrets.token_hex(16))
    root=Path(__file__).resolve().parents[2]
    command=["docker","compose","--env-file",str(env.resolve())]
    try:
        subprocess.run(command+["stop","inventory-service"],cwd=root,check=True,stdout=subprocess.DEVNULL)
        call(base,"POST","/api/v1/orders/"+str(order["id"])+"/cancel",{},token,expect=503)
        status=call(base,"GET","/api/v1/orders/"+str(order["id"]),token=token)["status"]
        assert status=="CANCELLING",status
    finally:
        subprocess.run(command+["start","inventory-service"],cwd=root,check=True,stdout=subprocess.DEVNULL)
    for _ in range(120):
        status=call(base,"GET","/api/v1/orders/"+str(order["id"]),token=token)["status"]
        if status=="CANCELLED":break
        time.sleep(2)
    assert status=="CANCELLED",status
    after=call(base,"GET","/api/v1/admin/books/"+str(b["id"]),token=admin)
    assert after["stock"]==2,after
    call(base,"POST","/api/v1/orders/"+str(order["id"])+"/cancel",{},token)
    assert call(base,"GET","/api/v1/admin/books/"+str(b["id"]),token=admin)["stock"]==2
    print("Durable cancellation recovered after Inventory outage; stock restored once",flush=True)

if __name__=="__main__":
    p=argparse.ArgumentParser();p.add_argument("--env",type=Path,required=True);p.add_argument("--base-url",default="http://localhost:8080")
    args=p.parse_args();run(args.base_url,args.env)
