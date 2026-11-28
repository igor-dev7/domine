package br.com.domine.app.acesso

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import br.com.domine.app.R
import br.com.domine.app.dados.Acesso
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityTermoUsoBinding
import br.com.domine.app.painel.InicioActivity
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaBase
import br.com.domine.app.ui.dp
import br.com.domine.app.ui.intentPara
import br.com.domine.app.ui.sairParaLogin
import br.com.domine.app.ui.visivel

/**
 * Termo de Uso em três modos:
 * - cadastro (padrão): "Aceitar termo" devolve RESULT_OK e o cadastro marca o aceite (RN-001);
 * - primeiro acesso: quem foi cadastrado pelo administrador aceita aqui antes de entrar (RN-001/RN-002);
 * - leitura: consulta pela área de privacidade, sem botões de aceite.
 */
class TermoUsoActivity : TelaBase() {

    private lateinit var binding: ActivityTermoUsoBinding
    private val modo by lazy { intent.getStringExtra(Extras.MODO) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTermoUsoBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.termo_titulo_topo))
        montarClausulas()

        when (modo) {
            Extras.MODO_PRIMEIRO_ACESSO -> modoPrimeiroAcesso()
            Extras.MODO_LEITURA -> modoLeitura()
            else -> modoCadastro()
        }
    }

    private fun modoCadastro() {
        binding.btAceitar.setText(R.string.termo_aceitar)
        binding.btAceitar.setOnClickListener {
            setResult(RESULT_OK)
            finish()
        }
        binding.btSecundario.setText(R.string.termo_voltar)
        binding.btSecundario.setOnClickListener { finish() }
    }

    private fun modoPrimeiroAcesso() {
        val usuario = Acesso.usuario
        if (usuario == null) {
            sairParaLogin()
            return
        }
        binding.tvPrimeiroAcesso.visivel(true)
        binding.btAceitar.setText(R.string.termo_aceitar_continuar)
        binding.btAceitar.setOnClickListener {
            Repositorio.registrarAceiteTermo(usuario)
            Recado.deixar("Termo de Uso aceito em ${Formato.instante(usuario.aceiteTermoEm)}.")
            val inicio = intentPara<InicioActivity>()
            inicio.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(inicio)
            finish()
        }
        binding.btSecundario.setText(R.string.termo_recusar)
        binding.btSecundario.setOnClickListener { recusar() }

        // Sem aceite não há acesso: voltar equivale a recusar.
        binding.topo.btTopoVoltar.setOnClickListener { recusar() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = recusar()
        })
    }

    private fun modoLeitura() {
        binding.llBotoes.visivel(false)
        Acesso.usuario?.aceiteTermoEm?.let {
            binding.tvAceite.text = "Você aceitou este termo em ${Formato.instante(it)}"
            binding.tvAceite.visivel(true)
        }
    }

    private fun recusar() {
        Repositorio.sair()
        sairParaLogin("Para usar o Domine é preciso aceitar o Termo de Uso.")
    }

    /** Cláusulas do termo, numeradas. */
    private fun montarClausulas() {
        CLAUSULAS.forEachIndexed { indice, (titulo, texto) ->
            val tvTitulo = TextView(this, null, 0, R.style.Texto_Subtitulo).apply {
                text = "${indice + 1}. $titulo"
                textSize = 15f
                setPadding(0, if (indice == 0) 0 else dp(18), 0, dp(6))
            }
            val tvTexto = TextView(this, null, 0, R.style.Texto_Corpo).apply {
                text = texto
                textSize = 14f
            }
            binding.llClausulas.addView(tvTitulo)
            binding.llClausulas.addView(tvTexto)
        }
    }

    companion object {
        private val CLAUSULAS = listOf(
            "Finalidade" to "O Domine é o sistema de gestão de TI da empresa: abertura e acompanhamento de chamados, inventário de equipamentos e base de conhecimento. O acesso é pessoal e restrito a colaboradores autorizados.",
            "Uso aceitável" to "Use o sistema apenas para assuntos de trabalho. Não compartilhe sua senha, não registre conteúdo ofensivo e descreva os problemas com informações verdadeiras.",
            "Dados coletados" to "Guardamos nome, e-mail corporativo, telefone, departamento, os chamados que você abre, seus comentários e o registro de acessos (data, hora e aparelho).",
            "LGPD e direitos do titular" to "Os dados são tratados conforme a Lei 13.709/2018 (LGPD). Você pode consultar, corrigir, exportar e pedir a exclusão dos seus dados pessoais a qualquer momento.",
            "Exportação e exclusão" to "Em Privacidade e dados você exporta um arquivo JSON com os seus dados. Ao excluir a conta, os dados pessoais são anonimizados e o histórico dos chamados é preservado para fins de auditoria.",
            "Segurança e sessões" to "As senhas são guardadas com criptografia. Você pode ver as sessões ativas e encerrar o acesso de qualquer aparelho; a sessão encerrada deixa de valer imediatamente.",
            "Responsabilidades" to "A TI responde pelo atendimento dos chamados conforme a prioridade. O usuário responde pelo uso da própria conta e pelos equipamentos sob a sua responsabilidade.",
            "Vigência e aceite" to "Este termo vale a partir do aceite, que fica registrado com data e hora exatas. Quando o termo mudar, um novo aceite será solicitado."
        )
    }
}
