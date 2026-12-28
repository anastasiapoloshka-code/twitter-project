# Twitter Microservices

## 1. Описание проекта

**Twitter Microservices** — учебное распределённое приложение, реализующее основные функции социальной сети: регистрацию пользователей, авторизацию, публикации, подписки и персональную ленту.

Система построена на микросервисной архитектуре. Каждый микросервис отвечает за отдельную область бизнес-логики и взаимодействует с другими сервисами через REST API.

Реализованы:
- регистрация и вход пользователей;
- JWT-аутентификация и получение профиля;
- роли `subscriber`, `producer`, `administrator`;
- создание, просмотр, редактирование и удаление публикаций;
- подписка на авторов и отмена подписки;
- персональная лента публикаций;
- межсервисное взаимодействие;
- развёртывание в Kubernetes;
- сетевые политики Calico и маршрутизация Istio.

## 2. Архитектура

Система состоит из трёх Java-микросервисов и PostgreSQL.

### User Service

Порт: `8000`.

Регистрация, проверка пароля, выдача JWT, получение профиля и данных пользователей.

### Message Service

Порт: `8002`.

Создание, получение, редактирование и удаление публикаций, формирование персональной ленты. Публиковать сообщения могут пользователи с ролью `producer`.

### Subscription Service

Порт: `8010`.

Создание и отмена подписок, проверка статуса, получение списка подписок и внутренний API для межсервисного взаимодействия. Подписываться можно на пользователей с ролью `producer`.

### PostgreSQL

Используются три отдельные базы данных:

| База данных | Назначение |
|---|---|
| `users_db` | Пользователи и роли |
| `messages_db` | Публикации |
| `subscriptions_db` | Подписки |

Каждый микросервис использует свою базу данных.

## 3. Технологический стек

| Технология | Назначение |
|---|---|
| Java 17 | Язык программирования |
| Spring Boot 3.5.7 | Основа микросервисов |
| Spring Security | Защита REST API |
| Spring Data JPA | Работа с PostgreSQL |
| Maven | Сборка приложений |
| PostgreSQL 19 | База данных |
| Docker / Docker Compose | Контейнеризация и локальный запуск |
| Kubernetes / Minikube | Оркестрация |
| Calico | CNI и сетевые политики |
| Istio 1.32.2 / Envoy | Service Mesh и проксирование |
| JWT | Аутентификация |

## 4. Структура репозитория

```text
twitter-project/
├── user-service/
│   ├── src/
│   ├── pom.xml
│   ├── Dockerfile
│   └── Dockerfile.ui
├── message-service/
│   ├── src/
│   ├── pom.xml
│   └── Dockerfile
├── subscription-service/
│   ├── src/
│   ├── pom.xml
│   └── Dockerfile
├── docker/
│   └── init-databases.sh
├── k8s/
│   ├── postgres.yaml
│   ├── apps.yaml
│   ├── message.yaml
│   ├── ingress.yaml
│   ├── network-policy.yaml
│   ├── istio-network-policy.yaml
│   ├── istio-gateway.yaml
│   └── istio-security.yaml
├── postman/
├── sql/
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

## 5. Требования

Для работы с проектом необходимы:
- Docker Desktop;
- JDK 17;
- Maven;
- kubectl;
- Minikube;
- `istioctl` 1.32.2 для управления установленной версией Istio.

Команды ниже рассчитаны на macOS и запуск из корневой папки репозитория.

## 6. Настройка окружения

Создайте локальный файл `.env` на основе шаблона:

```bash
cp .env.example .env
```

Заполните его собственными значениями. Проект использует переменные:
- `POSTGRES_USER`;
- `POSTGRES_PASSWORD`;
- `SECRET_KEY`;
- `INTERNAL_API_KEY`.

Используйте длинный случайный `SECRET_KEY`. Не добавляйте `.env`, реальные пароли, JWT и резервные копии с персональными данными в Git.

## 7. Сборка Java-приложений

Из корневой папки проекта:

```bash
cd user-service
mvn clean package -DskipTests

cd ../message-service
mvn clean package -DskipTests

cd ../subscription-service
mvn clean package -DskipTests

cd ..
```

JAR-файлы создаются в каталогах `target/`. Это результаты сборки; их не следует добавлять в Git.

## 8. Запуск через Docker Compose

Убедитесь, что Docker Desktop запущен, а `.env` заполнен.

```bash
cd ~/twitter-project
docker compose up -d --build
docker compose ps
```

Проверка health endpoints:

```bash
curl -i http://localhost:8000/health
curl -i http://localhost:8002/health
curl -i http://localhost:8010/health
```

Остановка:

```bash
docker compose down
```

Не используйте `docker compose down -v`, если нужно сохранить данные PostgreSQL.

## 9. Развёртывание в Kubernetes (Minikube)

В проекте используется профиль Minikube `twitter-netpol`.

```bash
minikube start -p twitter-netpol
kubectl config use-context twitter-netpol
minikube status -p twitter-netpol
kubectl get nodes
```

Проверка Calico:

```bash
kubectl get pods -n kube-system | grep calico
```

### 9.1. Namespace и Secret

```bash
kubectl create namespace twitter \
  --dry-run=client -o yaml | kubectl apply -f -
```

Создать или обновить Secret из локального `.env`:

```bash
kubectl create secret generic twitter-secrets \
  --namespace twitter \
  --from-env-file=.env \
  --dry-run=client -o yaml | kubectl apply -f -
```

Перед выполнением проверьте, что `.env` содержит переменные, ожидаемые Kubernetes-манифестами.

### 9.2. Загрузка образов

Пример тегов, использовавшихся в проверенном развёртывании:

```bash
minikube image load -p twitter-netpol postgres:19
minikube image load -p twitter-netpol twitter-user-service:java-1.3
minikube image load -p twitter-netpol twitter-message-service:java-1.0
minikube image load -p twitter-netpol twitter-subscription-service:java-1.0
```

Если образы пересобраны с другими тегами, обновите команды и поля `image` в манифестах.

### 9.3. Применение манифестов

```bash
kubectl apply -f k8s/postgres.yaml
kubectl apply -f k8s/apps.yaml
kubectl apply -f k8s/message.yaml
```

Проверка:

```bash
kubectl get pods -n twitter
kubectl get services -n twitter
kubectl get deployments -n twitter
kubectl get pvc -n twitter
```

Дождитесь готовности Pod и контейнеров.

## 10. Сетевые политики Calico

В проекте применяются Kubernetes NetworkPolicy. Настроены запрет трафика по умолчанию для выбранных приложений и разрешения для необходимых направлений: входящего трафика, межсервисного взаимодействия, доступа к PostgreSQL, DNS и компонентов Istio.

Применить политики:

```bash
kubectl apply -f k8s/network-policy.yaml
kubectl apply -f k8s/istio-network-policy.yaml
```

Проверить:

```bash
kubectl get networkpolicy -n twitter
```

Фактические разрешённые направления определяются содержимым YAML-манифестов.

## 11. Istio Service Mesh

В проекте используется Istio 1.32.2.

Основные компоненты:
- **Istiod** — управляющая плоскость;
- **Ingress Gateway** — входная точка HTTP-трафика;
- **Envoy Sidecar** — прокси внутри Pod приложения;
- **Gateway** — конфигурация входящего трафика;
- **VirtualService** — правила маршрутизации;
- **AuthorizationPolicy** — контроль доступа на уровне Service Mesh.

Проверка клиента и кластера:

```bash
istioctl version
istioctl x precheck
```

Установка, если Istio ещё не установлен:

```bash
istioctl install --set profile=default -y
```

Включение автоматического внедрения Sidecar:

```bash
kubectl label namespace twitter istio-injection=enabled --overwrite
```

Перезапуск приложений для внедрения Envoy:

```bash
kubectl rollout restart deployment/user-service -n twitter
kubectl rollout restart deployment/message-service -n twitter
kubectl rollout restart deployment/subscription-service -n twitter
```

Применение конфигурации:

```bash
kubectl apply -f k8s/istio-gateway.yaml
kubectl apply -f k8s/istio-security.yaml
```

Проверка:

```bash
kubectl get pods -n istio-system
kubectl get pods -n twitter
kubectl get gateway,virtualservice -n twitter
kubectl get authorizationpolicy -n twitter
istioctl analyze -n twitter
```

В текущей конфигурации PostgreSQL не подключён к Service Mesh через Sidecar.

## 12. Внешний доступ и Login UI

Для локального доступа к LoadBalancer Minikube используется туннель:

```bash
minikube tunnel -p twitter-netpol
```

Команду нужно оставить работающей в отдельном окне терминала.

После настройки Gateway:
- базовый адрес: `http://127.0.0.1`;
- интерфейс входа и регистрации: `http://127.0.0.1/ui/index.html`.

Login UI размещён в User Service как статический ресурс Spring Boot. Он поддерживает регистрацию, вход, получение JWT, просмотр профиля и выход из аккаунта.

В текущей реализации JWT хранится в `sessionStorage` браузера и передаётся в защищённые API через заголовок `Authorization: Bearer`.

## 13. REST API

Защищённые запросы требуют заголовок:

```http
Authorization: Bearer <JWT_TOKEN>
```

### 13.1. User Service

| Метод | Endpoint | Назначение |
|---|---|---|
| `POST` | `/users/register` | Регистрация |
| `POST` | `/users/login` | Вход и получение JWT |
| `GET` | `/users/me` | Собственный профиль |
| `GET` | `/users/{userId}` | Получение пользователя |
| `GET` | `/health` | Проверка состояния |

### 13.2. Subscription Service

| Метод | Endpoint | Назначение |
|---|---|---|
| `POST` | `/subscriptions/{authorId}` | Подписаться на автора |
| `DELETE` | `/subscriptions/{authorId}` | Отписаться от автора |
| `GET` | `/subscriptions` | Получить свои подписки |
| `GET` | `/subscriptions/{authorId}/status` | Проверить статус подписки |
| `GET` | `/health` | Проверка состояния |

Подписываться можно на пользователей с ролью `producer`.

### 13.3. Message Service

| Метод | Endpoint | Назначение |
|---|---|---|
| `POST` | `/messages` | Создать публикацию |
| `GET` | `/messages/{messageId}` | Получить публикацию |
| `PATCH` | `/messages/{messageId}` | Изменить публикацию |
| `DELETE` | `/messages/{messageId}` | Удалить публикацию |
| `GET` | `/feed` | Персональная лента |
| `GET` | `/health` | Проверка состояния |

Создавать публикации могут пользователи с ролью `producer`.

## 14. Примеры проверки API

Получение JWT:

```bash
TOKEN=$(curl -s -X POST http://127.0.0.1/users/login \
  -H "Content-Type: application/json" \
  -d '{"email":"EMAIL","password":"PASSWORD"}' \
  | python3 -c 'import sys,json; print(json.load(sys.stdin)["access_token"])')
```

Получение профиля:

```bash
curl -i http://127.0.0.1/users/me \
  -H "Authorization: Bearer $TOKEN"
```

Создание подписки (подставьте ID автора с ролью `producer`):

```bash
curl -i -X POST http://127.0.0.1/subscriptions/AUTHOR_ID \
  -H "Authorization: Bearer $TOKEN"
```

Получение списка подписок:

```bash
curl -i http://127.0.0.1/subscriptions \
  -H "Authorization: Bearer $TOKEN"
```

Создание публикации (используйте JWT пользователя с ролью `producer`):

```bash
curl -i -X POST http://127.0.0.1/messages \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $PRODUCER_TOKEN" \
  -d '{"text":"Моя первая публикация"}'
```

Получение публикации:

```bash
curl -i http://127.0.0.1/messages/MESSAGE_ID \
  -H "Authorization: Bearer $TOKEN"
```

Получение персональной ленты:

```bash
curl -i "http://127.0.0.1/feed?limit=20" \
  -H "Authorization: Bearer $TOKEN"
```

## 15. Результаты функционального тестирования

В ходе проверки развёрнутой системы получены следующие результаты:

| Проверка | Результат |
|---|---|
| Health User Service | `200 OK` |
| Health Message Service | `200 OK` |
| Health Subscription Service | `200 OK` |
| Регистрация пользователя | `201 Created` |
| Авторизация пользователя | `200 OK` |
| Получение профиля с JWT | `200 OK` |
| Создание подписки | `201 Created` |
| Получение списка подписок | `200 OK` |
| Создание публикации от Producer | `201 Created` |
| Получение публикации | `200 OK` |
| Получение персональной ленты | `200 OK` |
| Istio Gateway | Проверен |
| Envoy Sidecar | Работают в трёх Java-сервисах |
| Kubernetes NetworkPolicy | Применены |

Результаты относятся к фактически проведённым проверкам в локальном окружении Minikube.

## 16. Резервное копирование PostgreSQL

Для резервного копирования баз данных в Kubernetes можно использовать `pg_dump` внутри Pod PostgreSQL.

Пример для `users_db`:

```bash
mkdir -p backups

kubectl exec -n twitter deployment/postgres -- \
  sh -c 'pg_dump -U "$POSTGRES_USER" users_db' \
  > backups/users_db.sql
```

Аналогично создаются дампы `messages_db` и `subscriptions_db`, с заменой имени базы данных.

Пример восстановления:

```bash
kubectl exec -i -n twitter deployment/postgres -- \
  sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d users_db' \
  < backups/users_db.sql
```

Перед восстановлением проверьте целевую базу и наличие актуальной резервной копии. Дампы могут содержать персональные данные и не должны публиковаться в открытом репозитории.

## 17. Остановка и повторный запуск

Остановить Minikube:

```bash
minikube stop -p twitter-netpol
```

Запустить существующий кластер:

```bash
minikube start -p twitter-netpol
kubectl config use-context twitter-netpol
```

Проверить состояние:

```bash
kubectl get pods -n twitter
kubectl get pods -n istio-system
```

При необходимости снова запустить туннель:

```bash
minikube tunnel -p twitter-netpol
```

Для остановки Docker Compose:

```bash
docker compose down
```

Не удаляйте PVC и Docker volumes, если требуется сохранить данные PostgreSQL.

## 18. Безопасность

В проекте используются:
- JWT для пользовательской аутентификации;
- Spring Security для защиты REST API;
- роли пользователей для ограничения бизнес-операций;
- внутренний API-ключ для отдельных межсервисных запросов;
- Kubernetes Secrets для передачи конфиденциальных переменных;
- Calico NetworkPolicy для сетевой изоляции;
- Istio AuthorizationPolicy для контроля доступа между workload.

Для промышленного использования дополнительно необходимы безопасное хранение и ротация секретов, HTTPS, управление сроком жизни JWT и усиленная защита пользовательских токенов.

## 19. Заключение

В рамках проекта разработана и развёрнута микросервисная система социальной сети.

Реализованы управление пользователями, JWT-аутентификация, публикации, подписки и персональная лента.

Для запуска и оркестрации используются Docker, Docker Compose, Kubernetes и Minikube. Сетевая инфраструктура построена на Calico, а управление межсервисным трафиком реализовано с помощью Istio и Envoy.

Работоспособность основных сценариев проверена в локальном Kubernetes-кластере.
