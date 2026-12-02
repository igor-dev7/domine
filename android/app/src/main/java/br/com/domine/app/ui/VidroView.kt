package br.com.domine.app.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.PathInterpolator
import android.widget.LinearLayout
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import br.com.domine.app.R

/**
 * Pílula de vidro fosco da barra de navegação.
 *
 * No Android 12+ desenha, sob o próprio fundo translúcido, uma cópia desfocada do que está
 * atrás dela na tela (RenderNode + RenderEffect). Nas versões anteriores fica só o fundo mais
 * opaco de drawable/bg_nav.xml. Também desenha o indicador da aba ativa, que desliza entre as abas.
 */
class VidroView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val desfoque = 22f * resources.displayMetrics.density
    private val margem = (desfoque * 2).toInt()
    private val corDoFundo = ContextCompat.getColor(context, R.color.fundo)
    private val contorno = Path()
    private val aqui = IntArray(2)
    private val la = IntArray(2)

    // Criados só quando usados (Android 12+), para não carregar classes que não existem no 8.0.
    private val camadaDesfocada by lazy { RenderNode("vidro") }
    private val efeito by lazy { RenderEffect.createBlurEffect(desfoque, desfoque, Shader.TileMode.CLAMP) }

    private val indicador = ContextCompat.getDrawable(context, R.drawable.bg_nav_ativo)!!.mutate()
    private val posicao = Rect()
    private var animacao: ValueAnimator? = null

    // O que está atrás muda quando a tela rola ou é remontada: o vidro precisa acompanhar.
    private val aoRolar = ViewTreeObserver.OnScrollChangedListener { invalidate() }
    private val aoMontar = ViewTreeObserver.OnGlobalLayoutListener { invalidate() }

    init {
        setWillNotDraw(false)
    }

    /** Põe o indicador sob [aba]; se [vindoDe] for outra aba, desliza a partir dela. */
    fun marcar(aba: View, vindoDe: View? = null) {
        doOnLayout {
            animacao?.cancel()
            val fim = Rect(aba.left, aba.top, aba.right, aba.bottom)
            if (vindoDe == null || vindoDe === aba) {
                posicao.set(fim)
                invalidate()
                return@doOnLayout
            }
            val inicio = Rect(vindoDe.left, vindoDe.top, vindoDe.right, vindoDe.bottom)
            posicao.set(inicio)
            animacao = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = DURACAO_TROCA
                interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
                addUpdateListener {
                    val t = it.animatedValue as Float
                    posicao.set(
                        (inicio.left + (fim.left - inicio.left) * t).toInt(), fim.top,
                        (inicio.right + (fim.right - inicio.right) * t).toInt(), fim.bottom
                    )
                    invalidate()
                }
                start()
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnScrollChangedListener(aoRolar)
        viewTreeObserver.addOnGlobalLayoutListener(aoMontar)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnScrollChangedListener(aoRolar)
        viewTreeObserver.removeOnGlobalLayoutListener(aoMontar)
        animacao?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        contorno.reset()
        contorno.addRoundRect(0f, 0f, w.toFloat(), h.toFloat(), h / 2f, h / 2f, Path.Direction.CW)
    }

    override fun draw(canvas: Canvas) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && canvas.isHardwareAccelerated && width > 0) {
            desenharFundoDesfocado(canvas)
        }
        super.draw(canvas)
    }

    override fun dispatchDraw(canvas: Canvas) {
        if (!posicao.isEmpty) {
            indicador.bounds = posicao
            indicador.draw(canvas)
        }
        super.dispatchDraw(canvas)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun desenharFundoDesfocado(canvas: Canvas) {
        val camada = camadaDesfocada
        camada.setPosition(-margem, -margem, width + margem, height + margem)
        val gravacao = camada.beginRecording()
        try {
            gravacao.drawColor(corDoFundo)
            getLocationInWindow(aqui)
            for (atras in viewsAtras()) {
                atras.getLocationInWindow(la)
                gravacao.save()
                gravacao.translate(
                    (la[0] - aqui[0] + margem - atras.scrollX).toFloat(),
                    (la[1] - aqui[1] + margem - atras.scrollY).toFloat()
                )
                atras.draw(gravacao)
                gravacao.restore()
            }
        } finally {
            camada.endRecording()
        }
        camada.setRenderEffect(efeito)
        canvas.save()
        canvas.clipPath(contorno)
        canvas.drawRenderNode(camada)
        canvas.restore()
    }

    /** As views desenhadas antes desta na tela (o conteúdo que fica atrás da barra), de baixo para cima. */
    private fun viewsAtras(): List<View> {
        val views = ArrayList<View>()
        var ramo: View = this
        var pai = parent as? ViewGroup
        while (pai != null && pai.id != android.R.id.content) {
            val antes = (0 until pai.indexOfChild(ramo)).map(pai::getChildAt).filter { it.visibility == View.VISIBLE }
            views.addAll(0, antes)
            ramo = pai
            pai = pai.parent as? ViewGroup
        }
        return views
    }

    companion object {
        const val DURACAO_TROCA = 300L
    }
}
