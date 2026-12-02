package br.com.domine.app.conta

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityExcluirContaBinding
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.confirmar
import br.com.domine.app.ui.sairParaLogin
import br.com.domine.app.ui.tentar

/**
 * Exclusão da própria conta (RF-010). Exige confirmação e senha e é bloqueada para o
 * único administrador (RN-016); os dados pessoais são anonimizados e o histórico fica (RN-020).
 */
class ExcluirContaActivity : TelaLogada() {

    private lateinit var binding: ActivityExcluirContaBinding

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityExcluirContaBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.exc_titulo))
        binding.btExcluir.setOnClickListener { excluir() }
    }

    private fun excluir() {
        confirmar(
            "Excluir a conta?",
            "Seus dados pessoais serão anonimizados e você sairá do Domine. Não dá para desfazer.",
            "Excluir conta"
        ) {
            val ok = tentar {
                Repositorio.excluirConta(usuario, binding.etSenha.text.toString(), binding.cbConfirmo.isChecked)
            }
            if (ok) {
                sairParaLogin("Conta excluída. Seus dados pessoais foram anonimizados e o histórico foi preservado.")
            }
        }
    }
}
