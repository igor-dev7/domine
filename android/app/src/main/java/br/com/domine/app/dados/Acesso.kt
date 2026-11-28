package br.com.domine.app.dados

/**
 * Quem está usando o app agora. Equivale ao token JWT guardado pelo frontend web:
 * existe do login até o "Sair" (ou até a sessão ser revogada em outro aparelho).
 */
object Acesso {

    var usuario: Usuario? = null
        private set

    var sessao: Sessao? = null
        private set

    fun iniciar(usuario: Usuario, sessao: Sessao) {
        this.usuario = usuario
        this.sessao = sessao
    }

    fun encerrar() {
        usuario = null
        sessao = null
    }

    /** RN-018: se a sessão foi revogada (ou a conta desativada), o acesso deixa de valer na hora. */
    val valido: Boolean
        get() = usuario?.ativo == true && sessao?.ativa == true
}
