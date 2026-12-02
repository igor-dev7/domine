package br.com.domine.app.conta

import android.os.Bundle
import br.com.domine.app.R
import br.com.domine.app.dados.Acesso
import br.com.domine.app.dados.Formato
import br.com.domine.app.dados.Repositorio
import br.com.domine.app.dados.Sessao
import br.com.domine.app.dados.Tom
import br.com.domine.app.databinding.ActivitySegurancaBinding
import br.com.domine.app.databinding.ItemSessaoBinding
import br.com.domine.app.ui.TelaLogada
import br.com.domine.app.ui.avisar
import br.com.domine.app.ui.confirmar
import br.com.domine.app.ui.selo
import br.com.domine.app.ui.tentar
import br.com.domine.app.ui.visivel

/**
 * Troca de senha (RF-006) e sessões ativas (RF-007). Encerrar uma sessão
 * invalida o token daquele aparelho na hora (RF-008 / RN-018).
 */
class SegurancaActivity : TelaLogada() {

    private lateinit var binding: ActivitySegurancaBinding

    override fun aoCriar(estado: Bundle?) {
        binding = ActivitySegurancaBinding.inflate(layoutInflater)
        exibir(binding.root)
        topo(binding.topo, getString(R.string.seg_titulo))
        binding.btAlterar.setOnClickListener { alterarSenha() }
    }

    override fun aoRetomar() = renderizarSessoes()

    private fun alterarSenha() {
        val ok = tentar {
            Repositorio.alterarSenha(
                usuario,
                binding.etAtual.text.toString(),
                binding.etNova.text.toString(),
                binding.etConfirmar.text.toString()
            )
        }
        if (ok) {
            binding.etAtual.text.clear()
            binding.etNova.text.clear()
            binding.etConfirmar.text.clear()
            binding.etAtual.clearFocus()
            avisar("Senha alterada com sucesso.")
        }
    }

    private fun renderizarSessoes() {
        binding.llSessoes.removeAllViews()
        for (sessao in Repositorio.sessoesAtivas(usuario)) {
            val item = ItemSessaoBinding.inflate(layoutInflater, binding.llSessoes, false)
            val navegador = !sessao.dispositivo.startsWith("App") &&
                !sessao.dispositivo.contains("iPhone") && !sessao.dispositivo.contains("Android")
            item.ivIcone.setImageResource(if (navegador) R.drawable.ic_laptop else R.drawable.ic_dispositivo)
            item.tvDispositivo.text = sessao.dispositivo
            item.tvLocal.text = "${sessao.local} · último acesso ${Formato.relativo(sessao.ultimoAcesso)}"

            // A sessão em uso não se encerra por aqui: para ela existe o "Sair".
            val atual = sessao.id == Acesso.sessao?.id
            item.tvSelo.visivel(atual)
            if (atual) item.tvSelo.selo("Esta sessão", Tom.VERDE)
            item.btEncerrar.visivel(!atual)
            item.btEncerrar.setOnClickListener { encerrar(sessao) }
            binding.llSessoes.addView(item.root)
        }
    }

    private fun encerrar(sessao: Sessao) {
        confirmar(
            "Encerrar esta sessão?",
            "O acesso de \"${sessao.dispositivo}\" será desconectado e o token daquele aparelho deixará de valer na mesma hora.",
            "Encerrar"
        ) {
            if (tentar { Repositorio.encerrarSessao(usuario, sessao) }) {
                avisar("Sessão encerrada. O token daquele aparelho deixou de valer.")
                renderizarSessoes()
            }
        }
    }
}
