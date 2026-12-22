"""Run after docker build -f deploy/render/Dockerfile -t bookstore-render:check ."""
import os
import secrets
import subprocess
import sys
import time
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))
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
