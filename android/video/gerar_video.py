"""Gera o index.html (composição HyperFrames) do vídeo de navegação do app Domine.

Lê dados/<seg>.json (marcas de passo e de regra já no tempo dos vídeos enxutos de assets/telas)
e monta: abertura, 8 capítulos (celular com a gravação + registro do caminho e das regras)
e o fechamento com as 20 regras. Identidade visual em DESIGN.md.

uso: python3 gerar_video.py
"""
import html
import json
import math
from pathlib import Path

AQUI = Path(__file__).parent

CAPITULOS = [
    ("s1", "Acesso e cadastro", "O cadastro só termina com o aceite do Termo de Uso", "Visitante"),
    ("s2", "Abrir um chamado", "A usuária relata o problema a partir do próprio equipamento", "Usuária comum · Marina"),
    ("s3", "Atendimento", "Do alerta de SLA à resolução do chamado", "Administrador"),
    ("s4", "Retorno à solicitante", "Notificações, avaliação e preferências", "Usuária comum · Marina"),
    ("s5", "Inventário", "Patrimônio único e baixa de equipamento", "Administrador"),
    ("s6", "Gestão de usuários", "O administrador não desativa a própria conta", "Administrador"),
    ("s7", "Base de conhecimento", "Visualizações e votos úteis contados à parte", "Administrador"),
    ("s8", "Segurança e LGPD", "Sessões revogáveis e exclusão com anonimização", "Usuária comum · Marina"),
]

RESUMO_REGRAS = {
    "RN-001": "Aceite do Termo de Uso", "RN-002": "Data e hora do aceite", "RN-003": "Novo chamado notifica",
    "RN-004": "Técnico é notificado", "RN-005": "Comentário notifica", "RN-006": "Resolução notifica",
    "RN-007": "Preferências respeitadas", "RN-008": "Alerta de SLA", "RN-009": "Só os próprios chamados",
    "RN-010": "Ações só do admin", "RN-011": "Data da resolução", "RN-012": "Baixa de equipamento",
    "RN-013": "Patrimônio único", "RN-014": "E-mail único", "RN-015": "Admin não se desativa",
    "RN-016": "Exclusão com senha", "RN-017": "Histórico do chamado", "RN-018": "Sessão revogada",
    "RN-019": "Visualizações e úteis", "RN-020": "Anonimização",
}

INTRO = 5.6      # abertura
CABECA = 1.1     # o cabeçalho do capítulo entra antes do vídeo
CAUDA = 0.8      # respiro depois do vídeo
FECHO = 8.5      # fechamento

ALTURA_PASSO = 60
ALTURA_REGRA = 190
JANELA_LOG = 540

SETA = ('<svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="2" '
        'stroke-linecap="round" stroke-linejoin="round"><path d="M9 6c0 0 6 4.42 6 6s-6 6-6 6"/></svg>')
CHECK = ('<svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2.2" '
         'stroke-linecap="round" stroke-linejoin="round"><path d="M5 14l3.5 3.5L19 6.5"/></svg>')


def esc(texto: str) -> str:
    return html.escape(texto, quote=True)


def montar():
    dados = {seg: json.loads((AQUI / "dados" / f"{seg}.json").read_text()) for seg, *_ in CAPITULOS}

    js = []
    t = INTRO
    caps_html = []
    videos_html = []
    vistas = []  # ordem em que cada regra aparece pela primeira vez
    for i, (seg, titulo, subtitulo, ator) in enumerate(CAPITULOS, start=1):
        info = dados[seg]
        inicio = t
        v_inicio = inicio + CABECA
        v_fim = v_inicio + info["duracao"]
        fim = v_fim + CAUDA
        t = fim

        videos_html.append(
            f'<video id="v{i}" class="tela" data-start="{v_inicio:.2f}" data-duration="{info["duracao"]:.2f}" '
            f'data-track-index="0" src="assets/telas/{seg}.mp4" muted playsinline></video>')

        linhas = []
        altura = 0
        anteriores = []
        deslocamento = 0
        for j, m in enumerate(info["marcas"]):
            rid = f"c{i}r{j}"
            quando = v_inicio + m["t"]
            if m["tipo"] == "passo":
                linhas.append(f'<div class="row passo" id="{rid}"><span class="seta">{SETA}</span>'
                              f'<span class="txt">{esc(m["texto"])}</span></div>')
                altura += ALTURA_PASSO
                js.append(f'tl.from("#{rid}",{{opacity:0,x:-28,duration:.42,ease:"power3.out"}},{quando:.2f});')
            else:
                linhas.append(
                    f'<div class="row regra" id="{rid}"><div class="cab"><span class="rn">{m["rn"]}</span>'
                    f'<span class="lbl">Regra de negócio</span></div>'
                    f'<div class="texto">{esc(m["texto"])}</div>'
                    f'<div class="nota">{CHECK}<span>{esc(m.get("nota", ""))}</span></div></div>')
                altura += ALTURA_REGRA
                js.append(f'tl.from("#{rid}",{{opacity:0,y:34,scale:.97,duration:.5,ease:"expo.out"}},{quando:.2f});')
                js.append(f'tl.from("#{rid} .rn",{{scale:.55,duration:.45,ease:"back.out(2.2)"}},{quando + .08:.2f});')
                js.append(f'tl.from("#{rid} .nota",{{opacity:0,x:-14,duration:.4,ease:"power2.out"}},{quando + .35:.2f});')
                if m["rn"] not in vistas:
                    vistas.append(m["rn"])
                    n = int(m["rn"][-2:])
                    k = len(vistas)
                    js.append(f'tl.set("#pill{n}",{{backgroundImage:"linear-gradient(180deg, #3B82F6, #1D4ED8)",'
                              f'borderColor:"#60A5FA",color:"#FFFFFF"}},{quando + .2:.2f});')
                    js.append(f'tl.fromTo("#pill{n}",{{scale:1.45}},{{scale:1,duration:.5,ease:"back.out(2.4)",'
                              f'immediateRender:false}},{quando + .2:.2f});')
                    js.append(f'tl.set("#cnt{k - 1}",{{opacity:0}},{quando + .2:.2f});')
                    js.append(f'tl.set("#cnt{k}",{{opacity:1}},{quando + .2:.2f});')
            if anteriores:
                js.append(f'tl.to([{",".join(chr(34) + "#" + a + chr(34) for a in anteriores)}],'
                          f'{{opacity:.38,duration:.35,ease:"power1.out"}},{quando:.2f});')
            anteriores = [rid]
            novo = max(0, altura - JANELA_LOG)
            if novo != deslocamento:
                deslocamento = novo
                js.append(f'tl.to("#c{i}log",{{y:{-novo},duration:.55,ease:"power2.inOut"}},{quando - .05:.2f});')

        caps_html.append(f"""
      <section class="cap" id="cap{i}">
        <div class="eyebrow"><span class="num">Capítulo {i:02d} / {len(CAPITULOS):02d}</span><span class="ator">{esc(ator)}</span></div>
        <h2 class="titulo">{esc(titulo)}</h2>
        <p class="subtitulo">{esc(subtitulo)}</p>
        <div class="janela"><div class="log" id="c{i}log">{''.join(linhas)}</div></div>
      </section>""")

        # Transição de capítulo: o painel entra empurrado da direita e sai para a esquerda.
        js.append(f'tl.fromTo("#cap{i}",{{opacity:0,x:80,filter:"blur(10px)"}},'
                  f'{{opacity:1,x:0,filter:"blur(0px)",duration:.6,ease:"power3.out"}},{inicio:.2f});')
        js.append(f'tl.from("#cap{i} .eyebrow",{{opacity:0,y:14,duration:.4,ease:"power2.out"}},{inicio + .15:.2f});')
        js.append(f'tl.from("#cap{i} .titulo",{{opacity:0,y:30,duration:.6,ease:"expo.out"}},{inicio + .25:.2f});')
        js.append(f'tl.from("#cap{i} .subtitulo",{{opacity:0,y:16,duration:.5,ease:"sine.out"}},{inicio + .4:.2f});')
        js.append(f'tl.to("#cap{i}",{{opacity:0,x:-80,filter:"blur(10px)",duration:.45,ease:"power2.in"}},{fim - .1:.2f});')
        # Tela do celular: escurece entre um vídeo e outro.
        js.append(f'tl.to("#dip",{{opacity:0,duration:.35,ease:"power1.out"}},{v_inicio:.2f});')
        js.append(f'tl.to("#dip",{{opacity:1,duration:.3,ease:"power1.in"}},{v_fim - .3:.2f});')
        js.append(f'tl.to("#etapa{i}",{{opacity:1,borderColor:"#60A5FA",color:"#FFFFFF",duration:.3}},{inicio:.2f});')
        js.append(f'tl.to("#etapa{i}",{{opacity:.6,borderColor:"rgba(110,231,183,.35)",color:"#6EE7B7",duration:.3}},{fim:.2f});')

    fecho = t
    total = fecho + FECHO

    pills = "".join(f'<span class="pill" id="pill{n}">{n:02d}</span>' for n in range(1, 21))
    contadores = "".join(f'<span class="cnt" id="cnt{k}">{k:02d}</span>' for k in range(0, 21))
    etapas = "".join(f'<span class="etapa" id="etapa{i}">{i:02d}</span>' for i in range(1, len(CAPITULOS) + 1))
    cartoes = "".join(
        f'<div class="card"><span class="ok">{CHECK}</span><span class="cod">{rn}</span>'
        f'<span class="res">{esc(txt)}</span></div>' for rn, txt in RESUMO_REGRAS.items())

    respiros = math.ceil(total / 5) - 1
    if respiros % 2 == 0:
        respiros += 1  # yoyo termina no estado de partida
    js_intro = f"""
      // ===== Ambiente =====
      tl.fromTo("#glow",{{scale:1,opacity:.75}},{{scale:1.14,opacity:1,duration:5,ease:"sine.inOut",yoyo:true,repeat:{respiros}}},0);
      tl.fromTo("#ghost",{{x:0}},{{x:-220,duration:{total:.2f},ease:"none"}},0);
      // ===== Abertura =====
      tl.from("#intro .logo",{{opacity:0,y:28,duration:.7,ease:"power3.out"}},.25);
      tl.from("#intro h1",{{opacity:0,y:44,filter:"blur(10px)",duration:.85,ease:"expo.out"}},.55);
      tl.from("#intro .sub",{{opacity:0,y:20,duration:.6,ease:"power2.out"}},1.0);
      tl.from("#intro .chip",{{opacity:0,y:18,duration:.45,stagger:.09,ease:"back.out(1.7)"}},1.35);
      tl.to("#intro",{{opacity:0,scale:.96,filter:"blur(16px)",duration:.6,ease:"power2.in"}},{INTRO - .65:.2f});
      // ===== Palco =====
      tl.from("#phone",{{opacity:0,y:140,rotation:-2,duration:1,ease:"power3.out"}},{INTRO - .45:.2f});
      tl.set("#dip",{{opacity:1}},{INTRO - .5:.2f});
      tl.from("#marca",{{opacity:0,y:-16,duration:.5,ease:"power2.out"}},{INTRO - .2:.2f});
      tl.from("#tracker",{{opacity:0,y:30,duration:.6,ease:"power3.out"}},{INTRO:.2f});
      tl.from("#etapas",{{opacity:0,x:-20,duration:.5,ease:"power2.out"}},{INTRO + .1:.2f});
      """
    js_fecho = f"""
      // ===== Fechamento =====
      tl.to("#palco",{{opacity:0,scale:.97,filter:"blur(16px)",duration:.6,ease:"power2.in"}},{fecho - .1:.2f});
      tl.from("#outro",{{opacity:0,duration:.4,ease:"power1.out"}},{fecho + .1:.2f});
      tl.from("#outro .selo",{{opacity:0,scale:.6,duration:.6,ease:"back.out(2)"}},{fecho + .25:.2f});
      tl.from("#outro h2",{{opacity:0,y:40,filter:"blur(8px)",duration:.75,ease:"expo.out"}},{fecho + .4:.2f});
      tl.from("#outro .card",{{opacity:0,y:26,scale:.92,duration:.45,stagger:.045,ease:"power3.out"}},{fecho + .85:.2f});
      tl.from("#outro .rodape",{{opacity:0,y:18,duration:.6,ease:"sine.out"}},{fecho + 2.2:.2f});
      tl.to("#outro",{{opacity:0,duration:.9,ease:"power1.in"}},{total - 1.0:.2f});
"""

    pagina = MODELO
    trocas = {
        "{{TOTAL}}": f"{total:.2f}",
        "{{VIDEOS}}": "\n        ".join(videos_html),
        "{{CAPITULOS}}": "".join(caps_html),
        "{{PILLS}}": pills,
        "{{CONTADORES}}": contadores,
        "{{ETAPAS}}": etapas,
        "{{CARTOES}}": cartoes,
        "{{JS}}": js_intro + "\n      ".join(js) + js_fecho,
    }
    for chave, valor in trocas.items():
        pagina = pagina.replace(chave, valor)
    (AQUI / "index.html").write_text(pagina, encoding="utf-8")
    print(f"index.html gerado: {total:.1f}s, {len(vistas)} regras distintas")


MODELO = """<!doctype html>
<html lang="pt-BR">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=1920, height=1080" />
    <title>Domine no Android</title>
    <script src="https://cdn.jsdelivr.net/npm/gsap@3.14.2/dist/gsap.min.js"></script>
    <style>
      * { margin: 0; padding: 0; box-sizing: border-box; }
      html, body { width: 1920px; height: 1080px; overflow: hidden; background: #0B0C0F; }
      #root { position: relative; width: 1920px; height: 1080px; overflow: hidden; background: #0B0C0F;
        font-family: "Inter", system-ui, sans-serif; color: #F2F2F2; }

      /* ---------- ambiente ---------- */
      #grade { position: absolute; inset: 0; opacity: .45;
        background-image: linear-gradient(#181818 1px, transparent 1px), linear-gradient(90deg, #181818 1px, transparent 1px);
        background-size: 80px 80px; background-position: -1px -1px; }
      #glow { position: absolute; left: 70px; top: 90px; width: 820px; height: 900px; border-radius: 50%;
        background: radial-gradient(closest-side, rgba(37,99,235,.34), rgba(37,99,235,.10) 55%, rgba(37,99,235,0) 100%); }
      #glow2 { position: absolute; right: -260px; top: -320px; width: 1100px; height: 900px; border-radius: 50%;
        background: radial-gradient(closest-side, rgba(59,130,246,.22), rgba(59,130,246,0) 100%); }
      #glow3 { position: absolute; left: 700px; bottom: -420px; width: 1000px; height: 800px; border-radius: 50%;
        background: radial-gradient(closest-side, rgba(56,189,248,.12), rgba(56,189,248,0) 100%); }
      #ghost { position: absolute; right: -120px; bottom: -150px; font-size: 300px; font-weight: 800; letter-spacing: -.04em;
        color: rgba(242,242,242,.022); white-space: nowrap; }

      /* ---------- abertura ---------- */
      #intro { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center;
        gap: 30px; padding: 120px; }
      #intro .logo { height: 92px; }
      #intro h1 { font-size: 118px; font-weight: 800; letter-spacing: -.035em; line-height: 1; color: #FFFFFF; }
      #intro h1 em { font-style: normal; color: #93C5FD; }
      #intro .sub { font-size: 32px; color: #BDBDBD; max-width: 1200px; text-align: center; line-height: 1.35; }
      #intro .chips { display: flex; gap: 14px; margin-top: 18px; }
      #intro .chip { font-size: 24px; font-weight: 600; padding: 12px 24px; border-radius: 999px;
        border: 1px solid rgba(255,255,255,.14); background: linear-gradient(180deg, rgba(255,255,255,.10), rgba(255,255,255,.03));
        backdrop-filter: blur(18px); color: #F2F2F2; }
      #intro .chip b { color: #93C5FD; font-weight: 700; }

      /* ---------- palco ---------- */
      #palco { position: absolute; inset: 0; }
      #phone { position: absolute; left: 254px; top: 70px; width: 436px; height: 940px; padding: 14px; border-radius: 64px;
        background: linear-gradient(160deg, #4A4E57 0%, #1C1E23 22%, #121317 60%, #3A3D45 100%);
        box-shadow: 0 50px 140px rgba(0,0,0,.6), 0 0 80px rgba(37,99,235,.18), inset 0 0 0 1px rgba(255,255,255,.18); }
      #phone::after { content: ""; position: absolute; inset: 6px; border-radius: 58px; border: 2px solid #050506; pointer-events: none; }
      #tela { position: relative; width: 408px; height: 912px; border-radius: 52px; overflow: hidden; background: #0B0C0F; }
      #tela video.tela { position: absolute; left: 0; top: 0; width: 408px; height: 907px; }
      #dip { position: absolute; inset: 0; background: #0D0D0D; opacity: 0; display: flex; align-items: center; justify-content: center; }
      #dip img { width: 86px; opacity: .55; }

      #etapas { position: absolute; left: 96px; top: 300px; display: flex; flex-direction: column; gap: 14px; }
      .etapa { width: 74px; height: 50px; border-radius: 999px; border: 1px solid rgba(255,255,255,.12);
        background: linear-gradient(180deg, rgba(255,255,255,.08), rgba(255,255,255,.02)); color: #8B949E;
        font-size: 20px; font-weight: 700; display: flex; align-items: center; justify-content: center; opacity: .55;
        font-variant-numeric: tabular-nums; }

      #marca { position: absolute; left: 860px; top: 64px; display: flex; align-items: center; gap: 18px; }
      #marca img { height: 34px; }
      #marca span { font-size: 20px; color: #8B949E; font-weight: 500; padding-left: 18px; border-left: 1px solid #3D3A39; }

      .cap { position: absolute; left: 860px; top: 140px; width: 960px; height: 740px; }
      .eyebrow { display: flex; gap: 16px; align-items: center; font-size: 19px; font-weight: 600; letter-spacing: .1em;
        text-transform: uppercase; color: #8B949E; }
      .eyebrow .ator { letter-spacing: .02em; text-transform: none; font-size: 20px; color: #BFDBFE; padding: 7px 16px;
        border-radius: 999px; border: 1px solid rgba(96,165,250,.45);
        background: linear-gradient(180deg, rgba(59,130,246,.26), rgba(37,99,235,.10)); backdrop-filter: blur(16px); }
      .titulo { margin-top: 18px; font-size: 66px; font-weight: 800; letter-spacing: -.03em; line-height: 1.02; color: #FFFFFF; }
      .subtitulo { margin-top: 12px; font-size: 27px; color: #BDBDBD; line-height: 1.3; max-width: 900px; }
      .janela { position: absolute; left: 0; top: 160px; width: 960px; height: 576px; overflow: hidden;
        -webkit-mask-image: linear-gradient(to bottom, transparent 0, transparent 22px, #000 52px); mask-image: linear-gradient(to bottom, transparent 0, transparent 22px, #000 52px); }
      .log { position: absolute; left: 0; top: 36px; width: 960px; }
      .row { width: 960px; }
      .row.passo { height: 60px; display: flex; align-items: center; gap: 12px; font-size: 25px; color: #F2F2F2; }
      .row.passo .seta { color: #3B82F6; display: flex; }
      .row.passo .txt { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 900px; }
      .row.regra { height: 174px; margin: 6px 0 10px; padding: 18px 26px; border-radius: 26px;
        background: linear-gradient(180deg, rgba(255,255,255,.10), rgba(255,255,255,.03));
        border: 1px solid rgba(255,255,255,.13); backdrop-filter: blur(22px);
        box-shadow: inset 0 1px 0 rgba(255,255,255,.10), 0 20px 50px rgba(0,0,0,.25);
        display: flex; flex-direction: column; gap: 8px; }
      .row.regra .cab { display: flex; align-items: center; gap: 14px; }
      .row.regra .rn { font-size: 19px; font-weight: 800; letter-spacing: .04em; color: #FFFFFF;
        background: linear-gradient(90deg, #3B82F6, #1D4ED8); box-shadow: 0 0 24px rgba(59,130,246,.45);
        padding: 6px 14px; border-radius: 999px; font-variant-numeric: tabular-nums; }
      .row.regra .lbl { font-size: 18px; color: #8B949E; font-weight: 600; letter-spacing: .08em; text-transform: uppercase; }
      .row.regra .texto { font-size: 24px; font-weight: 600; line-height: 1.22; color: #F2F2F2; max-width: 900px;
        overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
      .row.regra .nota { display: flex; align-items: center; gap: 10px; font-size: 21px; color: #6EE7B7; white-space: nowrap; }
      .row.regra .nota span { overflow: hidden; text-overflow: ellipsis; max-width: 860px; }

      #tracker { position: absolute; left: 860px; top: 912px; width: 960px; }
      #tracker .topo { display: flex; align-items: baseline; justify-content: space-between; }
      #tracker .rotulo { font-size: 18px; font-weight: 600; letter-spacing: .1em; text-transform: uppercase; color: #8B949E; }
      #tracker .placar { position: relative; width: 150px; height: 44px; font-size: 38px; font-weight: 800; color: #FFFFFF;
        font-variant-numeric: tabular-nums; text-align: right; }
      #tracker .placar .cnt { position: absolute; right: 68px; top: 0; opacity: 0; }
      #tracker .placar #cnt0 { opacity: 1; }
      #tracker .placar .total { position: absolute; right: 0; top: 0; color: #8B949E; }
      #tracker .pills { margin-top: 12px; display: flex; gap: 7px; }
      .pill { width: 41px; height: 36px; border-radius: 999px; border: 1px solid rgba(255,255,255,.12);
        background: linear-gradient(180deg, rgba(255,255,255,.07), rgba(255,255,255,.02)); color: #8B949E;
        font-size: 16px; font-weight: 700; display: flex; align-items: center; justify-content: center;
        font-variant-numeric: tabular-nums; }

      /* ---------- fechamento ---------- */
      #outro { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center;
        gap: 22px; padding: 60px 80px; }
      #outro .selo { width: 84px; height: 84px; border-radius: 50%; background: rgba(16,185,129,.14);
        border: 1px solid rgba(16,185,129,.45); color: #6EE7B7; display: flex; align-items: center; justify-content: center; }
      #outro .selo svg { width: 44px; height: 44px; }
      #outro h2 { font-size: 70px; font-weight: 800; letter-spacing: -.03em; color: #FFFFFF; text-align: center; line-height: 1.05; }
      #outro h2 em { font-style: normal; color: #93C5FD; }
      #outro .grade { display: grid; grid-template-columns: repeat(4, 400px); gap: 12px 14px; margin-top: 6px; }
      #outro .card { height: 60px; display: flex; align-items: center; gap: 12px; padding: 0 18px; border-radius: 999px;
        background: linear-gradient(180deg, rgba(255,255,255,.09), rgba(255,255,255,.03));
        border: 1px solid rgba(255,255,255,.12); backdrop-filter: blur(18px); }
      #outro .card .ok { color: #6EE7B7; display: flex; }
      #outro .card .cod { font-size: 18px; font-weight: 800; color: #93C5FD; font-variant-numeric: tabular-nums; white-space: nowrap; }
      #outro .card .res { font-size: 20px; color: #F2F2F2; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
      #outro .rodape { display: flex; align-items: center; gap: 22px; margin-top: 12px; font-size: 22px; color: #BDBDBD; }
      #outro .rodape img { height: 34px; }
      #outro .rodape span { padding-left: 22px; border-left: 1px solid #3D3A39; }
    </style>
  </head>
  <body>
    <div id="root" data-composition-id="main" data-start="0" data-duration="{{TOTAL}}" data-width="1920" data-height="1080">
      <div id="grade" data-layout-ignore></div>
      <div id="glow" data-layout-ignore></div>
      <div id="glow2" data-layout-ignore></div>
      <div id="glow3" data-layout-ignore></div>
      <div id="ghost" data-layout-ignore>domine domine</div>

      <div id="intro">
        <img class="logo" src="assets/brand/logo-completo-colorido.svg" alt="Domine" />
        <h1>Domine no <em>Android</em></h1>
        <p class="sub">O sistema de gestão de TI da web, agora como app: chamados, inventário, base de conhecimento e LGPD, com as regras de negócio do charter.</p>
        <div class="chips">
          <span class="chip"><b>29</b> telas ligadas</span>
          <span class="chip"><b>20</b> regras de negócio</span>
          <span class="chip">Kotlin + Material 3</span>
          <span class="chip">Gravado no emulador</span>
        </div>
      </div>

      <div id="palco">
        <div id="etapas">{{ETAPAS}}</div>
        <div id="phone">
          <div id="tela">
        {{VIDEOS}}
            <div id="dip"><img src="assets/brand/icone-degrade.svg" alt="" /></div>
          </div>
        </div>
        <div id="marca"><img src="assets/brand/logo-completo-colorido.svg" alt="Domine" /><span>App Android · Gestão de TI</span></div>
        {{CAPITULOS}}
        <div id="tracker">
          <div class="topo">
            <span class="rotulo">Regras de negócio demonstradas</span>
            <span class="placar">{{CONTADORES}}<span class="total">/20</span></span>
          </div>
          <div class="pills">{{PILLS}}</div>
        </div>
      </div>

      <div id="outro">
        <div class="selo"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 14l3.5 3.5L19 6.5"/></svg></div>
        <h2><em>20 de 20</em> regras de negócio navegadas no app</h2>
        <div class="grade">{{CARTOES}}</div>
        <div class="rodape"><img src="assets/brand/logo-completo-colorido.svg" alt="Domine" /><span>App Android · Projeto integrador de ADS · ExpoTech 2026</span></div>
      </div>
    </div>
    <script>
      window.__timelines = window.__timelines || {};
      const tl = gsap.timeline({ paused: true });
      {{JS}}
      window.__timelines["main"] = tl;
    </script>
  </body>
</html>
"""

if __name__ == "__main__":
    montar()
