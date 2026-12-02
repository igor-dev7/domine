package br.com.domine.app.equipamento

import android.os.Bundle
import androidx.core.widget.doAfterTextChanged
import br.com.domine.app.R
import br.com.domine.app.chamado.NovoChamadoActivity
import br.com.domine.app.dados.Equipamento
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.StatusEquipamento
import br.com.domine.app.databinding.ActivityEquipamentosBinding
import br.com.domine.app.databinding.ItemEquipamentoBinding
import br.com.domine.app.ui.Extras
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.abrir
import br.com.domine.app.ui.foto
import br.com.domine.app.ui.opcoes
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.visivel

/**
 * Inventário de equipamentos (RF-016) para o administrador, com busca e filtro por status.
 * No modo "Meus equipamentos" (sempre, para o usuário comum) lista só os itens sob a
 * responsabilidade de quem está logado (RF-022) e permite abrir um chamado a partir deles.
 */
class EquipamentosActivity : TelaLogada() {

    private lateinit var binding: ActivityEquipamentosBinding

    private var meus = false
    private val filtrosStatus = listOf<StatusEquipamento?>(null) + StatusEquipamento.entries
    private var status: StatusEquipamento? = null

    override fun aoCriar(estado: Bundle?) {
        binding = ActivityEquipamentosBinding.inflate(layoutInflater)
        exibir(binding.root)

        // RN-010: o inventário completo é do administrador; o comum só vê os seus.
        meus = !usuario.isAdmin || intent.getStringExtra(Extras.MODO) == Extras.MODO_MEUS
        topo(binding.topo, getString(if (meus) R.string.eq_meus_titulo else R.string.eq_titulo))

        binding.etBusca.visivel(!meus)
        binding.svStatus.visivel(!meus)
        binding.fabNovo.visivel(!meus)
        binding.tvAvisoMeus.visivel(meus)
        binding.vazio.ivVazioIcone.setImageResource(R.drawable.ic_equipamento)

        if (!meus) {
            val rotulos = listOf("Todos") + StatusEquipamento.entries.map { it.rotulo }
            binding.cgStatus.opcoes(rotulos, 0) { indice ->
                status = filtrosStatus[indice]
                renderizar()
            }
            binding.etBusca.doAfterTextChanged { renderizar() }
            binding.fabNovo.setOnClickListener { abrir<EquipamentoFormActivity>() }
        }
    }

    override fun aoRetomar() = renderizar()

    private fun renderizar() {
        val lista = if (meus) {
            Repositorio.equipamentosDe(usuario)
        } else {
            Repositorio.listarEquipamentos(binding.etBusca.text.toString(), status)
        }
        binding.tvTotal.text = if (lista.size == 1) "1 equipamento" else "${lista.size} equipamentos"

        binding.llLista.removeAllViews()
        for (equipamento in lista) {
            val item = ItemEquipamentoBinding.inflate(layoutInflater, binding.llLista, false)
            preencher(item, equipamento)
            binding.llLista.addView(item.root)
        }
        binding.vazio.root.visivel(lista.isEmpty())
        binding.vazio.tvVazioTexto.setText(if (meus) R.string.eq_vazio_meus else R.string.eq_vazio)
    }

    private fun preencher(item: ItemEquipamentoBinding, equipamento: Equipamento) {
        item.ivFoto.foto(equipamento)
        item.tvPatrimonio.text = "${equipamento.patrimonio} · ${equipamento.tipo.rotulo}"
        item.tvNome.text = equipamento.nome
        item.tvStatus.selo(equipamento.status.rotulo, equipamento.status.tom)

        if (meus) {
            // Para quem usa o equipamento: tipo, modelo e onde ele está.
            item.tvMeta.text = equipamento.localizacao ?: "Local não informado"
            item.btAbrirChamado.visivel(true)
            item.btAbrirChamado.setOnClickListener {
                abrir<NovoChamadoActivity>(Extras.EQUIPAMENTO_ID to equipamento.id)
            }
            item.root.isClickable = false
            item.root.isFocusable = false
        } else {
            val responsavel = equipamento.responsavelId?.let { Repositorio.nomeDe(it) } ?: "Sem responsável"
            item.tvMeta.text = listOfNotNull(responsavel, equipamento.localizacao).joinToString(" · ")
            item.root.setOnClickListener {
                abrir<EquipamentoDetalheActivity>(Extras.EQUIPAMENTO_ID to equipamento.id)
            }
        }
    }
}
