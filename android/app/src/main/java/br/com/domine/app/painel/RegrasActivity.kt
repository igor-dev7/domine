package br.com.domine.app.painel

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.dados.Tom
import br.com.domine.app.databinding.ActivityRegrasBinding
import br.com.domine.app.databinding.ItemRegraBinding
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.selo

/**
 * As 20 regras de negócio da Seção 7 do charter, com o requisito vinculado e a tela
 * do app em que cada uma é aplicada. Serve de roteiro para conferir o app com o documento.
 */
class RegrasActivity : TelaLogada() {

    private lateinit var binding: ActivityRegrasBinding

    private class Regra(val codigo: String, val texto: String, val requisito: String, val ondeVer: String)

    private val regras = listOf(
        Regra("RN-001", "O cadastro só se conclui após o aceite explícito do Termo de Uso", "RF-002",
            "Login › Criar conta › aceite do Termo de Uso"),
        Regra("RN-002", "O sistema registra a data e hora exatas do aceite do Termo de Uso", "RF-003",
            "Conta › Privacidade e dados › Termo de Uso"),
        Regra("RN-003", "Ao abrir um chamado, o sistema notifica o Administrador", "RF-024",
            "Novo chamado › Notificações do administrador"),
        Regra("RN-004", "Ao atribuir técnico, o sistema notifica o técnico designado", "RF-028",
            "Chamado › Atender chamado › Técnico responsável"),
        Regra("RN-005", "Ao adicionar comentário, o sistema notifica os envolvidos no chamado", "RF-029",
            "Chamado › Comentários"),
        Regra("RN-006", "Ao resolver o chamado, o sistema notifica o solicitante", "RF-027",
            "Chamado › Resolver › Notificações do solicitante"),
        Regra("RN-007", "O sistema só envia notificação se o tipo estiver ativo nas preferências", "RF-042",
            "Conta › Notificações"),
        Regra("RN-008", "Chamados críticos sem atendimento podem gerar alerta de SLA", "RF-032",
            "Início (painel do administrador) › Alerta de SLA"),
        Regra("RN-009", "O Usuário Comum só visualiza e acessa os próprios chamados", "RF-025",
            "Meus chamados (perfil comum)"),
        Regra("RN-010", "Apenas o Administrador altera status, atribui técnico e gerencia recursos", "Diversos",
            "Chamado › detalhe (ações só do administrador)"),
        Regra("RN-011", "Ao resolver um chamado, o sistema registra a data e hora da resolução", "RF-027",
            "Chamado › detalhe › Resolvido em"),
        Regra("RN-012", "Dar baixa em equipamento remove o responsável e define o status como Baixado", "RF-020",
            "Equipamentos › detalhe › Dar baixa"),
        Regra("RN-013", "O número de patrimônio do equipamento é único", "RF-015",
            "Equipamentos › Novo equipamento"),
        Regra("RN-014", "O e-mail do usuário é único", "RF-011",
            "Usuários › Novo usuário e Login › Criar conta"),
        Regra("RN-015", "Um Administrador não pode desativar a própria conta", "RF-014",
            "Usuários › a própria conta › Desativar"),
        Regra("RN-016", "A exclusão de conta exige confirmação e senha, e é bloqueada para o único Administrador", "RF-010",
            "Conta › Privacidade e dados › Excluir minha conta"),
        Regra("RN-017", "Todo evento relevante gera registro no histórico do chamado", "RF-030",
            "Chamado › Histórico"),
        Regra("RN-018", "Revogar uma sessão invalida imediatamente o token correspondente", "RF-008",
            "Conta › Segurança › Sessões ativas"),
        Regra("RN-019", "A consulta de um artigo incrementa as visualizações; o voto útil é contado à parte", "RF-035",
            "Base de conhecimento › artigo"),
        Regra("RN-020", "A exclusão de conta anonimiza os dados pessoais e preserva o histórico", "RF-010",
            "Conta › Privacidade e dados › Excluir minha conta")
    )

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityRegrasBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.regras_titulo))

        binding.tvTotal.text = "${regras.size} regras"
        for (regra in regras) {
            val item = ItemRegraBinding.inflate(layoutInflater, binding.llLista, false)
            item.tvCodigo.selo(regra.codigo, Tom.AZUL)
            item.tvRf.text = if (regra.requisito == "Diversos") "Vários requisitos" else "Vinculada ao ${regra.requisito}"
            item.tvTexto.text = regra.texto
            item.tvOnde.text = "Onde ver: ${regra.ondeVer}"
            binding.llLista.addView(item.root)
        }
    }
}
