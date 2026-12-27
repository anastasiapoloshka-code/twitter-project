import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from fastapi.testclient import TestClient
from main import app, get_current_user

client = TestClient(app)


def test_home():
    response = client.get("/")

    assert response.status_code == 200
    assert response.json()["message"] == "MessageService is running"


def test_health():
    response = client.get("/health")

    assert response.status_code == 200
    assert response.json()["status"] == "OK"

def test_feed_invalid_limit():
    app.dependency_overrides[get_current_user] = lambda: 11

    try:
        response = client.get("/feed?limit=0")
        assert response.status_code == 422

    finally:
        app.dependency_overrides.clear()