# Como rodar

## Com Docker (recomendado)

Pré-requisitos: Docker 24+ e Docker Compose v2.

```bash
git clone https://github.com/igor-dev7/domine.git
cd domine
docker compose up
```

O Compose carrega sozinho o `docker-compose.override.yml`, que liga hot reload no backend
(Spring DevTools) e no frontend (Vite HMR). Depois de um `git pull`, as mudanças aparecem nos
containers em segundos.

| Serviço | URL |
|---|---|
| Frontend | http://localhost:5173 |
| API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/api/v1/swagger-ui.html |
| pgweb (cliente web do banco) | http://localhost:8081 |
| Postgres | `localhost:5432` · db `domine` · user `domine` · senha `domine123` |

Rebuild (`docker compose up --build`) só é necessário quando muda dependência (`pom.xml`,
`package.json`), `Dockerfile` ou variável de ambiente do compose.

### Modo "produção" local

```bash
docker compose -f docker-compose.yml up --build
```

Ignora o override e roda o código congelado dentro das imagens.

## Sem Docker

Pré-requisitos: Java 21, Maven 3.9, Node 22 e um Postgres 16 rodando.

```bash
# banco
createdb domine   # usuário/senha conforme backend/src/main/resources/application.yml

# backend
cd backend
mvn spring-boot:run

# frontend (outro terminal)
cd frontend
npm ci
npm run dev
```

O frontend lê a URL da API em `VITE_API_URL` (`frontend/.env.development` aponta para
`http://localhost:8080/api/v1`).

## Variáveis de ambiente do backend

| Variável | Padrão em dev | Uso |
|---|---|---|
| `JWT_SECRET` | chave de desenvolvimento | **Obrigatória em produção.** Assina os tokens. |
| `JWT_EXPIRATION_MS` | `86400000` (24 h) | Validade do token. |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Origens liberadas no CORS. |
| `SPRING_DATASOURCE_*` | Postgres local | Conexão com o banco. |

## Build

```bash
cd backend && mvn -DskipTests package   # gera target/gestao-ti-0.0.1-SNAPSHOT.jar
cd frontend && npm run build            # gera dist/
```

## Deploy

O workflow `.github/workflows/deploy.yml` builda as duas imagens, publica no GitHub Container
Registry e atualiza a stack numa VPS via SSH, usando `docker-compose.prod.yml`. O frontend fica
exposto só em `127.0.0.1:8090` e chega à internet por Cloudflare Tunnel. Segredos necessários no
repositório: `VPS_HOST`, `VPS_USER`, `VPS_SSH_KEY`; na VPS, `/opt/domine/.env` com
`POSTGRES_PASSWORD` e `JWT_SECRET`.
