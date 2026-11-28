package br.com.domine.app.equipamento

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.dados.Equipamento
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.StatusEquipamento
import br.com.domine.app.dados.TipoEquipamento
import br.com.domine.app.dados.Usuario
import br.com.domine.app.databinding.ActivityEquipamentoFormBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.erro
import br.com.domine.app.ui.escolher
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.tentar
import br.com.domine.app.ui.visivel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/**
 * Cadastro (RF-015) e edição (RF-017) de equipamento. O patrimônio repetido é barrado
 * pelo repositório (RN-013). Status e responsável só são escolhidos no cadastro: depois
 * mudam pelo detalhe, para cada mudança entrar no histórico do equipamento.
 */
class EquipamentoFormActivity : TelaLogada() {

    private lateinit var binding: ActivityEquipamentoFormBinding

    /** Presente quando a tela está editando um equipamento já cadastrado. */
    private var equipamento: Equipamento? = null

    private var tipo = TipoEquipamento.NOTEBOOK
    private var status = StatusEquipamento.ESTOQUE
    private var responsavel: Usuario? = null

    private val formatoData = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityEquipamentoFormBinding.inflate(layoutInflater)
        exibir(binding.root)

        equipamento = Repositorio.equipamento(intent.getIntExtra(Extras.EQUIPAMENTO_ID, -1))
        val edicao = equipamento != null
        topo(binding.topo, getString(if (edicao) R.string.eq_form_editar else R.string.eq_form_novo))
        binding.btSalvar.setText(if (edicao) R.string.eq_salvar else R.string.eq_cadastrar)
        binding.llSomenteCadastro.visivel(!edicao)

        equipamento?.let { preencher(it) }

        binding.cgStatus.opcoes(StatusEquipamento.entries.map { it.rotulo }, StatusEquipamento.entries.indexOf(status)) {
            status = StatusEquipamento.entries[it]
        }
        binding.tvTipo.setOnClickListener { escolherTipo() }
        binding.tvResponsavel.setOnClickListener { escolherResponsavel() }
        binding.btSalvar.setOnClickListener { salvar() }
        atualizarCampos()
    }

    private fun preencher(eq: Equipamento) {
        tipo = eq.tipo
        binding.etPatrimonio.setText(eq.patrimonio)
        binding.etMarca.setText(eq.marca)
        binding.etModelo.setText(eq.modelo)
        binding.etSerie.setText(eq.numeroSerie.orEmpty())
        binding.etLocal.setText(eq.localizacao.orEmpty())
        binding.etAquisicao.setText(eq.dataAquisicao?.let { Formato.data(it) }.orEmpty())
        binding.etObservacoes.setText(eq.observacoes.orEmpty())
    }

    private fun atualizarCampos() {
        binding.tvTipo.text = tipo.rotulo
        binding.tvResponsavel.text = responsavel?.nome ?: getString(R.string.eq_sem_responsavel)
    }

    private fun escolherTipo() {
        val todos = TipoEquipamento.entries
        escolher(getString(R.string.eq_campo_tipo), todos.map { it.rotulo }, todos.indexOf(tipo)) {
            tipo = todos[it]
            atualizarCampos()
        }
    }

    private fun escolherResponsavel() {
        val opcoes = listOf<Usuario?>(null) + Repositorio.listarUsuarios().filter { it.ativo }
        val rotulos = opcoes.map { u -> u?.let { "${it.nome} · ${it.departamento ?: it.perfil.rotulo}" } ?: "Sem responsável" }
        escolher(getString(R.string.eq_campo_responsavel), rotulos, opcoes.indexOf(responsavel)) {
            responsavel = opcoes[it]
            atualizarCampos()
        }
    }

    /** Data opcional em dd/mm/aaaa. Devolve false quando o texto não é uma data válida. */
    private fun lerData(): Pair<Boolean, LocalDate?> {
        val texto = binding.etAquisicao.text.toString().trim()
        if (texto.isEmpty()) return true to null
        return try {
            true to LocalDate.parse(texto, formatoData)
        } catch (e: DateTimeParseException) {
            false to null
        }
    }

    private fun salvar() {
        val (valida, data) = lerData()
        if (!valida) {
            erro("Data de aquisição inválida. Use o formato dd/mm/aaaa.")
            return
        }
        if (data != null && data.isAfter(LocalDate.now())) {
            erro("A data de aquisição não pode estar no futuro.")
            return
        }

        val atual = equipamento
        tentar {
            if (atual == null) {
                val novo = Repositorio.criarEquipamento(
                    usuario,
                    binding.etPatrimonio.text.toString(),
                    tipo,
                    binding.etMarca.text.toString(),
                    binding.etModelo.text.toString(),
                    binding.etSerie.text.toString(),
                    binding.etLocal.text.toString(),
                    status,
                    responsavel?.id,
                    data,
                    binding.etObservacoes.text.toString()
                )
                Recado.deixar("Equipamento ${novo.patrimonio} cadastrado.")
                abrir<EquipamentoDetalheActivity>(Extras.EQUIPAMENTO_ID to novo.id)
            } else {
                Repositorio.editarEquipamento(
                    usuario,
                    atual,
                    binding.etPatrimonio.text.toString(),
                    tipo,
                    binding.etMarca.text.toString(),
                    binding.etModelo.text.toString(),
                    binding.etSerie.text.toString(),
                    binding.etLocal.text.toString(),
                    data,
                    binding.etObservacoes.text.toString()
                )
                Recado.deixar("Equipamento ${atual.patrimonio} atualizado.")
            }
            finish()
        }
    }
}
