package br.com.domine.app.chamado

import android.content.Intent
import android.os.Bundle
import br.com.domine.app.base.ArtigoActivity
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityChamadoCriadoBinding
import br.com.domine.app.databinding.ItemArtigoBinding
import br.com.domine.app.painel.InicioActivity
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Itens
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.tentar
import br.com.domine.app.ui.visivel

/** Confirmação do chamado aberto, com os artigos sugeridos para o problema (RF-039). */
class ChamadoCriadoActivity : TelaLogada() {

    private lateinit var binding: ActivityChamadoCriadoBinding

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityChamadoCriadoBinding.inflate(layoutInflater)
        exibir(binding.root)

        val id = intent.getIntExtra(Extras.CHAMADO_ID, -1)
        tentar {
            val chamado = Repositorio.buscarChamado(usuario, id)
            binding.tvTitulo.text = "Chamado ${chamado.codigo} aberto"
            binding.tvStatus.selo(chamado.status.rotulo, chamado.status.tom)
            binding.tvResumoTitulo.text = chamado.titulo
            val equipamento = Repositorio.equipamento(chamado.equipamentoId)
            binding.tvResumoMeta.text = listOfNotNull(
                "${chamado.categoria.rotulo} · Prioridade ${chamado.prioridade.rotulo}",
                equipamento?.let { "${it.patrimonio} · ${it.nome}" }
            ).joinToString("\n")

            val artigos = Repositorio.sugerirArtigos("${chamado.titulo} ${chamado.descricao}")
            binding.llSugestoes.visivel(artigos.isNotEmpty())
            for (artigo in artigos) {
                val item = ItemArtigoBinding.inflate(layoutInflater, binding.llListaSugestoes, false)
                Itens.artigo(item, artigo)
                item.root.setOnClickListener { abrir<ArtigoActivity>(Extras.ARTIGO_ID to artigo.id) }
                binding.llListaSugestoes.addView(item.root)
            }

            binding.btAcompanhar.setOnClickListener {
                abrir<ChamadoDetalheActivity>(Extras.CHAMADO_ID to chamado.id)
                finish()
            }
        }
        binding.btInicio.setOnClickListener { voltarAoInicio() }
    }

    private fun voltarAoInicio() {
        val inicio = Intent(this, InicioActivity::class.java)
        inicio.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        startActivity(inicio)
        finish()
    }
}
