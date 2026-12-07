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
