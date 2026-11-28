package br.com.domine.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import br.com.domine.app.acesso.LoginActivity

/** Chaves dos extras trocados entre as telas. */
object Extras {
    const val CHAMADO_ID = "chamado_id"
    const val EQUIPAMENTO_ID = "equipamento_id"
    const val USUARIO_ID = "usuario_id"
    const val ARTIGO_ID = "artigo_id"
    const val MODO = "modo"
    const val MENSAGEM = "mensagem"
    const val EMAIL = "email"
    const val STATUS = "status"

    /** Valores de [MODO]. */
    const val MODO_MEUS = "meus"
    const val MODO_PRIMEIRO_ACESSO = "primeiro_acesso"
    const val MODO_LEITURA = "leitura"
}

/** Abre outra tela passando extras simples: abrir<ChamadoDetalheActivity>(Extras.CHAMADO_ID to 5). */
inline fun <reified T : Activity> Context.abrir(vararg extras: Pair<String, Any?>) {
    startActivity(intentPara<T>(*extras))
}

inline fun <reified T : Activity> Context.intentPara(vararg extras: Pair<String, Any?>): Intent =
    Intent(this, T::class.java).apply {
        extras.forEach { (chave, valor) ->
            when (valor) {
                is Int -> putExtra(chave, valor)
                is String -> putExtra(chave, valor)
                is Boolean -> putExtra(chave, valor)
                is Long -> putExtra(chave, valor)
            }
        }
    }

/**
 * Sai da sessão e volta para o login. Limpa a pilha para que o botão voltar
 * não devolva ninguém para dentro do app depois do logout.
 */
fun Activity.sairParaLogin(mensagem: String? = null) {
    val login = Intent(this, LoginActivity::class.java)
    login.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
    if (mensagem != null) login.putExtra(Extras.MENSAGEM, mensagem)
    startActivity(login)
    finish()
}
