package br.com.domine.app.usuario

import android.os.Bundle
import androidx.core.widget.doAfterTextChanged
import br.com.domine.app.R
import br.com.domine.app.dados.Perfil
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.Tom
import br.com.domine.app.dados.Usuario
import br.com.domine.app.databinding.ActivityUsuariosBinding
import br.com.domine.app.databinding.ItemUsuarioBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.avatar
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.visivel

/**
 * Lista de usuários com busca e filtro por perfil (RF-012). Só o administrador
 * gerencia usuários (RN-010). Inativos continuam na lista: a exclusão é lógica (RF-014).
 */
class UsuariosActivity : TelaLogada() {

    private lateinit var binding: ActivityUsuariosBinding

    private val filtrosPerfil = listOf<Perfil?>(null, Perfil.ADMIN, Perfil.COMUM)
    private var perfil: Perfil? = null

    override fun aoCriar(estado: Bundle?) {
        if (!usuario.isAdmin) {
            Recado.deixar("Apenas o administrador gerencia usuários.")
            finish()
            return
        }
        binding = ActivityUsuariosBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.us_titulo))

        binding.cgPerfil.opcoes(listOf("Todos", "Administradores", "Usuários comuns"), 0) { indice ->
            perfil = filtrosPerfil[indice]
            renderizar()
        }
        binding.etBusca.doAfterTextChanged { renderizar() }
        binding.vazio.ivVazioIcone.setImageResource(R.drawable.ic_usuarios)
        binding.fabNovo.setOnClickListener { abrir<UsuarioFormActivity>() }
    }

    override fun aoRetomar() {
        if (::binding.isInitialized) renderizar()
    }

    private fun renderizar() {
        val lista = Repositorio.listarUsuarios(binding.etBusca.text.toString(), perfil)
        binding.tvTotal.text = if (lista.size == 1) "1 usuário" else "${lista.size} usuários"

        binding.llLista.removeAllViews()
        for (pessoa in lista) {
            val item = ItemUsuarioBinding.inflate(layoutInflater, binding.llLista, false)
            preencher(item, pessoa)
            item.root.setOnClickListener { abrir<UsuarioFormActivity>(Extras.USUARIO_ID to pessoa.id) }
            binding.llLista.addView(item.root)
        }
        binding.vazio.root.visivel(lista.isEmpty())
        binding.vazio.tvVazioTexto.setText(R.string.us_vazio)
    }

    private fun preencher(item: ItemUsuarioBinding, pessoa: Usuario) {
        item.tvAvatar.avatar(pessoa.nome)
        item.tvAvatar.alpha = if (pessoa.ativo) 1f else 0.45f
        item.tvNome.text = if (pessoa.id == usuario.id) "${pessoa.nome} (você)" else pessoa.nome
        item.tvEmail.text = pessoa.email
        item.tvPerfil.selo(pessoa.perfil.rotulo, if (pessoa.isAdmin) Tom.AZUL else Tom.NEUTRO)
        item.tvInativo.visivel(!pessoa.ativo)
        if (!pessoa.ativo) item.tvInativo.selo("Inativo", Tom.VERMELHO)
        item.tvDepartamento.text = pessoa.departamento.orEmpty()
    }
}
