# Ставимо клод для розробки і тестуємо PowerShell
```
irm https://claude.ai/install.ps1 | iex
Test-Path "$env:USERPROFILE\.local\bin\claude.exe"
[Environment]::SetEnvironmentVariable("Path", $env:Path + ";$env:USERPROFILE\.local\bin", "User")

claude --version

claude

/init

Проаналізуй структуру проєкту, технології,
залежності та основні архітектурні рішення та запиши у spec.md

Додай у CLAUDE.md, додай правила кодування, архітектури та тестування.

/cost

/model

claude --resume 
```


# Робота з dotnet
```
dotnet build
dotnet run
dotnet watch

dotnet tool install --global dotnet-ef
dotnet ef migrations add AddIdentityTabels
dotnet ef database update
```

# Build Project

```
docker build -t test-api .
docker build --no-cache -t test-api .
docker run -d --restart=always --name test-api-container -p 8154:8080 test-api
docker run -d --restart=always --name test-api-container -p 8154:8434 --env-file .env test-api

docker tag test-api:latest novakvova/test-api:latest
docker push novakvova/test-api:latest

```

## nginx options
```
server {
    server_name   test.itstep.click *.test.itstep.click;
    client_max_body_size 200M;
    location / {
       proxy_pass         http://localhost:2454;
       proxy_http_version 1.1;
       proxy_set_header   Upgrade $http_upgrade;
       proxy_set_header   Connection keep-alive;
       proxy_set_header   Host $host;
       proxy_cache_bypass $http_upgrade;
       proxy_set_header   X-Forwarded-For $proxy_add_x_forwarded_for;
       proxy_set_header   X-Forwarded-Proto $scheme;
    }
}

server {
    server_name   test-api.itstep.click *.test-api.itstep.click;
    client_max_body_size 200M;
    location / {
       proxy_pass         http://localhost:8154;
       proxy_http_version 1.1;
       proxy_set_header   Upgrade $http_upgrade;
       proxy_set_header   Connection keep-alive;
       proxy_set_header   Host $host;
       proxy_cache_bypass $http_upgrade;
       proxy_set_header   X-Forwarded-For $proxy_add_x_forwarded_for;
       proxy_set_header   X-Forwarded-Proto $scheme;
    }
}

```
# Запуск проєкту на сервері (Docker Compose)

Схема: `nginx (хост, HTTPS)` → контейнери `web` (фронт, :8080) і `api` (Spring Boot, :8434) → `db` (PostgreSQL) + `db-backup` (щоденні дампи БД).

| Сервіс | Образ | Порт на хості | Домен |
|---|---|---|---|
| `web` | `novakvova/sonora-app` | 8080 | https://sonora.itstep.click |
| `api` | `novakvova/sonora-api` | 8434 | https://sonora-api.itstep.click |
| `db` | `postgres:17-alpine` | 5432 | — |
| `db-backup` | `prodrigestivill/postgres-backup-local:17` | — | дампи в `./backups` |

## 1. Зібрати і запушити образи (на ПК розробника)

Потрібен запущений Docker Desktop і `docker login`.

```
build_and_push.bat
```

Скрипт збирає `sonora-app` і `sonora-api` та пушить їх у Docker Hub.
`VITE_API_URL` (адреса API) **вшивається у фронтенд під час збірки**: якщо домен API змінився, змініть його в `build_and_push.bat` і перезберіть фронт.

## 2. Підготувати папку на сервері

На сервер потрібні лише два файли (приклад — папка `sonora.itstep.click/` у репозиторії):

```
mkdir -p /opt/sonora && cd /opt/sonora
# скопіювати сюди docker-compose.yml і .env
```

`.env` робиться з `.env.example`. Обов'язково заповнити:

| Змінна | Значення для сервера | Навіщо |
|---|---|---|
| `API_URL` | `https://sonora-api.itstep.click` | OAuth-redirect бекенду |
| `FRONTEND_ORIGIN` | `https://sonora.itstep.click` | посилання скидання пароля, повернення після Google-входу |
| `CORS_ORIGINS` | `https://sonora.itstep.click` | з яких сайтів API приймає запити (через кому, без пробілів) |
| `DB_NAME`, `DB_USER`, `DB_PASSWORD` | свої значення | локальна БД у контейнері |
| `JWT_SECRET` | випадковий рядок ≥ 32 символи | підпис токенів |
| `MAIL_USER`, `MAIL_APP_PASSWORD` | скринька ukr.net і пароль застосунку | відправка OTP-кодів і листів |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | з Google Cloud Console (необов'язково) | вхід через Google |

> **Важливо:** файл `JavaSpringBootSpotify/.env` у Docker **не потрапляє**. Усі секрети (пошта, JWT, БД) задаються тільки в `.env` поруч із `docker-compose.yml`.
> Не комітьте `.env` у git.

## 3. Запустити

```
docker compose pull
docker compose up -d
docker compose ps
docker logs -f sonora-api
```

При першому запуску бекенд сам створює таблиці і заповнює БД (ролі, адмін, жанри, пісні). Mp3 і картинки з образу копіюються у volume `mp3songs`, `uploads`, `images`.

## 4. Оновити після нового `build_and_push.bat`

```
cd /opt/sonora
docker compose pull
docker compose up -d
```

Після зміни лише `.env` достатньо `docker compose up -d` (контейнери з новими змінними перезапустяться).

## 5. nginx і HTTPS на хості

Конфіги — у `sonora.itstep.click/sonora.itstep.click` (→ `localhost:8080`) і `sonora.itstep.click/sonora-api.itstep.click` (→ `localhost:8434`).

```
sudo cp sonora.itstep.click /etc/nginx/sites-available/
sudo cp sonora-api.itstep.click /etc/nginx/sites-available/
sudo ln -s /etc/nginx/sites-available/sonora.itstep.click /etc/nginx/sites-enabled/
sudo ln -s /etc/nginx/sites-available/sonora-api.itstep.click /etc/nginx/sites-enabled/
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d sonora.itstep.click -d sonora-api.itstep.click
```

## 6. Резервні копії БД

`db-backup` робить дамп за розкладом `BACKUP_SCHEDULE` (за замовчуванням `@daily`) у `./backups/{daily,weekly,monthly}` і видаляє старі за `BACKUP_KEEP_*`.

Ручний бекап і відновлення:

```
docker exec sonora-db-backup /backup.sh
gunzip -c backups/last/sonora-latest.sql.gz | docker exec -i sonora-db psql -U sonora -d sonora
```

## 7. Типові проблеми

| Симптом | Причина / рішення |
|---|---|
| CORS-помилка в браузері | Перевірити `CORS_ORIGINS` у `.env`; часто це насправді 502 від nginx, коли `api` впав або ще стартує — дивіться `docker logs sonora-api` |
| Фронт ходить на `localhost:8434` | Образ фронту зібрано без правильного `VITE_API_URL` — перезберіть через `build_and_push.bat` |
| Не приходять листи / OTP | Порожні `MAIL_USER` / `MAIL_APP_PASSWORD` у `.env` на сервері |
| `api` не стартує: `jwt.secret має бути мінімум 32 байти` | Подовжити `JWT_SECRET` |
| Порт 5432 / 8080 зайнятий | Змінити `DB_PORT` / `WEB_PORT` у `.env` (і `proxy_pass` у nginx для `WEB_PORT`) |
