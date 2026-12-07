# Autosalon

## Локальный запуск

В корне проекта запустите PostgreSQL и Spring Boot. Maven должен быть установлен.

```powershell
docker compose up -d --wait
mvn -f backend/pom.xml package -DskipTests
java -jar backend/target/backend-0.0.1-SNAPSHOT.jar
```

В отдельном терминале запустите Vue.

```powershell
cd frontend
npm ci
npm run dev
```

Откройте [http://localhost:3000](http://localhost:3000). Vite передаёт запросы `/api` и `/img` в Spring Boot на порту `8080`. PostgreSQL из Docker Compose доступен на порту `5432`.

Если порты заняты, задайте `POSTGRES_PORT` в корневом `.env`, параметры `server.port` и `spring.datasource.url` в `config/application.properties` и адрес Spring Boot через `VITE_BACKEND_URL` в `frontend/.env.development.local`. Git игнорирует эти файлы.

При публикации статической сборки настройте прокси для `/api` и `/img` или задайте `VITE_API_URL` при сборке.


## AI-помощник CarVibe

AI-страница доступна авторизованным пользователям по адресу `/ai`. Для диалога используется OpenRouter с бесплатным маршрутизатором моделей `openrouter/free`; запросы проходят через Spring Boot, ключ не попадает во frontend.

Перед запуском backend задайте переменную окружения `AI_API_KEY` (ключ создаётся на https://openrouter.ai/keys). При необходимости можно переопределить `AI_API_MODEL`, `AI_API_BASE_URL`, `AI_SITE_URL` и `AI_SITE_NAME`. По умолчанию используется `https://openrouter.ai/api/v1` и модель-маршрутизатор `openrouter/free`.

macOS / Linux (в текущем терминале):

```bash
export AI_API_KEY='ваш_ключ_OpenRouter'
cd backend
bash ./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
$env:AI_API_KEY = 'ваш_ключ_OpenRouter'
cd backend
.\mvnw.cmd spring-boot:run
```

Калькулятор утильсбора считает отдельно от языковой модели по таблице коэффициентов 2026 года для легковых автомобилей с классическим ДВС. Электромобили и гибриды пока не поддерживаются. Возраст определяется от даты выпуска автомобиля. Льготный коэффициент включается только после подтверждения пользователем всех условий личного ввоза; сервер не проверяет документы, регистрацию и историю предыдущих ввозов. Формула: базовая ставка 20 000 ₽ × коэффициент. Смотрите действующую редакцию [постановления Правительства РФ № 1291](https://www.consultant.ru/document/cons_doc_LAW_156832/) и [информацию ФНС](https://www.nalog.gov.ru/rn77/taxation/util_sbor/). Это предварительная оценка, не платёжный документ. Перед использованием после 31 декабря 2026 года таблицу нужно обновить по действующей на дату расчёта редакции правил; до обновления backend специально откажет в расчёте, а не применит старые ставки.

Ограничения AI: 5 запросов в минуту на пользователя, 18 запросов в минуту и 45 за скользящие 24 часа на один экземпляр backend. Переписка хранится только в состоянии открытой страницы и не сохраняется в БД; после перезагрузки она исчезает. Для нескольких экземпляров backend общий лимит нужно вынести в Redis.
