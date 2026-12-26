from datetime import datetime, timedelta, timezone
import jwt
import os

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, EmailStr
from typing import Literal
from pwdlib import PasswordHash
from fastapi import Depends
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
import psycopg

from database import get_connection


app = FastAPI(title="UserService")

password_hash = PasswordHash.recommended()
SECRET_KEY = os.getenv("SECRET_KEY")

if not SECRET_KEY:
    raise RuntimeError("SECRET_KEY is not configured")

ALGORITHM = "HS256"
TOKEN_EXPIRE_MINUTES = 30

security = HTTPBearer()

def get_current_user(
    credentials: HTTPAuthorizationCredentials = Depends(security)
):
    token = credentials.credentials

    try:
        payload = jwt.decode(
            token,
            SECRET_KEY,
            algorithms=[ALGORITHM]
        )

        user_id = int(payload["sub"])

    except (jwt.InvalidTokenError, KeyError, ValueError):
        raise HTTPException(
            status_code=401,
            detail="Invalid token"
        )

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                SELECT id, firstname, lastname, email, role
                FROM users
                WHERE id = %s
                """,
                (user_id,)
            )

            user = cursor.fetchone()

    if user is None:
        raise HTTPException(401, "User not found")

    return user

class UserCreate(BaseModel):
    firstname: str
    lastname: str
    email: EmailStr
    phone_number: str | None = None
    password: str
    role: Literal[
        "user",
        "producer",
        "subscriber",
        "administrator"
    ]

class UserLogin(BaseModel):
    email: EmailStr
    password: str


@app.get("/")
def home():
    return {"message": "UserService is running"}


@app.get("/health")
def health():
    return {"status": "OK"}


@app.get("/users/me")
def get_my_profile(
    current_user = Depends(get_current_user)
):
    return current_user

@app.get("/users/{user_id}")
def get_user(user_id: int):

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                SELECT id, firstname, lastname, email,
                       phone_number, role, created_at
                FROM users
                WHERE id = %s
                """,
                (user_id,)
            )

            user = cursor.fetchone()

    if user is None:
        raise HTTPException(404, "User not found")

    return user


@app.post("/users/register", status_code=201)
def register_user(user: UserCreate):

    hashed_password = password_hash.hash(user.password)

    try:
        with get_connection() as conn:
            with conn.cursor() as cursor:
                cursor.execute(
                    """
                    INSERT INTO users
                    (firstname, lastname, email,
                     phone_number, password, role)
                    VALUES (%s, %s, %s, %s, %s, %s)
                    RETURNING id, firstname, lastname, email, role
                    """,
                    (
                        user.firstname,
                        user.lastname,
                        user.email,
                        user.phone_number,
                        hashed_password,
                        user.role
                    )
                )

                new_user = cursor.fetchone()

    except psycopg.errors.UniqueViolation:
        raise HTTPException(
            status_code=409,
            detail="Email already exists"
        )

    return new_user

@app.post("/users/login")
def login_user(user: UserLogin):

    with get_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                SELECT id, email, password, role
                FROM users
                WHERE email = %s
                """,
                (user.email,)
            )

            db_user = cursor.fetchone()

    if db_user is None:
        raise HTTPException(
            status_code=401,
            detail="Invalid email or password"
        )

    if not password_hash.verify(
        user.password,
        db_user["password"]
    ):
        raise HTTPException(
            status_code=401,
            detail="Invalid email or password"
        )

    expires = datetime.now(timezone.utc) + timedelta(
        minutes=TOKEN_EXPIRE_MINUTES
    )

    token = jwt.encode(
        {
            "sub": str(db_user["id"]),
            "role": db_user["role"],
            "exp": expires
        },
        SECRET_KEY,
        algorithm=ALGORITHM
    )

    return {
        "access_token": token,
        "token_type": "bearer"
    }
