package br.com.domine.app.dados

import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * "Backend" do app: guarda os dados em memória e aplica as regras de negócio do
 * charter (RN-001 a RN-020). Cada regra aparece marcada no ponto em que é aplicada.
 * As telas nunca alteram os modelos direto: sempre passam por aqui.
 *
 * Toda violação de regra lança [RegraNegocioException] com a mensagem para o usuário.
 */
object Repositorio {

    val usuarios = mutableListOf<Usuario>()
    val sessoes = mutableListOf<Sessao>()
    val equipamentos = mutableListOf<Equipamento>()
    val chamados = mutableListOf<Chamado>()
    val artigos = mutableListOf<Artigo>()
    val notificacoes = mutableListOf<Notificacao>()
    val auditoria = mutableListOf<EventoAuditoria>()

    /** Chamados que já dispararam alerta de SLA (o alerta sai uma vez por chamado). */
    private val alertasSla = mutableSetOf<Int>()

    init {
        Semente.popular(this)
    }

    private val agora: LocalDateTime get() = LocalDateTime.now()

    private fun <T> proximoId(lista: List<T>, id: (T) -> Int): Int = (lista.maxOfOrNull(id) ?: 0) + 1

    private fun falha(mensagem: String): Nothing = throw RegraNegocioException(mensagem)

    // =====================================================================
    // Consultas básicas
    // =====================================================================

    fun usuario(id: Int?): Usuario? = usuarios.find { it.id == id }

    fun equipamento(id: Int?): Equipamento? = equipamentos.find { it.id == id }

    fun artigo(id: Int): Artigo? = artigos.find { it.id == id }

    fun nomeDe(id: Int?): String = usuario(id)?.nome ?: "—"

    /** Técnicos são os administradores ativos. */
    fun tecnicos(): List<Usuario> = usuarios.filter { it.isAdmin && it.ativo }

    /** RN-010: só o administrador altera status, atribui técnico e gerencia recursos. */
    private fun exigirAdmin(usuario: Usuario, acao: String) {
        if (!usuario.isAdmin) falha("Apenas o administrador pode $acao.")
    }

    // =====================================================================
    // Acesso, cadastro e conta (RF-001 a RF-010)
    // =====================================================================

    fun entrar(email: String, senha: String): Usuario {
        val chave = email.trim().lowercase()
        if (chave.isEmpty() || senha.isEmpty()) falha("Informe o e-mail e a senha.")
        val usuario = usuarios.find { it.email.equals(chave, ignoreCase = true) }
        if (usuario == null || usuario.senha != senha) {
            auditar(TipoAuditoria.SEGURANCA, "Tentativa de login recusada para $chave", "Sistema")
            falha("E-mail ou senha inválidos.")
        }
        if (!usuario.ativo) falha("Esta conta está desativada. Fale com o administrador.")

        val sessao = Sessao(
            id = proximoId(sessoes) { it.id },
            usuarioId = usuario.id,
            dispositivo = "App Android",
            local = "Este aparelho",
            criadaEm = agora,
            ultimoAcesso = agora,
            token = UUID.randomUUID().toString()
        )
        sessoes.add(sessao)
        Acesso.iniciar(usuario, sessao)
        auditar(TipoAuditoria.LOGIN, "Login de ${usuario.nome} pelo app Android", usuario.nome)
        return usuario
    }

    fun sair() {
        Acesso.sessao?.ativa = false
        Acesso.encerrar()
    }

    /**
     * Autocadastro de um usuário comum.
     * RN-001: só conclui com o aceite explícito do Termo de Uso.
     * RN-002: guarda a data e a hora exatas do aceite.
     * RN-014: o e-mail precisa ser único.
     */
    fun cadastrar(
        nome: String,
        email: String,
        departamento: String,
        senha: String,
        confirmacao: String,
        aceitouTermo: Boolean
    ): Usuario {
        validarNome(nome)
        validarEmail(email)
        validarSenha(senha, confirmacao)
        if (!aceitouTermo) falha("Para concluir o cadastro, leia e aceite o Termo de Uso.")
        garantirEmailUnico(email)

        val usuario = Usuario(
            id = proximoId(usuarios) { it.id },
            nome = nome.trim(),
            email = email.trim().lowercase(),
            senha = senha,
            telefone = null,
            departamento = departamento.trim().ifEmpty { null },
            perfil = Perfil.COMUM,
            criadoEm = agora,
            aceiteTermoEm = agora
        )
        usuarios.add(usuario)
        auditar(TipoAuditoria.CRIACAO, "Conta criada por autocadastro: ${usuario.email}", usuario.nome)
        return usuario
    }

    /** RN-001 e RN-002 no primeiro acesso de quem foi cadastrado pelo administrador. */
    fun registrarAceiteTermo(usuario: Usuario) {
        usuario.aceiteTermoEm = agora
        auditar(TipoAuditoria.ALTERACAO, "Termo de Uso aceito em ${Formato.instante(usuario.aceiteTermoEm)}", usuario.nome)
    }

    fun atualizarPerfil(usuario: Usuario, nome: String, email: String, telefone: String, departamento: String) {
        validarNome(nome)
        validarEmail(email)
        garantirEmailUnico(email, ignorarId = usuario.id)
        usuario.nome = nome.trim()
        usuario.email = email.trim().lowercase()
        usuario.telefone = telefone.trim().ifEmpty { null }
        usuario.departamento = departamento.trim().ifEmpty { null }
        auditar(TipoAuditoria.ALTERACAO, "Perfil atualizado", usuario.nome)
    }

    fun alterarSenha(usuario: Usuario, atual: String, nova: String, confirmacao: String) {
        if (usuario.senha != atual) falha("A senha atual não confere.")
        validarSenha(nova, confirmacao)
        if (nova == atual) falha("A nova senha precisa ser diferente da atual.")
        usuario.senha = nova
        auditar(TipoAuditoria.SEGURANCA, "Senha alterada", usuario.nome)
    }

    fun sessoesAtivas(usuario: Usuario): List<Sessao> =
        sessoes.filter { it.usuarioId == usuario.id && it.ativa }.sortedByDescending { it.ultimoAcesso }

    /** RN-018: revogar uma sessão invalida o token correspondente na hora. */
    fun encerrarSessao(usuario: Usuario, sessao: Sessao) {
        if (sessao.usuarioId != usuario.id) falha("Esta sessão não pertence à sua conta.")
        if (sessao.id == Acesso.sessao?.id) falha("Esta é a sessão em uso. Para encerrá-la, use Sair.")
        sessao.ativa = false
        auditar(TipoAuditoria.SEGURANCA, "Sessão revogada (${sessao.dispositivo}). Token invalidado.", usuario.nome)
    }

    fun tokenValido(token: String): Boolean = sessoes.any { it.token == token && it.ativa }

    /** RF-009: portabilidade. Gera um JSON com perfil, chamados, comentários e notificações. */
    fun exportarDados(usuario: Usuario): String {
        val perfil = JSONObject()
            .put("id", usuario.id)
            .put("nome", usuario.nome)
            .put("email", usuario.email)
            .put("telefone", usuario.telefone ?: JSONObject.NULL)
            .put("departamento", usuario.departamento ?: JSONObject.NULL)
            .put("perfil", usuario.perfil.name)
            .put("criadoEm", usuario.criadoEm.toString())
            .put("aceiteTermoEm", usuario.aceiteTermoEm?.toString() ?: JSONObject.NULL)

        val meusChamados = JSONArray()
        chamados.filter { it.solicitanteId == usuario.id }.forEach { c ->
            meusChamados.put(
                JSONObject()
                    .put("id", c.id)
                    .put("titulo", c.titulo)
                    .put("status", c.status.name)
                    .put("prioridade", c.prioridade.name)
                    .put("criadoEm", c.criadoEm.toString())
            )
        }
        val comentarios = JSONArray()
        chamados.forEach { c ->
            c.comentarios.filter { it.autorId == usuario.id }.forEach {
                comentarios.put(JSONObject().put("chamado", c.id).put("texto", it.texto).put("criadoEm", it.criadoEm.toString()))
            }
        }
        val avisos = JSONArray()
        notificacoesDe(usuario).forEach {
            avisos.put(JSONObject().put("titulo", it.titulo).put("lida", it.lida).put("criadaEm", it.criadaEm.toString()))
        }

        auditar(TipoAuditoria.SEGURANCA, "Exportação de dados pessoais (LGPD)", usuario.nome)
        return JSONObject()
            .put("geradoEm", agora.toString())
            .put("perfil", perfil)
            .put("chamados", meusChamados)
            .put("comentarios", comentarios)
            .put("notificacoes", avisos)
            .toString(2)
    }

    /**
     * RN-016: exige confirmação e senha, e é bloqueada para o único administrador.
     * RN-020: anonimiza os dados pessoais e preserva o histórico.
     */
    fun excluirConta(usuario: Usuario, senha: String, confirmou: Boolean) {
        if (!confirmou) falha("Confirme que você entende que a exclusão é definitiva.")
        if (senha.isEmpty()) falha("Digite a sua senha para confirmar a exclusão.")
        if (usuario.senha != senha) falha("Senha incorreta. A conta não foi excluída.")
        if (usuario.isAdmin && tecnicos().size <= 1) {
            falha("Você é o único administrador ativo. Defina outro administrador antes de excluir a conta.")
        }

        val nomeAntigo = usuario.nome
        usuario.nome = "Usuário anonimizado ${usuario.id}"
        usuario.email = "anonimo-${usuario.id}@domine.invalid"
        // RN-020: os eventos continuam no histórico, mas sem o nome do titular no texto.
        chamados.forEach { c ->
            c.historico.replaceAll { e ->
                if (nomeAntigo in e.descricao) EventoChamado(e.tipo, e.descricao.replace(nomeAntigo, usuario.nome), e.autorId, e.em) else e
            }
        }
        equipamentos.forEach { eq ->
            eq.historico.replaceAll { e ->
                if (nomeAntigo in e.descricao || e.autorNome == nomeAntigo) {
                    EventoEquipamento(e.descricao.replace(nomeAntigo, usuario.nome),
                        if (e.autorNome == nomeAntigo) usuario.nome else e.autorNome, e.em)
                } else e
            }
        }
        usuario.telefone = null
        usuario.departamento = null
        usuario.senha = UUID.randomUUID().toString()
        usuario.ativo = false
        usuario.anonimizado = true
        sessoes.filter { it.usuarioId == usuario.id }.forEach { it.ativa = false }
        auditar(
            TipoAuditoria.EXCLUSAO,
            "Conta ${usuario.id} excluída: dados pessoais anonimizados, histórico de chamados preservado",
            "Titular dos dados"
        )
        Acesso.encerrar()
    }

    // =====================================================================
    // Gestão de usuários (RF-011 a RF-014)
    // =====================================================================

    fun listarUsuarios(busca: String = "", perfil: Perfil? = null): List<Usuario> {
        val termo = Formato.normalizar(busca.trim())
        return usuarios
            .filter { !it.anonimizado }
            .filter { perfil == null || it.perfil == perfil }
            .filter { termo.isEmpty() || Formato.normalizar("${it.nome} ${it.email} ${it.departamento.orEmpty()}").contains(termo) }
            .sortedWith(compareByDescending<Usuario> { it.ativo }.thenBy { it.nome })
    }

    fun criarUsuario(
        autor: Usuario,
        nome: String,
        email: String,
        senhaTemporaria: String,
        telefone: String,
        departamento: String,
        perfil: Perfil
    ): Usuario {
        exigirAdmin(autor, "cadastrar usuários")
        validarNome(nome)
        validarEmail(email)
        validarSenha(senhaTemporaria, senhaTemporaria)
        garantirEmailUnico(email)

        val usuario = Usuario(
            id = proximoId(usuarios) { it.id },
            nome = nome.trim(),
            email = email.trim().lowercase(),
            senha = senhaTemporaria,
            telefone = telefone.trim().ifEmpty { null },
            departamento = departamento.trim().ifEmpty { null },
            perfil = perfil,
            criadoEm = agora,
            aceiteTermoEm = null // aceita o termo no primeiro acesso (RN-001)
        )
        usuarios.add(usuario)
        auditar(TipoAuditoria.CRIACAO, "Usuário ${usuario.email} cadastrado (${perfil.rotulo})", autor.nome)
        return usuario
    }

    fun editarUsuario(
        autor: Usuario,
        alvo: Usuario,
        nome: String,
        email: String,
        telefone: String,
        departamento: String,
        perfil: Perfil
    ) {
        exigirAdmin(autor, "editar usuários")
        validarNome(nome)
        validarEmail(email)
        garantirEmailUnico(email, ignorarId = alvo.id)
        if (alvo.id == autor.id && perfil != Perfil.ADMIN) {
            falha("Você não pode remover o seu próprio perfil de administrador.")
        }
        alvo.nome = nome.trim()
        alvo.email = email.trim().lowercase()
        alvo.telefone = telefone.trim().ifEmpty { null }
        alvo.departamento = departamento.trim().ifEmpty { null }
        alvo.perfil = perfil
        auditar(TipoAuditoria.ALTERACAO, "Usuário ${alvo.email} editado", autor.nome)
    }

    /** RF-014: exclusão lógica. RN-015: o administrador não pode desativar a própria conta. */
    fun desativarUsuario(autor: Usuario, alvo: Usuario) {
        exigirAdmin(autor, "desativar usuários")
        if (alvo.id == autor.id) falha("Um administrador não pode desativar a própria conta.")
        if (!alvo.ativo) falha("Este usuário já está desativado.")
        alvo.ativo = false
        sessoes.filter { it.usuarioId == alvo.id }.forEach { it.ativa = false }
        auditar(TipoAuditoria.EXCLUSAO, "Usuário ${alvo.email} desativado (exclusão lógica)", autor.nome)
    }

    fun reativarUsuario(autor: Usuario, alvo: Usuario) {
        exigirAdmin(autor, "reativar usuários")
        alvo.ativo = true
        auditar(TipoAuditoria.ALTERACAO, "Usuário ${alvo.email} reativado", autor.nome)
    }

    // =====================================================================
    // Inventário de equipamentos (RF-015 a RF-023)
    // =====================================================================

    fun listarEquipamentos(busca: String = "", status: StatusEquipamento? = null): List<Equipamento> {
        val termo = Formato.normalizar(busca.trim())
        return equipamentos
            .filter { status == null || it.status == status }
            .filter {
                termo.isEmpty() || Formato.normalizar(
                    "${it.patrimonio} ${it.marca} ${it.modelo} ${it.localizacao.orEmpty()} ${nomeDe(it.responsavelId)}"
                ).contains(termo)
            }
            .sortedBy { it.patrimonio }
    }

    /** RF-022: equipamentos sob a responsabilidade do usuário. */
    fun equipamentosDe(usuario: Usuario): List<Equipamento> =
        equipamentos.filter { it.responsavelId == usuario.id }.sortedBy { it.patrimonio }

    /** RF-023: chamados vinculados a um equipamento. */
    fun chamadosDoEquipamento(equipamento: Equipamento): List<Chamado> =
        chamados.filter { it.equipamentoId == equipamento.id }.sortedByDescending { it.criadoEm }

    fun criarEquipamento(
        autor: Usuario,
        patrimonio: String,
        tipo: TipoEquipamento,
        marca: String,
        modelo: String,
        numeroSerie: String,
        localizacao: String,
        status: StatusEquipamento,
        responsavelId: Int?,
        dataAquisicao: LocalDate?,
        observacoes: String
    ): Equipamento {
        exigirAdmin(autor, "cadastrar equipamentos")
        validarEquipamento(patrimonio, marca, modelo)
        garantirPatrimonioUnico(patrimonio)

        // RN-012: equipamento baixado nunca tem responsável.
        val responsavel = if (status == StatusEquipamento.BAIXADO) null else responsavelId
        val equipamento = Equipamento(
            id = proximoId(equipamentos) { it.id },
            patrimonio = patrimonio.trim().uppercase(),
            tipo = tipo,
            marca = marca.trim(),
            modelo = modelo.trim(),
            numeroSerie = numeroSerie.trim().ifEmpty { null },
            localizacao = localizacao.trim().ifEmpty { null },
            status = status,
            responsavelId = responsavel,
            dataAquisicao = dataAquisicao,
            observacoes = observacoes.trim().ifEmpty { null }
        )
        equipamento.historico.add(EventoEquipamento("Equipamento cadastrado (${status.rotulo})", autor.nome, agora))
        if (responsavel != null) {
            equipamento.historico.add(EventoEquipamento("Responsável definido: ${nomeDe(responsavel)}", autor.nome, agora))
        }
        equipamentos.add(equipamento)
        auditar(TipoAuditoria.CRIACAO, "Equipamento ${equipamento.patrimonio} cadastrado", autor.nome)
        return equipamento
    }

    fun editarEquipamento(
        autor: Usuario,
        equipamento: Equipamento,
        patrimonio: String,
        tipo: TipoEquipamento,
        marca: String,
        modelo: String,
        numeroSerie: String,
        localizacao: String,
        dataAquisicao: LocalDate?,
        observacoes: String
    ) {
        exigirAdmin(autor, "editar equipamentos")
        validarEquipamento(patrimonio, marca, modelo)
        garantirPatrimonioUnico(patrimonio, ignorarId = equipamento.id)
        equipamento.patrimonio = patrimonio.trim().uppercase()
        equipamento.tipo = tipo
        equipamento.marca = marca.trim()
        equipamento.modelo = modelo.trim()
        equipamento.numeroSerie = numeroSerie.trim().ifEmpty { null }
        equipamento.localizacao = localizacao.trim().ifEmpty { null }
        equipamento.dataAquisicao = dataAquisicao
        equipamento.observacoes = observacoes.trim().ifEmpty { null }
        equipamento.historico.add(EventoEquipamento("Dados do equipamento editados", autor.nome, agora))
        auditar(TipoAuditoria.ALTERACAO, "Equipamento ${equipamento.patrimonio} editado", autor.nome)
    }

    /** RF-018. Escolher "Baixado" segue a regra da baixa (RN-012). */
    fun alterarStatusEquipamento(autor: Usuario, equipamento: Equipamento, status: StatusEquipamento) {
        exigirAdmin(autor, "alterar o status de equipamentos")
        if (status == equipamento.status) return
        if (status == StatusEquipamento.BAIXADO) {
            darBaixa(autor, equipamento)
            return
        }
        val anterior = equipamento.status
        equipamento.status = status
        equipamento.historico.add(EventoEquipamento("Status alterado de ${anterior.rotulo} para ${status.rotulo}", autor.nome, agora))
        auditar(TipoAuditoria.ALTERACAO, "Equipamento ${equipamento.patrimonio}: ${anterior.rotulo} → ${status.rotulo}", autor.nome)
    }

    /** RF-019: atribuir ou remover o responsável. */
    fun atribuirResponsavel(autor: Usuario, equipamento: Equipamento, responsavelId: Int?) {
        exigirAdmin(autor, "definir o responsável por equipamentos")
        if (equipamento.status == StatusEquipamento.BAIXADO) {
            falha("Equipamento baixado não pode ter responsável.")
        }
        if (responsavelId == equipamento.responsavelId) return
        equipamento.responsavelId = responsavelId
        val texto = if (responsavelId == null) "Responsável removido" else "Responsável definido: ${nomeDe(responsavelId)}"
        equipamento.historico.add(EventoEquipamento(texto, autor.nome, agora))
        // Quem sai do estoque com um responsável passa a estar em uso.
        if (responsavelId != null && equipamento.status == StatusEquipamento.ESTOQUE) {
            equipamento.status = StatusEquipamento.EM_USO
            equipamento.historico.add(EventoEquipamento("Status alterado de Estoque para Em uso", autor.nome, agora))
        }
        auditar(TipoAuditoria.ALTERACAO, "Equipamento ${equipamento.patrimonio}: $texto", autor.nome)
    }

    /** RN-012: dar baixa remove o responsável e define o status como Baixado. */
    fun darBaixa(autor: Usuario, equipamento: Equipamento) {
        exigirAdmin(autor, "dar baixa em equipamentos")
        if (equipamento.status == StatusEquipamento.BAIXADO) falha("Este equipamento já está baixado.")
        val anterior = equipamento.responsavelId
        equipamento.responsavelId = null
        equipamento.status = StatusEquipamento.BAIXADO
        val complemento = if (anterior != null) " Responsável removido (era ${nomeDe(anterior)})." else ""
        equipamento.historico.add(EventoEquipamento("Baixa registrada: status Baixado.$complemento", autor.nome, agora))
        auditar(TipoAuditoria.EXCLUSAO, "Baixa do equipamento ${equipamento.patrimonio}", autor.nome)
    }

    // =====================================================================
    // Chamados (RF-024 a RF-032)
    // =====================================================================

    /** RN-009: o usuário comum só vê e acessa os próprios chamados. */
    fun podeVer(usuario: Usuario, chamado: Chamado): Boolean =
        usuario.isAdmin || chamado.solicitanteId == usuario.id

    fun chamadosVisiveis(
        usuario: Usuario,
        status: StatusChamado? = null,
        busca: String = "",
        prioridade: Prioridade? = null,
        categoria: CategoriaChamado? = null
    ): List<Chamado> {
        val termo = Formato.normalizar(busca.trim().removePrefix("#"))
        return chamados
            .filter { podeVer(usuario, it) }
            .filter { status == null || it.status == status }
            .filter { prioridade == null || it.prioridade == prioridade }
            .filter { categoria == null || it.categoria == categoria }
            .filter {
                termo.isEmpty() || it.id.toString() == termo ||
                    Formato.normalizar("${it.titulo} ${it.descricao} ${nomeDe(it.solicitanteId)}").contains(termo)
            }
            .sortedByDescending { it.criadoEm }
    }

    fun buscarChamado(usuario: Usuario, id: Int): Chamado {
        val chamado = chamados.find { it.id == id } ?: falha("Chamado não encontrado.")
        if (!podeVer(usuario, chamado)) falha("Você só pode acessar os seus próprios chamados.")
        return chamado
    }

    /**
     * RF-024: abre um chamado com status Aberto.
     * RN-003: notifica os administradores.
     * RN-017: registra a criação no histórico.
     */
    fun abrirChamado(
        usuario: Usuario,
        titulo: String,
        descricao: String,
        categoria: CategoriaChamado,
        prioridade: Prioridade,
        equipamentoId: Int?
    ): Chamado {
        if (titulo.trim().length < 5) falha("Descreva o problema em um título com pelo menos 5 caracteres.")
        if (descricao.trim().length < 10) falha("Detalhe o problema na descrição (mínimo de 10 caracteres).")
        if (equipamentoId != null && !usuario.isAdmin && equipamento(equipamentoId)?.responsavelId != usuario.id) {
            falha("Escolha um equipamento que esteja sob a sua responsabilidade.")
        }

        val chamado = Chamado(
            // Os chamados importados do sistema anterior usam a faixa 100+; os novos seguem a numeração do app.
            id = proximoId(chamados.filter { it.id < 100 }) { it.id },
            titulo = titulo.trim(),
            descricao = descricao.trim(),
            categoria = categoria,
            prioridade = prioridade,
            status = StatusChamado.ABERTO,
            solicitanteId = usuario.id,
            tecnicoId = null,
            equipamentoId = equipamentoId,
            criadoEm = agora,
            atualizadoEm = agora
        )
        chamado.historico.add(EventoChamado(TipoEvento.CRIADO, "Chamado aberto por ${usuario.nome}", usuario.id, agora))
        chamados.add(chamado)

        tecnicos().filter { it.id != usuario.id }.forEach {
            notificar(it.id, TipoNotificacao.NOVO_CHAMADO, "Novo chamado ${chamado.codigo}",
                "${usuario.nome} abriu: ${chamado.titulo}", chamado.id)
        }
        auditar(TipoAuditoria.CRIACAO, "Chamado ${chamado.codigo} aberto (${prioridade.rotulo})", usuario.nome)
        return chamado
    }

    /** RF-026: o solicitante edita enquanto o chamado está aberto; o administrador, sempre. */
    fun editarChamado(
        usuario: Usuario,
        chamado: Chamado,
        titulo: String,
        descricao: String,
        categoria: CategoriaChamado,
        prioridade: Prioridade
    ) {
        if (!usuario.isAdmin && (chamado.solicitanteId != usuario.id || chamado.status != StatusChamado.ABERTO)) {
            falha("O chamado só pode ser editado pelo solicitante enquanto estiver aberto.")
        }
        if (titulo.trim().length < 5) falha("Descreva o problema em um título com pelo menos 5 caracteres.")
        if (prioridade != chamado.prioridade) {
            chamado.historico.add(EventoChamado(TipoEvento.PRIORIDADE_ALTERADA,
                "Prioridade alterada de ${chamado.prioridade.rotulo} para ${prioridade.rotulo}", usuario.id, agora))
        }
        chamado.titulo = titulo.trim()
        chamado.descricao = descricao.trim()
        chamado.categoria = categoria
        chamado.prioridade = prioridade
        chamado.atualizadoEm = agora
    }

    /** RF-028. RN-010: só o administrador. RN-004: notifica o técnico. RN-017: histórico. */
    fun atribuirTecnico(autor: Usuario, chamado: Chamado, tecnico: Usuario) {
        exigirAdmin(autor, "atribuir o técnico responsável")
        if (!tecnico.isAdmin || !tecnico.ativo) falha("O técnico precisa ser um administrador ativo.")
        if (chamado.tecnicoId == tecnico.id) return
        chamado.tecnicoId = tecnico.id
        chamado.atualizadoEm = agora
        chamado.historico.add(EventoChamado(TipoEvento.TECNICO_ATRIBUIDO,
            "Técnico ${tecnico.nome} atribuído ao chamado", autor.id, agora))
        notificar(tecnico.id, TipoNotificacao.TECNICO_ATRIBUIDO, "Chamado ${chamado.codigo} atribuído a você",
            chamado.titulo, chamado.id)
        auditar(TipoAuditoria.ALTERACAO, "Chamado ${chamado.codigo}: técnico ${tecnico.nome}", autor.nome)
    }

    /**
     * RF-027. RN-010: só o administrador altera o status. RN-017: histórico.
     * Ao resolver: RN-011 (data e hora da resolução) e RN-006 (notifica o solicitante).
     */
    fun alterarStatus(autor: Usuario, chamado: Chamado, novo: StatusChamado) {
        exigirAdmin(autor, "alterar o status do chamado")
        if (novo == chamado.status) return
        val anterior = chamado.status
        chamado.status = novo
        chamado.atualizadoEm = agora
        chamado.historico.add(EventoChamado(TipoEvento.STATUS_ALTERADO,
            "Status alterado de ${anterior.rotulo} para ${novo.rotulo}", autor.id, agora))

        if (novo == StatusChamado.RESOLVIDO) {
            chamado.resolvidoEm = agora
            chamado.historico.add(EventoChamado(TipoEvento.RESOLVIDO,
                "Resolvido em ${Formato.instante(chamado.resolvidoEm)}", autor.id, agora))
            notificar(chamado.solicitanteId, TipoNotificacao.CHAMADO_RESOLVIDO, "Chamado ${chamado.codigo} resolvido",
                "${autor.nome} resolveu: ${chamado.titulo}", chamado.id)
        } else if (novo.emAberto) {
            chamado.resolvidoEm = null // reaberto
        }
        auditar(TipoAuditoria.ALTERACAO, "Chamado ${chamado.codigo}: ${anterior.rotulo} → ${novo.rotulo}", autor.nome)
    }

    fun resolver(autor: Usuario, chamado: Chamado) = alterarStatus(autor, chamado, StatusChamado.RESOLVIDO)

    /** RF-029. RN-005: notifica os envolvidos (solicitante e técnico), menos quem comentou. RN-017: histórico. */
    fun comentar(autor: Usuario, chamado: Chamado, texto: String): Int {
        if (!podeVer(autor, chamado)) falha("Você só pode comentar nos seus próprios chamados.")
        if (texto.isBlank()) falha("Escreva o comentário antes de enviar.")
        if (chamado.status == StatusChamado.FECHADO) falha("Chamado fechado não recebe novos comentários.")

        chamado.comentarios.add(Comentario(proximoId(chamado.comentarios) { it.id }, texto.trim(), autor.id, agora))
        chamado.atualizadoEm = agora
        chamado.historico.add(EventoChamado(TipoEvento.COMENTARIO_ADICIONADO,
            "${autor.nome} comentou no chamado", autor.id, agora))

        val envolvidos = setOfNotNull(chamado.solicitanteId, chamado.tecnicoId) - autor.id
        return envolvidos.count {
            notificar(it, TipoNotificacao.NOVO_COMENTARIO, "Novo comentário no chamado ${chamado.codigo}",
                "${autor.primeiroNome}: ${texto.trim().take(90)}", chamado.id)
        }
    }

    /** Avaliação do atendimento pelo solicitante (alimenta a satisfação dos relatórios). */
    fun avaliar(usuario: Usuario, chamado: Chamado, nota: Int) {
        if (chamado.solicitanteId != usuario.id) falha("Só o solicitante avalia o atendimento.")
        if (chamado.status != StatusChamado.RESOLVIDO && chamado.status != StatusChamado.FECHADO) {
            falha("O atendimento é avaliado depois que o chamado é resolvido.")
        }
        chamado.satisfacao = nota.coerceIn(1, 5)
    }

    /** RN-008: críticos sem atendimento além do prazo de SLA. */
    fun chamadosForaDoSla(): List<Chamado> = chamados.filter {
        it.prioridade == Prioridade.CRITICA && it.status == StatusChamado.ABERTO && it.tecnicoId == null &&
            Duration.between(it.criadoEm, agora).toHours() >= it.prioridade.slaHoras
    }

    /** RN-008: emite o alerta de SLA para os administradores (uma vez por chamado). */
    fun verificarSla() {
        chamadosForaDoSla().filter { it.id !in alertasSla }.forEach { c ->
            alertasSla.add(c.id)
            val horas = Duration.between(c.criadoEm, agora).toHours()
            tecnicos().forEach {
                notificar(it.id, TipoNotificacao.ALERTA_SLA, "Alerta de SLA: chamado ${c.codigo}",
                    "Crítico sem atendimento há $horas h: ${c.titulo}", c.id)
            }
            auditar(TipoAuditoria.SEGURANCA, "Alerta de SLA emitido para o chamado ${c.codigo}", "Sistema")
        }
    }

    /** RF-031: exportação da lista de chamados visível ao usuário. */
    fun exportarChamados(usuario: Usuario, formato: String): String {
        val lista = chamadosVisiveis(usuario)
        auditar(TipoAuditoria.SEGURANCA, "Exportação de ${lista.size} chamados em $formato", usuario.nome)
        if (formato == "JSON") {
            val array = JSONArray()
            lista.forEach {
                array.put(JSONObject().put("id", it.id).put("titulo", it.titulo).put("status", it.status.name)
                    .put("prioridade", it.prioridade.name).put("categoria", it.categoria.name)
                    .put("solicitante", nomeDe(it.solicitanteId)).put("criadoEm", it.criadoEm.toString()))
            }
            return array.toString(2)
        }
        val linhas = lista.map {
            listOf(it.id, it.titulo, it.status.rotulo, it.prioridade.rotulo, it.categoria.rotulo,
                nomeDe(it.solicitanteId), Formato.dataHora(it.criadoEm)).joinToString(";") { campo -> "\"$campo\"" }
        }
        return (listOf("id;titulo;status;prioridade;categoria;solicitante;criado_em") + linhas).joinToString("\n")
    }

    // =====================================================================
    // Notificações (RN-003 a RN-008, UC-11)
    // =====================================================================

    /** RN-007: só envia se o tipo estiver ativo nas preferências do destinatário. */
    fun notificar(destinatarioId: Int, tipo: TipoNotificacao, titulo: String, mensagem: String, chamadoId: Int?): Boolean {
        val destinatario = usuario(destinatarioId) ?: return false
        if (!destinatario.ativo) return false
        if (tipo !in destinatario.preferencias) return false
        notificacoes.add(
            Notificacao(proximoId(notificacoes) { it.id }, destinatarioId, tipo, titulo, mensagem, chamadoId, agora)
        )
        return true
    }

    fun notificacoesDe(usuario: Usuario): List<Notificacao> =
        notificacoes.filter { it.destinatarioId == usuario.id }.sortedByDescending { it.criadaEm }

    fun naoLidas(usuario: Usuario): Int = notificacoes.count { it.destinatarioId == usuario.id && !it.lida }

    fun marcarLida(notificacao: Notificacao) {
        notificacao.lida = true
    }

    fun marcarTodasLidas(usuario: Usuario) {
        notificacoes.filter { it.destinatarioId == usuario.id }.forEach { it.lida = true }
    }

    /** Tipos que fazem sentido para o perfil (os administrativos só aparecem para admins). */
    fun tiposDeNotificacao(usuario: Usuario): List<TipoNotificacao> =
        TipoNotificacao.entries.filter { usuario.isAdmin || !it.soAdmin }

    fun alterarPreferencia(usuario: Usuario, tipo: TipoNotificacao, ativa: Boolean) {
        if (ativa) usuario.preferencias.add(tipo) else usuario.preferencias.remove(tipo)
        auditar(TipoAuditoria.ALTERACAO,
            "Notificação \"${tipo.rotulo}\" ${if (ativa) "ativada" else "desativada"}", usuario.nome)
    }

    // =====================================================================
    // Base de conhecimento (RF-033 a RF-039)
    // =====================================================================

    fun listarArtigos(busca: String = "", categoria: CategoriaArtigo? = null): List<Artigo> {
        val termo = Formato.normalizar(busca.trim())
        return artigos
            .filter { categoria == null || it.categoria == categoria }
            .filter { termo.isEmpty() || Formato.normalizar("${it.titulo} ${it.resumo} ${it.conteudo}").contains(termo) }
            .sortedByDescending { it.visualizacoes }
    }

    /** RN-019: cada consulta incrementa as visualizações. */
    fun abrirArtigo(id: Int): Artigo {
        val artigo = artigo(id) ?: falha("Artigo não encontrado.")
        artigo.visualizacoes += 1
        return artigo
    }

    /** RN-019: o voto "útil" é contado à parte das visualizações, um por usuário. */
    fun marcarUtil(usuario: Usuario, artigo: Artigo) {
        if (usuario.id in artigo.votosUteis) falha("Você já marcou este artigo como útil.")
        artigo.votosUteis.add(usuario.id)
    }

    fun criarArtigo(autor: Usuario, titulo: String, resumo: String, conteudo: String, categoria: CategoriaArtigo): Artigo {
        exigirAdmin(autor, "publicar artigos")
        validarArtigo(titulo, resumo, conteudo)
        val artigo = Artigo(
            id = proximoId(artigos) { it.id },
            titulo = titulo.trim(),
            resumo = resumo.trim(),
            conteudo = conteudo.trim(),
            categoria = categoria,
            autorId = autor.id,
            visualizacoes = 0,
            criadoEm = agora,
            atualizadoEm = agora
        )
        artigos.add(artigo)
        auditar(TipoAuditoria.CRIACAO, "Artigo \"${artigo.titulo}\" publicado", autor.nome)
        return artigo
    }

    fun editarArtigo(autor: Usuario, artigo: Artigo, titulo: String, resumo: String, conteudo: String, categoria: CategoriaArtigo) {
        exigirAdmin(autor, "editar artigos")
        validarArtigo(titulo, resumo, conteudo)
        artigo.titulo = titulo.trim()
        artigo.resumo = resumo.trim()
        artigo.conteudo = conteudo.trim()
        artigo.categoria = categoria
        artigo.atualizadoEm = agora
        auditar(TipoAuditoria.ALTERACAO, "Artigo \"${artigo.titulo}\" editado", autor.nome)
    }

    fun excluirArtigo(autor: Usuario, artigo: Artigo) {
        exigirAdmin(autor, "excluir artigos")
        artigos.remove(artigo)
        auditar(TipoAuditoria.EXCLUSAO, "Artigo \"${artigo.titulo}\" excluído", autor.nome)
    }

    /** RF-039: sugere artigos pelas palavras do problema (extensão do "Abrir chamado"). */
    fun sugerirArtigos(texto: String, limite: Int = 3): List<Artigo> {
        val palavras = Formato.normalizar(texto).split(Regex("[^a-z0-9]+")).filter { it.length >= 4 }.toSet()
        if (palavras.isEmpty()) return emptyList()
        return artigos
            .map { artigo ->
                val alvo = Formato.normalizar("${artigo.titulo} ${artigo.resumo}")
                artigo to palavras.count { alvo.contains(it) }
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Artigo, Int>> { it.second }.thenByDescending { it.first.visualizacoes })
            .take(limite)
            .map { it.first }
    }

    // =====================================================================
    // Painel e relatórios (RF-032, RF-040)
    // =====================================================================

    class Indicadores(
        val abertos: Int,
        val emAtendimento: Int,
        val resolvidosMes: Int,
        val porPrioridade: Map<Prioridade, Int>,
        val porCategoria: Map<CategoriaChamado, Int>
    )

    fun indicadores(): Indicadores {
        val mes = LocalDate.now().withDayOfMonth(1).atStartOfDay()
        val fila = chamados.filter { it.status.emAberto }
        return Indicadores(
            abertos = chamados.count { it.status == StatusChamado.ABERTO },
            emAtendimento = chamados.count { it.status == StatusChamado.EM_ATENDIMENTO || it.status == StatusChamado.AGUARDANDO_USUARIO },
            resolvidosMes = chamados.count { it.resolvidoEm?.isAfter(mes) == true },
            porPrioridade = Prioridade.entries.associateWith { p -> fila.count { it.prioridade == p } },
            porCategoria = CategoriaChamado.entries.associateWith { c -> fila.count { it.categoria == c } }
                .filterValues { it > 0 }
        )
    }

    /** Equipamentos com mais chamados (UC-12: "tops de equipamentos"). */
    fun topEquipamentos(limite: Int = 3): List<Pair<Equipamento, Int>> =
        chamados.mapNotNull { it.equipamentoId }.groupingBy { it }.eachCount()
            .mapNotNull { (id, total) -> equipamento(id)?.let { it to total } }
            .sortedByDescending { it.second }
            .take(limite)

    class Relatorio(
        val dias: Int,
        val total: Int,
        val resolvidos: Int,
        val tempoMedioHoras: Double,
        val taxaResolucao: Int,
        val slaCumprido: Int,
        val satisfacao: Double,
        val avaliacoes: Int,
        val porPrioridade: Map<Prioridade, Int>,
        val porDiaSemana: Map<DayOfWeek, Int>,
        val porCategoria: Map<CategoriaChamado, Int>
    )

    fun relatorio(dias: Int): Relatorio {
        val inicio = agora.minusDays(dias.toLong())
        val periodo = chamados.filter { it.criadoEm.isAfter(inicio) }
        val resolvidos = periodo.filter { it.resolvidoEm != null }
        val horas = resolvidos.map { Duration.between(it.criadoEm, it.resolvidoEm).toMinutes() / 60.0 }
        val dentroDoSla = resolvidos.count {
            Duration.between(it.criadoEm, it.resolvidoEm).toHours() <= it.prioridade.slaHoras
        }
        val notas = periodo.mapNotNull { it.satisfacao }
        return Relatorio(
            dias = dias,
            total = periodo.size,
            resolvidos = resolvidos.size,
            tempoMedioHoras = if (horas.isEmpty()) 0.0 else horas.average(),
            taxaResolucao = if (periodo.isEmpty()) 0 else resolvidos.size * 100 / periodo.size,
            slaCumprido = if (resolvidos.isEmpty()) 0 else dentroDoSla * 100 / resolvidos.size,
            satisfacao = if (notas.isEmpty()) 0.0 else notas.average(),
            avaliacoes = notas.size,
            porPrioridade = Prioridade.entries.associateWith { p -> periodo.count { it.prioridade == p } },
            porDiaSemana = DayOfWeek.entries.associateWith { d -> periodo.count { it.criadoEm.dayOfWeek == d } },
            porCategoria = CategoriaChamado.entries.associateWith { c -> periodo.count { it.categoria == c } }
                .filterValues { it > 0 }
        )
    }

    fun exportarRelatorioCsv(usuario: Usuario, dias: Int): String {
        val r = relatorio(dias)
        auditar(TipoAuditoria.SEGURANCA, "Relatório de $dias dias exportado em CSV", usuario.nome)
        val linhas = mutableListOf(
            "indicador;valor",
            "periodo_dias;${r.dias}",
            "chamados;${r.total}",
            "resolvidos;${r.resolvidos}",
            "tempo_medio_horas;${"%.1f".format(r.tempoMedioHoras)}",
            "taxa_resolucao_pct;${r.taxaResolucao}",
            "sla_cumprido_pct;${r.slaCumprido}",
            "satisfacao_media;${"%.1f".format(r.satisfacao)}"
        )
        r.porPrioridade.forEach { (p, n) -> linhas.add("prioridade_${p.name.lowercase()};$n") }
        r.porCategoria.forEach { (c, n) -> linhas.add("categoria_${c.name.lowercase()};$n") }
        return linhas.joinToString("\n")
    }

    // =====================================================================
    // Auditoria (RF-041)
    // =====================================================================

    fun auditar(tipo: TipoAuditoria, descricao: String, autorNome: String) {
        auditoria.add(EventoAuditoria(proximoId(auditoria) { it.id }, tipo, descricao, autorNome, agora))
    }

    fun eventosAuditoria(tipo: TipoAuditoria? = null): List<EventoAuditoria> =
        auditoria.filter { tipo == null || it.tipo == tipo }.sortedByDescending { it.em }

    // =====================================================================
    // Validações
    // =====================================================================

    private val padraoEmail = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    private fun validarNome(nome: String) {
        if (nome.trim().length < 3) falha("Informe o nome completo.")
    }

    private fun validarEmail(email: String) {
        if (!padraoEmail.matches(email.trim())) falha("Informe um e-mail válido.")
    }

    private fun validarSenha(senha: String, confirmacao: String) {
        if (senha.length < 6) falha("A senha precisa ter pelo menos 6 caracteres.")
        if (senha != confirmacao) falha("A confirmação não confere com a senha.")
    }

    /** RN-014: o e-mail do usuário é único. */
    private fun garantirEmailUnico(email: String, ignorarId: Int? = null) {
        val chave = email.trim().lowercase()
        if (usuarios.any { it.email.equals(chave, ignoreCase = true) && it.id != ignorarId }) {
            falha("Já existe um usuário com o e-mail $chave.")
        }
    }

    private fun validarEquipamento(patrimonio: String, marca: String, modelo: String) {
        if (patrimonio.isBlank()) falha("Informe o número de patrimônio.")
        if (marca.isBlank()) falha("Informe a marca.")
        if (modelo.isBlank()) falha("Informe o modelo.")
    }

    /** RN-013: o número de patrimônio do equipamento é único. */
    private fun garantirPatrimonioUnico(patrimonio: String, ignorarId: Int? = null) {
        val chave = patrimonio.trim().uppercase()
        if (equipamentos.any { it.patrimonio.equals(chave, ignoreCase = true) && it.id != ignorarId }) {
            falha("O patrimônio $chave já está cadastrado em outro equipamento.")
        }
    }

    private fun validarArtigo(titulo: String, resumo: String, conteudo: String) {
        if (titulo.trim().length < 5) falha("O título precisa ter pelo menos 5 caracteres.")
        if (resumo.isBlank()) falha("Escreva um resumo do artigo.")
        if (conteudo.trim().length < 20) falha("O conteúdo precisa ter pelo menos 20 caracteres.")
    }
}
