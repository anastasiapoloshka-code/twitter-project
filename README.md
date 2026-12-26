# Twitter Project

Учебный проект микросервисной социальной сети.

## Архитектура

Проект состоит из трёх микросервисов:

### UserService
- Регистрация пользователей
- Авторизация
- JWT-токены
- Получение профиля пользователя

### SubscriptionService
- Подписка на авторов
- Отписка
- Проверка статуса подписки
- Получение списка авторов

### MessageService
- Создание сообщений
- Получение сообщений
- Редактирование сообщений
- Удаление сообщений
- Формирование ленты подписок

## Технологии

- Python
- FastAPI
- PostgreSQL
- Psycopg
- JWT
- Uvicorn

## Базы данных

- users_db
- subscriptions_db
- messages_db

## Порты

- UserService: 8000
- SubscriptionService: 8010
- MessageService: 8002

## Запуск

Каждый микросервис запускается отдельно
в собственном виртуальном окружении.

Для запуска используется команда:

uvicorn main:app --reload --port PORT

Документация API доступна через /docs.

## Подготовка проекта

Для работы необходимы:
- Python 3.11+
- PostgreSQL
- DBeaver (для работы с базами данных)

Перед запуском необходимо создать три базы:
- users_db
- subscriptions_db
- messages_db

SQL-файлы для создания таблиц находятся в папке sql.

## Установка зависимостей

В каждом сервисе необходимо создать виртуальное окружение:

python3 -m venv .venv

Активировать его:

source .venv/bin/activate

Установить зависимости:

pip install -r requirements.txt

## Запуск сервисов

UserService:

uvicorn main:app --reload --port 8000

SubscriptionService:

uvicorn main:app --reload --port 8010

MessageService:

uvicorn main:app --reload --port 8002

## API документация

UserService: http://127.0.0.1:8000/docs

SubscriptionService: http://127.0.0.1:8010/docs

MessageService: http://127.0.0.1:8002/docs