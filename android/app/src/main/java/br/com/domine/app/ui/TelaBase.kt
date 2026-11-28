package br.com.domine.app.ui

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import br.com.domine.app.dados.Acesso
import br.com.domine.app.dados.Usuario
import br.com.domine.app.databinding.IncludeTopoBinding

/**
 * Base de todas as telas: desenha atrás das barras do sistema (padrão do Android 15+)
 * e devolve o espaço delas como recuo do layout, inclusive o do teclado.
 */
abstract class TelaBase : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
    }

    /** Coloca o layout na tela. A raiz não deve ter padding próprio: ele vira o recuo das barras. */
    protected fun exibir(raiz: View) {
        setContentView(raiz)
        ViewCompat.setOnApplyWindowInsetsListener(raiz) { view, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.updatePadding(left = barras.left, top = barras.top, right = barras.right, bottom = barras.bottom)
            WindowInsetsCompat.CONSUMED
        }
    }

    /** Topo padrão: voltar + título (+ ação opcional à direita). */
    protected fun topo(topo: IncludeTopoBinding, titulo: String) {
        topo.tvTopoTitulo.text = titulo
        topo.btTopoVoltar.setOnClickListener { finish() }
    }

    /** Topo das telas que são abas da barra flutuante: título grande, sem "voltar". */
    protected fun topoAba(topo: IncludeTopoBinding, titulo: String) {
        topo.tvTopoTitulo.text = titulo
        topo.btTopoVoltar.visibility = View.GONE
        topo.tvTopoTitulo.textSize = 28f
        topo.tvTopoTitulo.typeface = androidx.core.content.res.ResourcesCompat.getFont(this, br.com.domine.app.R.font.inter_bold)
        topo.tvTopoTitulo.letterSpacing = -0.03f
        topo.root.setPadding(dp(14), dp(8), dp(8), 0)
    }
}

/**
 * Tela que exige login. Se não houver sessão válida (RN-018: ela pode ter sido revogada
 * em outro aparelho), volta para o login antes de montar qualquer coisa.
 */
abstract class TelaLogada : TelaBase() {

    protected lateinit var usuario: Usuario

    final override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val atual = Acesso.usuario
        if (atual == null || !Acesso.valido) {
            sairParaLogin()
            return
        }
        usuario = atual
        aoCriar(savedInstanceState)
    }

    /** Monta a tela (no lugar do onCreate). */
    protected abstract fun aoCriar(estado: Bundle?)

    final override fun onResume() {
        super.onResume()
        if (!Acesso.valido) {
            sairParaLogin("Sua sessão foi encerrada. Entre novamente.")
            return
        }
        aoRetomar()
        Recado.pegar()?.let { avisar(it) }
    }

    /** Chamado sempre que a tela volta ao primeiro plano: bom lugar para redesenhar os dados. */
    protected open fun aoRetomar() {}
}
