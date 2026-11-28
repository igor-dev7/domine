package br.com.domine.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import br.com.domine.app.R
import br.com.domine.app.dados.Equipamento
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.RegraNegocioException
import br.com.domine.app.dados.TipoEquipamento
import br.com.domine.app.dados.Tom
import br.com.domine.app.databinding.ItemBarraBinding
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

// ===== Medidas =====

fun Context.dp(valor: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, valor.toFloat(), resources.displayMetrics).toInt()

fun View.visivel(mostrar: Boolean) {
    visibility = if (mostrar) View.VISIBLE else View.GONE
}

// ===== Mensagens =====

/** Mensagem de confirmação (fundo azul). */
fun Activity.avisar(mensagem: String) {
    val barra = Snackbar.make(findViewById(android.R.id.content), mensagem, Snackbar.LENGTH_LONG)
    barra.setBackgroundTint(ContextCompat.getColor(this, R.color.primaria_funda))
    barra.setTextColor(ContextCompat.getColor(this, R.color.branco))
    barra.setTextMaxLines(4)
    barra.show()
}

/** Mensagem de regra violada (fundo vermelho). */
fun Activity.erro(mensagem: String?) {
    val barra = Snackbar.make(findViewById(android.R.id.content), mensagem ?: "Não foi possível concluir.", Snackbar.LENGTH_LONG)
    barra.setBackgroundTint(0xFF8F1D1D.toInt())
    barra.setTextColor(ContextCompat.getColor(this, R.color.branco))
    barra.setTextMaxLines(4)
    barra.show()
}

/**
 * Executa uma ação do repositório. Se uma regra de negócio for violada, mostra a mensagem
 * e devolve false (equivale ao 422 do backend tratado pelo frontend).
 */
inline fun Activity.tentar(acao: () -> Unit): Boolean = try {
    acao()
    true
} catch (e: RegraNegocioException) {
    erro(e.message)
    false
}

// ===== Diálogos =====

/** Lista de opções em diálogo (substitui o "select" do web). */
fun Activity.escolher(titulo: String, opcoes: List<String>, selecionado: Int, aoEscolher: (Int) -> Unit) {
    MaterialAlertDialogBuilder(this)
        .setTitle(titulo)
        .setSingleChoiceItems(opcoes.toTypedArray(), selecionado) { dialogo, indice ->
            dialogo.dismiss()
            aoEscolher(indice)
        }
        .setNegativeButton("Cancelar", null)
        .show()
}

fun Activity.confirmar(titulo: String, mensagem: String, acao: String, aoConfirmar: () -> Unit) {
    MaterialAlertDialogBuilder(this)
        .setTitle(titulo)
        .setMessage(mensagem)
        .setPositiveButton(acao) { _, _ -> aoConfirmar() }
        .setNegativeButton("Cancelar", null)
        .show()
}

/** Abre a folha de compartilhamento do Android com um texto (CSV/JSON exportado). */
fun Activity.compartilhar(texto: String, assunto: String) {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, assunto)
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    startActivity(Intent.createChooser(envio, assunto))
}

// ===== Selos (badges) =====

private fun cores(tom: Tom): Triple<Int, Int, Int> = when (tom) {
    Tom.AZUL -> Triple(R.color.azul_texto, R.color.azul_borda, R.color.azul_fundo)
    Tom.AMBAR -> Triple(R.color.ambar_texto, R.color.ambar_borda, R.color.ambar_fundo)
    Tom.LARANJA -> Triple(R.color.laranja_texto, R.color.laranja_borda, R.color.laranja_fundo)
    Tom.VERDE -> Triple(R.color.verde_texto, R.color.verde_borda, R.color.verde_fundo)
    Tom.VERMELHO -> Triple(R.color.vermelho_texto, R.color.vermelho_borda, R.color.vermelho_fundo)
    Tom.NEUTRO -> Triple(R.color.neutro_texto, R.color.neutro_borda, R.color.neutro_fundo)
}

fun Context.corDoTom(tom: Tom): Int = ContextCompat.getColor(this, cores(tom).first)

/**
 * Transforma um TextView no selo do web (StatusBadge/PrioridadeBadge): borda 40%, fundo 10%,
 * texto em caixa alta. O texto sempre acompanha a cor (RNF-007: cor nunca é a única indicação).
 */
fun TextView.selo(texto: String, tom: Tom) {
    val (corTexto, corBorda, corFundo) = cores(tom)
    text = texto.uppercase()
    setTextColor(ContextCompat.getColor(context, corTexto))
    textSize = 11f
    letterSpacing = 0.06f
    typeface = ResourcesCompat.getFont(context, R.font.inter_semibold) ?: Typeface.DEFAULT_BOLD
    maxLines = 1
    val horizontal = context.dp(10)
    val vertical = context.dp(4)
    setPadding(horizontal, vertical, horizontal, vertical)
    background = GradientDrawable().apply {
        cornerRadius = context.dp(20).toFloat()
        setColor(ContextCompat.getColor(context, corFundo))
        setStroke(context.dp(1), ContextCompat.getColor(context, corBorda))
    }
}

// ===== Avatar e fotos =====

/** Avatar com as iniciais do nome (o web usa iniciaisDe()). */
fun TextView.avatar(nome: String) {
    text = Formato.iniciais(nome)
}

/** Mesma regra de lib/fotoEquipamento.ts: foto pelo tipo, Apple ou não, e palavra-chave do modelo. */
fun fotoDoEquipamento(equipamento: Equipamento): Int? {
    val chave = Formato.normalizar("${equipamento.marca} ${equipamento.modelo}")
    val apple = Regex("apple|macbook|iphone|ipad|imac|airpods").containsMatchIn(chave)
    return when (equipamento.tipo) {
        TipoEquipamento.NOTEBOOK -> if (apple) R.drawable.eq_macbook else R.drawable.eq_windows
        TipoEquipamento.DESKTOP -> R.drawable.eq_desktop
        TipoEquipamento.MONITOR -> R.drawable.eq_monitor
        TipoEquipamento.IMPRESSORA -> R.drawable.eq_impressora
        TipoEquipamento.CELULAR -> if (apple) R.drawable.eq_iphone else R.drawable.eq_android
        TipoEquipamento.PERIFERICO -> when {
            Regex("teclado|keyboard").containsMatchIn(chave) -> R.drawable.eq_teclado
            Regex("fone|headset|headphone|audio").containsMatchIn(chave) -> R.drawable.eq_fone
            else -> R.drawable.eq_mouse
        }
        TipoEquipamento.OUTRO -> null
    }
}

/** Mostra a foto do equipamento; sem foto (tipo Outro), mostra o ícone de HD. */
fun ImageView.foto(equipamento: Equipamento) {
    val foto = fotoDoEquipamento(equipamento)
    if (foto != null) {
        imageTintList = null
        setImageResource(foto)
        val margem = context.dp(4)
        setPadding(margem, margem, margem, margem)
    } else {
        setImageResource(R.drawable.ic_hd)
        imageTintList = ContextCompat.getColorStateList(context, R.color.texto_fraco)
        val margem = context.dp(14)
        setPadding(margem, margem, margem, margem)
    }
}

// ===== Filtros =====

/** Preenche um ChipGroup de escolha única. O índice 0 costuma ser "Todos". */
fun ChipGroup.opcoes(rotulos: List<String>, selecionado: Int = 0, aoMudar: (Int) -> Unit) {
    removeAllViews()
    isSingleSelection = true
    isSelectionRequired = true
    rotulos.forEachIndexed { indice, rotulo ->
        val chip = Chip(context).apply {
            id = View.generateViewId()
            text = rotulo
            isCheckable = true
            isChecked = indice == selecionado
            setOnClickListener { aoMudar(indice) }
        }
        addView(chip)
    }
}

// ===== Gráfico de barras simples =====

/** Desenha barras horizontais (rótulo, trilho e valor) num LinearLayout vertical. */
fun LinearLayout.barras(itens: List<Pair<String, Int>>, corBarra: (Int) -> Int? = { null }) {
    removeAllViews()
    val maximo = (itens.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    val inflater = LayoutInflater.from(context)
    itens.forEachIndexed { indice, (rotulo, valor) ->
        val linha = ItemBarraBinding.inflate(inflater, this, false)
        linha.tvRotulo.text = rotulo
        linha.tvValor.text = valor.toString()
        (linha.vCheio.layoutParams as LinearLayout.LayoutParams).weight = valor.toFloat()
        (linha.vVazio.layoutParams as LinearLayout.LayoutParams).weight = (maximo - valor).toFloat()
        linha.vCheio.visivel(valor > 0)
        corBarra(indice)?.let { cor ->
            linha.vCheio.background = GradientDrawable().apply {
                cornerRadius = context.dp(4).toFloat()
                setColor(cor)
            }
        }
        addView(linha.root)
    }
}
