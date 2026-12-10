# Концептуальна модель бізнес-логіки бекенду Sonora

> **Статус:** as-is модель, побудована за кодом `JavaSpringBootSpotify` (Spring Boot + PostgreSQL + JWT + Google OIDC).
>
> **Призначення:** описати бізнес-сутності, їхні зв'язки, основні бізнес-процеси, правила та інваріанти без прив'язки до деталей реалізації.

---

## 1. Призначення та межі системи

Бекенд **Sonora** — це REST API для музичного стрімінгового застосунку. Він відповідає за:

- ідентифікацію та доступ користувачів (email/пароль, OTP-код, Google OAuth 2.0);
- керування профілем користувача;
- каталог музики (виконавці, альбоми, пісні, жанри);
- глобальний пошук по каталогу;
- ролі користувачів;
- зберігання аудіофайлів та зображень профілю.

**Зовнішні системи:**

| Система | Призначення |
|---|---|
| PostgreSQL | основне сховище даних |
| SMTP (Ukr.net) | надсилання OTP-кодів і посилань для відновлення пароля |
| Google OIDC | вхід через Google (Authorization Code + PKCE) |
| Файлова система | `mp3songs/` для MP3, `uploads/` для зображень |
| React SPA | клієнт, що викликає API з JWT |

**Поточна межа доступу:** усе, крім `/api/auth/**`, `/oauth2/**`, `/login/oauth2/**`, статики, Swagger та `/error`, вимагає автентифікації. Тобто **гість не може переглядати каталог** — лише виконувати auth-операції.

---

## 2. Актори та бізнес-можливості

| Актор | Що може робити | Спосіб входу |
|---|---|---|
| **Гість** | перевірити email, зареєструватися, увійти за OTP або паролем, увійти через Google, відновити пароль | без JWT |
| **Користувач** (`user`) | усе, що гість, плюс перегляд/редагування профілю, перегляд каталогу, пошук | JWT |
| **Адміністратор** (`admin`) | усе, що користувач, плюс операції з ролями; за задумом — керування каталогом | JWT |
| **Google** | підтверджує особу користувача | OAuth 2.0 / OIDC |
| **SMTP-сервіс** | доставляє OTP і reset-посилання | — |

> **Важливо (as-is):** роль `admin` існує, але method-level перевірок ролей немає. Будь-який автентифікований користувач фактично може викликати CRUD каталогу та `/api/roles`.

```mermaid
flowchart LR
    Guest([Гість])
    User([Користувач])
    Admin([Адміністратор])

    Google[(Google OIDC)]
    Mail[(SMTP Ukr.net)]
    FS[(Файлове сховище<br/>mp3songs / uploads)]
    DB[(PostgreSQL)]

    subgraph BE["Sonora Backend — Spring Boot"]
        direction TB
        IAM["Ідентифікація та доступ"]
        ACC["Профіль користувача"]
        CAT["Каталог музики"]
        SEARCH["Глобальний пошук"]
        ROLES["Ролі"]
    end

    Guest -->|"email-check, register, login, reset"| IAM
    User -->|"JWT Bearer"| ACC
    User -->|"JWT Bearer"| CAT
    User -->|"JWT Bearer"| SEARCH
    Admin -->|"JWT Bearer"| CAT
    Admin -->|"JWT Bearer"| ROLES

    IAM -->|"redirect + PKCE"| Google
    Google -->|"callback + profile"| IAM
    IAM -->|"OTP, reset link"| Mail
    CAT -->|"MP3, зображення"| FS

    IAM --> DB
    ACC --> DB
    CAT --> DB
    SEARCH --> DB
    ROLES --> DB
```

---

## 3. Концептуальна карта домену

Система концептуально поділяється на два основні контексти:

1. **Ідентифікація та доступ** — обліковий запис, ролі, одноразові коди, OAuth-handoff.
2. **Музичний каталог** — виконавець → альбом → пісня, жанри.

Пошук є окремою можливістю, що читає каталог, але не володіє ним.

```mermaid
flowchart TB
    subgraph IAM["Контекст: Ідентифікація та доступ"]
        direction TB
        USER["User<br/>обліковий запис"]
        ROLE["Role<br/>роль"]
        OTP["LoginCode<br/>OTP-виклик"]
        HANDOFF["OAuthHandoff<br/>одноразовий код"]
        USER ---|"M:N"| ROLE
        USER -.->|"1:N за email"| OTP
        USER -.->|"1:N за userId"| HANDOFF
    end

    subgraph CATALOG["Контекст: Музичний каталог"]
        direction TB
        ARTIST["Artist<br/>виконавець"] -->|"1:N"| ALBUM["Album<br/>альбом"]
        ALBUM -->|"1:N"| SONG["Song<br/>пісня"]
        ARTIST -->|"1:N"| SONG
        SONG ---|"M:N"| GENRE["Genre<br/>жанр"]
    end

    subgraph DISCOVERY["Контекст: Виявлення"]
        SEARCH["Global Search"]
    end

    CATALOG --> DISCOVERY
    USER -->|"JWT"| DISCOVERY
```

### Ключові поняття

| Поняття | Сенс у бізнес-логіці |
|---|---|
| **User** | обліковий запис користувача; може мати пароль, Google-ідентичність, ролі, зображення, premium-поле |
| **Role** | бізнес-роль (`user`, `admin`); не містить дозволів, лише назву |
| **Artist** | корінь каталогу; виконавець, якому належать альбоми та пісні |
| **Album** | колекція пісень одного виконавця |
| **Song** | відтворюваний трек; належить виконавцю й альбому, має жанри та лічильник прослуховувань |
| **Genre** | класифікатор пісні; довідник, що наповнюється сідом і CRUD |
| **LoginCode** | короткоживучий OTP-виклик для входу за email; не є акаунтом |
| **OAuthHandoff** | короткоживучий одноразовий місток між Google-callback і SPA; буває `LOGIN` або `REGISTRATION` |

---

## 4. Модель даних (ER)

Фізично багато-до-багатьох реалізовано через join-таблиці `user_roles` та `song_genres`; на концептуальному рівні вони показані як `M:N`.

```mermaid
erDiagram
    USER }o--o{ ROLE : "має"
    USER ||--o{ LOGIN_CODE : "OTP-виклики за email"
    USER ||--o{ OAUTH_HANDOFF : "handoff за userId"
    ARTIST ||--o{ ALBUM : "створює"
    ARTIST ||--o{ SONG : "виконує"
    ALBUM ||--o{ SONG : "містить"
    SONG }o--o{ GENRE : "належить до"

    USER {
        bigint id PK
        string email UK "нормалізований, lower-case"
        string username UK "автогенерація з email"
        string fullName
        date birthDate
        string gender "MALE / FEMALE / OTHER / NONEBINARY / UNDISCLOSED"
        string password "BCrypt-хеш"
        string image "файл або зовнішній URL"
        string resetPasswordToken "SHA-256 від reset JWT"
        string googleId UK "nullable"
        timestamp premiumUntil "зарезервовано"
        timestamp createdAt
    }

    ROLE {
        bigint id PK
        string name UK "user / admin"
    }

    ARTIST {
        bigint id PK
        string name
        date birthDate
    }

    ALBUM {
        bigint id PK
        string title
        int releaseYear
        bigint artistId FK
    }

    SONG {
        bigint id PK
        string name
        string fileName "ім'я MP3-файлу"
        bigint playCount "стартує з 0"
        bigint artistId FK
        bigint albumId FK
    }

    GENRE {
        bigint id PK
        string name
        string description
    }

    LOGIN_CODE {
        bigint id PK
        string email "логічний FK на USER.email"
        string codeHash "BCrypt-хеш OTP"
        timestamp expiresAt
        int attempts
        timestamp createdAt
        timestamp consumedAt "nullable"
    }

    OAUTH_HANDOFF {
        bigint id PK
        string codeHash UK "SHA-256"
        string type "LOGIN / REGISTRATION"
        bigint userId FK "nullable, логічний"
        string googleSub
        string email
        string fullName
        string picture
        timestamp expiresAt
        timestamp consumedAt "nullable"
        timestamp createdAt
    }
```

### Інваріанти схеми

- `User.email`, `User.username` — унікальні; `User.googleId` — унікальний, якщо заданий.
- `Role.name` — унікальна.
- `Album.artist`, `Song.artist`, `Song.album` — обов'язкові.
- `Artist.name`, `Artist.birthDate`, `Album.title`, `Song.name`, `Genre.name` — обов'язкові.
- `OAuthHandoff.codeHash` — унікальний; `LoginCode.codeHash`, `LoginCode.expiresAt` — обов'язкові.
- Видалення `Artist` каскадно видаляє `Album` і `Song` на рівні JPA.

---

## 5. Бізнес-процеси

### 5.1 Реєстрація за email і паролем

```mermaid
sequenceDiagram
    autonumber
    actor U as Гість
    participant FE as SPA
    participant AUTH as AuthController
    participant REG as RegistrationService
    participant DB as PostgreSQL
    participant JWT as JwtUtil

    U->>FE: email, password, fullName,<br/>birthDate, gender
    FE->>AUTH: POST /api/auth/register
    AUTH->>REG: register(request)
    REG->>REG: email = trim + lower-case
    REG->>DB: findByEmailIgnoreCase(email)

    alt Email уже існує
        REG-->>AUTH: AuthException EMAIL_TAKEN
        AUTH-->>FE: 409 Conflict
    else Email вільний
        REG->>REG: username = generateUnique(email)
        REG->>REG: password = BCrypt(password)
        REG->>DB: save(User + Role user)
        REG->>JWT: generateToken(email)
        JWT-->>REG: access JWT (1 год)
        REG-->>AUTH: AuthResponse
        AUTH-->>FE: 201 Created + JWT + UserDto
    end
```

**Бізнес-результат:** створюється активний обліковий запис із роллю `user`, унікальним username та одразу видається access JWT. Окремого підтвердження email для цього шляху немає.

---

### 5.2 Вхід за одноразовим кодом (OTP)

```mermaid
sequenceDiagram
    autonumber
    actor U as Гість
    participant FE as SPA
    participant AUTH as AuthController
    participant LOGIN as LoginService
    participant OTP as OtpService
    participant DB as PostgreSQL
    participant MAIL as MailService

    U->>FE: вводить email
    FE->>AUTH: POST /api/auth/login/email
    AUTH->>LOGIN: startEmailLogin(email)
    LOGIN->>DB: findByEmailIgnoreCase(email)

    alt Email не знайдено
        LOGIN-->>AUTH: null
        AUTH-->>FE: 200 sent=true (без коду)
    else Email знайдено
        LOGIN->>OTP: issue(LOGIN policy, email)
        OTP->>DB: deleteAll(email)
        OTP->>OTP: 4-цифровий код, BCrypt, TTL 10 хв
        OTP->>MAIL: sendLoginCode(email, code)
        OTP-->>LOGIN: code
        LOGIN-->>AUTH: code
        AUTH-->>FE: 200 sent=true + devCode?
    end

    U->>FE: вводить код
    FE->>AUTH: POST /api/auth/login/code
    AUTH->>LOGIN: loginWithCode(email, code)
    LOGIN->>OTP: verify(LOGIN policy, email, code)

    alt Код недійсний / прострочений / 5 помилок
        OTP-->>LOGIN: CODE_INVALID / CODE_ATTEMPTS_EXCEEDED
        LOGIN-->>AUTH: AuthException
        AUTH-->>FE: 400 / 429
    else Код правильний
        OTP->>DB: markConsumed
        LOGIN->>DB: findByEmailIgnoreCase(email)
        LOGIN->>LOGIN: JwtUtil.generateToken(email)
        LOGIN-->>AUTH: AuthResponse
        AUTH-->>FE: 200 + JWT
    end
```

**Політика OTP:** 4 цифри, TTL 10 хв, повторна видача не частіше ніж раз на 60 с, максимум 5 невдалих спроб, зберігається BCrypt-хеш, активною є лише одна видача на email.

---

### 5.3 Вхід за паролем

```mermaid
flowchart LR
    A([Гість]) -->|"POST /api/auth/login/password"| B["Пошук User за email<br/>без урахування регістру"]
    B --> C{"Користувача знайдено?"}
    C -->|ні| E["401 INVALID_CREDENTIALS"]
    C -->|так| D{"BCrypt.matches(password)?"}
    D -->|ні| E
    D -->|так| F["JWT access token"]
    F --> G(["200 + AuthResponse"])
```

**Особливість:** повідомлення про помилку однакове для невідомого email і неправильного пароля — щоб не розкривати існування акаунта.

---

### 5.4 Відновлення пароля

```mermaid
sequenceDiagram
    autonumber
    actor U as Гість
    participant FE as SPA
    participant AUTH as AuthController
    participant PR as PasswordResetService
    participant DB as PostgreSQL
    participant MAIL as MailService

    U->>FE: "Забув пароль"
    FE->>AUTH: POST /api/auth/password/forgot
    AUTH->>PR: requestResetLink(email)
    PR->>DB: findByEmailIgnoreCase(email)

    alt Email не знайдено
        PR-->>AUTH: null
        AUTH-->>FE: 200 success=true
    else Email знайдено
        PR->>PR: reset JWT (purpose=password_reset, TTL 30 хв)
        PR->>DB: save resetPasswordToken = SHA-256(JWT)
        PR->>MAIL: sendPasswordResetLink(email, link)
        PR-->>AUTH: link
        AUTH-->>FE: 200 success=true + devLink?
    end

    U->>FE: переходить за посиланням, вводить новий пароль
    FE->>AUTH: POST /api/auth/password/reset
    AUTH->>PR: resetPassword(resetToken, newPassword)
    PR->>PR: extract email + purpose з JWT
    PR->>DB: findByEmailIgnoreCase(email)

    alt Хеш не збігається / токен прострочений / уже використаний
        PR-->>AUTH: RESET_TOKEN_INVALID
        AUTH-->>FE: 401
    else Хеш збігається
        PR->>PR: перевірка, що новий пароль відрізняється
        PR->>DB: password = BCrypt(newPassword), resetPasswordToken = null
        PR-->>AUTH: OK
        AUTH-->>FE: 200
    end
```

**Ключові рішення:**

- токен відновлення — окремий JWT із claim `purpose=password_reset`;
- у БД зберігається лише SHA-256-хеш токена, а не сам токен;
- після успішної зміни токен очищується, тому повторне використання неможливе;
- невідомий email не розкривається — відповідь однакова.

---

### 5.5 Google OAuth 2.0 / OIDC

```mermaid
sequenceDiagram
    autonumber
    actor U as Гість
    participant FE as SPA
    participant SEC as Spring Security OAuth2
    participant AUTH as AuthController
    participant ACC as OAuthAccountService
    participant HO as OAuthHandoffService
    participant G as Google
    participant DB as PostgreSQL

    U->>FE: "Увійти через Google"
    FE->>SEC: GET /api/auth/oauth/google/start
    SEC-->>U: 302 → /oauth2/authorization/google (PKCE)
    U->>G: логін і згода
    G-->>SEC: callback + authorization code
    SEC->>ACC: resolve(GoogleProfile)
    ACC->>DB: findByGoogleId / findByEmailIgnoreCase

    alt googleId уже прив'язаний
        ACC-->>SEC: existing user
        SEC->>HO: issueLoginCode(userId), TTL 2 хв
        SEC-->>FE: 302 → /auth/google/callback?code=...
        FE->>AUTH: POST /api/auth/oauth/google/exchange
        AUTH->>HO: consumeLoginCode
        AUTH-->>FE: 200 + JWT
    else email існує, googleId порожній
        ACC->>DB: link googleId + random password
        ACC-->>SEC: existing user
        SEC->>HO: issueLoginCode(userId), TTL 2 хв
        SEC-->>FE: 302 → /auth/google/callback?code=...
        FE->>AUTH: POST /api/auth/oauth/google/exchange
        AUTH-->>FE: 200 + JWT
    else новий користувач
        SEC->>HO: issueRegistrationCode(profile), TTL 10 хв
        SEC-->>FE: 302 → /auth/google/complete?code=...
        FE->>AUTH: POST /api/auth/oauth/google/registration/preview
        AUTH-->>FE: email, fullName, picture
        FE->>AUTH: POST /api/auth/oauth/google/complete
        AUTH->>HO: consumeRegistrationCode
        AUTH->>ACC: completeRegistration
        ACC->>DB: create User + Role user
        AUTH-->>FE: 201 + JWT
    end
```

**Правила Google-входу:**

- один `googleId` може бути прив'язаний лише до одного користувача;
- якщо email уже існує і `googleId` порожній — акаунт автоматично прив'язується;
- якщо email належить іншому `googleId` — конфлікт `OAUTH_ACCOUNT_ALREADY_LINKED`;
- для нового користувача обов'язкове заповнення профілю (`fullName`, `birthDate`, `gender`);
- JWT ніколи не передається в URL — лише одноразовий handoff-код;
- handoff-код зберігається як SHA-256-хеш, є single-use і прив'язаний до типу (`LOGIN` / `REGISTRATION`).

---

### 5.6 Керування каталогом

```mermaid
flowchart TD
    A([Автентифікований користувач]) --> B{"Операція"}

    B -->|"Створити виконавця"| C["POST /api/artists"]
    B -->|"Створити альбом"| D["POST /api/albums"]
    B -->|"Завантажити пісню"| E["POST /api/songs"]
    B -->|"Редагувати / видалити"| F["PUT / DELETE /api/..."]
    B -->|"Шукати"| S["GET /api/search/search"]

    C --> C1{"name і birthDate<br/>валідні?"}
    C1 -->|ні| ERR["400 Bad Request"]
    C1 -->|так| C2[(Artist)]

    D --> D1{"artistId існує?"}
    D1 -->|ні| ERR
    D1 -->|так| D2{"title непорожній<br/>і не дублюється?"}
    D2 -->|ні| ERR
    D2 -->|так| D3[(Album)]

    E --> E1{"file = audio/mpeg?"}
    E1 -->|ні| ERR
    E1 -->|так| E2{"artist, album,<br/>genres знайдено?"}
    E2 -->|ні| ERR
    E2 -->|так| E3["Зберегти MP3<br/>mp3songs/UUID_name.mp3"]
    E3 --> E4[(Song<br/>playCount = 0)]

    S --> S1["contains ignore case<br/>artists + albums + songs"]
    S1 --> S2["Результат: три списки"]
```

**Особливості поточної реалізації:**

- пісня створюється за **назвами** виконавця й альбому (частковий збіг, береться перший результат), а не за ID;
- жанри пісні мають існувати з точним збігом назви;
- приймається лише `audio/mpeg`, файл зберігається з UUID-префіксом;
- початковий `playCount` = 0;
- видалення виконавця каскадно прибирає альбоми й пісні з БД, але MP3-файли не видаляються.

---

### 5.7 Пошук

```mermaid
flowchart LR
    Q([Пошуковий запит]) --> A["Artist: name contains, ignore case"]
    Q --> B["Album: title contains, ignore case"]
    Q --> C["Song: name contains, ignore case"]
    A --> R["Map: artists, albums, songs"]
    B --> R
    C --> R
    R --> OUT(["200 OK"])
```

Пошук не змінює стан системи, не враховує жанри та не має окремого ранжування — це простий `contains`-пошук по трьох незалежних колекціях.

---

## 6. Життєвий цикл одноразових артефактів

OTP-код, OAuth-handoff і reset-токен мають схожий концептуальний життєвий цикл: видаються на обмежений час, використовуються один раз і стають недійсними після використання, прострочення або заміни.

```mermaid
stateDiagram-v2
    [*] --> Active: видано
    Active --> Used: успішно використано
    Active --> Expired: TTL вичерпано
    Active --> Revoked: новий код / скидання
    Used --> [*]
    Expired --> [*]
    Revoked --> [*]
```

| Артефакт | TTL | Одноразовість | Де зберігається |
|---|---:|---|---|
| OTP-код входу | 10 хв | так, після успіху або нової видачі | `login_codes`, BCrypt-хеш |
| OAuth handoff `LOGIN` | 2 хв | так, `consumedAt` | `oauth_handoffs`, SHA-256 |
| OAuth handoff `REGISTRATION` | 10 хв | так, `consumedAt` | `oauth_handoffs`, SHA-256 |
| Reset-токен | 30 хв | так, очищується після зміни пароля | `users.reset_password_token`, SHA-256 |
| Access JWT | 1 год (default) | ні, stateless | не зберігається на сервері |

---

## 7. Правила та інваріанти бізнес-логіки

### 7.1 Ідентифікація та акаунт

| ID | Правило |
|---|---|
| **BR-IAM-01** | Email унікальний; порівняння виконується без урахування регістру. Під час реєстрації email нормалізується (`trim` + `lower-case`). |
| **BR-IAM-02** | Username унікальний; генерується з локальної частини email, очищується від недозволених символів, має довжину 3–30 символів, при колізії додається числовий суфікс. |
| **BR-IAM-03** | Пароль має містити 10–72 символи, щонайменше одну літеру та одну цифру або спецсимвол; у БД зберігається BCrypt-хеш. |
| **BR-IAM-04** | Новий користувач (email або Google) отримує роль `user`. Роль `admin` створюється сідом і призначається лише сід-адміністратору. |
| **BR-IAM-05** | Один `googleId` може бути прив'язаний лише до одного користувача. Авто-лінк за email дозволений лише тоді, коли в користувача ще немає `googleId`. |
| **BR-IAM-06** | Невідомий email під час OTP-входу або запиту reset не розкривається: API повертає нейтральну успішну відповідь. |
| **BR-IAM-07** | Профіль може змінювати лише автентифікований користувач. `username` та `email` — опційні; зображення зберігається в оригінальному, малому (100×100) і середньому (300×300) розмірах. |
| **BR-IAM-08** | Усі запити, крім публічних auth/OAuth/static/Swagger шляхів, вимагають валідний JWT. Сесії не використовуються (stateless). |
| **BR-IAM-09** | Ролі не мають fine-grained permissions; у поточній конфігурації немає перевірок `hasRole`/`@PreAuthorize` для каталогу та ролей. |

### 7.2 Токени та одноразові коди

| ID | Правило |
|---|---|
| **BR-TOK-01** | Access JWT підписується HS256, `subject` = email, TTL за замовчуванням 1 год, передається як `Authorization: Bearer <token>`. |
| **BR-TOK-02** | Reset JWT має claim `purpose=password_reset`; такий токен не приймається як access token. |
| **BR-TOK-03** | У БД зберігається лише SHA-256-хеш reset-токена. Після успішної зміни пароля токен очищується, тому повторне використання неможливе. |
| **BR-TOK-04** | Reset дозволений лише для пароля, що відрізняється від поточного; інакше `PASSWORD_UNCHANGED`. |
| **BR-TOK-05** | OTP: 4 цифри, TTL 10 хв, cooldown 60 с, максимум 5 невдалих спроб, BCrypt-хеш, лише один активний код на email. |
| **BR-TOK-06** | OAuth handoff: 32-байтовий випадковий код, у БД SHA-256, single-use, прив'язаний до типу; `LOGIN` — 2 хв, `REGISTRATION` — 10 хв. |
| **BR-TOK-07** | JWT не передається в URL. У URL передається лише одноразовий handoff-код, який потім обмінюється на JWT через POST. |

### 7.3 Каталог

| ID | Правило |
|---|---|
| **BR-CAT-01** | `Artist` має обов'язкові `name` і `birthDate`; доступний CRUD для автентифікованих користувачів. |
| **BR-CAT-02** | `Album` належить існуючому `Artist`; `title` обов'язковий. При створенні/оновленні відхиляється, якщо будь-який наявний album title **містить** новий title (case-insensitive) — поточна глобальна перевірка. |
| **BR-CAT-03** | `Song` має обов'язкові `name`, `artist`, `album`. Виконавець і альбом шукаються за частковим збігом назви (перший результат); жанри — за точним збігом назви. Невідомі сутності спричиняють помилку. |
| **BR-CAT-04** | Аудіофайл пісні має бути `audio/mpeg`; зберігається як `UUID_<name>.mp3` у `mp3songs`; `playCount` початково 0. |
| **BR-CAT-05** | `Genre` має обов'язковий `name`; зв'язок із `Song` — many-to-many. Базові жанри сідяться: Pop, Rock, Hip-Hop, Electronic, Indie, Alternative, Metal, Jazz, Folk, Dance. |
| **BR-CAT-06** | Видалення `Artist` каскадно видаляє `Album` і `Song` на рівні JPA. Видалення `Song` не видаляє MP3-файл (as-is). |
| **BR-CAT-07** | Список пісень підтримує пагінацію `page` / `size`. Параметр `genre`, який надсилає фронтенд, бекендом наразі ігнорується. |
| **BR-CAT-08** | Глобальний пошук виконується як `contains ignore case` по `artists`, `albums`, `songs` і повертає три незалежні списки. |
| **BR-CAT-09** | Максимальний розмір завантаження — 20 MB. Зображення конвертуються в JPG і масштабуються до 100×100 та 300×300; оригінал також зберігається. |
| **BR-CAT-10** | Файли зображень доступні публічно через `/uploads/**`; статичні ресурси — через `/images/**`. |

---

## 8. Шари та залежності

```mermaid
flowchart TB
    SPA["React SPA<br/>Vite + RTK Query"] -->|"HTTP + JWT Bearer"| CTRL

    subgraph API["Spring Boot API"]
        direction TB
        SEC["SecurityConfig<br/>JWT filter / OAuth2 / CORS"]
        CTRL["Controllers<br/>Auth, Account, Songs, Artists,<br/>Albums, Genres, Roles, Search"]
        SVC["Services<br/>Identity, Catalog, Search,<br/>Storage, Mail"]
        REPO["Repositories<br/>Spring Data JPA"]
        MAP["Mappers / DTO / Validation"]
        EXC["AuthException +<br/>error handling"]

        SEC --> CTRL
        CTRL --> SVC
        SVC --> REPO
        CTRL --- MAP
        SVC --- EXC
    end

    REPO --> DB[(PostgreSQL)]
    SVC --> FS[(mp3songs / uploads)]
    SVC --> MAIL[(SMTP)]
    SEC -.->|"redirect / callback"| GOOGLE[(Google OIDC)]
```

### Призначення шарів

| Шар | Відповідальність |
|---|---|
| **Security** | JWT-фільтр, stateless-конфігурація, CORS, OAuth2 + PKCE, публічні шляхи |
| **Controllers** | HTTP-контракт, валідація вхідних DTO, коди відповідей |
| **Services** | бізнес-правила, транзакції, координація репозиторіїв і зовнішніх сервісів |
| **Repositories** | доступ до PostgreSQL через Spring Data JPA |
| **Mappers / DTO** | перетворення сутностей у клієнтські моделі, приховування пароля та внутрішніх полів |
| **Storage / Mail** | збереження MP3 та зображень, надсилання листів |
| **Exceptions** | єдиний формат auth-помилок із кодом, полем і HTTP-статусом |

---

## 9. Бізнес-можливості та API

| Контекст | Можливість | Основні операції |
|---|---|---|
| **Ідентифікація** | перевірка email | `POST /api/auth/email-check` |
| **Ідентифікація** | реєстрація | `POST /api/auth/register` |
| **Ідентифікація** | вхід за OTP | `POST /api/auth/login/email`, `POST /api/auth/login/code` |
| **Ідентифікація** | вхід за паролем | `POST /api/auth/login/password` |
| **Ідентифікація** | відновлення пароля | `POST /api/auth/password/forgot`, `POST /api/auth/password/reset` |
| **Ідентифікація** | Google OAuth | `GET /api/auth/oauth/google/start`, `POST /api/auth/oauth/google/exchange`, `preview`, `complete` |
| **Профіль** | перегляд / редагування | `GET /profile`, `PUT /profile/update` |
| **Каталог** | виконавці | `GET/POST/PUT/DELETE /api/artists` |
| **Каталог** | альбоми | `GET/POST/PUT/DELETE /api/albums` |
| **Каталог** | пісні | `GET/POST/PUT/DELETE /api/songs`, `GET /api/songs/page`, `/search`, `/by-album/{id}` |
| **Каталог** | жанри | `GET/POST/PUT/DELETE /api/genres` |
| **Пошук** | глобальний пошук | `GET /api/search/search?query=...` |
| **Адміністрування** | ролі | `GET/POST/PUT/DELETE /api/roles` |

---

## 10. Спостереження та прогалини (as-is)

| № | Спостереження | Вплив |
|---|---|---|
| 1 | Ролі `user` / `admin` існують, але немає перевірок доступу за роллю. | Будь-який автентифікований користувач може керувати каталогом і ролями. |
| 2 | `playCount` ніколи не інкрементується; фронтенд очікує `POST /api/songs/{id}/play`. | Немає обліку прослуховувань, endpoint відсутній. |
| 3 | Фронтенд очікує `GET /api/songs/by-artist/{artistId}`, але в бекенді такого маршруту немає. | Запит завершується помилкою / порожнім результатом. |
| 4 | Параметр `genre` у `/api/songs/page` не обробляється. | Фільтр за жанром не працює. |
| 5 | `User.premiumUntil` є в сутності та DTO, але бізнес-логіки premium/підписки немає. | Поле зарезервоване, функціональність не реалізована. |
| 6 | Legacy-ендпоінти `/login` і `/register` у `AccountController` розташовані поза `/api/auth/**` і тому вимагають JWT; вони дублюють новий auth API. | Плутанина в контракті, потенційні помилки клієнта. |
| 7 | `updateProfile` не перевіряє унікальність email/username до збереження; конфлікт БД не мапиться в `AuthException`. | Можлива відповідь 500 замість 409. |
| 8 | Перевірка дубліката альбому використовує `contains` глобально, а не точний збіг у межах виконавця. | Хибні відмови для схожих назв. |
| 9 | Пісня прив'язується до виконавця/альбому за назвою з частковим збігом і першим результатом. | Ризик прив'язки до неправильної сутності. |
| 10 | Немає підтвердження email для реєстрації за паролем; акаунт активний одразу. | Ризик сміттєвих акаунтів. |
| 11 | Видалення пісні/альбому/виконавця не прибирає відповідні MP3-файли. | Накопичення orphan-файлів у сховищі. |
| 12 | Немає refresh-токенів і серверної інвалідації access JWT. | Токен діє до завершення TTL. |

---

## 11. Підсумок

Концептуально бекенд — це дві слабко зв'язані підсистеми:

1. **Ідентифікація та доступ**, побудована навколо `User`, ролей і короткоживучих одноразових артефактів (OTP, OAuth handoff, reset-токен). Вона забезпечує кілька рівноцінних шляхів входу та видає stateless JWT.
2. **Музичний каталог**, побудований навколо ланцюжка `Artist → Album → Song` із багатозначними жанрами. Каталог підтримує CRUD, завантаження MP3, пагінацію та простий пошук.

Основні бізнес-інваріанти: унікальність email/username, одноразовість кодів, безпечне зберігання хешів, заборона використання reset-токена як access-токена, обов'язковість зв'язків `Song → Artist/Album` і каскадне видалення каталогу.

Найважливіші напрями розвитку: впровадити рольову авторизацію, завершити playback-аналітику (`playCount`, `/play`, `/by-artist`), додати premium-логіку, прибрати legacy-auth та централізувати обробку конфліктів профілю.
