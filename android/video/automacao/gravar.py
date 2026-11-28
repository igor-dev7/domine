"""Grava os fluxos do app Domine no emulador e anota o instante de cada passo e regra.

uso: gravar.py <segmento>   (s1 … s8, ou "todos")
Saída: gravacoes/<segmento>.mp4 e gravacoes/<segmento>.json (marcas com o tempo em segundos).
"""
import json
import subprocess
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import ui  # noqa: E402
from ui import ADB, adb, digitar, esperar, limpar_campo, rolar  # noqa: E402

ATIVA = None  # gravação em andamento (recebe a hora de cada toque)


def tocar(alvo):
    ui.tocar(alvo)
    if ATIVA:
        ATIVA.toques.append(time.time() - ATIVA.inicio)


def tocar_interruptor(texto):
    ui.tocar_interruptor(texto)
    if ATIVA:
        ATIVA.toques.append(time.time() - ATIVA.inicio)

SAIDA = Path(__file__).parent.parent / "gravacoes"  # android/video/gravacoes (fora do git)
LATENCIA = 0.05  # medido: o primeiro quadro sai ~0,05 s depois de disparar o screenrecord
SAIDA.mkdir(exist_ok=True)

REGRAS = {
    "RN-001": "O cadastro só se conclui após o aceite explícito do Termo de Uso",
    "RN-002": "O sistema registra a data e a hora exatas do aceite do Termo de Uso",
    "RN-003": "Ao abrir um chamado, o sistema notifica o Administrador",
    "RN-004": "Ao atribuir técnico, o sistema notifica o técnico designado",
    "RN-005": "Ao adicionar comentário, o sistema notifica os envolvidos no chamado",
    "RN-006": "Ao resolver o chamado, o sistema notifica o solicitante",
    "RN-007": "O sistema só envia notificação se o tipo estiver ativo nas preferências",
    "RN-008": "Chamados críticos sem atendimento podem gerar alerta de SLA",
    "RN-009": "O Usuário Comum só visualiza e acessa os próprios chamados",
    "RN-010": "Apenas o Administrador altera status, atribui técnico e gerencia recursos",
    "RN-011": "Ao resolver um chamado, o sistema registra a data e a hora da resolução",
    "RN-012": "Dar baixa em equipamento remove o responsável e define o status como Baixado",
    "RN-013": "O número de patrimônio do equipamento é único",
    "RN-014": "O e-mail do usuário é único",
    "RN-015": "Um Administrador não pode desativar a própria conta",
    "RN-016": "A exclusão de conta exige confirmação e senha",
    "RN-017": "Todo evento relevante gera registro no histórico do chamado",
    "RN-018": "Revogar uma sessão invalida imediatamente o token correspondente",
    "RN-019": "A consulta de um artigo incrementa as visualizações; o voto útil é contado à parte",
    "RN-020": "A exclusão de conta anonimiza os dados pessoais e preserva o histórico",
}


class Gravacao:
    def __init__(self, nome: str):
        global ATIVA
        self.nome = nome
        self.marcas = []
        self.toques = []
        ATIVA = self
        adb("shell", "rm", "-f", f"/sdcard/{nome}.mp4")
        self.disparo = time.time()
        self.processo = subprocess.Popen(
            [ADB, "shell", "screenrecord", "--bit-rate", "8000000", "--size", "720x1600", f"/sdcard/{nome}.mp4"],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        time.sleep(1.0)
        self.inicio = time.time()

    def passo(self, texto: str, pausa: float = 0.0):
        self.marcas.append({"t": round(time.time() - self.inicio, 2), "tipo": "passo", "texto": texto})
        time.sleep(pausa)

    def regra(self, codigo: str, nota: str = "", pausa: float = 0.0, no_toque: bool = False):
        """no_toque=True: a regra acontece no próximo toque (ex.: tocar em Criar conta)."""
        self.marcas.append({"t": round(time.time() - self.inicio, 2), "tipo": "regra", "rn": codigo,
                            "texto": REGRAS[codigo], "nota": nota, "no_toque": no_toque})
        time.sleep(pausa)

    def fim(self):
        time.sleep(1.2)
        fim = time.time()
        adb("shell", "pkill", "-INT", "screenrecord")
        self.processo.wait(timeout=20)
        time.sleep(1.5)
        destino = SAIDA / f"{self.nome}.mp4"
        subprocess.run([ADB, "pull", f"/sdcard/{self.nome}.mp4", str(destino)], capture_output=True, check=True)
        duracao = float(subprocess.run(
            ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(destino)],
            capture_output=True, text=True).stdout.strip())
        # O screenrecord só grava quadros quando a tela muda: o vídeo termina na última mudança,
        # então o alinhamento é pelo início. O primeiro quadro sai logo após o disparo (LATENCIA).
        atraso = (self.inicio - self.disparo) - LATENCIA
        for m in self.marcas:
            if m.pop("no_toque", False):
                proximo = next((t for t in self.toques if t > m["t"]), None)
                if proximo is not None:
                    m["t"] = round(proximo + 0.25, 2)
            m["t_bruto"] = m["t"]
            m["t"] = round(max(0.0, m["t"] + atraso), 2)
        (SAIDA / f"{self.nome}.json").write_text(
            json.dumps({"segmento": self.nome, "duracao": round(duracao, 2), "atraso": round(atraso, 3), "marcas": self.marcas},
                       ensure_ascii=False, indent=2), encoding="utf-8")
        print(f"{self.nome}: {duracao:.1f}s, {len(self.marcas)} marcas", flush=True)
        global ATIVA
        ATIVA = None


def entrar(perfil: str):
    tocar("text:Administrador" if perfil == "admin" else "text:Usuário comum")
    tocar("id:btEntrar")
    esperar("Olá", 10)


def sair():
    """Sai pela aba Conta da barra flutuante (fora da gravação)."""
    tocar("text:Conta")
    esperar("Privacidade e dados")
    tocar("text:Sair")
    time.sleep(0.8)
    tocar("text:Sair")
    esperar("Entrar no Domine", 10)


def voltar(vezes: int = 1, pausa: float = 0.7):
    for _ in range(vezes):
        adb("shell", "input", "keyevent", "4")
        time.sleep(pausa)


def campo(id_: str, texto: str, limpar: bool = False):
    tocar(f"id:{id_}")
    if limpar:
        limpar_campo()
    digitar(texto)
    time.sleep(0.5)
    ui.ocultar_teclado()


# ======================================================================
# Segmentos
# ======================================================================

def s1():
    """Abertura, cadastro com Termo de Uso (RN-001, RN-014, RN-002)."""
    adb("shell", "am", "force-stop", "br.com.domine.app")
    g = Gravacao("s1")
    adb("shell", "am", "start", "-n", "br.com.domine.app/.acesso.SplashActivity")
    g.passo("O app abre na marca e segue para o login", 0.2)
    esperar("Entrar no Domine", 10)
    time.sleep(1.2)
    g.passo("Login › Criar conta")
    tocar("text:Criar conta")
    esperar("Termo de Uso")
    time.sleep(1.0)
    g.passo("Preenche os dados do novo usuário")
    campo("etNome", "Ana Ribeiro")
    campo("etEmail", "marina@domine.com.br")
    campo("etDepartamento", "Compras")
    campo("etSenha", "senha123")
    campo("etConfirmar", "senha123")
    time.sleep(0.6)
    g.regra("RN-001", "Sem o aceite, o cadastro é recusado", no_toque=True)
    tocar("id:btCriar")
    time.sleep(3.0)
    g.passo("Ler o Termo de Uso › Aceitar termo")
    tocar("id:btLerTermo")
    esperar("Termo de Uso do Domine")
    time.sleep(1.2)
    rolar("down", 900)
    time.sleep(1.0)
    tocar("text:Aceitar termo")
    time.sleep(1.4)
    g.regra("RN-014", "O e-mail marina@domine.com.br já existe", no_toque=True)
    tocar("id:btCriar")
    time.sleep(3.0)
    g.passo("Corrige o e-mail e cria a conta")
    campo("etEmail", "ana.ribeiro@domine.com.br", limpar=True)
    time.sleep(0.6)
    tocar("id:btCriar")
    esperar("Olá, Ana", 10)
    g.regra("RN-002", "Conta criada com a data e a hora do aceite", 3.0)
    g.passo("Avatar › Minha conta › Privacidade e dados")
    tocar("desc:Minha conta")
    esperar("Privacidade e dados")
    time.sleep(1.0)
    tocar("text:Privacidade e dados")
    esperar("Aceito em")
    g.regra("RN-002", "Aceite guardado com dia, hora e segundos", 3.2)
    g.fim()
    voltar()
    tocar("text:Sair")
    time.sleep(0.8)
    tocar("text:Sair")
    esperar("Entrar no Domine", 10)


def s2():
    """Usuário comum abre chamado (RN-003, RN-010, RN-017, RN-009)."""
    g = Gravacao("s2")
    g.passo("Login como usuária comum (Marina)", 0.6)
    entrar("comum")
    time.sleep(1.4)
    g.passo("Início › Meus equipamentos")
    tocar("text:Meus equipamentos")
    esperar("PAT-0001")
    time.sleep(1.4)
    g.passo("Abrir chamado direto do notebook PAT-0001")
    tocar("id:btAbrirChamado")
    esperar("Novo chamado")
    time.sleep(1.0)
    campo("etTitulo", "Notebook com internet lenta")
    time.sleep(1.2)
    g.passo("O app sugere artigos da base enquanto digita", 1.6)
    campo("etDescricao", "Sites demoram para carregar desde hoje cedo, mesmo perto do roteador.")
    tocar("id:tvCategoria")
    time.sleep(0.8)
    tocar("text:Rede")
    time.sleep(0.6)
    tocar("text:Alta")
    time.sleep(0.8)
    g.regra("RN-003", "Ao enviar, os administradores são notificados", no_toque=True)
    tocar("id:btEnviar")
    esperar("aberto", 8)
    time.sleep(3.0)
    g.passo("Acompanhar chamado")
    tocar("id:btAcompanhar")
    esperar("Solicitante", 8)
    time.sleep(1.0)
    g.regra("RN-010", "O usuário comum acompanha, mas não altera status nem técnico", 3.0)
    rolar("down", 1100)
    time.sleep(0.8)
    g.regra("RN-017", "A criação já aparece no histórico do chamado", 2.8)
    voltar(2, 0.9)
    g.passo("Início › Meus chamados")
    tocar("text:Meus chamados")
    esperar("Você vê apenas")
    g.regra("RN-009", "A lista mostra só os chamados abertos pela Marina", 3.2)
    g.fim()
    voltar()
    sair()


def s3():
    """Administrador: SLA, notificação e atendimento (RN-008, RN-003, RN-004, RN-005, RN-017, RN-011, RN-006)."""
    g = Gravacao("s3")
    g.passo("Login como administrador", 0.6)
    entrar("admin")
    time.sleep(1.0)
    g.regra("RN-008", "Painel alerta o chamado crítico #5 sem atendimento", 2.6)
    tocar("id:llSla")
    esperar("Fora do SLA")
    time.sleep(2.6)
    voltar(1, 1.0)
    g.passo("Sino › Notificações")
    tocar("desc:Notificações")
    esperar("Novo chamado #9")
    g.regra("RN-003", "O chamado #9 da Marina chegou como notificação", 2.6)
    tocar("text:Novo chamado #9")
    esperar("Solicitante")
    time.sleep(1.4)
    g.passo("Chamado #9 › Atender")
    tocar("id:btAtender")
    esperar("Salvar atendimento")
    time.sleep(1.0)
    g.regra("RN-004", "Atribuir o técnico Rafael Lima", no_toque=True)
    tocar("id:tvTecnico")
    time.sleep(0.9)
    tocar("text:Rafael Lima")
    time.sleep(1.2)
    campo("etComentario", "Estou verificando o roteador da sua sala.")
    time.sleep(0.6)
    g.regra("RN-005", "A atualização vira comentário e avisa a solicitante", no_toque=True)
    tocar("id:btSalvar")
    esperar("Solicitante", 8)
    time.sleep(3.0)
    rolar("down", 1300)
    time.sleep(0.8)
    g.regra("RN-017", "Técnico, status e comentário registrados no histórico", 3.0)
    rolar("up", 1800)
    time.sleep(0.8)
    g.passo("Resolver › Confirmar")
    tocar("id:btResolver")
    time.sleep(1.4)
    tocar("text:Resolver")
    time.sleep(1.2)
    g.regra("RN-011", "Data e hora exatas da resolução registradas", 2.4)
    g.regra("RN-006", "A solicitante é notificada da resolução", 2.4)
    g.fim()
    voltar(2)
    sair()


def s4():
    """Solicitante recebe as notificações e ajusta preferências (RN-006, RN-005, RN-007)."""
    g = Gravacao("s4")
    g.passo("Login como Marina: o sino mostra as novidades", 0.6)
    entrar("comum")
    time.sleep(1.6)
    tocar("desc:Notificações")
    esperar("Chamado #9 resolvido")
    time.sleep(0.8)
    g.regra("RN-006", "Aviso de chamado resolvido", 2.0)
    g.regra("RN-005", "Aviso do comentário do técnico", 2.0)
    g.passo("Toca na notificação › abre o chamado")
    tocar("text:Chamado #9 resolvido")
    esperar("Solicitante")
    time.sleep(1.2)
    rolar("down", 700)
    time.sleep(1.0)
    g.passo("Avalia o atendimento com 5 estrelas")
    tocar("desc:5 de 5 estrelas")
    time.sleep(2.6)
    voltar(1, 0.8)
    g.passo("Notificações › Preferências de notificação")
    tocar("id:btPreferencias")
    esperar("Tipos de notificação")
    time.sleep(1.2)
    g.regra("RN-007", "Desligar “Novos comentários”: esse tipo deixa de ser enviado", no_toque=True)
    tocar_interruptor("Novos comentários")
    time.sleep(3.0)
    g.fim()
    voltar(2)
    sair()


def s5():
    """Equipamentos (RN-013, RN-012)."""
    g = Gravacao("s5")
    g.passo("Login como administrador", 0.6)
    entrar("admin")
    time.sleep(1.0)
    g.passo("Início › Equipamentos › Novo equipamento")
    tocar("text:Equipamentos")
    esperar("PAT-0001")
    time.sleep(1.2)
    tocar("text:Novo equipamento")
    esperar("Número de patrimônio")
    time.sleep(0.8)
    campo("etPatrimonio", "PAT-0001")
    campo("etMarca", "Dell")
    campo("etModelo", "Latitude 7450")
    campo("etLocal", "Sala 202 - Compras")
    time.sleep(0.6)
    g.regra("RN-013", "PAT-0001 já pertence a outro equipamento", no_toque=True)
    tocar("id:btSalvar")
    time.sleep(3.0)
    g.passo("Corrige para PAT-0021 e cadastra")
    campo("etPatrimonio", "PAT-0021", limpar=True)
    time.sleep(0.5)
    tocar("id:btSalvar")
    esperar("PAT-0021", 8)
    time.sleep(2.6)
    voltar(1, 1.0)
    g.passo("Abre o HP EliteDesk 800 (responsável: Carlos)")
    tocar("text:HP EliteDesk 800")
    esperar("PAT-0002")
    time.sleep(1.6)
    g.regra("RN-012", "Dar baixa remove o responsável e marca Baixado", no_toque=True)
    tocar("id:btBaixa")
    time.sleep(1.6)
    tocar("text:Dar baixa")
    time.sleep(2.8)
    rolar("down", 1300)
    time.sleep(2.6)
    g.fim()


def s6():
    """Usuários (RN-015) — continua logado como administrador."""
    voltar(2, 0.8)
    g = Gravacao("s6")
    g.passo("Início › Usuários › a própria conta", 0.4)
    tocar("text:Usuários")
    esperar("Admin Domine (você)")
    time.sleep(1.2)
    tocar("text:Admin Domine (você)")
    esperar("Editar usuário")
    time.sleep(1.0)
    rolar("down", 1200)
    time.sleep(0.8)
    g.regra("RN-015", "Tentar desativar a própria conta é bloqueado", no_toque=True)
    tocar("id:btDesativar")
    time.sleep(1.4)
    tocar("text:Desativar usuário")
    time.sleep(3.2)
    g.fim()


def s7():
    """Base de conhecimento (RN-019) — continua como administrador."""
    voltar(2, 0.8)
    g = Gravacao("s7")
    g.passo("Início › Base de conhecimento", 0.4)
    tocar("text:Base")
    esperar("artigos", 8)
    time.sleep(1.2)
    g.passo("Abre o artigo mais lido")
    tocar("text:Internet lenta — checklist antes de abrir chamado")
    esperar("visualizações")
    g.regra("RN-019", "Abrir o artigo soma uma visualização", 2.4)
    rolar("down", 900)
    time.sleep(0.8)
    g.passo("Sim, foi útil › o voto é contado à parte")
    tocar("id:btUtil")
    time.sleep(2.6)
    rolar("up", 1400)
    time.sleep(1.8)
    voltar(1, 0.8)
    g.passo("Abre de novo: +1 visualização, mesmo número de úteis")
    tocar("text:Internet lenta — checklist antes de abrir chamado")
    esperar("visualizações")
    time.sleep(2.2)
    rolar("down", 900)
    time.sleep(0.6)
    g.regra("RN-019", "Um voto útil por pessoa", no_toque=True)
    tocar("id:btUtil")
    time.sleep(3.0)
    g.fim()
    voltar(2)
    sair()


def s8():
    """Sessões e exclusão de conta (RN-018, RN-016, RN-020)."""
    g = Gravacao("s8")
    g.passo("Login como Marina › Minha conta › Segurança", 0.6)
    entrar("comum")
    time.sleep(0.8)
    tocar("desc:Minha conta")
    esperar("Segurança")
    time.sleep(0.8)
    tocar("text:Segurança")
    esperar("Alterar senha")
    time.sleep(0.8)
    rolar("down", 1300)
    time.sleep(1.2)
    g.regra("RN-018", "Encerrar a sessão do Chrome invalida aquele token", no_toque=True)
    tocar("text:Encerrar")
    time.sleep(1.6)
    tocar("text:Encerrar")
    time.sleep(3.0)
    voltar(1, 0.8)
    g.passo("Privacidade e dados › Excluir minha conta")
    tocar("text:Privacidade e dados")
    esperar("Excluir minha conta")
    time.sleep(0.8)
    tocar("text:Excluir minha conta")
    esperar("Esta ação é definitiva")
    time.sleep(1.6)
    g.regra("RN-016", "Sem confirmar, a exclusão não acontece", no_toque=True)
    tocar("id:btExcluir")
    time.sleep(1.4)
    tocar("text:Excluir conta")
    time.sleep(2.8)
    tocar("id:cbConfirmo")
    campo("etSenha", "errada99")
    g.regra("RN-016", "Com a senha errada, também não", no_toque=True)
    tocar("id:btExcluir")
    time.sleep(1.4)
    tocar("text:Excluir conta")
    time.sleep(2.8)
    g.passo("Senha correta › conta excluída")
    campo("etSenha", "senha123", limpar=True)
    tocar("id:btExcluir")
    time.sleep(1.4)
    tocar("text:Excluir conta")
    esperar("Entrar no Domine", 10)
    g.regra("RN-020", "Dados pessoais anonimizados e sessão encerrada", 3.0)
    g.passo("Admin confere: o histórico do chamado #1 continua lá")
    entrar("admin")
    time.sleep(0.8)
    tocar("text:Chamados")
    esperar("chamados")
    time.sleep(1.0)
    tocar("text:Notebook não conecta no Wi-Fi corporativo")
    esperar("Solicitante")
    g.regra("RN-020", "Solicitante virou “Usuário anonimizado 3”; histórico preservado", 2.6)
    rolar("down", 1300)
    time.sleep(2.4)
    g.fim()


SEGMENTOS = {"s1": s1, "s2": s2, "s3": s3, "s4": s4, "s5": s5, "s6": s6, "s7": s7, "s8": s8}

if __name__ == "__main__":
    alvo = sys.argv[1]
    if alvo == "sair":
        sair()
        sys.exit(0)
    for nome in (SEGMENTOS if alvo == "todos" else alvo.split(",")):
        SEGMENTOS[nome]()
