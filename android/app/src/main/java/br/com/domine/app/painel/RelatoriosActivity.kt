package br.com.domine.app.painel

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.databinding.ActivityRelatoriosBinding
import br.com.domine.app.ui.Recado
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.barras
import br.com.domine.app.ui.compartilhar
import br.com.domine.app.ui.corDoTom
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.visivel
import java.time.DayOfWeek
import java.util.Locale

/**
 * Relatórios gerenciais (RF-040 / UC-13): o administrador escolhe o período e vê
 * tempo médio, taxa de resolução, SLA e satisfação, com gráficos e exportação em CSV.
 */
class RelatoriosActivity : TelaLogada() {

    private lateinit var binding: ActivityRelatoriosBinding

    private val periodos = listOf(7, 30, 90)
    private var dias = 30

    private val br = Locale.forLanguageTag("pt-BR")

    private val diasDaSemana = mapOf(
        DayOfWeek.MONDAY to "Segunda",
        DayOfWeek.TUESDAY to "Terça",
        DayOfWeek.WEDNESDAY to "Quarta",
        DayOfWeek.THURSDAY to "Quinta",
        DayOfWeek.FRIDAY to "Sexta",
        DayOfWeek.SATURDAY to "Sábado",
        DayOfWeek.SUNDAY to "Domingo"
    )

    override fun aoCriar(estado: Bundle?) {
        // RN-010: relatórios fazem parte da gestão, exclusiva do administrador.
        if (!usuario.isAdmin) {
            Recado.deixar("Os relatórios são exclusivos do administrador.")
            finish()
            return
        }
        binding = ActivityRelatoriosBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.rel_titulo))

        binding.topo.btTopoAcao.setImageResource(R.drawable.ic_exportar)
        binding.topo.btTopoAcao.contentDescription = getString(R.string.rel_exportar)
        binding.topo.btTopoAcao.visivel(true)
        binding.topo.btTopoAcao.setOnClickListener {
            compartilhar(Repositorio.exportarRelatorioCsv(usuario, dias), "Relatório Domine (CSV)")
        }

        binding.cgPeriodo.opcoes(periodos.map { "$it dias" }, periodos.indexOf(dias)) { indice ->
            dias = periodos[indice]
            renderizar()
        }
    }

    override fun aoRetomar() = renderizar()

    private fun renderizar() {
        val r = Repositorio.relatorio(dias)
        binding.tvResumo.text = "${r.total} chamados nos últimos ${r.dias} dias · ${r.resolvidos} resolvidos"

        // Indicadores: sem chamados resolvidos não há média a mostrar.
        binding.tvTempoMedio.text = if (r.resolvidos == 0) "—" else Formato.horas(r.tempoMedioHoras)
        binding.tvTaxa.text = if (r.total == 0) "—" else "${r.taxaResolucao}%"
        binding.tvSla.text = if (r.resolvidos == 0) "—" else "${r.slaCumprido}%"
        binding.tvSatisfacao.text = if (r.avaliacoes == 0) "—" else String.format(br, "%.1f / 5", r.satisfacao)
        binding.tvSatisfacaoRotulo.text = when (r.avaliacoes) {
            0 -> getString(R.string.rel_satisfacao)
            1 -> "Satisfação · 1 avaliação"
            else -> "Satisfação · ${r.avaliacoes} avaliações"
        }

        // Prioridade: cada barra na cor do selo da prioridade.
        val prioridades = r.porPrioridade.keys.toList()
        binding.llPrioridade.barras(r.porPrioridade.map { (p, n) -> p.rotulo to n }) { indice ->
            corDoTom(prioridades[indice].tom)
        }
        binding.llPrioridadeVazio.visivel(r.total == 0)

        binding.llDias.barras(r.porDiaSemana.map { (dia, n) -> (diasDaSemana[dia] ?: dia.name) to n })
        binding.llDiasVazio.visivel(r.total == 0)

        binding.llCategoria.barras(r.porCategoria.map { (c, n) -> c.rotulo to n })
        binding.llCategoriaVazio.visivel(r.porCategoria.isEmpty())
    }
}
