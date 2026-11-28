"""Extrai um quadro de cada regra (1,4 s depois da marca) para conferir o vídeo. uso: verificar.py s1 s2 ..."""
import json, subprocess, sys
from pathlib import Path
AQUI = Path(__file__).parent
saida = Path(sys.argv[1]); saida.mkdir(parents=True, exist_ok=True)
for seg in sys.argv[2:]:
    d = json.loads((AQUI / "dados" / f"{seg}.json").read_text())
    quadros = []
    for i, m in enumerate(x for x in d["marcas"] if x["tipo"] == "regra"):
        q = saida / f"{seg}_{i}_{m['rn']}.png"
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-ss", f"{m['t'] + 1.4:.2f}", "-i",
                        str(AQUI / "assets/telas" / f"{seg}.mp4"), "-frames:v", "1", "-vf", "scale=300:-1", str(q)], check=True)
        quadros.append(str(q))
    subprocess.run(["magick", *quadros, "+append", str(saida / f"{seg}_regras.png")], check=True)
    print(saida / f"{seg}_regras.png", [m["rn"] for m in d["marcas"] if m["tipo"] == "regra"])
