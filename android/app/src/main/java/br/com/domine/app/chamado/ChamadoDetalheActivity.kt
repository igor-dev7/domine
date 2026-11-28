package br.com.domine.app.chamado

import android.content.Context
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.ImageButton
import androidx.core.content.ContextCompat
import br.com.domine.app.R
import br.com.domine.app.dados.Chamado
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.RegraNegocioException
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.StatusChamado
import br.com.domine.app.databinding.ActivityChamadoDetalheBinding
import br.com.domine.app.databinding.ItemComentarioBinding
import br.com.domine.app.databinding.ItemEventoBinding
import br.com.domine.app.equipamento.EquipamentoDetalheActivity
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Itens
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.avisar
import br.com.domine.app.ui.confirmar
import br.com.domine.app.ui.dp
import br.com.domine.app.ui.erro
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.tentar
import br.com.domine.app.ui.visivel
import java.time.Duration
import java.time.LocalDateTime

/**
 * Detalhe do chamado. Todos acompanham dados, comentários (RF-029) e histórico (RF-030 / RN-017).
 * Só o administrador vê as ações de atendimento (RN-010); o usuário comum só abre os seus (RN-009).
 */
class ChamadoDetalheActivity : TelaLogada() {

    private lateinit var binding: ActivityChamadoDetalheBinding
    private var chamadoId = -1

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityChamadoDetalheBinding.inflate(layoutInflater)
        exibir(binding.root)
        chamadoId = intent.getIntExtra(Extras.CHAMADO_ID, -1)
        topo(binding.topo, "Chamado #$chamadoId")

        binding.btAtender.setOnClickListener { abrir<AtenderChamadoActivity>(Extras.CHAMADO_ID to chamadoId) }
        binding.btResolver.setOnClickListener { resolver() }
        binding.btEnviar.setOnClickListener { comentar() }
    }

    override fun aoRetomar() = renderizar()

    private fun carregar(): Chamado? = try {
        Repositorio.buscarChamado(usuario, chamadoId)
    } catch (e: RegraNegocioException) {
        erro(e.message)
        binding.root.postDelayed({ finish() }, 1800)
        null
    }

    private fun renderizar() {
        val chamado = carregar() ?: return

        binding.tvStatus.selo(chamado.status.rotulo, chamado.status.tom)
        binding.tvPrioridade.selo("Prioridade ${chamado.prioridade.rotulo}", chamado.prioridade.tom)
        binding.tvTitulo.text = chamado.titulo
        binding.tvDescricao.text = chamado.descricao

        // RN-008
        val foraDoSla = Repositorio.chamadosForaDoSla().any { it.id == chamado.id }
        binding.tvSla.visivel(foraDoSla)
        if (foraDoSla) {
            val horas = Duration.between(chamado.criadoEm, LocalDateTime.now()).toHours()
            binding.tvSla.text = "Fora do SLA: crítico sem atendimento há $horas h (limite de ${chamado.prioridade.slaHoras} h)"
        }

        binding.tvSolicitante.text = Repositorio.nomeDe(chamado.solicitanteId)
        binding.tvTecnico.text = chamado.tecnicoId?.let { Repositorio.nomeDe(it) } ?: getString(R.string.detalhe_nao_atribuido)
        binding.tvTecnico.setTextColor(
            ContextCompat.getColor(this, if (chamado.tecnicoId == null) R.color.texto_fraco else R.color.tinta)
        )
        binding.tvCategoria.text = chamado.categoria.rotulo
        val equipamento = Repositorio.equipamento(chamado.equipamentoId)
        binding.tvEquipamento.text = equipamento?.let { "${it.patrimonio} · ${it.nome}" } ?: "—"
        if (equipamento != null && usuario.isAdmin) {
            binding.tvEquipamento.setTextColor(ContextCompat.getColor(this, R.color.azul_texto))
            binding.llEquipamento.setOnClickListener {
                abrir<EquipamentoDetalheActivity>(Extras.EQUIPAMENTO_ID to equipamento.id)
            }
        }
        binding.tvAberto.text = Formato.dataHora(chamado.criadoEm)

        // RN-011: data e hora exatas da resolução
        binding.llResolvido.visivel(chamado.resolvidoEm != null)
        binding.vDivisorResolvido.visivel(chamado.resolvidoEm != null)
        binding.tvResolvido.text = Formato.instante(chamado.resolvidoEm)
        binding.tvResolvido.setTextColor(ContextCompat.getColor(this, R.color.verde_texto))

        // RN-010
        binding.llAcoesAdmin.visivel(usuario.isAdmin && chamado.status != StatusChamado.FECHADO)
        binding.btResolver.visivel(chamado.status.emAberto)
        binding.tvAvisoComum.visivel(!usuario.isAdmin)

        renderizarAvaliacao(chamado)
        renderizarComentarios(chamado)
        renderizarHistorico(chamado)
        binding.llComentar.visivel(chamado.status != StatusChamado.FECHADO)
    }

    private fun renderizarAvaliacao(chamado: Chamado) {
        val podeAvaliar = chamado.solicitanteId == usuario.id &&
            (chamado.status == StatusChamado.RESOLVIDO || chamado.status == StatusChamado.FECHADO)
        binding.llAvaliacao.visivel(podeAvaliar)
        if (!podeAvaliar) return

        binding.llEstrelas.removeAllViews()
        val nota = chamado.satisfacao ?: 0
        for (estrela in 1..5) {
            val botao = ImageButton(this).apply {
                setImageResource(R.drawable.ic_estrela)
                background = ContextCompat.getDrawable(context, R.drawable.bg_icone_acao)
                imageTintList = ContextCompat.getColorStateList(
                    context, if (estrela <= nota) R.color.ambar_texto else R.color.texto_fraco
                )
                contentDescription = "$estrela de 5 estrelas"
                setPadding(dp(8), dp(8), dp(8), dp(8))
                layoutParams = android.widget.LinearLayout.LayoutParams(dp(44), dp(44))
                setOnClickListener {
                    if (tentar { Repositorio.avaliar(usuario, chamado, estrela) }) {
                        avisar("Obrigado! Sua avaliação ajuda a medir a satisfação do atendimento.")
                        renderizar()
                    }
                }
            }
            binding.llEstrelas.addView(botao)
        }
        binding.tvAvaliacao.text = if (nota == 0) "Toque nas estrelas para avaliar." else "Você avaliou com $nota de 5 estrelas."
    }

    private fun renderizarComentarios(chamado: Chamado) {
        binding.tvTituloComentarios.text = "${getString(R.string.detalhe_comentarios)} (${chamado.comentarios.size})"
        binding.llComentarios.removeAllViews()
        for (comentario in chamado.comentarios) {
            val item = ItemComentarioBinding.inflate(layoutInflater, binding.llComentarios, false)
            Itens.comentario(item, comentario)
            binding.llComentarios.addView(item.root)
        }
        binding.tvSemComentarios.visivel(chamado.comentarios.isEmpty())
    }

    private fun renderizarHistorico(chamado: Chamado) {
        binding.llHistorico.removeAllViews()
        chamado.historico.forEachIndexed { indice, evento ->
            val item = ItemEventoBinding.inflate(layoutInflater, binding.llHistorico, false)
            val autor = evento.autorId?.let { Repositorio.nomeDe(it) }
            Itens.evento(item, evento.descricao, autor, evento.em, ultimo = indice == chamado.historico.lastIndex)
            binding.llHistorico.addView(item.root)
        }
    }

    /** RN-011 + RN-006: registra a data e a hora e notifica o solicitante. */
    private fun resolver() {
        val chamado = carregar() ?: return
        confirmar(
            "Resolver chamado ${chamado.codigo}?",
            "A data e a hora da resolução ficam registradas e ${Repositorio.nomeDe(chamado.solicitanteId)} será notificado(a).",
            "Resolver"
        ) {
            if (tentar { Repositorio.resolver(usuario, chamado) }) {
                avisar("Chamado resolvido. ${Repositorio.nomeDe(chamado.solicitanteId)} foi notificado(a).")
                renderizar()
            }
        }
    }

    /** RN-005: o comentário notifica os outros envolvidos no chamado. */
    private fun comentar() {
        val chamado = carregar() ?: return
        val texto = binding.etComentario.text.toString()
        val envolvidos = (setOfNotNull(chamado.solicitanteId, chamado.tecnicoId) - usuario.id).map { Repositorio.nomeDe(it) }
        var notificados = 0
        if (!tentar { notificados = Repositorio.comentar(usuario, chamado, texto) }) return

        binding.etComentario.setText("")
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(binding.etComentario.windowToken, 0)
        avisar(
            when {
                notificados == 0 -> "Comentário enviado."
                notificados == 1 && envolvidos.size == 1 -> "Comentário enviado. ${envolvidos.first()} foi notificado(a)."
                notificados == envolvidos.size -> "Comentário enviado. ${envolvidos.joinToString(" e ")} foram notificados."
                else -> "Comentário enviado. $notificados pessoa(s) notificada(s)."
            }
        )
        renderizar()
        binding.nsvConteudo.post { binding.nsvConteudo.smoothScrollTo(0, binding.tvTituloComentarios.top) }
    }
}
