package br.com.domine.app.conta

import android.os.Bundle
import androidx.core.widget.doAfterTextChanged
import br.com.domine.app.R
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Perfil
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.Tom
import br.com.domine.app.databinding.ActivityPerfilBinding
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.tentar

/** Consulta e edição dos próprios dados (RF-004, RF-005). O e-mail continua único (RN-014). */
class PerfilActivity : TelaLogada() {

    private lateinit var binding: ActivityPerfilBinding

    /** Evita que a máscara do telefone dispare o próprio TextWatcher em laço. */
    private var formatando = false

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityPerfilBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.perfil_titulo))

        binding.etNome.setText(usuario.nome)
        binding.etEmail.setText(usuario.email)
        binding.etTelefone.setText(usuario.telefone.orEmpty())
        binding.etDepartamento.setText(usuario.departamento.orEmpty())
        binding.tvPerfil.selo(usuario.perfil.rotulo, if (usuario.perfil == Perfil.ADMIN) Tom.AZUL else Tom.NEUTRO)

        binding.etTelefone.doAfterTextChanged { texto ->
            if (formatando || texto == null) return@doAfterTextChanged
            val mascarado = Formato.telefone(texto.toString())
            if (mascarado != texto.toString()) {
                formatando = true
                binding.etTelefone.setText(mascarado)
                binding.etTelefone.setSelection(mascarado.length)
                formatando = false
            }
        }
        binding.btSalvar.setOnClickListener { salvar() }
    }

    private fun salvar() {
        tentar {
            Repositorio.atualizarPerfil(
                usuario,
                binding.etNome.text.toString(),
                binding.etEmail.text.toString(),
                binding.etTelefone.text.toString(),
                binding.etDepartamento.text.toString()
            )
            Recado.deixar("Perfil atualizado.")
            finish()
        }
    }
}
