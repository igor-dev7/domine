package br.com.domine.app.conta

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.acesso.TermoUsoActivity
import br.com.domine.app.dados.Formato
import br.com.domine.app.databinding.ActivityPrivacidadeBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir

/**
 * Direitos do titular (UC-03, LGPD): mostra o instante do aceite do termo (RN-002)
 * e leva à exportação (RF-009) e à exclusão da conta (RF-010).
 */
class PrivacidadeActivity : TelaLogada() {

    private lateinit var binding: ActivityPrivacidadeBinding

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityPrivacidadeBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.priv_titulo))

        binding.btLerTermo.setOnClickListener { abrir<TermoUsoActivity>(Extras.MODO to Extras.MODO_LEITURA) }
        binding.cExportar.setOnClickListener { abrir<ExportarDadosActivity>() }
        binding.cExcluir.setOnClickListener { abrir<ExcluirContaActivity>() }
    }

    override fun aoRetomar() {
        binding.tvAceite.text = usuario.aceiteTermoEm
            ?.let { "Aceito em ${Formato.instante(it)}" }
            ?: "Ainda não aceito"
    }
}
