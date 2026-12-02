package br.com.domine.app.acesso

import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import br.com.domine.app.R
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityCadastroBinding
import br.com.domine.app.painel.InicioActivity
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaBase
import br.com.domine.app.ui.intentPara
import br.com.domine.app.ui.tentar

/**
 * Autocadastro de usuário comum. O repositório recusa o cadastro sem o aceite do
 * Termo de Uso (RN-001), com e-mail repetido (RN-014) e grava o instante do aceite (RN-002).
 */
class CadastroActivity : TelaBase() {

    private lateinit var binding: ActivityCadastroBinding

    /** Quem aceita o termo na tela de leitura volta com o checkbox já marcado. */
    private val lerTermo = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
        if (resultado.resultCode == RESULT_OK) binding.cbTermo.isChecked = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCadastroBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.cad_titulo_topo))

        binding.btLerTermo.setOnClickListener { lerTermo.launch(intentPara<TermoUsoActivity>()) }
        binding.btCriar.setOnClickListener { criarConta() }
        binding.btJaTenho.setOnClickListener { finish() }
    }

    private fun criarConta() {
        val email = binding.etEmail.text.toString()
        val senha = binding.etSenha.text.toString()
        tentar {
            val usuario = Repositorio.cadastrar(
                binding.etNome.text.toString(),
                email,
                binding.etDepartamento.text.toString(),
                senha,
                binding.etConfirmar.text.toString(),
                binding.cbTermo.isChecked
            )
            Repositorio.entrar(email, senha)
            Recado.deixar("Conta criada. Termo de Uso aceito em ${Formato.instante(usuario.aceiteTermoEm)}.")

            // Já entra logado: a pilha é limpa para o voltar não cair no cadastro.
            val inicio = intentPara<InicioActivity>()
            inicio.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(inicio)
            finish()
        }
    }
}
