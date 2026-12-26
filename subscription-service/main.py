from fastapi import FastAPI, HTTPException, Depends
from fastapi import FastAPI, HTTPException, Depends, Header
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
import psycopg
import httpx
import jwt
import os
import secrets

from database import get_connection


app = FastAPI(title="SubscriptionService")

security = HTTPBearer()

SECRET_KEY = os.getenv("SECRET_KEY")

if not SECRET_KEY:
    raise RuntimeError("SECRET_KEY is not configured")
ALGORITHM = "HS256"

USER_SERVICE_URL = os.getenv(
    "USER_SERVICE_URL",
    "http://127.0.0.1:8000"
)


def get_current_user(
    credentials: HTTPAuthorizationCredentials = Depends(security)
):
    try:
        payload = jwt.decode(
            credentials.credentials,
            SECRET_KEY,
            algorithms=[ALGORITHM]
        )

        return int(payload["sub"])

    except (jwt.InvalidTokenError, KeyError, ValueError):
        raise HTTPException(
            status_code=401,
            detail="Invalid token"
        )


def get_user(user_id: int):

    try:
        response = httpx.get(
            f"{USER_SERVICE_URL}/users/{user_id}",
            timeout=5
        )

    except httpx.RequestError:
        raise HTTPException(
            status_code=503,
            detail="UserService unavailable"
        )

    if response.status_code == 404:
        raise HTTPException(404, "User not found")

    if response.status_code != 200:
        raise HTTPException(503, "UserService error")

    return response.json()


@app.get("/")
def home():
    return {"message": "SubscriptionService is running"}


@app.get("/health")
def health():
    return {"status": "OK"}


@app.post("/subscriptions/{author_id}", status_code=201)
def subscribe(
    author_id: int,
    subscriber_id: int = Depends(get_current_user)
):

    if subscriber_id == author_id:
        raise HTTPException(
            422,
            "You cannot subscribe to yourself"
        )

    subscriber = get_user(subscriber_id)
    author = get_user(author_id)

    if subscriber["role"] != "subscriber":
        raise HTTPException(
            403,
            "Only subscribers can subscribe"
        )

    if author["role"] != "producer":
        raise HTTPException(
            403,
            "You can subscribe only to producers"
        )

    try:
        with get_connection() as conn:
            with conn.cursor() as cursor:
                cursor.execute(
                    """
                    INSERT INTO subscriptions
                    (subscriber_id, author_id)
                    VALUES (%s, %s)
                    RETURNING subscriber_id, author_id, created_at
                    """,
                    (subscriber_id, author_id)
                )

                subscription = cursor.fetchone()

    except psycopg.errors.UniqueViolation:
        raise HTTPException(
            409,
            "Subscription already exists"
        )

    return subscription


@app.delete("/subscriptions/{author_id}")
def unsubscribe(
    author_id: int,
    subscriber_id: int = Depends(get_current_user)
):

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                DELETE FROM subscriptions
                WHERE subscriber_id = %s
                  AND author_id = %s
                RETURNING subscriber_id, author_id
                """,
                (subscriber_id, author_id)
            )

            deleted = cursor.fetchone()

    if deleted is None:
        raise HTTPException(
            404,
            "Subscription not found"
        )

    return {
        "message": "Successfully unsubscribed",
        "subscriber_id": subscriber_id,
        "author_id": author_id
    }

@app.get("/subscriptions/{author_id}/status")
def subscription_status(
    author_id: int,
    subscriber_id: int = Depends(get_current_user)
):

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM subscriptions
                    WHERE subscriber_id = %s
                      AND author_id = %s
                ) AS subscribed
                """,
                (subscriber_id, author_id)
            )

            result = cursor.fetchone()

    return {
        "subscriber_id": subscriber_id,
        "author_id": author_id,
        "subscribed": result["subscribed"]
    }


@app.get("/subscriptions")
def get_my_subscriptions(
    subscriber_id: int = Depends(get_current_user)
):

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                SELECT author_id, created_at
                FROM subscriptions
                WHERE subscriber_id = %s
                ORDER BY created_at DESC
                """,
                (subscriber_id,)
            )

            subscriptions = cursor.fetchall()

    return subscriptions


@app.get("/internal/users/{user_id}/subscriptions/authors")
def get_subscription_authors(
    user_id: int,
    x_internal_api_key: str | None = Header(None)
):
    expected_key = os.getenv("INTERNAL_API_KEY")

    if (
    not expected_key
    or not x_internal_api_key
    or not secrets.compare_digest(
        x_internal_api_key,
        expected_key
    )
    ):
        raise HTTPException(
        status_code=403,
        detail="Forbidden"
    )

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                SELECT author_id
                FROM subscriptions
                WHERE subscriber_id = %s
                ORDER BY created_at DESC
                """,
                (user_id,)
            )

            authors = cursor.fetchall()

    return {
        "user_id": user_id,
        "author_ids": [
            item["author_id"] for item in authors
        ]
    }