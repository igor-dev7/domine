package br.com.domine.app.conta

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import androidx.core.content.ContextCompat
import br.com.domine.app.R
import br.com.domine.app.dados.Perfil
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.Tom
import br.com.domine.app.databinding.ActivityContaBinding
import br.com.domine.app.databinding.ItemMenuContaBinding
import br.com.domine.app.painel.RegrasActivity
import br.com.domine.app.ui.Aba
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.barraNavegacao
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.avatar
import br.com.domine.app.ui.confirmar
import br.com.domine.app.ui.sairParaLogin
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.visivel

/** Minha conta: dados do usuário logado e atalhos para perfil, segurança, notificações e privacidade. */
class ContaActivity : TelaLogada() {

    private lateinit var binding: ActivityContaBinding

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityContaBinding.inflate(layoutInflater)
        exibir(binding.root)
        topoAba(binding.topo, getString(R.string.conta_titulo))
        barraNavegacao(binding.nav, Aba.CONTA)

        item(binding.mPerfil, R.drawable.ic_usuario, R.string.conta_perfil, R.string.conta_perfil_sub) {
            abrir<PerfilActivity>()
        }
        item(binding.mSeguranca, R.drawable.ic_seguranca, R.string.conta_seguranca, R.string.conta_seguranca_sub) {
            abrir<SegurancaActivity>()
        }
        item(binding.mNotificacoes, R.drawable.ic_notificacao, R.string.conta_notificacoes, R.string.conta_notificacoes_sub) {
            abrir<PreferenciasActivity>()
        }
        item(binding.mPrivacidade, R.drawable.ic_privacidade, R.string.conta_privacidade, R.string.conta_privacidade_sub) {
            abrir<PrivacidadeActivity>()
        }
        item(binding.mRegras, R.drawable.ic_regras, R.string.conta_regras, R.string.conta_regras_sub) {
            abrir<RegrasActivity>()
        }
        item(binding.mSair, R.drawable.ic_sair, R.string.conta_sair, R.string.conta_sair_sub) { sair() }

        // "Sair" em vermelho e sem seta: é uma ação, não uma tela.
        val vermelho = ContextCompat.getColor(this, R.color.vermelho_texto)
        binding.mSair.ivIcone.imageTintList = ColorStateList.valueOf(vermelho)
        binding.mSair.ivIcone.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ContextCompat.getColor(this@ContaActivity, R.color.vermelho_fundo))
        }
        binding.mSair.tvTitulo.setTextColor(vermelho)
        binding.mSair.ivSeta.visivel(false)
    }

    /** O cabeçalho é redesenhado ao voltar do perfil (nome e e-mail podem ter mudado). */
    override fun aoRetomar() {
        binding.tvAvatar.avatar(usuario.nome)
        binding.tvNome.text = usuario.nome
        binding.tvEmail.text = usuario.email
        binding.tvPerfil.selo(usuario.perfil.rotulo, if (usuario.perfil == Perfil.ADMIN) Tom.AZUL else Tom.NEUTRO)
        binding.tvDepartamento.text = usuario.departamento ?: "Sem departamento"
    }

    private fun item(linha: ItemMenuContaBinding, icone: Int, titulo: Int, subtitulo: Int, aoTocar: () -> Unit) {
        linha.ivIcone.setImageResource(icone)
        linha.tvTitulo.setText(titulo)
        linha.tvSubtitulo.setText(subtitulo)
        linha.root.setOnClickListener { aoTocar() }
    }

    private fun sair() {
        confirmar("Sair do Domine?", "A sessão deste aparelho será encerrada.", "Sair") {
            Repositorio.sair()
            sairParaLogin()
        }
    }
}
