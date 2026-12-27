from fastapi.testclient import TestClient
from main import app

client = TestClient(app)


def test_home():
    response = client.get("/")

    assert response.status_code == 200
    assert response.json() == {
        "message": "UserService is running"
    }


def test_health():
    response = client.get("/health")

    assert response.status_code == 200
    assert response.json() == {
        "status": "OK"
    }

def test_admin_registration_forbidden():
    response = client.post(
        "/users/register",
        json={
            "firstname": "Test",
            "lastname": "Admin",
            "email": "fake2.admin@example.com",
            "phone_number": "+79009990000",
            "password": "AdminTest123!",
            "role": "administrator"
        }
    )

    assert response.status_code == 422