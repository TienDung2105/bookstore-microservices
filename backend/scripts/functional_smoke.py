"""Additional functional checks on a disposable local stack. Optional SMTP test inbox."""
import argparse,json,secrets,re,time
from pathlib import Path
from urllib.parse import quote
from urllib.request import urlopen
from seven_smoke import call,login
def run(base,settings,inbox=None):
 email="functional-"+secrets.token_hex(6)+"@example.test";password="Qa9"+secrets.token_hex(12)
 auth=lambda p,b,t=None,e=200:call(base,"POST","/api/v1/auth/"+p,b,t,expect=e)
 auth("register",dict(email=email,password=password,confirmPassword="mismatch"),e=400)
 auth("register",dict(email=email,password=password,confirmPassword=password),e=201)
 auth("register",dict(email=email,password=password,confirmPassword=password),e=409)
 auth("login",dict(identifier=email,password="WrongPassword9"),e=401)
 session=auth("login",dict(identifier=email,password=password));token=session["accessToken"]
 call(base,"GET","/api/v1/cart",token="invalid",expect=401)
 profile=dict(fullName="Kiểm thử chức năng",email=email,phone="090"+str(secrets.randbelow(10000000)).zfill(7),address="10 Phố Sách, Hà Nội")
 me=call(base,"PUT","/api/v1/me",profile,token);assert me["fullName"]==profile["fullName"]
 me=call(base,"GET","/api/v1/me",token=token);assert me["address"]==profile["address"]
 call(base,"PUT","/api/v1/me/password",dict(currentPassword="WrongPassword9",newPassword="NewPassword9"),token,expect=400)
 replacement="New9"+secrets.token_hex(12)
 call(base,"PUT","/api/v1/me/password",dict(currentPassword=password,newPassword=replacement),token)
 auth("login",dict(identifier=email,password=password),e=401)
 session=auth("login",dict(identifier=email,password=replacement))
 refreshed=auth("refresh",dict(refreshToken=session["refreshToken"]))
 auth("refresh",dict(refreshToken=session["refreshToken"]),e=401)
 auth("logout",dict(refreshToken=refreshed["refreshToken"]),refreshed["accessToken"])
 auth("refresh",dict(refreshToken=refreshed["refreshToken"]),e=401)
 call(base,"GET","/api/v1/me",token=refreshed["accessToken"],expect=401)
 print("Registration validation, profile, password change, refresh rotation and logout OK",flush=True)
 if inbox:
  auth("forgot-password",dict(email=email))
  messages=[]
  for _ in range(30):
   with urlopen(inbox,timeout=5) as r:messages=json.load(r)
   matching=[m for m in messages if email in m["to"]]
   if matching:break
   time.sleep(.5)
  assert matching,"SMTP did not receive reset email"
  otp=re.search(r"\b\d{6}\b",matching[-1]["body"]).group()
  wrong="111111" if otp!="111111" else "222222"
  auth("reset-password",dict(email=email,otp=wrong,newPassword="ResetPassword9"),e=400)
  auth("reset-password",dict(email=email,otp=otp,newPassword="ResetPassword9"))
  auth("reset-password",dict(email=email,otp=otp,newPassword="ResetPasswordAgain9"),e=400)
  auth("login",dict(identifier=email,password=replacement),e=401)
  token=auth("login",dict(identifier=email,password="ResetPassword9"))["accessToken"]
  print("SMTP reset email, invalid OTP, password reset and OTP reuse rejection OK",flush=True)
 else:token=auth("login",dict(identifier=email,password=replacement))["accessToken"]
 admin=login(base,settings["ADMIN_EMAIL"],settings["ADMIN_PASSWORD"])
 name="Functional "+secrets.token_hex(5)
 category=call(base,"POST","/api/v1/admin/categories",dict(name=name,description="QA",active=True),admin)
 call(base,"POST","/api/v1/admin/categories",dict(name=name),admin,expect=409)
 category=call(base,"PUT","/api/v1/admin/categories/"+str(category["id"]),dict(name=name+" edited",description="QA edited",active=True),admin)
 isbn="978"+str(secrets.randbelow(10000000000)).zfill(10)
 body=dict(isbn=isbn,title=name,author="QA",price=80000,listPrice=100000,stock=4,categoryId=category["id"],status="ACTIVE")
 book=call(base,"POST","/api/v1/admin/books",body,admin);id=book["id"]
 call(base,"POST","/api/v1/admin/books",body,admin,expect=409)
 call(base,"DELETE","/api/v1/admin/categories/"+str(category["id"]),token=admin,expect=409)
 body.update(title=name+" edited",price=90000,stock=5)
 edited=call(base,"PUT","/api/v1/admin/books/"+str(id),body,admin);assert edited["stock"]==5
 detail=call(base,"GET","/api/v1/books/"+str(id));assert detail["title"]==body["title"]
 books=call(base,"GET","/api/v1/books?q="+quote(name)+"&inStock=true&minPrice=85000&maxPrice=95000")
 assert any(b["id"]==id for b in books["content"])
 for sort in ("price_asc","price_desc","title"):
  call(base,"GET","/api/v1/books?sort="+sort)
 call(base,"GET","/api/v1/books?minPrice=200000&maxPrice=1000",expect=400)
 collections=call(base,"GET","/api/v1/collections")
 if collections:call(base,"GET","/api/v1/collections/"+str(collections[0]["id"])+"/books")
 updated=call(base,"PATCH","/api/v1/admin/inventory/"+str(id),dict(adjustment=-1,price=95000,lowStockThreshold=5),admin)
 assert updated["stock"]==4 and updated["price"]==95000
 by_isbn=call(base,"GET","/api/v1/admin/inventory/isbn/"+isbn,token=admin);assert by_isbn["id"]==id
 call(base,"PATCH","/api/v1/admin/inventory/"+str(id),dict(adjustment=-100),admin,expect=400)
 call(base,"PATCH","/api/v1/admin/inventory/"+str(id),dict(adjustment=-100,price=96000),admin,expect=400)
 assert call(base,"GET","/api/v1/books/"+str(id))["price"]==95000,"Rejected stock adjustment must not change price"
 for level in ("LOW","OUT","OK"):
  call(base,"GET","/api/v1/admin/inventory?level="+level,token=admin)
 call(base,"POST","/api/v1/favorites/"+str(id),{},token)
 assert call(base,"GET","/api/v1/favorites/"+str(id),token=token)["favorite"]
 assert any(b["id"]==id for b in call(base,"GET","/api/v1/favorites",token=token)["content"])
 call(base,"DELETE","/api/v1/favorites/"+str(id),token=token)
 assert not call(base,"GET","/api/v1/favorites/"+str(id),token=token)["favorite"]
 call(base,"POST","/api/v1/cart/items",dict(bookId=id,quantity=1),token)
 assert call(base,"PUT","/api/v1/cart/items/"+str(id),dict(quantity=2),token)["totalQuantity"]==2
 call(base,"PUT","/api/v1/cart/items/"+str(id),dict(quantity=99),token,expect=400)
 call(base,"DELETE","/api/v1/cart/items/"+str(id),token=token)
 assert call(base,"GET","/api/v1/cart",token=token)["totalQuantity"]==0
 assert not call(base,"GET","/api/v1/reviews/eligibility?bookId="+str(id),token=token)["eligible"]
 call(base,"POST","/api/v1/reviews",dict(bookId=id,rating=5,content="not bought"),token,expect=403)
 retired=call(base,"DELETE","/api/v1/admin/books/"+str(id),token=admin);assert retired["status"]=="INACTIVE"
 call(base,"PATCH","/api/v1/admin/inventory/"+str(id),dict(stock=1),admin,expect=400)
 empty=call(base,"POST","/api/v1/admin/categories",dict(name="Empty "+secrets.token_hex(4)),admin)
 call(base,"DELETE","/api/v1/admin/categories/"+str(empty["id"]),token=admin)
 print("Catalog/category CRUD, search, inventory/price, cart, favorites and review eligibility OK",flush=True)
 promo_body=dict(code="STATES"+secrets.token_hex(5),name="QA states",discountType="fixed",amount=10000,startsAt="2090-01-01T00:00:00Z",endsAt="2099-01-01T00:00:00Z",active=True)
 promotion=call(base,"POST","/api/v1/admin/promotions",promo_body,admin);assert promotion["state"]=="UPCOMING"
 promo_body.update(startsAt="2020-01-01T00:00:00Z",endsAt="2021-01-01T00:00:00Z")
 promotion=call(base,"PUT","/api/v1/admin/promotions/"+str(promotion["id"]),promo_body,admin);assert promotion["state"]=="EXPIRED"
 promo_body.update(active=False)
 promotion=call(base,"PUT","/api/v1/admin/promotions/"+str(promotion["id"]),promo_body,admin);assert promotion["state"]=="DISABLED"
 assert call(base,"DELETE","/api/v1/admin/promotions/"+str(promotion["id"]),token=admin)["deleted"]
 call(base,"GET","/api/v1/orders",token=token)
 call(base,"GET","/api/v1/admin/orders/counts",token=admin)
 call(base,"GET","/api/v1/admin/users?role=ADMIN&active=true",token=admin)
 call(base,"GET","/api/v1/admin/statistics?from=2030-01-02&to=2030-01-01",token=admin,expect=400)
 for state in ("RUNNING","UPCOMING","EXPIRED","DISABLED","EXHAUSTED"):
  result=call(base,"GET","/api/v1/admin/promotions?state="+state,token=admin)
  assert all(promotion["state"]==state for promotion in result["content"]),(state,result)
 print("All five promotion status filters OK",flush=True)

if __name__=="__main__":
 p=argparse.ArgumentParser();p.add_argument("--env",type=Path,required=True);p.add_argument("--base-url",default="http://127.0.0.1:8080");p.add_argument("--smtp-inbox")
 args=p.parse_args();settings=dict(l.split("=",1) for l in args.env.read_text(encoding="utf-8-sig").splitlines() if "=" in l and not l.startswith("#"))
 run(args.base_url,settings,args.smtp_inbox)
