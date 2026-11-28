"""Controle do emulador para os testes e a gravação.

uso:
  ui.py tap id:btEntrar | tap text:Entrar | tap desc:Voltar | tap 540,1200
  ui.py type "texto"            (digita no campo focado)
  ui.py find text:Algo          (imprime o centro)
  ui.py scroll down|up
  ui.py back | wait-text "Texto" [segundos]
"""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

import os
import shutil

# adb: variável ADB, depois $ANDROID_HOME/platform-tools, depois o PATH.
ADB = os.environ.get("ADB") or (
    os.path.join(os.environ["ANDROID_HOME"], "platform-tools", "adb") if "ANDROID_HOME" in os.environ
    else shutil.which("adb") or "adb")
PKG = "br.com.domine.app"
ZONA_BARRA = 2040  # px: abaixo disso fica a barra flutuante (tela de 2400 px)


def adb(*args, capture=True):
    return subprocess.run([ADB, *args], capture_output=capture, text=True).stdout


def dump():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    xml = adb("exec-out", "cat", "/sdcard/ui.xml")
    return ET.fromstring(xml[xml.index("<"):])


def centro(no):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", no.get("bounds")))
    return (x1 + x2) // 2, (y1 + y2) // 2


def achar(alvo, raiz=None):
    raiz = raiz if raiz is not None else dump()
    tipo, valor = alvo.split(":", 1)
    for no in raiz.iter("node"):
        if tipo == "id" and no.get("resource-id") == f"{PKG}:id/{valor}":
            return centro(no)
        if tipo == "text" and no.get("text") == valor:
            return centro(no)
        if tipo == "has" and valor.lower() in (no.get("text") or "").lower():
            return centro(no)
        if tipo == "desc" and no.get("content-desc") == valor:
            return centro(no)
    return None


def teclado_visivel():
    return "mInputShown=true" in adb("shell", "dumpsys", "input_method")


def ocultar_teclado():
    """Esconde o teclado só se ele estiver aberto: com o teclado na tela, BACK apenas o fecha."""
    if teclado_visivel():
        adb("shell", "input", "keyevent", "4")
        time.sleep(0.5)


def tocar(alvo):
    if re.fullmatch(r"\d+,\d+", alvo):
        x, y = map(int, alvo.split(","))
    else:
        ponto = None
        for tentativa in range(14):
            ponto = achar(alvo)
            if ponto:
                break
            if tentativa >= 2:  # não está visível: rola para baixo e, se não achar, para cima
                ocultar_teclado()  # com o teclado aberto, o gesto viraria digitação por deslize
                if tentativa < 7:
                    adb("shell", "input", "swipe", "540", "1700", "540", "1000", "300")
                else:
                    adb("shell", "input", "swipe", "540", "700", "540", "1700", "300")
            time.sleep(0.6)
        if not ponto:
            sys.exit(f"não achei {alvo}")
        # A barra de navegação flutua sobre o conteúdo: se o alvo estiver atrás dela, rola mais um pouco.
        if ponto[1] > ZONA_BARRA and not alvo.startswith(("text:Início", "text:Chamados", "text:Base", "text:Conta", "desc:Novo chamado")):
            ocultar_teclado()
            adb("shell", "input", "swipe", "540", "1500", "540", str(1500 - (ponto[1] - 1400)), "400")
            time.sleep(0.7)
            ponto = achar(alvo) or ponto
        x, y = ponto
    adb("shell", "input", "tap", str(x), str(y))


def digitar(texto):
    # input text não aceita espaço literal nem acentos: espaço vira %s; acento é digitado por partes
    seguro = texto.replace(" ", "%s").replace("'", "\\'").replace("(", "\\(").replace(")", "\\)")
    adb("shell", "input", "text", seguro)


def limpar_campo():
    """Apaga o texto do campo focado (Ctrl+A e Delete)."""
    adb("shell", "input", "keycombination", "113", "29")
    adb("shell", "input", "keyevent", "67")


def tocar_interruptor(texto):
    """Toca no interruptor da linha que tem esse texto (fica à direita, na mesma altura)."""
    raiz = dump()
    for no in raiz.iter("node"):
        if no.get("text") == texto:
            _, y = centro(no)
            adb("shell", "input", "tap", "930", str(y + 18))
            return
    sys.exit(f"não achei {texto}")


def esperar(texto, segundos=8):
    limite = time.time() + segundos
    while time.time() < limite:
        if achar(f"has:{texto}"):
            return True
        time.sleep(0.4)
    raise SystemExit(f"tempo esgotado esperando {texto}")


def main():
    cmd = sys.argv[1]
    if cmd == "tap":
        tocar(sys.argv[2])
    elif cmd == "type":
        digitar(sys.argv[2])
    elif cmd == "find":
        print(achar(sys.argv[2]))
    elif cmd == "scroll":
        rolar(sys.argv[2])
    elif cmd == "back":
        adb("shell", "input", "keyevent", "4")
    elif cmd == "wait-text":
        esperar(sys.argv[2], float(sys.argv[3] if len(sys.argv) > 3 else 8))


def rolar(direcao, distancia=1000):
    ocultar_teclado()
    meio = 1300
    if direcao == "down":
        adb("shell", "input", "swipe", "540", str(meio + distancia // 2), "540", str(meio - distancia // 2), "500")
    else:
        adb("shell", "input", "swipe", "540", str(meio - distancia // 2), "540", str(meio + distancia // 2), "500")


if __name__ == "__main__":
    main()
