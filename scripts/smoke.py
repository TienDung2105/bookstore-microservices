"""Exercise the storefront through the Compose gateway and clean up the stock reservation."""
import argparse
import json
import secrets
from decimal import Decimal
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import Request, urlopen


def request(base, method, path, body=None, token=None, expected_status=200):
    headers = {"Accept": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    data = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode("utf-8")
    call = Request(base + path, data=data, method=method, headers=headers)
    try:
        with urlopen(call, timeout=20) as response:
            status, raw = response.status, response.read()
    except HTTPError as error:
        status, raw = error.code, error.read()
    if status != expected_status:
        raise RuntimeError(f"{method} {path} returned {status}, expected {expected_status}: {raw[:500]!r}")
    if not raw or expected_status >= 400:
        return None
    result = json.loads(raw, parse_float=Decimal)
    return result.get("data", result)


def smoke(base, admin_settings=None):
    request(base, "GET", "/api/v1/health")
    request(base, "GET", "/internal/session", expected_status=404)
    request(base, "GET", "/api/v1/cart", expected_status=401)
    books = request(base, "GET", "/api/v1/books?inStock=true")["content"]
    if not books:
        raise RuntimeError("Enable the demo catalog or add a book with stock first.")
    email = f"smoke-{secrets.token_hex(6)}@example.test"
    password = f"Smoke9{secrets.token_hex(10)}"
    request(base, "POST", "/api/v1/auth/register",
            {"email": email, "password": password, "confirmPassword": password}, expected_status=201)
    login = request(base, "POST", "/api/v1/auth/login", {"identifier": email, "password": password})
    token = login["accessToken"]
    request(base, "GET", "/api/v1/admin/books", token=token, expected_status=403)
    address = "10 Pho Sach, Ha Noi"
    profile = request(base, "PUT", "/api/v1/me",
                      {"fullName": "Smoke Test", "email": email, "phone": None, "address": address}, token)
    assert profile["address"] == address
    request(base, "POST", "/api/v1/cart/items", {"bookId": books[0]["id"], "quantity": 1}, token)
    preview = request(base, "POST", "/api/v1/orders/preview", {}, token)
    assert preview["shippingAddress"] == address
    order_fields = {"recipientName": "Smoke Test", "recipientPhone": "0901234567", "shippingAddress": address,
                    "paymentMethod": "COD", "expectedTotal": str(preview["total"] + 1)}
    request(base, "POST", "/api/v1/orders", order_fields, token, expected_status=409)
    order_fields["expectedTotal"] = str(preview["total"])
    order = request(base, "POST", "/api/v1/orders", order_fields, token)
    path = f"/api/v1/orders/{order['id']}"
    try:
        assert request(base, "GET", path, token=token)["status"] == "PENDING"
    finally:
        cancelled = request(base, "POST", path + "/cancel", {"reason": "Smoke test"}, token)
        assert cancelled["status"] == "CANCELLED"
    if admin_settings:
        check_admin(base, admin_settings, login["user"]["id"], order["id"], token)
    print("Smoke test passed")


def check_admin(base, settings, user_id, order_id, customer_token):
    login = request(base, "POST", "/api/v1/auth/login",
                    {"identifier": settings["ADMIN_EMAIL"], "password": settings["ADMIN_PASSWORD"]})
    token = login["accessToken"]
    user_path = f"/api/v1/admin/users/{user_id}"
    assert request(base, "GET", user_path, token=token)["orderCount"] == 1
    order = request(base, "GET", f"/api/v1/admin/orders/{order_id}", token=token)
    assert order["customerEmail"].endswith("@example.test")
    request(base, "GET", "/api/v1/admin/statistics", token=token)
    request(base, "PATCH", user_path + "/status", {"active": False}, token)
    try:
        request(base, "GET", "/api/v1/cart", token=customer_token, expected_status=401)
    finally:
        request(base, "PATCH", user_path + "/status", {"active": True}, token)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--admin-env", type=Path, help="Local Compose .env with the demo administrator settings")
    arguments = parser.parse_args()
    settings = None
    if arguments.admin_env:
        settings = dict(line.split("=", 1) for line in arguments.admin_env.read_text(encoding="utf-8").splitlines()
                        if line.startswith(("ADMIN_EMAIL=", "ADMIN_PASSWORD=")))
        if not settings.get("ADMIN_EMAIL") or not settings.get("ADMIN_PASSWORD"):
            parser.error("ADMIN_EMAIL and ADMIN_PASSWORD are required for the admin checks")
    smoke(arguments.base_url.rstrip("/"), settings)
