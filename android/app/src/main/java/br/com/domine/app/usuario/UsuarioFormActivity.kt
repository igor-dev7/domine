package br.com.domine.app.usuario

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import br.com.domine.app.R
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Perfil
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.Tom
import br.com.domine.app.dados.Usuario
import br.com.domine.app.databinding.ActivityUsuarioFormBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.avisar
import br.com.domine.app.ui.confirmar
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.tentar
import br.com.domine.app.ui.visivel

/**
 * Cadastro (RF-011) e edição (RF-013) de usuário pelo administrador. O e-mail repetido é
 * barrado pelo repositório (RN-014). A desativação é lógica (RF-014) e o administrador
 * não pode desativar a própria conta (RN-015): o botão continua visível e a regra responde.
 */
class UsuarioFormActivity : TelaLogada() {

    private lateinit var binding: ActivityUsuarioFormBinding

    /** Presente quando a tela está editando um usuário existente. */
    private var alvo: Usuario? = null
    private var perfil = Perfil.COMUM
    private val perfis = listOf(Perfil.ADMIN, Perfil.COMUM)

    override fun aoCriar(estado: Bundle?) {
        if (!usuario.isAdmin) {
            Recado.deixar("Apenas o administrador gerencia usuários.")
            finish()
            return
        }
        binding = ActivityUsuarioFormBinding.inflate(layoutInflater)
        exibir(binding.root)

        alvo = Repositorio.usuario(intent.getIntExtra(Extras.USUARIO_ID, -1))?.takeIf { !it.anonimizado }
        val edicao = alvo != null
        topo(binding.topo, getString(if (edicao) R.string.us_form_editar else R.string.us_form_novo))
        binding.btSalvar.setText(if (edicao) R.string.us_salvar else R.string.us_cadastrar)
        binding.llSenha.visivel(!edicao)
        binding.llSituacao.visivel(edicao)

        alvo?.let { preencher(it) }

        binding.cgPerfil.opcoes(perfis.map { it.rotulo }, perfis.indexOf(perfil)) { perfil = perfis[it] }
        mascararTelefone()
        binding.btSalvar.setOnClickListener { salvar() }
        binding.btDesativar.setOnClickListener { alvo?.let { desativar(it) } }
        binding.btReativar.setOnClickListener { alvo?.let { reativar(it) } }
        alvo?.let { renderizarSituacao(it) }
    }

    private fun preencher(pessoa: Usuario) {
        perfil = pessoa.perfil
        binding.etNome.setText(pessoa.nome)
        binding.etEmail.setText(pessoa.email)
        binding.etTelefone.setText(pessoa.telefone.orEmpty())
        binding.etDepartamento.setText(pessoa.departamento.orEmpty())
    }

    /** Aplica a máscara (11) 99999-9999 enquanto digita, sem reentrar no próprio watcher. */
    private fun mascararTelefone() {
        binding.etTelefone.addTextChangedListener(object : TextWatcher {
            private var formatando = false

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

            override fun afterTextChanged(texto: Editable?) {
                if (formatando || texto == null) return
                val formatado = Formato.telefone(texto.toString())
                if (formatado == texto.toString()) return
                formatando = true
                texto.replace(0, texto.length, formatado)
                formatando = false
            }
        })
    }

    private fun renderizarSituacao(pessoa: Usuario) {
        if (pessoa.ativo) {
            binding.tvSituacao.selo("Ativo", Tom.VERDE)
        } else {
            binding.tvSituacao.selo("Inativo", Tom.VERMELHO)
        }
        binding.tvCriadoEm.text = "Cadastrado em ${Formato.data(pessoa.criadoEm.toLocalDate())}"
        binding.tvTermo.text = pessoa.aceiteTermoEm?.let { "Aceito em ${Formato.instante(it)}" }
            ?: "Ainda não aceito: será pedido no primeiro acesso."
        binding.btDesativar.visivel(pessoa.ativo)
        binding.btReativar.visivel(!pessoa.ativo)
    }

    private fun salvar() {
        val atual = alvo
        tentar {
            if (atual == null) {
                val novo = Repositorio.criarUsuario(
                    usuario,
                    binding.etNome.text.toString(),
                    binding.etEmail.text.toString(),
                    binding.etSenha.text.toString(),
                    binding.etTelefone.text.toString(),
                    binding.etDepartamento.text.toString(),
                    perfil
                )
                Recado.deixar("${novo.nome} cadastrado. O Termo de Uso será aceito no primeiro acesso.")
            } else {
                Repositorio.editarUsuario(
                    usuario,
                    atual,
                    binding.etNome.text.toString(),
                    binding.etEmail.text.toString(),
                    binding.etTelefone.text.toString(),
                    binding.etDepartamento.text.toString(),
                    perfil
                )
                Recado.deixar("Dados de ${atual.nome} atualizados.")
            }
            finish()
        }
    }

    /** RF-014 (exclusão lógica). RN-015 vem do repositório quando o alvo é a própria conta. */
    private fun desativar(pessoa: Usuario) {
        confirmar(
            "Desativar ${pessoa.nome}?",
            "O usuário perde o acesso e as sessões abertas são encerradas. Os chamados e o histórico continuam registrados.",
            getString(R.string.us_desativar)
        ) {
            if (tentar { Repositorio.desativarUsuario(usuario, pessoa) }) {
                avisar("${pessoa.nome} foi desativado. O histórico foi preservado.")
                renderizarSituacao(pessoa)
            }
        }
    }

    private fun reativar(pessoa: Usuario) {
        if (tentar { Repositorio.reativarUsuario(usuario, pessoa) }) {
            avisar("${pessoa.nome} foi reativado e pode entrar de novo.")
            renderizarSituacao(pessoa)
        }
    }
}
