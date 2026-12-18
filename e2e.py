import json
import os
import time
import uuid
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

base = os.environ["TASKS_BASE_URL"].rstrip("/")


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def call(method, path, payload=None):
    body = None if payload is None else json.dumps(payload).encode()
    request = Request(
        base + path, data=body, method=method,
        headers={"Content-Type": "application/json"})
    try:
        response = urlopen(request, timeout=5)
    except HTTPError as error:
        response = error
    with response:
        raw = response.read().decode()
        return response.status, response.headers, raw


# GET несуществующей задачи должен вернуть 404:
# одновременно ждём HTTP-сервер перед проверкой создания задачи.
deadline = time.monotonic() + 60
while True:
    try:
        status, _, _ = call("GET", "/tasks/0")
        if status == 404:
            break
    except (URLError, TimeoutError):
        pass
    if time.monotonic() >= deadline:
        raise RuntimeError("Application is not ready")
    time.sleep(0.5)

name = "e2e-" + uuid.uuid4().hex
status, headers, raw = call("POST", "/tasks", {"title": "  " + name + "  "})
require(status == 201, f"Expected 201, got {status}: {raw}")
require("application/json" in headers.get("Content-Type", ""),
        "Expected JSON response")
created = json.loads(raw)
require(type(created["id"]) is int and created["id"] > 0,
        "Expected positive task id")
require(created["title"] == name, "Title was not normalized")
require(headers.get("Location") == f"/tasks/{created['id']}",
        "Unexpected Location")

status, _, raw = call("GET", headers["Location"])
require(status == 200, f"Expected 200, got {status}: {raw}")
require(json.loads(raw) == created, "Read result differs from creation")

status, _, raw = call("POST", "/tasks", {"title": "   "})
require(status == 400, f"Expected 400, got {status}: {raw}")
print("E2E passed")
