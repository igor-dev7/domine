<div align="center">

<img src="frontend/public/logos/icone-degrade.svg" alt="" width="72" />

# Domine

**Gestão de TI num lugar só: helpdesk, inventário e base de conhecimento.**

Projeto integrador do 3º semestre de Análise e Desenvolvimento de Sistemas · Fatec Zona Sul · ExpoTech 2026

![Java](https://img.shields.io/badge/Java_21-111111?style=flat-square&logo=openjdk&logoColor=C8B2FF)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_3.3-111111?style=flat-square&logo=springboot&logoColor=C8B2FF)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL_16-111111?style=flat-square&logo=postgresql&logoColor=C8B2FF)
![React](https://img.shields.io/badge/React_18-111111?style=flat-square&logo=react&logoColor=C8B2FF)
![TypeScript](https://img.shields.io/badge/TypeScript-111111?style=flat-square&logo=typescript&logoColor=C8B2FF)
![Tailwind](https://img.shields.io/badge/Tailwind-111111?style=flat-square&logo=tailwindcss&logoColor=C8B2FF)
![Docker](https://img.shields.io/badge/Docker-111111?style=flat-square&logo=docker&logoColor=C8B2FF)

</div>

---

## O que é

O Domine junta o que um time de TI pequeno costuma espalhar em planilha, e-mail e grupo de
mensagem. O usuário abre chamado, acompanha o atendimento e vê os equipamentos que estão com
ele; o administrador distribui os chamados, controla o inventário e mantém uma base de
conhecimento que o próprio sistema sugere na hora em que alguém vai abrir um chamado.

São dois perfis com permissões diferentes:

| Perfil | O que faz |
|---|---|
| **ADMIN** | Painel com indicadores, todos os chamados, atribuição de técnico, inventário, usuários, relatórios, auditoria e base de conhecimento |
| **COMUM** | Abre e acompanha os próprios chamados, comenta, consulta os equipamentos sob sua responsabilidade e a base de conhecimento |

## Funcionalidades

- **Chamados** com categoria, prioridade e status, timeline única de comentários e eventos, e
  atribuição de técnico.
- **Inventário** de equipamentos com patrimônio, responsável e histórico. O status do equipamento
  acompanha o chamado: entrou em atendimento, vai para manutenção.
- **Base de conhecimento** com busca full-text em português direto no Postgres e sugestão de
  artigos enquanto o usuário descreve o problema.
- **Painel e relatórios** com gráficos (Recharts) e **auditoria** em linha do tempo.
- **Notificações in-app** por evento, com preferências por tipo.
- **Sessões**: cada login vira uma sessão que o usuário pode encerrar de outro aparelho; o token
  revogado deixa de valer na hora.
- **LGPD**: exportar os próprios dados em JSON e excluir a conta, com anonimização no histórico.

## Stack

| Camada | Tecnologia |
|---|---|
| Backend | Java 21 · Spring Boot 3.3 · Spring Security · Spring Data JPA · JWT (jjwt) · springdoc-openapi |
| Banco | PostgreSQL 16 |
| Frontend | React 18 · Vite · TypeScript · TailwindCSS · shadcn/ui · TanStack Query · React Hook Form + Zod · Recharts · Framer Motion |
| Infra | Docker Compose · nginx · GitHub Actions · GHCR · Cloudflare Tunnel |

## Rodando

```bash
git clone https://github.com/igor-dev7/domine.git
cd domine
docker compose up
```

| Serviço | URL |
|---|---|
| Frontend | http://localhost:5173 |
| API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/api/v1/swagger-ui.html |
| pgweb | http://localhost:8081 |

Sem Docker, variáveis de ambiente e deploy: [docs/como-rodar.md](docs/como-rodar.md).

### Credenciais de teste

O `DataSeeder` popula o banco na primeira execução:

| Perfil | E-mail | Senha |
|---|---|---|
| ADMIN | `admin@domine.com.br` | `admin123` |
| COMUM | `marina@domine.com.br` | `senha123` |
| COMUM | `carlos@domine.com.br` | `senha123` |
| COMUM | `joao@domine.com.br` | `senha123` |

## Arquitetura

```mermaid
flowchart LR
    U[Navegador] --> N[nginx + SPA React]
    N -->|/api/v1| B[Spring Boot API]
    B --> P[(PostgreSQL)]
```

O backend é organizado por domínio (`auth`, `usuario`, `chamado`, `equipamento`, `artigo`,
`notificacao`, `sessao`, `conta`), cada um com controller, service, repository e DTOs próprios.
O frontend usa um hook de query/mutation por domínio sobre TanStack Query.

## Documentação

| Documento | Conteúdo |
|---|---|
| [Arquitetura](docs/arquitetura.md) | Camadas, decisões técnicas, infra e entrega |
| [Como rodar](docs/como-rodar.md) | Docker, sem Docker, variáveis, build e deploy |
| [API](docs/api.md) | Todos os endpoints, perfis e formato de erro |
| [Modelo de dados](docs/modelo-de-dados.md) | Diagrama ER, enums e regras de integridade |

Os arquivos `docs/handoff-sprint-*.md` são os registros de cada sprint, mantidos como histórico.

## App Android

Existe também uma versão Android nativa (Kotlin, XML + ViewBinding, Material 3) na branch
[`feat/app-android`](https://github.com/igor-dev7/domine/tree/feat/app-android), com as mesmas
telas e as 20 regras de negócio do projeto, rodando offline com os dados de demonstração.

## Estrutura

```
domine/
├── backend/     API Spring Boot (br.com.domine.gestaoti)
├── frontend/    SPA React + Vite
├── docs/        documentação técnica
├── ._figma/     protótipos das telas
└── docker-compose*.yml
```

## Equipe

| Integrante | Área |
|---|---|
| Igor Moreira | Coordenação, full-stack e design de interface |
| Gabriel P. Anjos | Back-end |
| Vinicios Reis | Banco de dados |
| Raul Justos | Front-end |

O projeto foi acompanhado em sprints num quadro Kanban (backlog → para fazer → em andamento →
revisão → concluído).
