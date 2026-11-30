package br.com.domine.app.painel

import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import br.com.domine.app.R
import br.com.domine.app.chamado.ChamadoDetalheActivity
import br.com.domine.app.chamado.ChamadosActivity
import br.com.domine.app.conta.ContaActivity
import br.com.domine.app.dados.Prioridade
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.StatusChamado
import br.com.domine.app.databinding.ActivityInicioBinding
import br.com.domine.app.databinding.ItemChamadoBinding
import br.com.domine.app.databinding.ItemDestaqueBinding
import br.com.domine.app.databinding.ItemModuloBinding
import br.com.domine.app.equipamento.EquipamentoDetalheActivity
import br.com.domine.app.equipamento.EquipamentosActivity
import br.com.domine.app.notificacao.NotificacoesActivity
import br.com.domine.app.ui.Aba
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.Itens
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.avatar
import br.com.domine.app.ui.barraNavegacao
import br.com.domine.app.ui.barras
import br.com.domine.app.ui.corDoTom
import br.com.domine.app.ui.dp
import br.com.domine.app.ui.visivel
import br.com.domine.app.usuario.UsuariosActivity
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Tela inicial. Três destaques em vidro resumem a fila; o administrador ainda vê o alerta
 * de SLA (RN-008) e os indicadores do painel (RF-032 / UC-12). O usuário comum vê só os
 * próprios chamados (RN-009).
 */
class InicioActivity : TelaLogada() {

    private lateinit var binding: ActivityInicioBinding
    private val pontos = mutableListOf<ImageView>()

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityInicioBinding.inflate(layoutInflater)
        exibir(binding.root)
        barraNavegacao(binding.nav, Aba.INICIO)

        binding.btNotificacoes.setOnClickListener { abrir<NotificacoesActivity>() }
        binding.tvAvatar.setOnClickListener { abrir<ContaActivity>() }
        binding.tvPerfil.setOnClickListener { abrir<ContaActivity>() }
        binding.btVerLista.setOnClickListener { abrir<ChamadosActivity>() }
        binding.llAdmin.visivel(usuario.isAdmin)
        binding.llModulosAdmin.visivel(usuario.isAdmin)

        pintarDestaque(binding.destaque1, R.drawable.bg_destaque_azul, R.color.azul_texto)
        pintarDestaque(binding.destaque2, R.drawable.bg_destaque_ambar, R.color.ambar_texto)
        pintarDestaque(binding.destaque3, R.drawable.bg_destaque_verde, R.color.verde_texto)
        prepararPontos()

        if (usuario.isAdmin) prepararAdmin() else prepararComum()
    }

    /** O card fica escuro; a cor do indicador aparece só no rótulo, na seta e no brilho do canto. */
    private fun pintarDestaque(card: ItemDestaqueBinding, fundo: Int, cor: Int) {
        card.root.setBackgroundResource(fundo)
        card.tvDestaqueRotulo.setTextColor(getColor(cor))
        card.ivDestaqueSeta.imageTintList = ColorStateList.valueOf(getColor(cor))
    }

    override fun aoRetomar() {
        if (usuario.isAdmin) Repositorio.verificarSla()

        val hoje = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR")))
        binding.tvData.text = hoje
        binding.tvSaudacao.text = "Olá, ${usuario.primeiroNome}"
        binding.tvPerfil.text = listOfNotNull(usuario.perfil.rotulo, usuario.departamento).joinToString(" · ")
        binding.tvAvatar.avatar(usuario.nome)
        val naoLidas = Repositorio.naoLidas(usuario)
        binding.tvContador.text = if (naoLidas > 9) "9+" else naoLidas.toString()
        binding.tvContador.visivel(naoLidas > 0)

        if (usuario.isAdmin) renderizarAdmin() else renderizarComum()
    }

    // ===== Administrador =====

    private fun prepararAdmin() {
        binding.tvTituloLista.setText(R.string.inicio_fila)
        destaque(binding.destaque1, "Chamados abertos") {
            abrir<ChamadosActivity>(Extras.STATUS to StatusChamado.ABERTO.name)
        }
        destaque(binding.destaque2, "Em atendimento") {
            abrir<ChamadosActivity>(Extras.STATUS to StatusChamado.EM_ATENDIMENTO.name)
        }
        destaque(binding.destaque3, "Resolvidos no mês") {
            abrir<ChamadosActivity>(Extras.STATUS to StatusChamado.RESOLVIDO.name)
        }
        modulo(binding.modulo1, R.drawable.ic_equipamento, "Equipamentos") { abrir<EquipamentosActivity>() }
        modulo(binding.modulo2, R.drawable.ic_usuarios, "Usuários") { abrir<UsuariosActivity>() }
        modulo(binding.modulo3, R.drawable.ic_relatorio, "Relatórios") { abrir<RelatoriosActivity>() }
        modulo(binding.modulo4, R.drawable.ic_auditoria, "Auditoria") { abrir<AuditoriaActivity>() }
    }

    private fun renderizarAdmin() {
        // RN-008: alerta de SLA para crítico sem atendimento
        val foraDoSla = Repositorio.chamadosForaDoSla()
        binding.llSla.visivel(foraDoSla.isNotEmpty())
        foraDoSla.firstOrNull()?.let { c ->
            val horas = Duration.between(c.criadoEm, LocalDateTime.now()).toHours()
            val extra = if (foraDoSla.size > 1) " (+${foraDoSla.size - 1})" else ""
            binding.tvSla.text = "${c.codigo} ${c.titulo} — crítico sem atendimento há $horas h$extra"
            binding.llSla.setOnClickListener { abrir<ChamadoDetalheActivity>(Extras.CHAMADO_ID to c.id) }
        }

        val ind = Repositorio.indicadores()
        val abertos = Repositorio.chamados.filter { it.status == StatusChamado.ABERTO }
        val semTecnico = abertos.count { it.tecnicoId == null }
        val criticos = abertos.count { it.prioridade == Prioridade.CRITICA }
        binding.destaque1.tvDestaqueValor.text = ind.abertos.toString()
        binding.destaque1.tvDestaqueDetalhe.text = "$semTecnico sem técnico · $criticos crítico${if (criticos == 1) "" else "s"}"
        binding.destaque2.tvDestaqueValor.text = ind.emAtendimento.toString()
        binding.destaque2.tvDestaqueDetalhe.text = "com técnico responsável"
        binding.destaque3.tvDestaqueValor.text = ind.resolvidosMes.toString()
        binding.destaque3.tvDestaqueDetalhe.text = "SLA cumprido em ${Repositorio.relatorio(30).slaCumprido}%"

        val prioridades = ind.porPrioridade.entries.reversed()
        binding.llBarrasPrioridade.barras(prioridades.map { it.key.rotulo to it.value }) { indice ->
            corDoTom(prioridades[indice].key.tom)
        }
        binding.llBarrasCategoria.barras(
            ind.porCategoria.entries.sortedByDescending { it.value }.map { it.key.rotulo to it.value }
        )

        binding.llTopEquipamentos.removeAllViews()
        Repositorio.topEquipamentos().forEach { (equipamento, total) ->
            val linha = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(10), 0, dp(10))
                setOnClickListener { abrir<EquipamentoDetalheActivity>(Extras.EQUIPAMENTO_ID to equipamento.id) }
            }
            linha.addView(TextView(this, null, 0, R.style.Texto).apply {
                text = "${equipamento.patrimonio} · ${equipamento.nome}"
                textSize = 14f
                maxLines = 1
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            linha.addView(TextView(this, null, 0, R.style.Texto_Apoio).apply {
                text = if (total == 1) "1 chamado" else "$total chamados"
            })
            binding.llTopEquipamentos.addView(linha)
        }

        val fila = Repositorio.chamadosVisiveis(usuario).filter { it.status.emAberto }.take(3)
        preencherLista(fila.map { it.id }, mostrarSolicitante = true)
        binding.tvSemChamados.visivel(fila.isEmpty())

        binding.modulo1.tvDetalhe.text = "${Repositorio.equipamentos.size} ativos"
        binding.modulo2.tvDetalhe.text = "${Repositorio.listarUsuarios().count { it.ativo }} ativos"
        binding.modulo3.tvDetalhe.text = "SLA e satisfação"
        binding.modulo4.tvDetalhe.text = "${Repositorio.auditoria.size} eventos"
    }

    // ===== Usuário comum =====

    private fun prepararComum() {
        binding.tvTituloLista.setText(R.string.inicio_meus_recentes)
        destaque(binding.destaque1, "Em andamento") { abrir<ChamadosActivity>() }
        destaque(binding.destaque2, "Aguardando você") {
            abrir<ChamadosActivity>(Extras.STATUS to StatusChamado.AGUARDANDO_USUARIO.name)
        }
        destaque(binding.destaque3, "Resolvidos") {
            abrir<ChamadosActivity>(Extras.STATUS to StatusChamado.RESOLVIDO.name)
        }
        modulo(binding.modulo1, R.drawable.ic_chamado, "Meus chamados") { abrir<ChamadosActivity>() }
        modulo(binding.modulo2, R.drawable.ic_equipamento, "Meus equipamentos") {
            abrir<EquipamentosActivity>(Extras.MODO to Extras.MODO_MEUS)
        }
    }

    private fun renderizarComum() {
        // RN-009: o repositório devolve só os chamados do próprio usuário
        val meus = Repositorio.chamadosVisiveis(usuario)
        val andamento = meus.count { it.status.emAberto }
        val aguardando = meus.count { it.status == StatusChamado.AGUARDANDO_USUARIO }
        val resolvidos = meus.count { it.status == StatusChamado.RESOLVIDO || it.status == StatusChamado.FECHADO }
        binding.destaque1.tvDestaqueValor.text = andamento.toString()
        binding.destaque1.tvDestaqueDetalhe.text = "chamados seus na fila da TI"
        binding.destaque2.tvDestaqueValor.text = aguardando.toString()
        binding.destaque2.tvDestaqueDetalhe.text = "responda para seguir o atendimento"
        binding.destaque3.tvDestaqueValor.text = resolvidos.toString()
        binding.destaque3.tvDestaqueDetalhe.text = "chamados concluídos"

        preencherLista(meus.take(3).map { it.id }, mostrarSolicitante = false)
        binding.tvSemChamados.visivel(meus.isEmpty())

        binding.modulo1.tvDetalhe.text = if (meus.size == 1) "1 chamado" else "${meus.size} chamados"
        binding.modulo2.tvDetalhe.text = "${Repositorio.equipamentosDe(usuario).size} com você"
    }

    // ===== Peças =====

    private fun preencherLista(ids: List<Int>, mostrarSolicitante: Boolean) {
        binding.llLista.removeAllViews()
        for (id in ids) {
            val chamado = Repositorio.chamados.first { it.id == id }
            val item = ItemChamadoBinding.inflate(layoutInflater, binding.llLista, false)
            Itens.chamado(item, chamado, mostrarSolicitante)
            item.root.setOnClickListener { abrir<ChamadoDetalheActivity>(Extras.CHAMADO_ID to chamado.id) }
            binding.llLista.addView(item.root)
        }
    }

    private fun destaque(b: ItemDestaqueBinding, rotulo: String, aoTocar: () -> Unit) {
        b.tvDestaqueRotulo.text = rotulo
        b.root.contentDescription = rotulo
        b.root.setOnClickListener { aoTocar() }
    }

    private fun modulo(b: ItemModuloBinding, icone: Int, titulo: String, aoTocar: () -> Unit) {
        b.ivIcone.setImageResource(icone)
        b.tvTitulo.text = titulo
        b.root.setOnClickListener { aoTocar() }
    }

    /** Indicador de página do carrossel (o ponto ativo vira um traço). */
    private fun prepararPontos() {
        repeat(3) {
            val ponto = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                    .apply { marginStart = dp(3); marginEnd = dp(3) }
            }
            pontos += ponto
            binding.llPontos.addView(ponto)
        }
        marcarPonto(0)
        binding.hsvDestaques.setOnScrollChangeListener { _, x, _, _, _ ->
            marcarPonto(((x + dp(150)) / dp(308)).coerceIn(0, 2))
        }
    }

    private fun marcarPonto(ativo: Int) {
        pontos.forEachIndexed { i, ponto ->
            ponto.setImageResource(if (i == ativo) R.drawable.bg_ponto_ativo else R.drawable.bg_ponto_inativo)
        }
    }
}
