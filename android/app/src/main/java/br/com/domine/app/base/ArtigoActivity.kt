package br.com.domine.app.base

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.chamado.NovoChamadoActivity
import br.com.domine.app.dados.Artigo
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.RegraNegocioException
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.Tom
import br.com.domine.app.databinding.ActivityArtigoBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.avisar
import br.com.domine.app.ui.confirmar
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.tentar
import br.com.domine.app.ui.visivel

/**
 * Leitura de um artigo (RF-035). RN-019: abrir a tela soma uma visualização;
 * o voto "útil" é um contador separado, um voto por usuário (RF-038).
 */
class ArtigoActivity : TelaLogada() {

    private lateinit var binding: ActivityArtigoBinding

    private var artigoId = -1

    /** Voto dado nesta abertura da tela: desabilita o botão. */
    private var votou = false

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityArtigoBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.base_artigo_titulo))
        artigoId = intent.getIntExtra(Extras.ARTIGO_ID, -1)

        // RN-019: conta a visualização uma vez por consulta (não a cada volta para a tela
        // nem quando o aparelho gira).
        if (estado == null) {
            try {
                Repositorio.abrirArtigo(artigoId)
            } catch (e: RegraNegocioException) {
                Recado.deixar(e.message ?: "Artigo não encontrado.")
                finish()
                return
            }
        }

        // RN-010: editar e excluir são ações do administrador.
        if (usuario.isAdmin) {
            binding.topo.btTopoAcao.setImageResource(R.drawable.ic_editar)
            binding.topo.btTopoAcao.contentDescription = getString(R.string.base_editar)
            binding.topo.btTopoAcao.visivel(true)
            binding.topo.btTopoAcao.setOnClickListener { abrir<ArtigoFormActivity>(Extras.ARTIGO_ID to artigoId) }

            binding.topo.btTopoAcao2.setImageResource(R.drawable.ic_excluir)
            binding.topo.btTopoAcao2.contentDescription = getString(R.string.base_excluir)
            binding.topo.btTopoAcao2.visivel(true)
            binding.topo.btTopoAcao2.setOnClickListener { excluir() }
        }

        binding.btUtil.setOnClickListener { votar() }
        binding.btAbrirChamado.setOnClickListener { abrir<NovoChamadoActivity>() }
    }

    override fun aoRetomar() {
        val artigo = Repositorio.artigo(artigoId)
        if (artigo == null) {
            finish()
            return
        }
        renderizar(artigo)
    }

    private fun renderizar(artigo: Artigo) {
        binding.tvCategoria.selo(artigo.categoria.rotulo, Tom.AZUL)
        binding.tvTitulo.text = artigo.titulo
        binding.tvResumo.text = artigo.resumo
        binding.tvMeta.text = "Atualizado em ${Formato.dataHora(artigo.atualizadoEm)} · por ${Repositorio.nomeDe(artigo.autorId)}"
        binding.tvVisualizacoes.text = artigo.visualizacoes.toString()
        binding.tvUteis.text = artigo.uteis.toString()
        binding.tvConteudo.text = artigo.conteudo
        binding.btUtil.isEnabled = !votou
        binding.tvObrigado.visivel(votou)
    }

    /** RN-019: o voto útil não mexe nas visualizações. Votar de novo é recusado pelo repositório. */
    private fun votar() {
        val artigo = Repositorio.artigo(artigoId) ?: return
        if (tentar { Repositorio.marcarUtil(usuario, artigo) }) {
            votou = true
            renderizar(artigo)
            avisar(getString(R.string.base_util_obrigado))
        }
    }

    private fun excluir() {
        val artigo = Repositorio.artigo(artigoId) ?: return
        confirmar(
            getString(R.string.base_excluir),
            "\"${artigo.titulo}\" sai da base de conhecimento. Essa ação não pode ser desfeita.",
            "Excluir"
        ) {
            if (tentar { Repositorio.excluirArtigo(usuario, artigo) }) {
                Recado.deixar("Artigo excluído da base de conhecimento.")
                finish()
            }
        }
    }
}
