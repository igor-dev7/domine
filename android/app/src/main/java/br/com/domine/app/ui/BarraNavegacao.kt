package br.com.domine.app.ui

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import br.com.domine.app.R
import br.com.domine.app.base.BaseConhecimentoActivity
import br.com.domine.app.chamado.ChamadosActivity
import br.com.domine.app.chamado.NovoChamadoActivity
import br.com.domine.app.conta.ContaActivity
import br.com.domine.app.databinding.IncludeNavBinding
import br.com.domine.app.databinding.ItemNavBinding
import br.com.domine.app.painel.InicioActivity

/** As abas da barra flutuante. */
enum class Aba { INICIO, CHAMADOS, BASE, CONTA }

/** Aba de onde saiu o último toque na barra: a tela da aba seguinte anima a partir dela. */
private var abaDeOrigem: Aba? = null

/**
 * Monta a barra de navegação flutuante. Trocar de aba reaproveita a tela da aba se ela já estiver
 * aberta (como as abas de um app), com um fade curto, e o indicador desliza da aba anterior até a atual.
 */
fun Activity.barraNavegacao(nav: IncludeNavBinding, atual: Aba) {
    val abas = mapOf(
        Aba.INICIO to nav.navInicio,
        Aba.CHAMADOS to nav.navChamados,
        Aba.BASE to nav.navBase,
        Aba.CONTA to nav.navConta
    )
    aba(abas.getValue(Aba.INICIO), Aba.INICIO, atual, R.drawable.ic_home, "Início", InicioActivity::class.java)
    aba(abas.getValue(Aba.CHAMADOS), Aba.CHAMADOS, atual, R.drawable.ic_chamado, "Chamados", ChamadosActivity::class.java)
    aba(abas.getValue(Aba.BASE), Aba.BASE, atual, R.drawable.ic_base, "Base", BaseConhecimentoActivity::class.java)
    aba(abas.getValue(Aba.CONTA), Aba.CONTA, atual, R.drawable.ic_conta, "Conta", ContaActivity::class.java)
    nav.navNovo.setOnClickListener { startActivity(Intent(this, NovoChamadoActivity::class.java)) }

    // Sempre que a tela da aba aparece, o indicador vai para ela (deslizando, se veio de outra aba).
    (this as? LifecycleOwner)?.lifecycle?.addObserver(object : DefaultLifecycleObserver {
        override fun onResume(owner: LifecycleOwner) {
            val origem = abaDeOrigem?.takeIf { it != atual }
            abaDeOrigem = null
            val daAba = abas.getValue(atual)
            val daOrigem = origem?.let(abas::getValue)
            nav.navVidro.marcar(daAba.root, daOrigem?.root)
            if (daOrigem != null) {
                animarCor(daOrigem, R.color.azul_texto, R.color.texto_fraco)
                animarCor(daAba, R.color.texto_fraco, R.color.azul_texto)
            }
        }
    })
}

private fun Activity.aba(
    b: ItemNavBinding,
    aba: Aba,
    atual: Aba,
    icone: Int,
    rotulo: String,
    destino: Class<out Activity>
) {
    val ativa = aba == atual
    pintar(b, ContextCompat.getColor(this, if (ativa) R.color.azul_texto else R.color.texto_fraco))
    b.ivNavIcone.setImageResource(icone)
    b.tvNavRotulo.text = rotulo
    b.root.contentDescription = rotulo
    b.root.isSelected = ativa
    if (!ativa) {
        b.root.setOnClickListener {
            abaDeOrigem = atual
            startActivity(Intent(this, destino).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
            @Suppress("DEPRECATION")
            overridePendingTransition(R.anim.aba_entrar, R.anim.aba_sair)
        }
    }
}

private fun pintar(b: ItemNavBinding, cor: Int) {
    b.ivNavIcone.setColorFilter(cor)
    b.tvNavRotulo.setTextColor(cor)
}

private fun Activity.animarCor(b: ItemNavBinding, de: Int, para: Int) {
    ValueAnimator.ofArgb(ContextCompat.getColor(this, de), ContextCompat.getColor(this, para)).apply {
        duration = VidroView.DURACAO_TROCA
        addUpdateListener { pintar(b, it.animatedValue as Int) }
        start()
    }
}
