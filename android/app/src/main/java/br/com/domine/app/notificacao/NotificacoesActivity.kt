package br.com.domine.app.notificacao

import android.os.Bundle
import androidx.core.content.ContextCompat
import br.com.domine.app.R
import br.com.domine.app.chamado.ChamadoDetalheActivity
import br.com.domine.app.conta.PreferenciasActivity
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.TipoNotificacao
import br.com.domine.app.databinding.ActivityNotificacoesBinding
import br.com.domine.app.databinding.ItemNotificacaoBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.avisar
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.visivel

/**
 * Caixa de notificações (UC-11). Elas são geradas pelas regras RN-003 a RN-008 e só chegam
 * se o tipo estiver ativo nas preferências (RN-007). Tocar marca como lida e abre o chamado.
 */
class NotificacoesActivity : TelaLogada() {

    private lateinit var binding: ActivityNotificacoesBinding
    private var soNaoLidas = false

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityNotificacoesBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.notif_titulo))

        binding.cgFiltro.opcoes(listOf("Todas", "Não lidas")) {
            soNaoLidas = it == 1
            renderizar()
        }
        binding.tvMarcarTodas.setOnClickListener {
            Repositorio.marcarTodasLidas(usuario)
            avisar("Todas as notificações foram marcadas como lidas.")
            renderizar()
        }
        binding.btPreferencias.setOnClickListener { abrir<PreferenciasActivity>() }
    }

    override fun aoRetomar() = renderizar()

    private fun renderizar() {
        val todas = Repositorio.notificacoesDe(usuario)
        val lista = if (soNaoLidas) todas.filter { !it.lida } else todas
        val naoLidas = todas.count { !it.lida }
        binding.tvResumo.text = when (naoLidas) {
            0 -> "Tudo lido"
            1 -> "1 não lida"
            else -> "$naoLidas não lidas"
        }
        binding.tvMarcarTodas.visivel(naoLidas > 0)

        binding.llLista.removeAllViews()
        for (notificacao in lista) {
            val item = ItemNotificacaoBinding.inflate(layoutInflater, binding.llLista, false)
            item.ivIcone.setImageResource(icone(notificacao.tipo))
            val alerta = notificacao.tipo == TipoNotificacao.ALERTA_SLA
            item.ivIcone.imageTintList = ContextCompat.getColorStateList(
                this, if (alerta) R.color.vermelho_texto else R.color.azul_texto
            )
            item.tvTitulo.text = notificacao.titulo
            item.tvMensagem.text = notificacao.mensagem
            item.tvQuando.text = "${Formato.relativo(notificacao.criadaEm)} · ${notificacao.tipo.rotulo}"
            item.tvNaoLida.visivel(!notificacao.lida)
            if (!notificacao.lida) item.root.setBackgroundResource(R.drawable.bg_cartao_destaque)
            item.root.setOnClickListener {
                Repositorio.marcarLida(notificacao)
                val chamado = notificacao.chamadoId
                if (chamado != null) abrir<ChamadoDetalheActivity>(Extras.CHAMADO_ID to chamado) else renderizar()
            }
            binding.llLista.addView(item.root)
        }
        binding.vazio.root.visivel(lista.isEmpty())
        binding.vazio.ivVazioIcone.setImageResource(R.drawable.ic_notificacao)
        binding.vazio.tvVazioTexto.setText(R.string.notif_vazio)
    }

    private fun icone(tipo: TipoNotificacao): Int = when (tipo) {
        TipoNotificacao.NOVO_CHAMADO -> R.drawable.ic_chamado
        TipoNotificacao.TECNICO_ATRIBUIDO -> R.drawable.ic_usuario
        TipoNotificacao.NOVO_COMENTARIO -> R.drawable.ic_comentario
        TipoNotificacao.CHAMADO_RESOLVIDO -> R.drawable.ic_check_circulo
        TipoNotificacao.ALERTA_SLA -> R.drawable.ic_alerta
    }
}
