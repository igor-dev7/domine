package br.com.domine.app.ui

/**
 * Recado de uma tela para a próxima. Ex.: o atendimento é salvo, a tela fecha e o detalhe
 * do chamado mostra "Atendimento salvo" ao voltar. A TelaLogada exibe o recado no onResume.
 */
object Recado {

    private var pendente: String? = null

    fun deixar(mensagem: String) {
        pendente = mensagem
    }

    fun pegar(): String? = pendente.also { pendente = null }
}
