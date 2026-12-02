package br.com.domine.app.painel

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.TipoAuditoria
import br.com.domine.app.databinding.ActivityAuditoriaBinding
import br.com.domine.app.databinding.ItemAuditoriaBinding
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.visivel

/**
 * Trilha de auditoria (RF-041 / UC-14): logins, criações, alterações, exclusões e alertas
 * de segurança, do mais recente para o mais antigo. Os eventos são gravados pelo
 * repositório e nunca editados (RNF-012: histórico imutável).
 */
class AuditoriaActivity : TelaLogada() {

    private lateinit var binding: ActivityAuditoriaBinding

    private val filtros = listOf<TipoAuditoria?>(null) + TipoAuditoria.entries
    private var tipo: TipoAuditoria? = null

    override fun aoCriar(estado: Bundle?) {
        // RN-010: a auditoria é exclusiva do administrador.
        if (!usuario.isAdmin) {
            Recado.deixar("A auditoria é exclusiva do administrador.")
            finish()
            return
        }
        binding = ActivityAuditoriaBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.aud_titulo))

        val rotulos = listOf("Todos") + TipoAuditoria.entries.map { it.rotulo }
        binding.cgTipo.opcoes(rotulos) { indice ->
            tipo = filtros[indice]
            renderizar()
        }
    }

    // Toda ação feita em outras telas gera evento novo: a lista é redesenhada ao voltar.
    override fun aoRetomar() = renderizar()

    private fun renderizar() {
        val eventos = Repositorio.eventosAuditoria(tipo)
        binding.tvTotal.text = if (eventos.size == 1) "1 evento" else "${eventos.size} eventos"

        binding.llLista.removeAllViews()
        for (evento in eventos) {
            val item = ItemAuditoriaBinding.inflate(layoutInflater, binding.llLista, false)
            item.tvTipo.selo(evento.tipo.rotulo, evento.tipo.tom)
            item.tvQuando.text = Formato.relativo(evento.em)
            item.tvDescricao.text = evento.descricao
            item.tvMeta.text = "${evento.autorNome} · ${Formato.dataHora(evento.em)}"
            binding.llLista.addView(item.root)
        }
        binding.vazio.root.visivel(eventos.isEmpty())
        binding.vazio.tvVazioTexto.setText(R.string.aud_vazio)
    }
}
