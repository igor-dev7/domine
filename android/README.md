# Domine — app Android

Versão Android do Domine (gestão de TI): chamados, inventário de equipamentos, base de
conhecimento, relatórios, auditoria e LGPD. Segue a identidade do sistema web (tema escuro
`#101010`, azul `#2563EB`, fonte Inter, logos de `frontend/public/logos`, ícones Hugeicons) e as
regras de negócio do charter (RN-001 a RN-020).

## Como abrir

1. Android Studio → **Open** → selecione a pasta `android/`.
2. Aguarde o Gradle sincronizar (AGP 8.12.3, Kotlin 2.0.21, JDK 17 ou 21).
3. Rode o módulo `app` num emulador ou aparelho com Android 8.0 (API 26) ou superior.

Pelo terminal: `./gradlew assembleDebug` gera `app/build/outputs/apk/debug/app-debug.apk`.

O app funciona sem internet: os dados ficam em memória (`dados/Repositorio.kt`), carregados com
os mesmos usuários, equipamentos, chamados e artigos do `DataSeeder` do backend. Ao fechar o app,
tudo volta ao estado inicial — bom para repetir a demonstração.

## Contas de teste

| Perfil | E-mail | Senha |
|---|---|---|
| Administrador | `admin@domine.com.br` | `admin123` |
| Administrador (técnico) | `rafael@domine.com.br` | `senha123` |
| Usuário comum | `marina@domine.com.br` | `senha123` |
| Usuário comum | `carlos@domine.com.br` | `senha123` |
| Usuário comum | `joao@domine.com.br` | `senha123` |

Na tela de login, os botões de **Acesso de demonstração** preenchem admin e Marina.

## Estrutura

Mesmo padrão dos apps da disciplina: uma Activity por tela, layouts XML com ViewBinding,
Material 3 e navegação por `Intent`.

```
app/src/main/java/br/com/domine/app/
├── dados/        Modelos, Repositorio (regras de negócio), Semente (dados de demonstração)
├── ui/           TelaBase, helpers (selos, diálogos, mensagens), itens reaproveitados
├── acesso/       Splash, Login, Cadastro, Termo de Uso
├── painel/       Início (painel admin / resumo comum), Relatórios, Auditoria, Regras
├── chamado/      Lista, Novo chamado, Chamado aberto, Detalhe, Atender
├── notificacao/  Caixa de notificações
├── equipamento/  Lista / Meus equipamentos, Cadastro, Detalhe
├── usuario/      Lista, Cadastro e edição
├── base/         Base de conhecimento, Artigo, Cadastro de artigo
└── conta/        Conta, Perfil, Segurança, Preferências, Privacidade, Exportar dados, Excluir conta
```

## Onde cada regra de negócio aparece

| Regra | Tela |
|---|---|
| RN-001 aceite obrigatório do Termo | Login › Criar conta (e primeiro acesso de quem o admin cadastrou) |
| RN-002 data e hora do aceite | Conta › Privacidade e dados |
| RN-003 novo chamado notifica o admin | Novo chamado › Notificações do administrador |
| RN-004 técnico atribuído é notificado | Chamado › Atender › Técnico responsável |
| RN-005 comentário notifica os envolvidos | Chamado › comentário / atualização do atendimento |
| RN-006 resolução notifica o solicitante | Chamado › Resolver |
| RN-007 preferências de notificação | Conta › Notificações |
| RN-008 alerta de SLA | Início do administrador (chamado crítico sem atendimento) |
| RN-009 comum vê só os próprios chamados | Meus chamados |
| RN-010 ações exclusivas do admin | Detalhe do chamado (sem ações para o comum), Atender |
| RN-011 data e hora da resolução | Detalhe do chamado › Resolvido em |
| RN-012 baixa remove o responsável | Equipamento › Dar baixa |
| RN-013 patrimônio único | Novo equipamento |
| RN-014 e-mail único | Criar conta, Novo usuário, Meu perfil |
| RN-015 admin não desativa a própria conta | Usuários › própria conta › Desativar |
| RN-016 exclusão com confirmação e senha | Conta › Privacidade › Excluir minha conta |
| RN-017 histórico do chamado | Detalhe do chamado › Histórico |
| RN-018 revogar sessão invalida o token | Conta › Segurança › Sessões ativas |
| RN-019 visualizações e votos úteis | Base de conhecimento › Artigo |
| RN-020 anonimização preservando histórico | Excluir conta › chamados continuam com "Usuário anonimizado" |

Dentro do app, **Conta › Regras de negócio** lista as 20 regras e onde ver cada uma.

## Vídeo de navegação

`video/` tem o projeto HyperFrames do vídeo pedido pelo professor: as telas gravadas no emulador,
com o caminho percorrido e as regras de negócio sincronizados. Identidade visual em `video/DESIGN.md`.

Para gravar e renderizar de novo (emulador aberto com o app instalado, toques visíveis ligados):

```bash
cd video
python3 automacao/gravar.py todos                      # grava s1…s8 em video/gravacoes
python3 comprimir.py gravacoes s1 s2 s3 s4 s5 s6 s7 s8  # enxuga e alinha as marcas
python3 gerar_video.py                                  # monta o index.html
npm run render                                          # renders/domine-android.mp4
```
