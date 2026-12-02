# Modelo de dados

PostgreSQL 16, mapeado com JPA/Hibernate (`ddl-auto: update`). Todas as entidades herdam de
`EntidadeBase`: `id` (bigint), `criado_em` e `atualizado_em`.

```mermaid
erDiagram
    USUARIOS ||--o{ CHAMADOS : "abre (solicitante)"
    USUARIOS ||--o{ CHAMADOS : "atende (técnico)"
    USUARIOS ||--o{ EQUIPAMENTOS : "é responsável"
    EQUIPAMENTOS ||--o{ CHAMADOS : "aparece em"
    CHAMADOS ||--o{ COMENTARIOS : tem
    CHAMADOS ||--o{ HISTORICO_CHAMADOS : registra
    EQUIPAMENTOS ||--o{ HISTORICO_EQUIPAMENTOS : registra
    USUARIOS ||--o{ ARTIGOS : escreve
    USUARIOS ||--o{ NOTIFICACOES : recebe
    USUARIOS ||--o{ PREFERENCIAS_NOTIFICACAO : configura
    USUARIOS ||--o{ SESSOES : abre

    USUARIOS {
        string nome
        string email UK
        string senha "BCrypt"
        string telefone
        string departamento
        enum perfil "ADMIN | COMUM"
        bool ativo
    }
    EQUIPAMENTOS {
        string patrimonio UK
        enum tipo
        string marca
        string modelo
        string numero_serie
        string localizacao
        enum status
        date data_aquisicao
        string observacoes
    }
    CHAMADOS {
        string titulo
        text descricao
        enum categoria
        enum prioridade
        enum status
        datetime resolvido_em
    }
    COMENTARIOS {
        text texto
    }
    HISTORICO_CHAMADOS {
        enum tipo_evento
        string descricao
    }
    HISTORICO_EQUIPAMENTOS {
        enum tipo_evento
        string descricao
    }
    ARTIGOS {
        string titulo
        string resumo
        text conteudo
        enum categoria
        long visualizacoes
        long uteis
    }
    NOTIFICACOES {
        enum tipo
        string titulo
        string descricao
        long chamado_id
        bool lida
    }
    PREFERENCIAS_NOTIFICACAO {
        enum tipo
        bool ativo
    }
    SESSOES {
        string jti UK
        string user_agent
        string ip_origem
        datetime ultimo_acesso_em
        datetime revogada_em
    }
```

## Enums

| Enum | Valores |
|---|---|
| `PerfilUsuario` | `ADMIN`, `COMUM` |
| `StatusChamado` | `ABERTO`, `EM_ATENDIMENTO`, `AGUARDANDO_USUARIO`, `RESOLVIDO`, `FECHADO` |
| `PrioridadeChamado` | `BAIXA`, `MEDIA`, `ALTA`, `CRITICA` |
| `CategoriaChamado` | `HARDWARE`, `SOFTWARE`, `REDE`, `ACESSO`, `EMAIL`, `IMPRESSAO`, `OUTRO` |
| `StatusEquipamento` | `EM_USO`, `ESTOQUE`, `MANUTENCAO`, `BAIXADO` |
| `TipoEquipamento` | `NOTEBOOK`, `DESKTOP`, `MONITOR`, `IMPRESSORA`, `CELULAR`, `PERIFERICO`, `OUTRO` |
| `CategoriaArtigo` | `HARDWARE`, `SOFTWARE`, `REDE`, `ACESSO`, `OUTROS` |
| `TipoEventoHistorico` | `CRIADO`, `STATUS_ALTERADO`, `TECNICO_ATRIBUIDO`, `PRIORIDADE_ALTERADA`, `COMENTARIO_ADICIONADO` |
| `TipoEventoEquipamento` | `CADASTRADO`, `STATUS_ALTERADO`, `RESPONSAVEL_ATRIBUIDO`, `RESPONSAVEL_REMOVIDO`, `ATUALIZADO`, `BAIXADO` |
| `TipoNotificacao` | `NOVO_CHAMADO`, `ATRIBUICAO`, `COMENTARIO`, `RESOLVIDO`, `SLA` |

## Regras que o modelo garante

- E-mail do usuário e patrimônio do equipamento são únicos.
- Usuário e equipamento não são apagados: usuário é **desativado** (`ativo = false`) e
  equipamento recebe **baixa** (`BAIXADO`), para o histórico continuar consistente.
- Comentários pertencem ao chamado (`cascade` + `orphanRemoval`).
- Na exclusão de conta (LGPD), o nome vira "Usuário removido" e o registro fica, preservando a
  autoria no histórico.
- Uma sessão por token emitido; o filtro JWT só aceita o token se a sessão do `jti` estiver ativa.

## Dados de demonstração

O `DataSeeder` popula o banco vazio com usuários, equipamentos, chamados em vários status e
artigos da base de conhecimento. Contas no [README](../README.md#credenciais-de-teste).
