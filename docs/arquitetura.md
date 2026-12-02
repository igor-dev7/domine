# Arquitetura

O Domine é um monorepo com três peças que sobem juntas no Docker Compose: banco Postgres, API
Spring Boot e SPA React. Em produção, o frontend é servido por nginx, que também faz o proxy de
`/api` para o backend, então o navegador só fala com uma origem.

```mermaid
flowchart LR
    U[Navegador] -->|HTTPS| N[nginx<br/>SPA React build]
    N -->|/api/v1| B[Spring Boot 3.3<br/>Java 21]
    B -->|JPA / Hibernate| P[(PostgreSQL 16)]
    subgraph Dev
      V[Vite dev server :5173] -->|VITE_API_URL| B
    end
```

## Backend (`backend/`)

Pacote base `br.com.domine.gestaoti`, organizado **por domínio** (feature packages), não por
camada técnica:

```
config/        SecurityConfig, OpenApiConfig, DataSeeder, HealthController
domain/
  auth/        login, emissão e validação do JWT, filtro de autenticação
  usuario/     CRUD de usuários (ADMIN), /usuarios/me
  chamado/     chamados, comentários, histórico, dashboard
  equipamento/ inventário, histórico por equipamento, responsável
  artigo/      base de conhecimento + busca full-text
  notificacao/ caixa de notificações e preferências por tipo
  sessao/      sessões ativas (um registro por token emitido)
  conta/       LGPD: exportar dados, pré-exclusão e exclusão da conta
enums/         status, prioridades, categorias, tipos de evento
exception/     BusinessException, ResourceNotFoundException, GlobalExceptionHandler
```

Cada domínio segue o mesmo desenho: `Controller` → `Service` (interface) → `ServiceImpl` →
`Repository` (Spring Data JPA), com DTOs de entrada e saída em `dto/` (as entidades nunca saem
pela API).

### Decisões que valem destacar

- **Autenticação stateless com JWT** (jjwt 0.12). O token carrega um `jti`; cada login grava uma
  `Sessao` com user agent e IP, e o usuário pode encerrar sessões de outros aparelhos. Revogar a
  sessão invalida o token mesmo antes de expirar.
- **Autorização por perfil** com `@PreAuthorize("hasRole('ADMIN')")` nos endpoints
  administrativos. Usuário comum só vê os próprios chamados e equipamentos.
- **Senhas com BCrypt.**
- **Histórico como trilha de auditoria.** Toda mudança relevante em chamado ou equipamento gera
  um evento (`HistoricoChamado`, `HistoricoEquipamento`), que alimenta a timeline do chamado e a
  tela de Auditoria.
- **Status do equipamento acompanha o chamado.** Quando um chamado vinculado entra em
  atendimento, o equipamento vai para manutenção; quando sai de atendimento, volta para em uso
  (se tiver responsável) ou estoque.
- **Busca full-text em português** na base de conhecimento, direto no Postgres
  (`to_tsvector('portuguese', …)` com pesos por título, resumo e conteúdo e `ts_rank_cd`). Ao
  abrir um chamado, o sistema sugere artigos parecidos com o título digitado.
- **LGPD**: exportação dos dados do usuário em JSON e exclusão de conta com anonimização do nome
  no histórico, para não quebrar a trilha de auditoria.
- **Erros padronizados** pelo `GlobalExceptionHandler` (`ErroResponse` com timestamp, status,
  erro e lista de mensagens).
- **Documentação viva** com springdoc-openapi: Swagger UI em `/api/v1/swagger-ui.html`.

## Frontend (`frontend/`)

Vite 5 · React 18 · TypeScript strict · TailwindCSS 3 · shadcn/ui (Radix) · TanStack Query 5 ·
React Router 6 · React Hook Form + Zod · Recharts · Framer Motion · Sonner.

```
src/
  pages/       Dashboard, Chamados (lista e detalhe), Equipamentos, Meus equipamentos,
               Usuários, Relatórios, Auditoria, Base de conhecimento, Login
  components/  layout (Sidebar, Header com breadcrumbs), ui (shadcn), badges, diálogos
  contexts/    AuthContext (token, usuário logado, perfil)
  lib/         cliente Axios + hooks de query/mutation por domínio
  types/       tipos espelhando os DTOs do backend
```

- **Hooks por domínio** (`lib/chamados.ts`, `lib/equipamentos.ts`, `lib/usuarios.ts`): cada
  arquivo exporta uma factory de query keys e os hooks `useXxx`, `useCriarXxx`,
  `useAtualizarXxx`. Mutations invalidam o cache dos domínios afetados.
- **Rotas protegidas** por `<PrivateRoute>` (logado) e `<AdminRoute>` (perfil ADMIN).
- **Estados de tela centralizados**: `EmptyState`, skeletons e `ConfirmDialog` reaproveitados em
  todas as listas.
- Interface escura, desenhada antes no Figma (protótipos estáticos em `._figma/`).

## Infra e entrega

- `docker-compose.yml`: base (db, backend, frontend).
- `docker-compose.override.yml`: carregado automaticamente em dev; hot reload no backend
  (Spring DevTools) e no frontend (Vite HMR) e um **pgweb** em `:8081` para olhar o banco.
- `docker-compose.prod.yml`: imagens do GHCR, nenhuma porta pública além do frontend em
  `127.0.0.1:8090`, exposto por Cloudflare Tunnel.
- `.github/workflows/deploy.yml`: a cada push na `main` com mudança de código, builda as imagens
  do backend e do frontend, publica no GHCR e atualiza a stack na VPS por SSH.

## App Android

A branch [`feat/app-android`](https://github.com/igor-dev7/domine/tree/feat/app-android) traz uma
versão Android nativa (Kotlin, XML + ViewBinding, Material 3) com as mesmas telas e as 20 regras de
negócio do projeto, rodando offline com os dados de demonstração do `DataSeeder`.
