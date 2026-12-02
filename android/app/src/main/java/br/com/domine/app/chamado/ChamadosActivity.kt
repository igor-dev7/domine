package br.com.domine.app.chamado

import android.content.Intent
import android.os.Bundle
import androidx.core.widget.doAfterTextChanged
import br.com.domine.app.R
import br.com.domine.app.dados.CategoriaChamado
import br.com.domine.app.dados.Prioridade
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.StatusChamado
import br.com.domine.app.databinding.ActivityChamadosBinding
import br.com.domine.app.databinding.ItemChamadoBinding
import br.com.domine.app.ui.Aba
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.barraNavegacao
import br.com.domine.app.ui.Itens
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.compartilhar
import br.com.domine.app.ui.escolher
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.visivel

/**
 * Lista de chamados com busca e filtros (RF-025). O administrador vê todos;
 * o usuário comum vê só os que ele abriu (RN-009). Exporta em CSV ou JSON (RF-031).
 */
class ChamadosActivity : TelaLogada() {

    private lateinit var binding: ActivityChamadosBinding

    private val filtrosStatus = listOf<StatusChamado?>(null) + StatusChamado.entries
    private var status: StatusChamado? = null
    private var prioridade: Prioridade? = null
    private var categoria: CategoriaChamado? = null

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityChamadosBinding.inflate(layoutInflater)
        exibir(binding.root)
        topoAba(binding.topo, getString(if (usuario.isAdmin) R.string.chamados_titulo else R.string.chamados_meus))
        barraNavegacao(binding.nav, Aba.CHAMADOS)

        // O painel pode abrir a lista já filtrada (ex.: toque em "Abertos").
        status = intent.getStringExtra(Extras.STATUS)?.let { StatusChamado.valueOf(it) }

        binding.topo.btTopoAcao.setImageResource(R.drawable.ic_exportar)
        binding.topo.btTopoAcao.contentDescription = getString(R.string.chamados_exportar)
        binding.topo.btTopoAcao.visivel(true)
        binding.topo.btTopoAcao.setOnClickListener { exportar() }

        val rotulos = listOf("Todos") + StatusChamado.entries.map { it.rotulo }
        binding.cgStatus.opcoes(rotulos, filtrosStatus.indexOf(status)) { indice ->
            status = filtrosStatus[indice]
            renderizar()
        }
        binding.tvFiltroPrioridade.setOnClickListener { escolherPrioridade() }
        binding.tvFiltroCategoria.setOnClickListener { escolherCategoria() }
        binding.etBusca.doAfterTextChanged { renderizar() }
        binding.tvAvisoComum.visivel(!usuario.isAdmin)
    }

    override fun aoRetomar() = renderizar()

    /** Aberta de novo pela barra ou por um destaque do início: aplica o filtro pedido. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(Extras.STATUS)?.let {
            status = StatusChamado.valueOf(it)
            val rotulos = listOf("Todos") + StatusChamado.entries.map { s -> s.rotulo }
            binding.cgStatus.opcoes(rotulos, filtrosStatus.indexOf(status)) { indice ->
                status = filtrosStatus[indice]
                renderizar()
            }
        }
    }

    private fun renderizar() {
        binding.tvFiltroPrioridade.text = "Prioridade: ${prioridade?.rotulo ?: "todas"}"
        binding.tvFiltroCategoria.text = "Categoria: ${categoria?.rotulo ?: "todas"}"

        val lista = Repositorio.chamadosVisiveis(
            usuario, status, binding.etBusca.text.toString(), prioridade, categoria
        )
        binding.tvTotal.text = if (lista.size == 1) "1 chamado" else "${lista.size} chamados"

        binding.llLista.removeAllViews()
        for (chamado in lista) {
            val item = ItemChamadoBinding.inflate(layoutInflater, binding.llLista, false)
            Itens.chamado(item, chamado, mostrarSolicitante = usuario.isAdmin)
            item.root.setOnClickListener { abrir<ChamadoDetalheActivity>(Extras.CHAMADO_ID to chamado.id) }
            binding.llLista.addView(item.root)
        }
        binding.vazio.root.visivel(lista.isEmpty())
        binding.vazio.tvVazioTexto.setText(R.string.chamados_vazio)
    }

    private fun escolherPrioridade() {
        val opcoes = listOf<Prioridade?>(null) + Prioridade.entries
        escolher("Prioridade", opcoes.map { it?.rotulo ?: "Todas" }, opcoes.indexOf(prioridade)) {
            prioridade = opcoes[it]
            renderizar()
        }
    }

    private fun escolherCategoria() {
        val opcoes = listOf<CategoriaChamado?>(null) + CategoriaChamado.entries
        escolher("Categoria", opcoes.map { it?.rotulo ?: "Todas" }, opcoes.indexOf(categoria)) {
            categoria = opcoes[it]
            renderizar()
        }
    }

    /** RF-031: exporta a lista que o usuário pode ver. */
    private fun exportar() {
        val formatos = listOf("CSV", "JSON")
        escolher(getString(R.string.chamados_exportar), formatos.map { "Arquivo $it" }, -1) { indice ->
            val formato = formatos[indice]
            compartilhar(Repositorio.exportarChamados(usuario, formato), "Chamados Domine ($formato)")
        }
    }
}
