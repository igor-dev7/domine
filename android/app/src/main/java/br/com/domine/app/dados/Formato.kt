package br.com.domine.app.dados

import java.text.Normalizer
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formatação no padrão brasileiro, igual ao frontend (lib/format.ts). */
object Formato {

    private val br = Locale.forLanguageTag("pt-BR")
    private val dataHora = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", br)
    private val data = DateTimeFormatter.ofPattern("dd/MM/yyyy", br)
    private val hora = DateTimeFormatter.ofPattern("HH:mm", br)
    private val segundos = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm:ss", br)

    fun dataHora(valor: LocalDateTime?): String = valor?.format(dataHora) ?: "—"

    /** Com segundos: usado onde a regra pede o instante exato (RN-002, RN-011). */
    fun instante(valor: LocalDateTime?): String = valor?.format(segundos) ?: "—"

    fun data(valor: LocalDate?): String = valor?.format(data) ?: "—"

    fun hora(valor: LocalDateTime): String = valor.format(hora)

    /** "agora", "há 5 min", "há 2 h", "ontem", "há 3 dias" ou a data. */
    fun relativo(valor: LocalDateTime): String {
        val minutos = Duration.between(valor, LocalDateTime.now()).toMinutes()
        return when {
            minutos < 1 -> "agora"
            minutos < 60 -> "há $minutos min"
            minutos < 24 * 60 -> "há ${minutos / 60} h"
            minutos < 48 * 60 -> "ontem"
            minutos < 7 * 24 * 60 -> "há ${minutos / (24 * 60)} dias"
            else -> data(valor.toLocalDate())
        }
    }

    fun horas(total: Double): String = when {
        total < 1 -> "${(total * 60).toInt()} min"
        total < 48 -> String.format(br, "%.1f h", total)
        else -> String.format(br, "%.1f dias", total / 24)
    }

    fun iniciais(nome: String): String =
        nome.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1) }.uppercase(br)

    /** Máscara (11) 99999-9999, igual a formatarTelefone() do web. */
    fun telefone(valor: String): String {
        val d = valor.filter { it.isDigit() }.take(11)
        return when {
            d.isEmpty() -> ""
            d.length <= 2 -> "($d"
            d.length <= 6 -> "(${d.take(2)}) ${d.drop(2)}"
            d.length <= 10 -> "(${d.take(2)}) ${d.substring(2, 6)}-${d.drop(6)}"
            else -> "(${d.take(2)}) ${d.substring(2, 7)}-${d.drop(7)}"
        }
    }

    /** Minúsculas e sem acento, para buscas. */
    fun normalizar(texto: String): String =
        Normalizer.normalize(texto.lowercase(br), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
}
