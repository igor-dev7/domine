# API

Base: `http://localhost:8080/api/v1` · Swagger UI: `http://localhost:8080/api/v1/swagger-ui.html`

Todas as rotas, exceto `POST /auth/login` e `GET /health`, exigem o header
`Authorization: Bearer <token>`. As marcadas com **ADMIN** respondem `403` para o perfil COMUM.
Listagens paginadas aceitam `page`, `size` e `sort` (padrão Spring Data) e devolvem um `Page`.

## Autenticação

| Método | Rota | Descrição |
|---|---|---|
| POST | `/auth/login` | Recebe `{ email, senha }`, devolve o JWT e os dados do usuário. Registra uma sessão. |
| GET | `/health` | Healthcheck usado pelo Docker e pelo deploy. |

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@domine.com.br","senha":"admin123"}'
```

## Chamados

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/chamados` | todos | Lista paginada com filtros. O COMUM vê só os próprios. |
| GET | `/chamados/dashboard` | ADMIN | Totais por status, prioridade e categoria para o painel. |
| GET | `/chamados/{id}` | todos | Detalhe do chamado com comentários. |
| POST | `/chamados` | todos | Abre um chamado (título, descrição, categoria, prioridade, equipamento opcional). |
| PUT | `/chamados/{id}` | todos | Edita dados do chamado. |
| PATCH | `/chamados/{id}/status` | ADMIN | Muda o status e sincroniza o status do equipamento vinculado. |
| PATCH | `/chamados/{id}/atribuir` | ADMIN | Atribui o técnico responsável. |
| POST | `/chamados/{id}/comentarios` | todos | Adiciona comentário (notifica os envolvidos). |
| GET | `/chamados/{id}/historico` | todos | Eventos do chamado, em ordem cronológica. |

## Equipamentos

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/equipamentos` | ADMIN | Inventário paginado com filtros. |
| GET | `/equipamentos/meus` | todos | Equipamentos sob responsabilidade do usuário logado. |
| GET | `/equipamentos/{id}` | todos | Detalhe. |
| POST | `/equipamentos` | ADMIN | Cadastra (patrimônio único). |
| PUT | `/equipamentos/{id}` | ADMIN | Atualiza. |
| PATCH | `/equipamentos/{id}/status` | ADMIN | Muda o status (em uso, estoque, manutenção). |
| PATCH | `/equipamentos/{id}/responsavel` | ADMIN | Atribui ou remove o responsável. |
| GET | `/equipamentos/{id}/chamados` | ADMIN | Chamados ligados ao equipamento. |
| GET | `/equipamentos/{id}/historico` | ADMIN | Eventos do equipamento. |
| DELETE | `/equipamentos/{id}` | ADMIN | Dá baixa (status `BAIXADO`; não apaga o registro). |

## Usuários

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/usuarios/me` | todos | Usuário logado. |
| GET | `/usuarios` | ADMIN | Lista paginada com filtros. |
| GET | `/usuarios/{id}` | ADMIN | Detalhe. |
| POST | `/usuarios` | ADMIN | Cadastra. |
| PUT | `/usuarios/{id}` | ADMIN | Atualiza (sem senha). |
| DELETE | `/usuarios/{id}` | ADMIN | Desativa (`ativo = false`). |

## Base de conhecimento

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/artigos` | todos | Lista paginada, com busca e filtro por categoria. |
| GET | `/artigos/sugestoes?busca=&categoria=&limite=3` | todos | Sugestões por busca full-text em português (usada ao abrir chamado). |
| GET | `/artigos/{id}` | todos | Detalhe. |
| POST | `/artigos` | ADMIN | Cria. |
| PUT | `/artigos/{id}` | ADMIN | Atualiza. |
| DELETE | `/artigos/{id}` | ADMIN | Exclui. |
| POST | `/artigos/{id}/uteis` | todos | Marca o artigo como útil. |

## Conta, sessões e notificações (`/me`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/me/notificacoes` | Caixa de notificações com contagem de não lidas. |
| PATCH | `/me/notificacoes/{id}/lida` | Marca uma como lida. |
| POST | `/me/notificacoes/lidas` | Marca todas como lidas. |
| GET | `/me/preferencias/notificacoes` | Preferências por tipo de notificação. |
| PUT | `/me/preferencias/notificacoes` | Liga ou desliga um tipo. |
| GET | `/me/sessoes` | Sessões ativas do usuário. |
| DELETE | `/me/sessoes/{id}` | Encerra uma sessão (revoga o token). |
| GET | `/me/export` | Exporta os dados do usuário em JSON (LGPD). |
| GET | `/me/pre-exclusao` | O que acontece com os dados se a conta for excluída. |
| DELETE | `/me` | Exclui a conta, com confirmação. |

## Erros

Respostas de erro seguem o formato do `GlobalExceptionHandler` (`ErroResponse`). Exemplo ilustrativo:

```json
{
  "timestamp": "2026-05-17T18:00:00",
  "status": 400,
  "erro": "Bad Request",
  "mensagens": ["titulo: não deve estar em branco"]
}
```

O formato exato de cada DTO está no Swagger UI.
