from fastapi import FastAPI, HTTPException, Depends
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from pydantic import BaseModel, Field
import psycopg
import httpx
import jwt
import os

from database import get_connection

INTERNAL_API_KEY = os.getenv("INTERNAL_API_KEY")
app = FastAPI(title="MessageService")

security = HTTPBearer()

SECRET_KEY = os.getenv("SECRET_KEY")

if not SECRET_KEY:
    raise RuntimeError("SECRET_KEY is not configured")
ALGORITHM = "HS256"

USER_SERVICE_URL = os.getenv(
    "USER_SERVICE_URL",
    "http://127.0.0.1:8000"
)

SUBSCRIPTION_SERVICE_URL = os.getenv(
    "SUBSCRIPTION_SERVICE_URL",
    "http://127.0.0.1:8010"
)


class MessageCreate(BaseModel):
    text: str = Field(min_length=1)


class MessageUpdate(BaseModel):
    text: str = Field(min_length=1)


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
        raise HTTPException(401, "Invalid token")


def get_user(user_id: int):
    try:
        response = httpx.get(
            f"{USER_SERVICE_URL}/users/{user_id}",
            timeout=5
        )
    except httpx.RequestError:
        raise HTTPException(503, "UserService unavailable")

    if response.status_code == 404:
        raise HTTPException(404, "User not found")

    if response.status_code != 200:
        raise HTTPException(503, "UserService error")

    return response.json()


def get_author_ids(user_id: int):
    try:
        response = httpx.get(
    f"{SUBSCRIPTION_SERVICE_URL}/internal/users/{user_id}/subscriptions/authors",
    headers={
        "X-Internal-API-Key": INTERNAL_API_KEY
    },
    timeout=5
)
    except httpx.RequestError:
        raise HTTPException(503, "SubscriptionService unavailable")

    if response.status_code != 200:
        raise HTTPException(503, "SubscriptionService error")

    return response.json()["author_ids"]


@app.get("/")
def home():
    return {"message": "MessageService is running"}


@app.get("/health")
def health():
    return {"status": "OK"}


@app.post("/messages", status_code=201)
def create_message(
    message: MessageCreate,
    user_id: int = Depends(get_current_user)
):
    user = get_user(user_id)

    if user["role"] != "producer":
        raise HTTPException(
            403,
            "Only producers can publish messages"
        )

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                INSERT INTO messages (text, author_id)
                VALUES (%s, %s)
                RETURNING id, text, author_id, created_at, updated_at
                """,
                (message.text, user_id)
            )

            new_message = cursor.fetchone()

    return new_message


@app.get("/messages/{message_id}")
def get_message(message_id: int):
    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                SELECT id, text, author_id, created_at, updated_at
                FROM messages
                WHERE id = %s
                """,
                (message_id,)
            )

            message = cursor.fetchone()

    if message is None:
        raise HTTPException(404, "Message not found")

    return message


@app.patch("/messages/{message_id}")
def update_message(
    message_id: int,
    message: MessageUpdate,
    user_id: int = Depends(get_current_user)
):
    user = get_user(user_id)
    is_admin = user["role"] == "administrator"

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                UPDATE messages
                SET text = %s,
                    updated_at = NOW()
                WHERE id = %s
                  AND (author_id = %s OR %s = TRUE)
                RETURNING id, text, author_id, created_at, updated_at
                """,
                (message.text, message_id, user_id, is_admin)
            )

            updated_message = cursor.fetchone()

    if updated_message is None:
        raise HTTPException(
            404,
            "Message not found or you are not allowed to edit it"
        )

    return updated_message

@app.delete("/messages/{message_id}")
def delete_message(
    message_id: int,
    user_id: int = Depends(get_current_user)
):
    user = get_user(user_id)
    is_admin = user["role"] == "administrator"

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                DELETE FROM messages
                WHERE id = %s
                  AND (author_id = %s OR %s = TRUE)
                RETURNING id
                """,
                (message_id, user_id, is_admin)
            )

            deleted = cursor.fetchone()

    if deleted is None:
        raise HTTPException(
            404,
            "Message not found or you are not allowed to delete it"
        )

    return {
        "message": "Message deleted",
        "message_id": message_id
    }


@app.get("/feed")
def get_feed(
    limit: int = 20,
    before_id: int | None = None,
    user_id: int = Depends(get_current_user)
):
    if limit < 1 or limit > 100:
        raise HTTPException(
            422,
            "Limit must be between 1 and 100"
        )

    if before_id is not None and before_id < 1:
        raise HTTPException(
            422,
            "before_id must be greater than 0"
        )

    author_ids = get_author_ids(user_id)

    if not author_ids:
        return {
            "user_id": user_id,
            "messages": [],
            "next_before_id": None
        }

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                SELECT id, text, author_id, created_at, updated_at
                FROM messages
                WHERE author_id = ANY(%s)
                AND (%s::BIGINT IS NULL OR id < %s)
                ORDER BY id DESC
                LIMIT %s
                """,
                (author_ids, before_id, before_id, limit)
            )

            messages = cursor.fetchall()

    next_before_id = (
        messages[-1]["id"] if len(messages) == limit else None
    )

    return {
        "user_id": user_id,
        "messages": messages,
        "next_before_id": next_before_id
    }