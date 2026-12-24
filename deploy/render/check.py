"""Run after docker build -f deploy/render/Dockerfile -t bookstore-render:check ."""
import os
import secrets
import subprocess
import sys
import time
import json
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "backend" / "scripts"))
from smoke import smoke

BASE = "http://127.0.0.1:19120"
ORIGIN = "https://bookstore-check.onrender.com"
key = secrets.token_hex(24)
project = "bookstore-check-" + secrets.token_hex(4)


def compose(*args):
    subprocess.run(["docker", "compose", "-f", "deploy/render/check.yaml", "-p", project, *args],
                   cwd=ROOT, env=dict(os.environ, CHECK_KEY=key), check=True)


try:
    compose("up", "-d")
    for _ in range(280):
        try:
            with urlopen(BASE + "/ready", timeout=3) as ready:
                assert ready.status == 200
            break
        except (URLError, ConnectionError, TimeoutError):
            time.sleep(2)
    else:
        raise RuntimeError("Startup timeout")
    print("Both services ready", flush=True)
    specs = [json.load(urlopen(BASE + "/openapi/" + service, timeout=60))
             for service in ("identity", "commerce")]
    count = sum(len([m for m in item if m in ("get", "post", "put", "patch", "delete")])
                for spec in specs for item in spec["paths"].values())
    assert count == 57, count  # 56 public operations and the shared health operation in each service.
    for spec in specs:
        assert all(path.startswith("/api/v1/") for path in spec["paths"])
        for path, item in spec["paths"].items():
            for method, operation in item.items():
                if method in ("get", "post", "put", "patch", "delete"):
                    assert operation.get("summary"), path
                    if "/admin/" in path:
                        assert operation["security"] == [{"bearerAuth": []}], path
    assert b"SwaggerUIBundle" in urlopen(BASE + "/docs/init.js").read()
    assert b"API" in urlopen(BASE + "/swagger-ui/index.html").read()
    assert b"SwaggerUIBundle" in urlopen(BASE + "/swagger-ui/swagger-ui-bundle.js").read()
    print("OpenAPI schemas, Vietnamese descriptions, JWT and Swagger assets OK", flush=True)
    if os.environ.get("CHECK_BROWSER_NODE"):
        subprocess.run([os.environ["CHECK_BROWSER_NODE"], str(ROOT / "deploy/render/browser-check.mjs")],
                       cwd=ROOT, check=True)
    assert b'id="root"' in urlopen(BASE + "/admin/statistics").read()
    for origin, expected in [(ORIGIN, 200), ("https://invalid.example", 403)]:
        try:
            result = urlopen(Request(BASE + "/api/v1/books", headers={"Origin": origin})).status
        except HTTPError as error:
            result = error.code
        assert result == expected, result
    smoke(BASE, {"ADMIN_EMAIL": "test-admin@example.test", "ADMIN_PASSWORD": key})
    compose("exec", "-T", "web", "cat", "/sys/fs/cgroup/memory.peak")
except Exception:
    compose("logs", "--tail", "24", "web")
    raise
finally:
    compose("down")
