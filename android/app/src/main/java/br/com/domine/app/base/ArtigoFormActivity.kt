package br.com.domine.app.base

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.dados.Artigo
import br.com.domine.app.dados.CategoriaArtigo
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityArtigoFormBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.escolher
import br.com.domine.app.ui.tentar

/**
 * Cadastro (RF-033) e edição (RF-036) de artigo. Sem ARTIGO_ID cria um novo;
 * com ARTIGO_ID edita. O repositório recusa quem não é administrador (RN-010).
 */
class ArtigoFormActivity : TelaLogada() {

    private lateinit var binding: ActivityArtigoFormBinding

    private var artigo: Artigo? = null
    private var categoria = CategoriaArtigo.HARDWARE

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityArtigoFormBinding.inflate(layoutInflater)
        exibir(binding.root)

        artigo = Repositorio.artigo(intent.getIntExtra(Extras.ARTIGO_ID, -1))
        val existente = artigo
        topo(binding.topo, getString(if (existente == null) R.string.base_form_novo else R.string.base_form_editar))
        binding.btSalvar.setText(if (existente == null) R.string.base_form_publicar else R.string.base_form_salvar)

        if (existente != null) {
            categoria = existente.categoria
            // Ao girar o aparelho os campos já guardam o que foi digitado.
            if (estado == null) {
                binding.etTitulo.setText(existente.titulo)
                binding.etResumo.setText(existente.resumo)
                binding.etConteudo.setText(existente.conteudo)
            }
        }

        binding.tvCategoria.setOnClickListener { escolherCategoria() }
        binding.btSalvar.setOnClickListener { salvar() }
        atualizarCategoria()
    }

    private fun atualizarCategoria() {
        binding.tvCategoria.text = categoria.rotulo
    }

    private fun escolherCategoria() {
        val todas = CategoriaArtigo.entries
        escolher(getString(R.string.base_form_categoria), todas.map { it.rotulo }, todas.indexOf(categoria)) {
            categoria = todas[it]
            atualizarCategoria()
        }
    }

    private fun salvar() {
        val titulo = binding.etTitulo.text.toString()
        val resumo = binding.etResumo.text.toString()
        val conteudo = binding.etConteudo.text.toString()
        val existente = artigo
        tentar {
            if (existente == null) {
                val novo = Repositorio.criarArtigo(usuario, titulo, resumo, conteudo, categoria)
                Recado.deixar("Artigo publicado na base de conhecimento.")
                abrir<ArtigoActivity>(Extras.ARTIGO_ID to novo.id)
            } else {
                Repositorio.editarArtigo(usuario, existente, titulo, resumo, conteudo, categoria)
                Recado.deixar("Alterações do artigo salvas.")
            }
            finish()
        }
    }
}
