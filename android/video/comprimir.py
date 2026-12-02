"""Enxuga as gravações do emulador para o vídeo.

As gravações têm longos trechos de tela parada (a automação esperando o próximo passo).
Cada trecho parado mantém o primeiro instante em velocidade normal e o resto passa acelerado,
mas as janelas de cada passo e de cada regra de negócio ficam sempre em 1x para dar tempo de ler.
Saída: assets/telas/<seg>.mp4 (30 fps) e dados/<seg>.json com as marcas no novo tempo.

uso: python3 comprimir.py <pasta-das-gravacoes> s1 s2 ...
"""
import json
import re
import subprocess
import sys
from pathlib import Path

AQUI = Path(__file__).parent
ACELERADO = 5.0          # velocidade dos trechos parados
MOVIMENTO = 1.35         # rolagens, digitação e transições fora das janelas das regras
MANTER_PARADO = 0.9      # segundos de cada pausa que ficam em 1x
JANELA_REGRA = (0.3, 3.4)
JANELA_PASSO = (0.2, 1.2)


def congelados(video: Path):
    saida = subprocess.run(
        ["ffmpeg", "-hide_banner", "-i", str(video), "-vf", "freezedetect=n=0.003:d=0.8", "-map", "0:v",
         "-f", "null", "-"], capture_output=True, text=True).stderr
    inicios = [float(x) for x in re.findall(r"freeze_start: ([\d.]+)", saida)]
    fins = [float(x) for x in re.findall(r"freeze_end: ([\d.]+)", saida)]
    return list(zip(inicios, fins))


def pedacos(duracao, parados, marcas):
    protegidos = []
    for m in marcas:
        antes, depois = JANELA_REGRA if m["tipo"] == "regra" else JANELA_PASSO
        protegidos.append((m["t"] - antes, m["t"] + depois))

    # Instante a instante (passo de 0,05 s): 1x nas janelas protegidas, acelerado no resto.
    passo = 0.05
    velocidades = []
    t = 0.0
    while t < duracao:
        protegido = any(a <= t < b for a, b in protegidos)
        parado = any(a + MANTER_PARADO <= t < b for a, b in parados)
        if protegido:
            velocidades.append(1.0)
        elif parado:
            velocidades.append(ACELERADO)
        else:
            velocidades.append(MOVIMENTO)
        t += passo

    # Junta instantes vizinhos com a mesma velocidade.
    resultado = []
    inicio = 0.0
    for i in range(1, len(velocidades) + 1):
        if i == len(velocidades) or velocidades[i] != velocidades[i - 1]:
            fim = min(i * passo, duracao)
            resultado.append((inicio, fim, velocidades[i - 1]))
            inicio = fim
    return [p for p in resultado if p[1] - p[0] > 0.01]


def remapear(t, partes):
    novo = 0.0
    for a, b, v in partes:
        if t <= a:
            break
        novo += (min(t, b) - a) / v
    return round(novo, 2)


def taxa_constante(origem: Path) -> Path:
    """O screenrecord grava com taxa variável; cortar nela desalinha o tempo. Converte para 30 fps antes."""
    cfr = origem.with_name(origem.stem + ".cfr.mp4")
    subprocess.run(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-i", str(origem), "-vf", "fps=30",
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "14", "-pix_fmt", "yuv420p", str(cfr)], check=True)
    return cfr


def comprimir(pasta: Path, seg: str):
    origem = taxa_constante(pasta / f"{seg}.mp4")
    info = json.loads((pasta / f"{seg}.json").read_text())
    duracao_cfr = float(subprocess.run(
        ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(origem)],
        capture_output=True, text=True).stdout)
    info["duracao"] = duracao_cfr
    partes = pedacos(info["duracao"], congelados(origem), info["marcas"])

    filtros, rotulos = [], []
    for i, (a, b, v) in enumerate(partes):
        filtros.append(f"[0:v]trim=start={a:.3f}:end={b:.3f},setpts=(PTS-STARTPTS)/{v},fps=30[p{i}]")
        rotulos.append(f"[p{i}]")
    # O screenrecord para de gravar quando a tela fica parada: segura o último quadro por 3,5 s.
    filtros.append("".join(rotulos) + f"concat=n={len(partes)}:v=1:a=0[junto]")
    filtros.append("[junto]tpad=stop_mode=clone:stop_duration=3.5[saida]")
    destino = AQUI / "assets" / "telas" / f"{seg}.mp4"
    destino.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        ["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-i", str(origem),
         "-filter_complex", ";".join(filtros), "-map", "[saida]",
         "-c:v", "libx264", "-preset", "medium", "-crf", "19", "-pix_fmt", "yuv420p",
         "-movflags", "+faststart", str(destino)], check=True)

    duracao = float(subprocess.run(
        ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(destino)],
        capture_output=True, text=True).stdout)
    # Marca que caiu depois do último quadro gravado entra no trecho congelado, com tempo de leitura.
    marcas = [{**m, "t": min(remapear(m["t"], partes), round(duracao - 3.0, 2))} for m in info["marcas"]]
    dados = AQUI / "dados"
    dados.mkdir(exist_ok=True)
    (dados / f"{seg}.json").write_text(
        json.dumps({"segmento": seg, "duracao": round(duracao, 2), "marcas": marcas}, ensure_ascii=False, indent=2),
        encoding="utf-8")
    print(f"{seg}: {info['duracao']:.1f}s -> {duracao:.1f}s")


if __name__ == "__main__":
    pasta = Path(sys.argv[1])
    for seg in sys.argv[2:]:
        comprimir(pasta, seg)
