package br.com.domine.app.base

import android.os.Bundle
import androidx.core.widget.doAfterTextChanged
import br.com.domine.app.R
import br.com.domine.app.dados.CategoriaArtigo
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityBaseConhecimentoBinding
import br.com.domine.app.databinding.ItemArtigoBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Itens
import br.com.domine.app.ui.Aba
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.barraNavegacao
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.visivel

/**
 * Base de conhecimento (RF-034 / UC-10): qualquer usuário busca e filtra por categoria.
 * Só o administrador publica artigos (RN-010), por isso o botão flutuante é dele.
 */
class BaseConhecimentoActivity : TelaLogada() {

    private lateinit var binding: ActivityBaseConhecimentoBinding

    private val filtros = listOf<CategoriaArtigo?>(null) + CategoriaArtigo.entries
    private var categoria: CategoriaArtigo? = null

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityBaseConhecimentoBinding.inflate(layoutInflater)
        exibir(binding.root)
        topoAba(binding.topo, getString(R.string.base_titulo))
        barraNavegacao(binding.nav, Aba.BASE)

        val rotulos = listOf("Todas") + CategoriaArtigo.entries.map { it.rotulo }
        binding.cgCategoria.opcoes(rotulos) { indice ->
            categoria = filtros[indice]
            renderizar()
        }
        binding.etBusca.doAfterTextChanged { renderizar() }

        // RN-010: só o administrador publica artigos.
        binding.topo.btTopoAcao.setImageResource(R.drawable.ic_mais)
        binding.topo.btTopoAcao.contentDescription = "Novo artigo"
        binding.topo.btTopoAcao.visivel(usuario.isAdmin)
        binding.topo.btTopoAcao.setOnClickListener { abrir<ArtigoFormActivity>() }
    }

    // Visualizações e votos mudam ao voltar de um artigo: a lista é redesenhada.
    override fun aoRetomar() = renderizar()

    private fun renderizar() {
        val lista = Repositorio.listarArtigos(binding.etBusca.text.toString(), categoria)
        binding.tvTotal.text = if (lista.size == 1) "1 artigo" else "${lista.size} artigos"

        binding.llLista.removeAllViews()
        for (artigo in lista) {
            val item = ItemArtigoBinding.inflate(layoutInflater, binding.llLista, false)
            Itens.artigo(item, artigo)
            item.root.setOnClickListener { abrir<ArtigoActivity>(Extras.ARTIGO_ID to artigo.id) }
            binding.llLista.addView(item.root)
        }
        binding.vazio.root.visivel(lista.isEmpty())
        binding.vazio.tvVazioTexto.setText(R.string.base_vazio)
    }
}
