package br.com.domine.app.chamado

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.dados.Chamado
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.StatusChamado
import br.com.domine.app.dados.Usuario
import br.com.domine.app.databinding.ActivityAtenderChamadoBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.erro
import br.com.domine.app.ui.escolher
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.tentar

/**
 * Atendimento do chamado pelo administrador (UC-07): atribuir técnico (RF-028 / RN-004),
 * mudar o status (RF-027 / RN-011 / RN-006) e publicar uma atualização (RF-029 / RN-005).
 */
class AtenderChamadoActivity : TelaLogada() {

    private lateinit var binding: ActivityAtenderChamadoBinding
    private lateinit var chamado: Chamado
    private var tecnico: Usuario? = null
    private var status = StatusChamado.ABERTO

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityAtenderChamadoBinding.inflate(layoutInflater)
        exibir(binding.root)

        // RN-010: tela exclusiva do administrador.
        if (!usuario.isAdmin) {
            erro("Apenas o administrador atende chamados.")
            finish()
            return
        }
        val id = intent.getIntExtra(Extras.CHAMADO_ID, -1)
        if (!tentar { chamado = Repositorio.buscarChamado(usuario, id) }) {
            finish()
            return
        }
        topo(binding.topo, "Atender chamado ${chamado.codigo}")
        tecnico = Repositorio.usuario(chamado.tecnicoId)
        status = chamado.status

        binding.tvStatusAtual.selo(chamado.status.rotulo, chamado.status.tom)
        binding.tvPrioridade.selo("Prioridade ${chamado.prioridade.rotulo}", chamado.prioridade.tom)
        binding.tvTitulo.text = chamado.titulo
        binding.tvSolicitante.text =
            "Aberto por ${Repositorio.nomeDe(chamado.solicitanteId)} · ${Formato.relativo(chamado.criadoEm)}"

        binding.tvTecnico.setOnClickListener { escolherTecnico() }
        binding.btSalvar.setOnClickListener { salvar() }
        desenharCampos()
    }

    private fun desenharCampos() {
        binding.tvTecnico.text = tecnico?.nome ?: getString(R.string.detalhe_nao_atribuido)
        binding.cgStatus.opcoes(StatusChamado.entries.map { it.rotulo }, StatusChamado.entries.indexOf(status)) {
            status = StatusChamado.entries[it]
        }
    }

    private fun escolherTecnico() {
        val tecnicos = Repositorio.tecnicos()
        escolher(getString(R.string.atender_tecnico), tecnicos.map { it.nome }, tecnicos.indexOfFirst { it.id == tecnico?.id }) {
            tecnico = tecnicos[it]
            // Chamado que ganha técnico sai da fila de espera.
            if (status == StatusChamado.ABERTO) status = StatusChamado.EM_ATENDIMENTO
            desenharCampos()
        }
    }

    private fun salvar() {
        val resultado = mutableListOf<String>()
        tentar {
            val escolhido = tecnico
            if (escolhido != null && escolhido.id != chamado.tecnicoId) {
                Repositorio.atribuirTecnico(usuario, chamado, escolhido)
                resultado += "${escolhido.nome} foi notificado(a) como técnico."
            }
            if (status != chamado.status) {
                Repositorio.alterarStatus(usuario, chamado, status)
                resultado += if (status == StatusChamado.RESOLVIDO) {
                    "Resolução registrada e ${Repositorio.nomeDe(chamado.solicitanteId)} avisado(a)."
                } else {
                    "Status: ${status.rotulo}."
                }
            }
            val texto = binding.etComentario.text.toString()
            if (texto.isNotBlank()) {
                Repositorio.comentar(usuario, chamado, texto)
                resultado += "Atualização publicada."
            }
            if (resultado.isEmpty()) {
                erro("Nada mudou. Escolha um técnico, um status ou escreva uma atualização.")
                return
            }
            Recado.deixar("Atendimento salvo. ${resultado.joinToString(" ")}")
            finish()
        }
    }
}
