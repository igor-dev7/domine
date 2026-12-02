package br.com.domine.app.ui

import br.com.domine.app.R
import br.com.domine.app.dados.Artigo
import br.com.domine.app.dados.CategoriaChamado
import br.com.domine.app.dados.Chamado
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.Tom
import br.com.domine.app.databinding.ItemArtigoBinding
import br.com.domine.app.databinding.ItemChamadoBinding
import br.com.domine.app.databinding.ItemComentarioBinding
import br.com.domine.app.databinding.ItemEventoBinding
import br.com.domine.app.dados.Comentario
import java.time.LocalDateTime

/** Preenchimento dos itens reaproveitados em várias telas. */
object Itens {

    fun chamado(b: ItemChamadoBinding, chamado: Chamado, mostrarSolicitante: Boolean = true) {
        b.ivCategoria.setImageResource(iconeDaCategoria(chamado.categoria))
        b.ivCategoria.contentDescription = chamado.categoria.rotulo
        b.tvTitulo.text = chamado.titulo
        b.tvStatus.selo(chamado.status.rotulo, chamado.status.tom)
        b.tvPrioridade.selo(chamado.prioridade.rotulo, chamado.prioridade.tom)
        val quem = if (mostrarSolicitante) " · ${Repositorio.nomeDe(chamado.solicitanteId)}" else ""
        b.tvMeta.text = "${chamado.codigo} · ${chamado.categoria.rotulo}$quem · ${Formato.relativo(chamado.criadoEm)}"
    }

    fun iconeDaCategoria(categoria: CategoriaChamado): Int = when (categoria) {
        CategoriaChamado.HARDWARE -> R.drawable.ic_laptop
        CategoriaChamado.SOFTWARE -> R.drawable.ic_software
        CategoriaChamado.REDE -> R.drawable.ic_wifi
        CategoriaChamado.ACESSO -> R.drawable.ic_chave
        CategoriaChamado.EMAIL -> R.drawable.ic_email
        CategoriaChamado.IMPRESSAO -> R.drawable.ic_impressora
        CategoriaChamado.OUTRO -> R.drawable.ic_info
    }

    fun evento(b: ItemEventoBinding, descricao: String, autor: String?, em: LocalDateTime, ultimo: Boolean) {
        b.tvDescricao.text = descricao
        b.tvMeta.text = listOfNotNull(autor, Formato.dataHora(em)).joinToString(" · ")
        b.vLinha.visivel(!ultimo)
    }

    fun comentario(b: ItemComentarioBinding, comentario: Comentario) {
        val autor = Repositorio.nomeDe(comentario.autorId)
        b.tvAvatar.avatar(autor)
        b.tvAutor.text = autor
        b.tvQuando.text = Formato.relativo(comentario.criadoEm)
        b.tvTexto.text = comentario.texto
    }

    fun artigo(b: ItemArtigoBinding, artigo: Artigo) {
        b.tvCategoria.selo(artigo.categoria.rotulo, Tom.AZUL)
        b.tvTitulo.text = artigo.titulo
        b.tvResumo.text = artigo.resumo
        b.tvVisualizacoes.text = "${artigo.visualizacoes} visualizações"
        b.tvUteis.text = "${artigo.uteis} acharam útil"
    }
}
