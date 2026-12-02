package br.com.domine.app.equipamento

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import br.com.domine.app.R
import br.com.domine.app.chamado.ChamadoDetalheActivity
import br.com.domine.app.dados.Equipamento
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.StatusEquipamento
import br.com.domine.app.dados.Usuario
import br.com.domine.app.databinding.ActivityEquipamentoDetalheBinding
import br.com.domine.app.databinding.ItemChamadoBinding
import br.com.domine.app.databinding.ItemEventoBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Itens
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.avatar
import br.com.domine.app.ui.avisar
import br.com.domine.app.ui.confirmar
import br.com.domine.app.ui.dp
import br.com.domine.app.ui.escolher
import br.com.domine.app.ui.foto
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.tentar
import br.com.domine.app.ui.visivel

/**
 * Detalhe do equipamento. O administrador altera o status (RF-018), define o responsável
 * (RF-019) e dá baixa (RN-012). Mostra os chamados vinculados (RF-023) e o histórico de
 * eventos do equipamento (RF-021). O usuário comum só consulta os equipamentos que estão com ele.
 */
class EquipamentoDetalheActivity : TelaLogada() {

    private lateinit var binding: ActivityEquipamentoDetalheBinding
    private var equipamento: Equipamento? = null

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityEquipamentoDetalheBinding.inflate(layoutInflater)
        exibir(binding.root)

        val eq = Repositorio.equipamento(intent.getIntExtra(Extras.EQUIPAMENTO_ID, -1))
        if (eq == null) {
            Recado.deixar("Equipamento não encontrado.")
            finish()
            return
        }
        if (!usuario.isAdmin && eq.responsavelId != usuario.id) {
            Recado.deixar("Você só pode consultar os equipamentos sob a sua responsabilidade.")
            finish()
            return
        }
        equipamento = eq
        topo(binding.topo, eq.patrimonio)

        // RN-010: as ações de gestão do inventário são do administrador.
        binding.llAcoes.visivel(usuario.isAdmin)
        if (usuario.isAdmin) {
            binding.topo.btTopoAcao.setImageResource(R.drawable.ic_editar)
            binding.topo.btTopoAcao.contentDescription = getString(R.string.eq_editar)
            binding.topo.btTopoAcao.visivel(true)
            binding.topo.btTopoAcao.setOnClickListener {
                abrir<EquipamentoFormActivity>(Extras.EQUIPAMENTO_ID to eq.id)
            }
            binding.btStatus.setOnClickListener { escolherStatus(eq) }
            binding.btResponsavel.setOnClickListener { escolherResponsavel(eq) }
            binding.btBaixa.setOnClickListener { confirmarBaixa(eq) }
        }
    }

    override fun aoRetomar() {
        equipamento?.let { renderizar(it) }
    }

    private fun renderizar(eq: Equipamento) {
        binding.topo.tvTopoTitulo.text = eq.patrimonio
        binding.ivFoto.foto(eq)
        binding.tvPatrimonio.text = "${eq.patrimonio} · ${eq.tipo.rotulo}"
        binding.tvNome.text = eq.nome
        binding.tvStatus.selo(eq.status.rotulo, eq.status.tom)

        binding.llDados.removeAllViews()
        linha("Tipo", eq.tipo.rotulo)
        linha("Marca", eq.marca)
        linha("Modelo", eq.modelo)
        linha("Nº de série", eq.numeroSerie ?: "—")
        linha("Localização", eq.localizacao ?: "—")
        linha("Aquisição", Formato.data(eq.dataAquisicao))
        linha("Observações", eq.observacoes ?: "—", ultima = true)

        renderizarResponsavel(eq)

        // Equipamento baixado não tem responsável nem uma nova baixa (RN-012).
        val baixado = eq.status == StatusEquipamento.BAIXADO
        binding.btResponsavel.visivel(!baixado)
        binding.btBaixa.visivel(!baixado)
        binding.tvRegraBaixa.visivel(!baixado)

        renderizarChamados(eq)
        renderizarHistorico(eq)
    }

    /** Uma linha "rótulo — valor" no card de dados. */
    private fun linha(rotulo: String, valor: String, ultima: Boolean = false) {
        val fila = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val tvRotulo = TextView(this, null, 0, R.style.Texto_Apoio).apply { text = rotulo }
        val tvValor = TextView(this, null, 0, R.style.Texto).apply {
            text = valor
            textSize = 14f
            gravity = Gravity.END
        }
        fila.addView(tvRotulo, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        fila.addView(tvValor, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.6f).apply {
            marginStart = dp(12)
        })
        binding.llDados.addView(fila)
        if (!ultima) {
            val divisor = View(this).apply {
                setBackgroundColor(ContextCompat.getColor(this@EquipamentoDetalheActivity, R.color.borda_suave))
            }
            binding.llDados.addView(divisor, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
        }
    }

    private fun renderizarResponsavel(eq: Equipamento) {
        val responsavel = Repositorio.usuario(eq.responsavelId)
        binding.tvAvatar.visivel(responsavel != null)
        binding.ivSemResponsavel.visivel(responsavel == null)
        if (responsavel != null) {
            binding.tvAvatar.avatar(responsavel.nome)
            binding.tvResponsavel.text = responsavel.nome
            binding.tvResponsavelApoio.text =
                listOfNotNull(responsavel.departamento, responsavel.email).joinToString(" · ")
        } else {
            binding.tvResponsavel.setText(R.string.eq_sem_responsavel)
            binding.tvResponsavelApoio.text = if (eq.status == StatusEquipamento.BAIXADO) {
                "Equipamento baixado não tem responsável."
            } else {
                eq.localizacao ?: "Disponível para atribuição"
            }
        }
    }

    private fun renderizarChamados(eq: Equipamento) {
        // RN-009: o usuário comum só enxerga os próprios chamados, mesmo no equipamento dele.
        val chamados = Repositorio.chamadosDoEquipamento(eq).filter { Repositorio.podeVer(usuario, it) }
        binding.llChamados.removeAllViews()
        for (chamado in chamados) {
            val item = ItemChamadoBinding.inflate(layoutInflater, binding.llChamados, false)
            Itens.chamado(item, chamado)
            item.root.setOnClickListener { abrir<ChamadoDetalheActivity>(Extras.CHAMADO_ID to chamado.id) }
            binding.llChamados.addView(item.root)
        }
        binding.tvSemChamados.visivel(chamados.isEmpty())
    }

    private fun renderizarHistorico(eq: Equipamento) {
        val eventos = eq.historico.sortedByDescending { it.em }
        binding.llHistorico.removeAllViews()
        eventos.forEachIndexed { indice, evento ->
            val item = ItemEventoBinding.inflate(layoutInflater, binding.llHistorico, false)
            Itens.evento(item, evento.descricao, evento.autorNome, evento.em, ultimo = indice == eventos.lastIndex)
            binding.llHistorico.addView(item.root)
        }
    }

    /** RF-018. Escolher "Baixado" passa pela confirmação da baixa (RN-012). */
    private fun escolherStatus(eq: Equipamento) {
        val todos = StatusEquipamento.entries
        escolher(getString(R.string.eq_alterar_status), todos.map { it.rotulo }, todos.indexOf(eq.status)) { indice ->
            val novo = todos[indice]
            if (novo == eq.status) return@escolher
            if (novo == StatusEquipamento.BAIXADO) {
                confirmarBaixa(eq)
                return@escolher
            }
            if (tentar { Repositorio.alterarStatusEquipamento(usuario, eq, novo) }) {
                avisar("Status alterado para ${novo.rotulo}. O evento entrou no histórico.")
                renderizar(eq)
            }
        }
    }

    /** RF-019: atribuir ou remover o responsável. */
    private fun escolherResponsavel(eq: Equipamento) {
        val opcoes = listOf<Usuario?>(null) + Repositorio.listarUsuarios().filter { it.ativo }
        val rotulos = opcoes.map { u -> u?.let { "${it.nome} · ${it.departamento ?: it.perfil.rotulo}" } ?: "Sem responsável" }
        val atual = opcoes.indexOfFirst { it?.id == eq.responsavelId }
        escolher(getString(R.string.eq_definir_responsavel), rotulos, atual) { indice ->
            val escolhido = opcoes[indice]
            val statusAntes = eq.status
            if (tentar { Repositorio.atribuirResponsavel(usuario, eq, escolhido?.id) }) {
                val mensagem = if (escolhido == null) "Responsável removido." else "Responsável definido: ${escolhido.nome}."
                val complemento = if (eq.status != statusAntes) " Status agora: ${eq.status.rotulo}." else ""
                avisar(mensagem + complemento)
                renderizar(eq)
            }
        }
    }

    /** RN-012: dar baixa remove o responsável e define o status como Baixado. */
    private fun confirmarBaixa(eq: Equipamento) {
        val responsavel = Repositorio.usuario(eq.responsavelId)?.let { " ${it.nome} deixa de ser o responsável." }.orEmpty()
        confirmar(
            "Dar baixa em ${eq.patrimonio}?",
            "O equipamento sai do inventário ativo e o status passa a ser Baixado.$responsavel O histórico continua registrado.",
            getString(R.string.eq_dar_baixa)
        ) {
            if (tentar { Repositorio.darBaixa(usuario, eq) }) {
                avisar("Baixa registrada. O responsável foi removido e o status agora é Baixado.")
                renderizar(eq)
            }
        }
    }
}
