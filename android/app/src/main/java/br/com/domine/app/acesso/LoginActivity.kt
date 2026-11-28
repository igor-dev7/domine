package br.com.domine.app.acesso

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.RegraNegocioException
import br.com.domine.app.databinding.ActivityLoginBinding
import br.com.domine.app.painel.InicioActivity
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.TelaBase
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.avisar
import br.com.domine.app.ui.intentPara
import br.com.domine.app.ui.visivel

/**
 * Entrada do app (RF-001). Valida e-mail e senha, cria a sessão e leva cada perfil ao seu
 * painel. Quem foi cadastrado pelo administrador aceita o Termo de Uso no primeiro acesso (RN-001).
 */
class LoginActivity : TelaBase() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        exibir(binding.root)

        intent.getStringExtra(Extras.EMAIL)?.let { binding.etEmail.setText(it) }
        intent.getStringExtra(Extras.MENSAGEM)?.let { avisar(it) }

        binding.btEntrar.setOnClickListener { entrar() }
        binding.etSenha.setOnEditorActionListener { _, acao, _ ->
            if (acao == EditorInfo.IME_ACTION_DONE) entrar()
            false
        }
        binding.btCriarConta.setOnClickListener { abrir<CadastroActivity>() }
        binding.chAdmin.setOnClickListener { preencher("admin@domine.com.br", "admin123") }
        binding.chComum.setOnClickListener { preencher("marina@domine.com.br", "senha123") }
    }

    private fun preencher(email: String, senha: String) {
        binding.etEmail.setText(email)
        binding.etSenha.setText(senha)
        binding.tvErro.visivel(false)
    }

    private fun entrar() {
        binding.tvErro.visivel(false)
        val usuario = try {
            Repositorio.entrar(binding.etEmail.text.toString(), binding.etSenha.text.toString())
        } catch (e: RegraNegocioException) {
            binding.tvErro.text = e.message
            binding.tvErro.visivel(true)
            binding.etSenha.setText("")
            return
        }

        val destino = if (usuario.aceiteTermoEm == null) {
            intentPara<TermoUsoActivity>(Extras.MODO to Extras.MODO_PRIMEIRO_ACESSO)
        } else {
            Intent(this, InicioActivity::class.java)
        }
        startActivity(destino)
        finish() // impede voltar para o login pelo botão de voltar
    }
}
