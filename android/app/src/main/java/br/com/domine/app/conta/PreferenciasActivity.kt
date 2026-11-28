package br.com.domine.app.conta

import android.os.Bundle
import android.view.View
import br.com.domine.app.R
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityPreferenciasBinding
import br.com.domine.app.databinding.ItemPreferenciaBinding
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.avisar
import br.com.domine.app.ui.dp

/**
 * Preferências de notificação (UC-11). O repositório só envia uma notificação
 * se o tipo estiver ativo aqui (RN-007). Tipos administrativos só aparecem para admins.
 */
class PreferenciasActivity : TelaLogada() {

    private lateinit var binding: ActivityPreferenciasBinding

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityPreferenciasBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.pref_titulo))

        val tipos = Repositorio.tiposDeNotificacao(usuario)
        tipos.forEachIndexed { indice, tipo ->
            val linha = ItemPreferenciaBinding.inflate(layoutInflater, binding.llTipos, false)
            linha.tvTitulo.text = tipo.rotulo
            linha.tvDescricao.text = tipo.descricao
            linha.swAtivo.contentDescription = tipo.rotulo
            // O estado entra antes do listener para não disparar a alteração ao montar a tela.
            linha.swAtivo.isChecked = tipo in usuario.preferencias
            linha.swAtivo.setOnCheckedChangeListener { _, ativa ->
                Repositorio.alterarPreferencia(usuario, tipo, ativa)
                avisar(if (ativa) "\"${tipo.rotulo}\" ativada." else "\"${tipo.rotulo}\" desativada: você não vai mais receber este aviso.")
            }
            linha.root.setOnClickListener { linha.swAtivo.toggle() }
            binding.llTipos.addView(linha.root)

            if (indice < tipos.lastIndex) {
                val divisor = View(this).apply { setBackgroundResource(R.color.borda_suave) }
                binding.llTipos.addView(divisor, android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
                ).apply { marginStart = dp(16) })
            }
        }
    }
}
