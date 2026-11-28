package br.com.domine.app.chamado

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import br.com.domine.app.R
import br.com.domine.app.base.ArtigoActivity
import br.com.domine.app.dados.CategoriaChamado
import br.com.domine.app.dados.Equipamento
import br.com.domine.app.dados.Prioridade
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityNovoChamadoBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.dp
import br.com.domine.app.ui.escolher
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.tentar
import br.com.domine.app.ui.visivel

/**
 * Formulário de abertura de chamado (RF-024). Ao enviar, o repositório registra o chamado
 * como Aberto, grava o histórico (RN-017) e notifica os administradores (RN-003).
 */
class NovoChamadoActivity : TelaLogada() {

    private lateinit var binding: ActivityNovoChamadoBinding

    private var categoria = CategoriaChamado.HARDWARE
    private var prioridade = Prioridade.MEDIA
    private var equipamento: Equipamento? = null
    private lateinit var equipamentos: List<Equipamento>

    /** Espera o usuário parar de digitar antes de buscar artigos. */
    private val espera = Handler(Looper.getMainLooper())

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityNovoChamadoBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.novo_titulo))

        // O usuário comum só relaciona os equipamentos que estão com ele.
        equipamentos = if (usuario.isAdmin) Repositorio.listarEquipamentos() else Repositorio.equipamentosDe(usuario)
        equipamento = Repositorio.equipamento(intent.getIntExtra(Extras.EQUIPAMENTO_ID, -1))

        binding.cgPrioridade.opcoes(Prioridade.entries.map { it.rotulo }, Prioridade.entries.indexOf(prioridade)) {
            prioridade = Prioridade.entries[it]
        }
        binding.tvCategoria.setOnClickListener { escolherCategoria() }
        binding.tvEquipamento.setOnClickListener { escolherEquipamento() }
        binding.etTitulo.doAfterTextChanged {
            espera.removeCallbacksAndMessages(null)
            espera.postDelayed({ sugerirArtigos() }, 400)
        }
        binding.btEnviar.setOnClickListener { enviar() }
        atualizarCampos()
    }

    private fun atualizarCampos() {
        binding.tvCategoria.text = categoria.rotulo
        binding.tvEquipamento.text = equipamento?.let { "${it.patrimonio} · ${it.nome}" } ?: "Nenhum"
    }

    private fun escolherCategoria() {
        val todas = CategoriaChamado.entries
        escolher(getString(R.string.novo_campo_categoria), todas.map { it.rotulo }, todas.indexOf(categoria)) {
            categoria = todas[it]
            atualizarCampos()
        }
    }

    private fun escolherEquipamento() {
        val opcoes = listOf<Equipamento?>(null) + equipamentos
        val rotulos = opcoes.map { it?.let { e -> "${e.patrimonio} · ${e.nome}" } ?: "Nenhum" }
        escolher(getString(R.string.novo_campo_equipamento), rotulos, opcoes.indexOf(equipamento)) {
            equipamento = opcoes[it]
            atualizarCampos()
        }
    }

    /** RF-039: artigos relacionados às palavras do título. */
    private fun sugerirArtigos() {
        val artigos = Repositorio.sugerirArtigos(binding.etTitulo.text.toString())
        binding.llListaSugestoes.removeAllViews()
        for (artigo in artigos) {
            val link = TextView(this, null, 0, R.style.Texto).apply {
                text = "→  ${artigo.titulo}"
                textSize = 14f
                setPadding(0, dp(8), 0, dp(8))
                setOnClickListener { abrir<ArtigoActivity>(Extras.ARTIGO_ID to artigo.id) }
            }
            binding.llListaSugestoes.addView(link)
        }
        binding.llSugestoes.visivel(artigos.isNotEmpty())
    }

    private fun enviar() {
        tentar {
            val chamado = Repositorio.abrirChamado(
                usuario,
                binding.etTitulo.text.toString(),
                binding.etDescricao.text.toString(),
                categoria,
                prioridade,
                equipamento?.id
            )
            abrir<ChamadoCriadoActivity>(Extras.CHAMADO_ID to chamado.id)
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        espera.removeCallbacksAndMessages(null)
    }
}
