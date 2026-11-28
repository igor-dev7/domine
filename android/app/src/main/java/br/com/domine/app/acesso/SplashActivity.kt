package br.com.domine.app.acesso

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.DecelerateInterpolator
import br.com.domine.app.databinding.ActivitySplashBinding
import br.com.domine.app.ui.TelaBase

/** Tela de carregamento: a marca entra com um fade e o app segue para o login. */
class SplashActivity : TelaBase() {

    private lateinit var binding: ActivitySplashBinding
    private val aguardar = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        exibir(binding.root)

        binding.llMarca.alpha = 0f
        binding.llMarca.translationY = 24f
        binding.llMarca.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(700)
            .setInterpolator(DecelerateInterpolator())
            .start()

        aguardar.postDelayed({ abrirLogin() }, DURACAO_MS)
    }

    private fun abrirLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish() // tira a splash da pilha: o botão voltar não retorna para ela
    }

    override fun onDestroy() {
        super.onDestroy()
        aguardar.removeCallbacksAndMessages(null)
    }

    companion object {
        private const val DURACAO_MS = 1800L
    }
}
