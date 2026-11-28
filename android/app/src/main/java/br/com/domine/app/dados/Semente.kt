package br.com.domine.app.dados

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Dados de demonstração, os mesmos do DataSeeder do backend (usuários, equipamentos,
 * chamados e artigos). As datas são relativas a "agora" para o painel sempre fazer sentido:
 * por exemplo, o chamado crítico #5 está sem atendimento há 5 horas e dispara o alerta de SLA.
 */
object Semente {

    private val agora: LocalDateTime = LocalDateTime.now()

    private fun ha(dias: Long = 0, horas: Long = 0, minutos: Long = 0): LocalDateTime =
        agora.minusDays(dias).minusHours(horas).minusMinutes(minutos)

    fun popular(repo: Repositorio) {
        usuarios(repo)
        sessoes(repo)
        equipamentos(repo)
        chamados(repo)
        historicoAntigo(repo)
        artigos(repo)
        notificacoes(repo)
        auditoria(repo)
    }

    private fun usuarios(repo: Repositorio) {
        repo.usuarios += listOf(
            Usuario(1, "Admin Domine", "admin@domine.com.br", "admin123", "(11) 4000-1000", "TI", Perfil.ADMIN,
                criadoEm = ha(dias = 260), aceiteTermoEm = ha(dias = 260, horas = 2)),
            Usuario(2, "Rafael Lima", "rafael@domine.com.br", "senha123", "(11) 98123-4455", "TI", Perfil.ADMIN,
                criadoEm = ha(dias = 210), aceiteTermoEm = ha(dias = 210, horas = 1)),
            Usuario(3, "Marina Silva", "marina@domine.com.br", "senha123", "(11) 99876-1020", "Financeiro", Perfil.COMUM,
                criadoEm = ha(dias = 180), aceiteTermoEm = LocalDateTime.of(2026, 6, 2, 9, 14, 37)),
            Usuario(4, "Carlos Souza", "carlos@domine.com.br", "senha123", "(11) 97654-3321", "Comercial", Perfil.COMUM,
                criadoEm = ha(dias = 170), aceiteTermoEm = ha(dias = 170)),
            Usuario(5, "João Pereira", "joao@domine.com.br", "senha123", null, "RH", Perfil.COMUM,
                criadoEm = ha(dias = 150), aceiteTermoEm = ha(dias = 150))
        )
    }

    private fun sessoes(repo: Repositorio) {
        var id = 1
        repo.usuarios.forEach { u ->
            repo.sessoes += Sessao(id++, u.id, "Chrome · Windows 11", "São Paulo, SP", ha(dias = 1), ha(horas = 2),
                UUID.randomUUID().toString())
            repo.sessoes += Sessao(id++, u.id, "Safari · iPhone 14", "Campinas, SP", ha(dias = 6), ha(dias = 3),
                UUID.randomUUID().toString())
        }
    }

    private fun equipamentos(repo: Repositorio) {
        data class Item(
            val pat: String, val tipo: TipoEquipamento, val marca: String, val modelo: String, val serie: String?,
            val local: String, val status: StatusEquipamento, val resp: Int?, val aquisicao: LocalDate, val obs: String? = null
        )
        val itens = listOf(
            Item("PAT-0001", TipoEquipamento.NOTEBOOK, "Dell", "Latitude 5440", "BR-NB-0001", "Sala 201 - Financeiro", StatusEquipamento.EM_USO, 3, LocalDate.of(2024, 3, 15)),
            Item("PAT-0002", TipoEquipamento.DESKTOP, "HP", "EliteDesk 800", "BR-DT-0002", "Sala 105 - Comercial", StatusEquipamento.EM_USO, 4, LocalDate.of(2023, 11, 2)),
            Item("PAT-0003", TipoEquipamento.MONITOR, "LG", "24MK430H", null, "Estoque TI", StatusEquipamento.ESTOQUE, null, LocalDate.of(2024, 7, 1)),
            Item("PAT-0004", TipoEquipamento.IMPRESSORA, "Brother", "HL-L2360DW", null, "Sala 105 - Comercial", StatusEquipamento.MANUTENCAO, null, LocalDate.of(2022, 5, 20), "Em manutenção externa — driver de fusor"),
            Item("PAT-0005", TipoEquipamento.CELULAR, "Samsung", "Galaxy A54", null, "Estoque TI", StatusEquipamento.ESTOQUE, null, LocalDate.of(2024, 9, 10)),
            Item("PAT-0006", TipoEquipamento.NOTEBOOK, "Apple", "MacBook Pro 14 M3", "C02ZW3XYZ1A2", "Sala 301 - Diretoria", StatusEquipamento.EM_USO, 1, LocalDate.of(2024, 6, 12)),
            Item("PAT-0007", TipoEquipamento.NOTEBOOK, "Apple", "MacBook Air 13 M2", "C02XYZA8BC", "Estoque TI", StatusEquipamento.ESTOQUE, null, LocalDate.of(2024, 8, 1)),
            Item("PAT-0008", TipoEquipamento.NOTEBOOK, "HP", "EliteBook 840 G10", "BR-NB-0008", "Sala 110 - RH", StatusEquipamento.EM_USO, 5, LocalDate.of(2024, 1, 22)),
            Item("PAT-0009", TipoEquipamento.NOTEBOOK, "Lenovo", "ThinkPad X1 Carbon Gen 11", "BR-NB-0009", "Estoque TI", StatusEquipamento.ESTOQUE, null, LocalDate.of(2024, 4, 5)),
            Item("PAT-0010", TipoEquipamento.DESKTOP, "Dell", "OptiPlex 7090", "BR-DT-0010", "Sala 201 - Financeiro", StatusEquipamento.EM_USO, 3, LocalDate.of(2023, 8, 18)),
            Item("PAT-0011", TipoEquipamento.MONITOR, "Dell", "UltraSharp U2723QE", null, "Sala 105 - Comercial", StatusEquipamento.EM_USO, 4, LocalDate.of(2024, 2, 9)),
            Item("PAT-0012", TipoEquipamento.MONITOR, "Samsung", "Odyssey G5 27\"", null, "Estoque TI", StatusEquipamento.ESTOQUE, null, LocalDate.of(2025, 1, 14)),
            Item("PAT-0013", TipoEquipamento.IMPRESSORA, "HP", "LaserJet Pro M404dn", null, "Sala 110 - RH", StatusEquipamento.EM_USO, 5, LocalDate.of(2023, 5, 30)),
            Item("PAT-0014", TipoEquipamento.CELULAR, "Apple", "iPhone 14 Pro", "IMEI-3589-1142", "Sala 301 - Diretoria", StatusEquipamento.EM_USO, 1, LocalDate.of(2024, 5, 4)),
            Item("PAT-0015", TipoEquipamento.CELULAR, "Xiaomi", "Redmi Note 12", null, "Estoque TI", StatusEquipamento.ESTOQUE, null, LocalDate.of(2024, 11, 2)),
            Item("PAT-0016", TipoEquipamento.CELULAR, "Motorola", "Moto G84 5G", null, "Sala 110 - RH", StatusEquipamento.EM_USO, 5, LocalDate.of(2024, 10, 18)),
            Item("PAT-0017", TipoEquipamento.PERIFERICO, "Logitech", "MX Keys Teclado Sem Fio", null, "Sala 105 - Comercial", StatusEquipamento.EM_USO, 4, LocalDate.of(2024, 3, 28)),
            Item("PAT-0018", TipoEquipamento.PERIFERICO, "Logitech", "MX Master 3S Mouse", null, "Sala 201 - Financeiro", StatusEquipamento.EM_USO, 3, LocalDate.of(2024, 3, 28)),
            Item("PAT-0019", TipoEquipamento.PERIFERICO, "Sony", "WH-1000XM5 Fone Bluetooth", null, "Estoque TI", StatusEquipamento.ESTOQUE, null, LocalDate.of(2025, 2, 6)),
            Item("PAT-0020", TipoEquipamento.OUTRO, "Western Digital", "My Passport 2TB", null, "Estoque TI", StatusEquipamento.ESTOQUE, null, LocalDate.of(2023, 9, 12), "HD externo de backup.")
        )
        itens.forEachIndexed { i, it ->
            val eq = Equipamento(i + 1, it.pat, it.tipo, it.marca, it.modelo, it.serie, it.local, it.status, it.resp,
                it.aquisicao, it.obs)
            val cadastro = it.aquisicao.atTime(10, 0)
            eq.historico += EventoEquipamento("Equipamento cadastrado (Estoque)", "Admin Domine", cadastro)
            if (it.resp != null) {
                eq.historico += EventoEquipamento("Responsável definido: ${repo.nomeDe(it.resp)}", "Admin Domine", cadastro.plusDays(2))
                eq.historico += EventoEquipamento("Status alterado de Estoque para Em uso", "Admin Domine", cadastro.plusDays(2))
            }
            if (it.status == StatusEquipamento.MANUTENCAO) {
                eq.historico += EventoEquipamento("Status alterado de Em uso para Manutenção", "Rafael Lima", ha(dias = 3))
            }
            repo.equipamentos += eq
        }
    }

    private fun chamados(repo: Repositorio) {
        fun novo(
            id: Int, titulo: String, descricao: String, cat: CategoriaChamado, pri: Prioridade, status: StatusChamado,
            solicitante: Int, tecnico: Int?, equipamento: Int?, criado: LocalDateTime
        ): Chamado {
            val c = Chamado(id, titulo, descricao, cat, pri, status, solicitante, tecnico, equipamento, criado, criado)
            c.historico += EventoChamado(TipoEvento.CRIADO, "Chamado aberto por ${repo.nomeDe(solicitante)}", solicitante, criado)
            repo.chamados += c
            return c
        }

        // #1 — Aberto
        novo(1, "Notebook não conecta no Wi-Fi corporativo",
            "Desde ontem o notebook não reconhece a rede Domine-Corp. Já tentei reiniciar.",
            CategoriaChamado.REDE, Prioridade.MEDIA, StatusChamado.ABERTO, 3, null, 1, ha(dias = 1, horas = 3))

        // #2 — Em atendimento, com comentário
        novo(2, "Impressora travando ao imprimir lotes grandes",
            "Quando mandamos imprimir mais de 50 páginas, a impressora trava no meio.",
            CategoriaChamado.IMPRESSAO, Prioridade.ALTA, StatusChamado.EM_ATENDIMENTO, 4, 1, 4, ha(dias = 3)).apply {
            historico += EventoChamado(TipoEvento.TECNICO_ATRIBUIDO, "Técnico Admin Domine atribuído ao chamado", 1, ha(dias = 2, horas = 22))
            historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Aberto para Em atendimento", 1, ha(dias = 2, horas = 22))
            comentarios += Comentario(1, "Vou enviar a impressora para manutenção externa amanhã.", 1, ha(dias = 2, horas = 20))
            historico += EventoChamado(TipoEvento.COMENTARIO_ADICIONADO, "Admin Domine comentou no chamado", 1, ha(dias = 2, horas = 20))
            atualizadoEm = ha(dias = 2, horas = 20)
        }

        // #3 — Aguardando usuário
        novo(3, "Acesso ao sistema financeiro bloqueado",
            "Ao entrar no ERP aparece \"usuário sem permissão\" na tela de contas a pagar.",
            CategoriaChamado.ACESSO, Prioridade.ALTA, StatusChamado.AGUARDANDO_USUARIO, 3, 2, null, ha(dias = 2, horas = 5)).apply {
            historico += EventoChamado(TipoEvento.TECNICO_ATRIBUIDO, "Técnico Rafael Lima atribuído ao chamado", 1, ha(dias = 2, horas = 4))
            historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Aberto para Em atendimento", 2, ha(dias = 2, horas = 3))
            comentarios += Comentario(1, "Liberei o perfil no ERP. Pode testar de novo e me confirmar se o erro sumiu?", 2, ha(horas = 20))
            historico += EventoChamado(TipoEvento.COMENTARIO_ADICIONADO, "Rafael Lima comentou no chamado", 2, ha(horas = 20))
            historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Em atendimento para Aguardando usuário", 2, ha(horas = 20))
            atualizadoEm = ha(horas = 20)
        }

        // #4 — Resolvido
        novo(4, "Instalar Adobe Acrobat Pro",
            "Preciso do Acrobat Pro para assinar os contratos de admissão.",
            CategoriaChamado.SOFTWARE, Prioridade.BAIXA, StatusChamado.RESOLVIDO, 5, 1, 8, ha(dias = 6)).apply {
            historico += EventoChamado(TipoEvento.TECNICO_ATRIBUIDO, "Técnico Admin Domine atribuído ao chamado", 1, ha(dias = 5, horas = 20))
            historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Aberto para Em atendimento", 1, ha(dias = 5, horas = 20))
            comentarios += Comentario(1, "Licença aplicada pelo portal corporativo. Já aparece no menu Iniciar.", 1, ha(dias = 4))
            resolvidoEm = ha(dias = 4)
            historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Em atendimento para Resolvido", 1, ha(dias = 4))
            historico += EventoChamado(TipoEvento.RESOLVIDO, "Resolvido em ${Formato.instante(resolvidoEm)}", 1, ha(dias = 4))
            atualizadoEm = ha(dias = 4)
            satisfacao = 5
        }

        // #5 — Crítico sem atendimento há 5 horas: dispara o alerta de SLA (RN-008)
        novo(5, "Servidor de arquivos fora do ar",
            "O mapeamento da unidade F: caiu para todo o RH. Ninguém consegue abrir as planilhas da folha.",
            CategoriaChamado.REDE, Prioridade.CRITICA, StatusChamado.ABERTO, 5, null, null, ha(horas = 5, minutos = 12))

        // #6 — Fechado
        novo(6, "Outlook não sincroniza no celular",
            "Os e-mails pararam de chegar no aplicativo do Outlook no celular corporativo.",
            CategoriaChamado.EMAIL, Prioridade.MEDIA, StatusChamado.FECHADO, 4, 2, null, ha(dias = 12)).apply {
            historico += EventoChamado(TipoEvento.TECNICO_ATRIBUIDO, "Técnico Rafael Lima atribuído ao chamado", 1, ha(dias = 11, horas = 22))
            resolvidoEm = ha(dias = 11, horas = 6)
            historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Em atendimento para Resolvido", 2, ha(dias = 11, horas = 6))
            historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Resolvido para Fechado", 2, ha(dias = 9))
            atualizadoEm = ha(dias = 9)
            satisfacao = 4
        }

        // #7 — Resolvido ontem
        novo(7, "Teclado com teclas falhando",
            "As teclas A e S do teclado sem fio falham com frequência.",
            CategoriaChamado.HARDWARE, Prioridade.BAIXA, StatusChamado.RESOLVIDO, 4, 2, 17, ha(dias = 2, horas = 2)).apply {
            historico += EventoChamado(TipoEvento.TECNICO_ATRIBUIDO, "Técnico Rafael Lima atribuído ao chamado", 1, ha(dias = 2))
            resolvidoEm = ha(dias = 1, horas = 1)
            historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Em atendimento para Resolvido", 2, ha(dias = 1, horas = 1))
            atualizadoEm = ha(dias = 1, horas = 1)
            satisfacao = 5
        }

        // #8 — Em atendimento
        novo(8, "VPN cai a cada 10 minutos",
            "Trabalhando de casa, a VPN desconecta sozinha e preciso logar de novo.",
            CategoriaChamado.REDE, Prioridade.ALTA, StatusChamado.EM_ATENDIMENTO, 5, 2, 8, ha(horas = 20)).apply {
            historico += EventoChamado(TipoEvento.TECNICO_ATRIBUIDO, "Técnico Rafael Lima atribuído ao chamado", 1, ha(horas = 19))
            historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Aberto para Em atendimento", 2, ha(horas = 18))
            atualizadoEm = ha(horas = 18)
        }
    }

    /** Chamados já fechados dos últimos 3 meses: dão volume aos relatórios. */
    private fun historicoAntigo(repo: Repositorio) {
        val modelos = listOf(
            Triple("Troca de toner da impressora do RH", CategoriaChamado.IMPRESSAO, Prioridade.BAIXA),
            Triple("Senha do AD expirada", CategoriaChamado.ACESSO, Prioridade.MEDIA),
            Triple("Monitor sem sinal na estação 12", CategoriaChamado.HARDWARE, Prioridade.MEDIA),
            Triple("Instalação do Slack desktop", CategoriaChamado.SOFTWARE, Prioridade.BAIXA),
            Triple("Wi-Fi lento na sala de reunião", CategoriaChamado.REDE, Prioridade.ALTA),
            Triple("Caixa de e-mail cheia", CategoriaChamado.EMAIL, Prioridade.MEDIA),
            Triple("Acesso ao CRM para novo vendedor", CategoriaChamado.ACESSO, Prioridade.ALTA),
            Triple("Notebook superaquecendo", CategoriaChamado.HARDWARE, Prioridade.ALTA),
            Triple("Erro ao atualizar o Windows", CategoriaChamado.SOFTWARE, Prioridade.MEDIA),
            Triple("Link principal de internet caiu", CategoriaChamado.REDE, Prioridade.CRITICA)
        )
        val solicitantes = listOf(3, 4, 5)
        val duracoes = listOf(30L, 5L, 9L, 50L, 6L, 20L, 7L, 26L, 14L, 3L) // horas até resolver
        for (i in 0 until 22) {
            val (titulo, cat, pri) = modelos[i % modelos.size]
            val id = 100 + i
            val criado = ha(dias = 4L + i * 4L, horas = (i % 7).toLong())
            val horas = duracoes[i % duracoes.size]
            val tecnico = if (i % 2 == 0) 1 else 2
            val c = Chamado(id, titulo, "Registro histórico importado do sistema anterior.", cat, pri, StatusChamado.FECHADO,
                solicitantes[i % 3], tecnico, null, criado, criado.plusHours(horas + 24))
            c.resolvidoEm = criado.plusHours(horas)
            c.satisfacao = listOf(5, 4, 5, 3, 5, 4)[i % 6]
            c.historico += EventoChamado(TipoEvento.CRIADO, "Chamado aberto por ${repo.nomeDe(c.solicitanteId)}", c.solicitanteId, criado)
            c.historico += EventoChamado(TipoEvento.TECNICO_ATRIBUIDO, "Técnico ${repo.nomeDe(tecnico)} atribuído ao chamado", 1, criado.plusMinutes(40))
            c.historico += EventoChamado(TipoEvento.RESOLVIDO, "Resolvido em ${Formato.instante(c.resolvidoEm)}", tecnico, c.resolvidoEm!!)
            c.historico += EventoChamado(TipoEvento.STATUS_ALTERADO, "Status alterado de Resolvido para Fechado", tecnico, criado.plusHours(horas + 24))
            repo.chamados += c
        }
    }

    private fun artigos(repo: Repositorio) {
        data class A(val titulo: String, val resumo: String, val conteudo: String, val cat: CategoriaArtigo, val views: Int, val uteis: Int, val dias: Long)
        val lista = listOf(
            A("Como resetar a senha do Wi-Fi corporativo",
                "Passo a passo para trocar a senha do roteador principal sem derrubar a rede do escritório.",
                "1. Agende uma janela de manutenção fora do horário comercial.\n2. Acesse o painel do roteador em 192.168.0.1 com a conta de TI.\n3. Em Wireless > Segurança, gere uma senha WPA3 com 16 caracteres.\n4. Atualize o perfil de Wi-Fi no MDM antes de salvar, para os aparelhos corporativos reconectarem sozinhos.\n5. Salve e avise os colaboradores pelo canal #avisos.",
                CategoriaArtigo.REDE, 214, 41, 40),
            A("Internet lenta — checklist antes de abrir chamado",
                "Speed test, troca de canal Wi-Fi, conferência de cabo e diagnóstico de DNS: 90% dos casos se resolvem aqui.",
                "1. Rode um teste em speedtest.net e anote download, upload e ping.\n2. Se estiver no Wi-Fi, aproxime-se do roteador ou use o cabo.\n3. Confira se o cabo de rede está bem encaixado (a luz da porta deve piscar).\n4. Rode ipconfig /flushdns no Prompt de Comando.\n5. Se persistir, abra um chamado de Rede com o resultado do teste.",
                CategoriaArtigo.REDE, 388, 97, 25),
            A("VPN corporativa: instalação e troubleshooting",
                "Como instalar o cliente VPN, configurar o perfil e resolver timeout, DNS e certificado expirado.",
                "Instalação: baixe o cliente no portal da TI e importe o perfil domine.ovpn.\n\nTimeout: confira se a internet de casa está estável e troque para a porta 443 nas configurações.\n\nCertificado expirado: reimporte o perfil atualizado no portal (ele é renovado a cada 90 dias).\n\nQueda frequente: desative a economia de energia da placa de rede.",
                CategoriaArtigo.REDE, 176, 38, 18),
            A("Instalação do Microsoft Office via portal corporativo",
                "Procedimento oficial para novos colaboradores instalarem o Office com a licença Microsoft 365 da empresa.",
                "1. Acesse portal.office.com com o e-mail corporativo.\n2. Clique em Instalar aplicativos > Microsoft 365.\n3. Execute o instalador e aguarde o término.\n4. Abra o Word e verifique se o seu nome aparece no canto superior direito.",
                CategoriaArtigo.SOFTWARE, 152, 30, 60),
            A("O que fazer se sua impressora não imprime",
                "Causas comuns (driver, fila travada, IP duplicado) e como resolver antes de abrir chamado para a TI.",
                "1. Verifique se há papel e toner e se o painel mostra algum erro.\n2. Limpe a fila de impressão em Configurações > Impressoras.\n3. Remova e adicione a impressora de novo pelo nome de rede.\n4. Rode ping no IP da impressora.\nSe nada funcionar, abra um chamado de Impressão com o resultado do ping e o nome da impressora.",
                CategoriaArtigo.HARDWARE, 131, 22, 33),
            A("Monitor sem sinal — diagnóstico rápido",
                "Fluxo de eliminação para descobrir se o problema é cabo, fonte, placa de vídeo ou o próprio monitor.",
                "1. Confirme que o monitor está ligado (luz acesa).\n2. Troque o cabo HDMI/DisplayPort por outro.\n3. Teste o monitor em outro computador.\n4. Teste outro monitor neste computador.\nSe passou em todos os testes e ainda não funciona, abra um chamado de Hardware com a marca e o modelo.",
                CategoriaArtigo.HARDWARE, 97, 19, 50),
            A("Reset de senha do AD corporativo",
                "Como trocar a senha do domínio Windows, requisitos de complexidade e o que fazer com a conta bloqueada.",
                "Para trocar: pressione Ctrl+Alt+Del > Alterar senha.\n\nRequisitos: mínimo de 12 caracteres, com maiúsculas, minúsculas, números e símbolos. Não pode conter seu nome nem repetir as 5 últimas senhas.\n\nConta bloqueada: após 5 tentativas erradas a conta trava por 15 minutos. Se precisar antes, abra um chamado de Acesso.",
                CategoriaArtigo.ACESSO, 243, 66, 15),
            A("Solicitação de acesso a sistemas internos",
                "Fluxo de aprovação para liberar acesso a ERP, CRM e ferramentas restritas. SLA típico de 1 dia útil.",
                "1. Abra um chamado na categoria Acesso.\n2. Informe o sistema, o perfil desejado e o nome do gestor aprovador.\n3. O gestor recebe o pedido por e-mail e aprova.\n4. A TI libera o acesso e comenta no chamado.",
                CategoriaArtigo.ACESSO, 120, 25, 70),
            A("MFA — configuração do Microsoft Authenticator",
                "Passo a passo para registrar o segundo fator de autenticação no celular e configurar o backup.",
                "1. Instale o Microsoft Authenticator na loja do celular.\n2. Acesse aka.ms/mfasetup com o e-mail corporativo.\n3. Escolha Aplicativo autenticador e leia o QR Code.\n4. Ative o backup na nuvem do app para não perder o acesso ao trocar de aparelho.",
                CategoriaArtigo.ACESSO, 88, 17, 9),
            A("Como identificar e reportar phishing",
                "Sinais clássicos de e-mails maliciosos, fluxo de denúncia interna e o que fazer se você clicou por engano.",
                "Sinais: remetente estranho, urgência exagerada, saudação genérica (\"Caro usuário\") e links que não batem com o texto.\n\nDenúncia: use o botão Reportar mensagem no Outlook.\n\nClicou por engano? Troque a senha na hora e abra um chamado de Acesso com prioridade Alta.",
                CategoriaArtigo.OUTROS, 205, 58, 21),
            A("LGPD — direitos dos titulares e como atender pedidos",
                "Resposta padronizada para pedidos de acesso, correção, exclusão e portabilidade de dados pessoais.",
                "No Domine, o próprio titular exporta os seus dados em Conta > Privacidade e dados > Exportar meus dados (arquivo JSON).\n\nA exclusão da conta anonimiza os dados pessoais e preserva o histórico dos chamados, como exige a rastreabilidade.\n\nPedidos de terceiros devem ser encaminhados ao encarregado de dados (DPO).",
                CategoriaArtigo.OUTROS, 64, 12, 11),
            A("Configuração de e-mail corporativo no celular pessoal",
                "Tutorial para Android e iOS, com aplicação do perfil MDM e ativação do PIN obrigatório.",
                "1. Instale o app Outlook.\n2. Entre com seu.email@domine.com.br.\n3. Aceite a instalação do perfil de gerenciamento (MDM).\n4. Defina um PIN de 6 dígitos quando o app pedir.",
                CategoriaArtigo.SOFTWARE, 143, 27, 45)
        )
        lista.forEachIndexed { i, a ->
            repo.artigos += Artigo(i + 1, a.titulo, a.resumo, a.conteudo, a.cat, 1, a.views,
                uteisAnteriores = a.uteis, criadoEm = ha(dias = a.dias), atualizadoEm = ha(dias = a.dias / 2))
        }
    }

    private fun notificacoes(repo: Repositorio) {
        repo.notificacoes += listOf(
            Notificacao(1, 1, TipoNotificacao.NOVO_CHAMADO, "Novo chamado #1", "Marina Silva abriu: Notebook não conecta no Wi-Fi corporativo", 1, ha(dias = 1, horas = 3), lida = true),
            Notificacao(2, 1, TipoNotificacao.NOVO_CHAMADO, "Novo chamado #8", "João Pereira abriu: VPN cai a cada 10 minutos", 8, ha(horas = 20), lida = true),
            Notificacao(3, 1, TipoNotificacao.NOVO_CHAMADO, "Novo chamado #5", "João Pereira abriu: Servidor de arquivos fora do ar", 5, ha(horas = 5, minutos = 12)),
            Notificacao(4, 2, TipoNotificacao.TECNICO_ATRIBUIDO, "Chamado #3 atribuído a você", "Acesso ao sistema financeiro bloqueado", 3, ha(dias = 2, horas = 4), lida = true),
            Notificacao(5, 3, TipoNotificacao.NOVO_COMENTARIO, "Novo comentário no chamado #3", "Rafael: Liberei o perfil no ERP. Pode testar de novo e me confirmar se o erro sumiu?", 3, ha(horas = 20)),
            Notificacao(6, 5, TipoNotificacao.CHAMADO_RESOLVIDO, "Chamado #4 resolvido", "Admin Domine resolveu: Instalar Adobe Acrobat Pro", 4, ha(dias = 4), lida = true),
            Notificacao(7, 4, TipoNotificacao.CHAMADO_RESOLVIDO, "Chamado #7 resolvido", "Rafael Lima resolveu: Teclado com teclas falhando", 7, ha(dias = 1, horas = 1))
        )
    }

    private fun auditoria(repo: Repositorio) {
        var id = 1
        fun ev(tipo: TipoAuditoria, descricao: String, autor: String, em: LocalDateTime) {
            repo.auditoria += EventoAuditoria(id++, tipo, descricao, autor, em)
        }
        ev(TipoAuditoria.CRIACAO, "Usuário joao@domine.com.br cadastrado (Usuário comum)", "Admin Domine", ha(dias = 150))
        ev(TipoAuditoria.EXCLUSAO, "Artigo \"Política antiga de senhas\" excluído", "Admin Domine", ha(dias = 30))
        ev(TipoAuditoria.ALTERACAO, "Equipamento PAT-0004: Em uso → Manutenção", "Rafael Lima", ha(dias = 3))
        ev(TipoAuditoria.CRIACAO, "Chamado #2 aberto (Alta)", "Carlos Souza", ha(dias = 3))
        ev(TipoAuditoria.SEGURANCA, "3 tentativas de login recusadas para carlos@domine.com.br", "Sistema", ha(dias = 2, horas = 7))
        ev(TipoAuditoria.LOGIN, "Login de Rafael Lima pelo navegador (Chrome · Windows 11)", "Rafael Lima", ha(dias = 1, horas = 2))
        ev(TipoAuditoria.CRIACAO, "Chamado #1 aberto (Média)", "Marina Silva", ha(dias = 1, horas = 3))
        ev(TipoAuditoria.CRIACAO, "Chamado #8 aberto (Alta)", "João Pereira", ha(horas = 20))
        ev(TipoAuditoria.ALTERACAO, "Chamado #3: Em atendimento → Aguardando usuário", "Rafael Lima", ha(horas = 20))
        ev(TipoAuditoria.CRIACAO, "Chamado #5 aberto (Crítica)", "João Pereira", ha(horas = 5, minutos = 12))
        ev(TipoAuditoria.LOGIN, "Login de Admin Domine pelo navegador (Chrome · Windows 11)", "Admin Domine", ha(horas = 2))
    }
}
