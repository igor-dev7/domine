package br.com.domine.app.conta

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityExportarDadosBinding
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.compartilhar
import java.util.Locale

/** Portabilidade (RF-009): gera o JSON com perfil, chamados, comentários e notificações. */
class ExportarDadosActivity : TelaLogada() {

    private lateinit var binding: ActivityExportarDadosBinding

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityExportarDadosBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.exp_titulo))

        // Gerado uma única vez: cada exportação fica registrada na auditoria.
        val json = Repositorio.exportarDados(usuario)
        binding.tvJson.text = json
        val kb = json.toByteArray().size / 1024.0
        binding.tvTamanho.text = String.format(Locale.forLanguageTag("pt-BR"), "%.1f KB", kb)
        binding.btCompartilhar.setOnClickListener { compartilhar(json, "Meus dados - Domine") }
    }
}
