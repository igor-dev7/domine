package br.com.domine.app.ui

import android.app.Activity
import android.content.Intent
import androidx.core.content.ContextCompat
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

/**
 * Monta a barra de navegação flutuante: marca a aba atual e troca de tela sem animação,
 * reaproveitando a tela da aba se ela já estiver aberta (como as abas de um app).
 */
fun Activity.barraNavegacao(nav: IncludeNavBinding, atual: Aba) {
    aba(nav.navInicio, Aba.INICIO, atual, R.drawable.ic_home, "Início", InicioActivity::class.java)
    aba(nav.navChamados, Aba.CHAMADOS, atual, R.drawable.ic_chamado, "Chamados", ChamadosActivity::class.java)
    aba(nav.navBase, Aba.BASE, atual, R.drawable.ic_base, "Base", BaseConhecimentoActivity::class.java)
    aba(nav.navConta, Aba.CONTA, atual, R.drawable.ic_conta, "Conta", ContaActivity::class.java)
    nav.navNovo.setOnClickListener { startActivity(Intent(this, NovoChamadoActivity::class.java)) }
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
    val cor = ContextCompat.getColor(this, if (ativa) R.color.azul_texto else R.color.texto_fraco)
    b.ivNavIcone.setImageResource(icone)
    b.ivNavIcone.setColorFilter(cor)
    b.tvNavRotulo.text = rotulo
    b.tvNavRotulo.setTextColor(cor)
    b.root.contentDescription = rotulo
    if (ativa) {
        b.root.setBackgroundResource(R.drawable.bg_nav_ativo)
        b.root.isSelected = true
    } else {
        b.root.setOnClickListener {
            val intent = Intent(this, destino).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
