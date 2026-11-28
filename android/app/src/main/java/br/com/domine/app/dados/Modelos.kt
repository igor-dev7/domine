package br.com.domine.app.dados

import java.time.LocalDate
import java.time.LocalDateTime

/*
 * Modelos do Domine. Espelham as entidades e enums do backend Spring Boot
 * (backend/src/main/java/br/com/domine/gestaoti) para que o app siga as mesmas
 * regras de negócio do sistema web.
 */

/** Tom de cor de um selo. A cor nunca é a única indicação: o selo sempre leva texto (RNF-007). */
enum class Tom { AZUL, AMBAR, LARANJA, VERDE, VERMELHO, NEUTRO }

enum class Perfil(val rotulo: String) {
    ADMIN("Administrador"),
    COMUM("Usuário comum")
}

enum class StatusChamado(val rotulo: String, val tom: Tom) {
    ABERTO("Aberto", Tom.AZUL),
    EM_ATENDIMENTO("Em atendimento", Tom.AMBAR),
    AGUARDANDO_USUARIO("Aguardando usuário", Tom.LARANJA),
    RESOLVIDO("Resolvido", Tom.VERDE),
    FECHADO("Fechado", Tom.NEUTRO);

    /** Chamado ainda na fila do suporte (não resolvido nem fechado). */
    val emAberto: Boolean get() = this == ABERTO || this == EM_ATENDIMENTO || this == AGUARDANDO_USUARIO
}

enum class Prioridade(val rotulo: String, val tom: Tom, val slaHoras: Long) {
    BAIXA("Baixa", Tom.NEUTRO, 72),
    MEDIA("Média", Tom.AZUL, 24),
    ALTA("Alta", Tom.LARANJA, 8),
    CRITICA("Crítica", Tom.VERMELHO, 4)
}

enum class CategoriaChamado(val rotulo: String) {
    HARDWARE("Hardware"),
    SOFTWARE("Software"),
    REDE("Rede"),
    ACESSO("Acesso"),
    EMAIL("E-mail"),
    IMPRESSAO("Impressão"),
    OUTRO("Outro")
}

enum class TipoEquipamento(val rotulo: String) {
    NOTEBOOK("Notebook"),
    DESKTOP("Desktop"),
    MONITOR("Monitor"),
    IMPRESSORA("Impressora"),
    CELULAR("Celular"),
    PERIFERICO("Periférico"),
    OUTRO("Outro")
}

enum class StatusEquipamento(val rotulo: String, val tom: Tom) {
    EM_USO("Em uso", Tom.VERDE),
    ESTOQUE("Estoque", Tom.AZUL),
    MANUTENCAO("Manutenção", Tom.AMBAR),
    BAIXADO("Baixado", Tom.NEUTRO)
}

enum class CategoriaArtigo(val rotulo: String) {
    HARDWARE("Hardware"),
    SOFTWARE("Software"),
    REDE("Rede"),
    ACESSO("Acesso"),
    OUTROS("Outros")
}

enum class TipoEvento(val rotulo: String) {
    CRIADO("Chamado criado"),
    STATUS_ALTERADO("Status alterado"),
    TECNICO_ATRIBUIDO("Técnico atribuído"),
    PRIORIDADE_ALTERADA("Prioridade alterada"),
    COMENTARIO_ADICIONADO("Comentário adicionado"),
    RESOLVIDO("Chamado resolvido")
}

/**
 * Tipos de notificação. As notificações são regras de negócio (RN-003 a RN-008):
 * nascem como consequência de um evento do chamado e respeitam as preferências (RN-007).
 */
enum class TipoNotificacao(val rotulo: String, val descricao: String, val soAdmin: Boolean) {
    NOVO_CHAMADO("Novos chamados", "Quando um usuário abre um chamado", true),
    TECNICO_ATRIBUIDO("Chamados atribuídos a mim", "Quando você vira o técnico responsável", true),
    NOVO_COMENTARIO("Novos comentários", "Quando alguém comenta em um chamado seu", false),
    CHAMADO_RESOLVIDO("Chamado resolvido", "Quando o suporte resolve o seu chamado", false),
    ALERTA_SLA("Alertas de SLA", "Chamados críticos sem atendimento", true)
}

enum class TipoAuditoria(val rotulo: String, val tom: Tom) {
    LOGIN("Login", Tom.AZUL),
    CRIACAO("Criação", Tom.VERDE),
    ALTERACAO("Alteração", Tom.AMBAR),
    EXCLUSAO("Exclusão", Tom.VERMELHO),
    SEGURANCA("Segurança", Tom.LARANJA)
}

class Usuario(
    val id: Int,
    var nome: String,
    var email: String,
    var senha: String,
    var telefone: String?,
    var departamento: String?,
    var perfil: Perfil,
    var ativo: Boolean = true,
    val criadoEm: LocalDateTime,
    /** RN-002: data e hora exatas do aceite do Termo de Uso. */
    var aceiteTermoEm: LocalDateTime?,
    /** RN-007: tipos de notificação ativos para este usuário. */
    val preferencias: MutableSet<TipoNotificacao> = TipoNotificacao.entries.toMutableSet(),
    /** RN-020: conta excluída com dados pessoais anonimizados. */
    var anonimizado: Boolean = false
) {
    val isAdmin: Boolean get() = perfil == Perfil.ADMIN
    val primeiroNome: String get() = nome.substringBefore(' ')
}

/** Sessão de acesso (um token emitido no login). RN-018: revogar invalida o token na hora. */
class Sessao(
    val id: Int,
    val usuarioId: Int,
    val dispositivo: String,
    val local: String,
    val criadaEm: LocalDateTime,
    var ultimoAcesso: LocalDateTime,
    val token: String,
    var ativa: Boolean = true
)

class EventoEquipamento(
    val descricao: String,
    val autorNome: String,
    val em: LocalDateTime
)

class Equipamento(
    val id: Int,
    var patrimonio: String,
    var tipo: TipoEquipamento,
    var marca: String,
    var modelo: String,
    var numeroSerie: String?,
    var localizacao: String?,
    var status: StatusEquipamento,
    var responsavelId: Int?,
    var dataAquisicao: LocalDate?,
    var observacoes: String? = null,
    val historico: MutableList<EventoEquipamento> = mutableListOf()
) {
    val nome: String get() = "$marca $modelo"
}

class Comentario(
    val id: Int,
    val texto: String,
    val autorId: Int,
    val criadoEm: LocalDateTime
)

class EventoChamado(
    val tipo: TipoEvento,
    val descricao: String,
    val autorId: Int?,
    val em: LocalDateTime
)

class Chamado(
    val id: Int,
    var titulo: String,
    var descricao: String,
    var categoria: CategoriaChamado,
    var prioridade: Prioridade,
    var status: StatusChamado,
    val solicitanteId: Int,
    var tecnicoId: Int?,
    var equipamentoId: Int?,
    val criadoEm: LocalDateTime,
    var atualizadoEm: LocalDateTime,
    /** RN-011: data e hora em que o chamado foi resolvido. */
    var resolvidoEm: LocalDateTime? = null,
    val comentarios: MutableList<Comentario> = mutableListOf(),
    /** RN-017: linha do tempo com todo evento relevante do chamado. */
    val historico: MutableList<EventoChamado> = mutableListOf(),
    /** Nota de satisfação (1 a 5) dada pelo solicitante após a resolução. */
    var satisfacao: Int? = null
) {
    val codigo: String get() = "#$id"
}

class Artigo(
    val id: Int,
    var titulo: String,
    var resumo: String,
    var conteudo: String,
    var categoria: CategoriaArtigo,
    val autorId: Int?,
    /** RN-019: cada consulta soma uma visualização. */
    var visualizacoes: Int,
    /** RN-019: votos de "útil" contados à parte, um por usuário. */
    val votosUteis: MutableSet<Int> = mutableSetOf(),
    var uteisAnteriores: Int = 0,
    val criadoEm: LocalDateTime,
    var atualizadoEm: LocalDateTime
) {
    val uteis: Int get() = uteisAnteriores + votosUteis.size
}

class Notificacao(
    val id: Int,
    val destinatarioId: Int,
    val tipo: TipoNotificacao,
    val titulo: String,
    val mensagem: String,
    val chamadoId: Int?,
    val criadaEm: LocalDateTime,
    var lida: Boolean = false
)

class EventoAuditoria(
    val id: Int,
    val tipo: TipoAuditoria,
    val descricao: String,
    val autorNome: String,
    val em: LocalDateTime
)

/** Erro de regra de negócio (equivale ao BusinessException / HTTP 422 do backend). */
class RegraNegocioException(mensagem: String) : Exception(mensagem)
