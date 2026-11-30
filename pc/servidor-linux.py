#!/usr/bin/env python3
"""
DitaAíClaude (atalhos) - servidor do PC para Linux (Wayland e X11)

Mesmo protocolo do servidor original (Wi-Fi, porta 8790, anúncio UDP 8791),
mas sem pynput: injeta teclas pelo kernel via `ydotool` (funciona em janelas
Wayland nativas) e cai para `xdotool` quando só há XWayland.

O app Android v1 continua exatamente o mesmo: ele descobre o PC pela rede e
manda POST /acao com {id, tipo}.

Uso:
    ./iniciar-linux.sh          # instala o que falta e sobe
    python3 servidor-linux.py --teste   # não injeta, só registra

Requisitos (EndeavourOS/Arch):
    ydotool + serviço ydotoold ativo  (recomendado)
    ou xdotool                        (só janelas XWayland)
"""
import glob
import ipaddress
import json
import os
import shutil
import socket
import subprocess
import sys
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

VERSAO = "2-linux"
PASTA = os.path.dirname(os.path.abspath(__file__))
ARQ_CONFIG = os.path.join(PASTA, "config.json")
ARQ_PAGINA = os.path.join(PASTA, "index.html")

LIMITE_SEGURAR = 2.5
PORTA_ANUNCIO = 8791

BOTOES_PADRAO = [
    # ---- linha de baixo (fixa) ----
    {"id": "caps", "rotulo": "Segurar para falar", "teclas": "caps_lock",
     "modo": "segurar", "lugar": "principal", "desligar_caps_depois": True},
    {"id": "ditado_ini", "rotulo": "Iniciar ditado", "teclas": "cmd+h",
     "modo": "tocar", "lugar": "ditado"},
    {"id": "ditado_fim", "rotulo": "Parar ditado", "teclas": "cmd+h",
     "modo": "tocar", "lugar": "ditado"},
    {"id": "enter", "rotulo": "Enter", "teclas": "enter",
     "modo": "tocar", "lugar": "enter"},
    {"id": "space", "rotulo": "Espaço", "teclas": "space",
     "modo": "tocar", "lugar": "topo"},
    # ---- atalhos do alto ----
    {"id": "abrir", "rotulo": "Abrir Claude", "teclas": "ctrl+alt+space",
     "modo": "tocar", "lugar": "topo"},
    {"id": "voz_claude", "rotulo": "Voz do Claude", "teclas": "ctrl_l+ctrl_r",
     "modo": "tocar", "lugar": "topo"},
    {"id": "esc", "rotulo": "Esc", "teclas": "esc",
     "modo": "tocar", "lugar": "topo"},
    {"id": "apagar_palavra", "rotulo": "Apagar palavra", "teclas": "ctrl+backspace",
     "modo": "tocar", "lugar": "topo"},
    {"id": "desfazer", "rotulo": "Desfazer", "teclas": "ctrl+z",
     "modo": "tocar", "lugar": "topo"},
    {"id": "nova_linha", "rotulo": "Nova linha", "teclas": "shift+enter",
     "modo": "tocar", "lugar": "topo"},
]

# Linux input-event codes (KEY_*), usados pelo ydotool.
CODIGOS = {
    "esc": 1, "1": 2, "2": 3, "3": 4, "4": 5, "5": 6, "6": 7, "7": 8, "8": 9,
    "9": 10, "0": 11, "minus": 12, "equal": 13, "backspace": 14, "tab": 15,
    "q": 16, "w": 17, "e": 18, "r": 19, "t": 20, "y": 21, "u": 22, "i": 23,
    "o": 24, "p": 25, "leftbrace": 26, "rightbrace": 27, "enter": 28,
    "ctrl": 29, "ctrl_l": 29, "a": 30, "s": 31, "d": 32, "f": 33, "g": 34,
    "h": 35, "j": 36, "k": 37, "l": 38, "semicolon": 39, "apostrophe": 40,
    "grave": 41, "shift": 42, "shift_l": 42, "backslash": 43, "z": 44, "x": 45,
    "c": 46, "v": 47, "b": 48, "n": 49, "m": 50, "comma": 51, "dot": 52,
    "slash": 53, "shift_r": 54, "alt": 56, "space": 57, "caps_lock": 58,
    "f1": 59, "f2": 60, "f3": 61, "f4": 62, "f5": 63, "f6": 64, "f7": 65,
    "f8": 66, "f9": 67, "f10": 68, "f11": 87, "f12": 88, "ctrl_r": 97,
    "alt_gr": 100, "cmd": 125, "cmd_l": 125, "cmd_r": 126,
}

# Nomes equivalentes para o xdotool.
XDOTOOL = {
    "esc": "Escape", "backspace": "BackSpace", "tab": "Tab",
    "enter": "Return", "ctrl": "Control_L", "ctrl_l": "Control_L",
    "ctrl_r": "Control_R", "shift": "Shift_L", "shift_l": "Shift_L",
    "shift_r": "Shift_R", "alt": "Alt_L", "alt_gr": "ISO_Level3_Shift",
    "space": "space", "caps_lock": "Caps_Lock", "cmd": "Super_L",
    "cmd_l": "Super_L", "cmd_r": "Super_R", "minus": "minus",
    "equal": "equal", "leftbrace": "bracketleft", "rightbrace": "bracketright",
    "semicolon": "semicolon", "apostrophe": "apostrophe", "grave": "grave",
    "backslash": "backslash", "comma": "comma", "dot": "period",
    "slash": "slash",
}

APELIDOS = {
    "win": "cmd", "super": "cmd", "control": "ctrl", "escape": "esc",
    "espaco": "space", "espaço": "space", "capslock": "caps_lock",
    "altgr": "alt_gr", "return": "enter",
}


# ---------------------------------------------------------------- config
def carregar_config():
    if os.path.exists(ARQ_CONFIG):
        with open(ARQ_CONFIG, encoding="utf-8") as f:
            cfg = json.load(f)
    else:
        cfg = {}
    alterou = False
    if "porta" not in cfg:
        cfg["porta"] = 8790
        alterou = True
    if "botoes" not in cfg:
        cfg["botoes"] = BOTOES_PADRAO
        alterou = True
    if alterou:
        try:
            with open(ARQ_CONFIG, "w", encoding="utf-8") as f:
                json.dump(cfg, f, ensure_ascii=False, indent=2)
        except OSError:
            pass
    return cfg


# ---------------------------------------------------------------- teclado
class Teclado:
    """Aperta e solta combinações como 'ctrl+alt+space' ou 'caps_lock'."""

    def __init__(self, falso=False):
        self.falso = falso
        self.registro = []
        self.backend = None if falso else self._detectar()

    # ---------- backend ----------
    @staticmethod
    def _ydotool_pronto():
        if not shutil.which("ydotool"):
            return False
        sock = os.environ.get("YDOTOOL_SOCKET") or f"/run/user/{os.getuid()}/.ydotool_socket"
        if not os.path.exists(sock):
            return False
        try:
            return subprocess.run(["pgrep", "-x", "ydotoold"],
                                  capture_output=True, timeout=3).returncode == 0
        except (OSError, subprocess.SubprocessError):
            return False

    def _detectar(self):
        if self._ydotool_pronto():
            return "ydotool"
        if shutil.which("xdotool") and os.environ.get("DISPLAY"):
            return "xdotool"
        return None

    def _exigir_backend(self):
        if self.backend is None:
            raise RuntimeError(
                "nenhum injetor disponível: ative o ydotoold "
                "(systemctl --user enable --now ydotool.service) "
                "ou instale xdotool para janelas XWayland"
            )

    # ---------- nomes ----------
    def _nome(self, bruto):
        nome = APELIDOS.get(bruto.strip().lower(), bruto.strip().lower())
        if len(nome) == 1 and nome.isalpha() and nome not in CODIGOS:
            return nome
        if nome not in CODIGOS:
            raise RuntimeError(f"tecla desconhecida: {bruto}")
        return nome

    def teclas(self, combo):
        return [self._nome(p) for p in combo.split("+") if p.strip()]

    # ---------- primitivas ----------
    def _evento(self, nomes, pressionar):
        if self.falso:
            for nome in nomes:
                self.registro.append(("down" if pressionar else "up", nome))
            return
        self._exigir_backend()
        if self.backend == "ydotool":
            flag = 1 if pressionar else 0
            args = ["ydotool", "key"] + [f"{CODIGOS[n]}:{flag}" for n in nomes]
            subprocess.run(args, capture_output=True, timeout=15, check=True)
            return
        for nome in nomes:
            subprocess.run(["xdotool", "keydown" if pressionar else "keyup",
                            XDOTOOL.get(nome, nome)],
                           capture_output=True, timeout=15, check=True)

    def apertar(self, combo):
        self._evento(self.teclas(combo), True)

    def soltar(self, combo):
        self._evento(list(reversed(self.teclas(combo))), False)

    def tocar(self, combo):
        nomes = self.teclas(combo)
        self._evento(nomes, True)
        time.sleep(0.03)
        self._evento(list(reversed(nomes)), False)

    # ---------- caps ----------
    @staticmethod
    def _caps_ligado():
        for arq in glob.glob("/sys/class/leds/*::capslock/brightness"):
            try:
                with open(arq, encoding="ascii") as f:
                    if f.read().strip() == "1":
                        return True
            except OSError:
                continue
        return False

    def desligar_caps(self):
        """Depois de segurar o Caps Lock, tenta deixá-lo desligado."""
        if self.falso:
            self.registro.append(("caps_off", ""))
            return
        time.sleep(0.05)
        if self._caps_ligado():
            self.tocar("caps_lock")


# ---------------------------------------------------------------- estado
class Estado:
    def __init__(self, cfg, teclado):
        self.cfg = cfg
        self.teclado = teclado
        self.segurando = {}
        self.trava = threading.Lock()

    def botao(self, bid):
        for b in self.cfg["botoes"]:
            if b["id"] == bid:
                return b
        return None

    def acao(self, bid, tipo):
        b = self.botao(bid)
        if not b:
            return False, "botão desconhecido"
        with self.trava:
            try:
                if tipo == "tocar":
                    self.teclado.tocar(b["teclas"])
                elif tipo == "apertar":
                    if bid not in self.segurando:
                        self.teclado.apertar(b["teclas"])
                    self.segurando[bid] = time.monotonic()
                elif tipo == "vivo":
                    if bid in self.segurando:
                        self.segurando[bid] = time.monotonic()
                elif tipo == "soltar":
                    if bid in self.segurando:
                        del self.segurando[bid]
                        self.teclado.soltar(b["teclas"])
                        if b.get("desligar_caps_depois"):
                            self.teclado.desligar_caps()
                else:
                    return False, "tipo inválido"
            except Exception as erro:  # noqa: BLE001
                return False, str(erro)[:200]
        return True, "ok"

    def vigiar(self):
        """Solta teclas 'esquecidas' se o celular sumir da rede."""
        while True:
            time.sleep(0.5)
            agora = time.monotonic()
            with self.trava:
                vencidos = [k for k, t in self.segurando.items()
                            if agora - t > LIMITE_SEGURAR]
            for bid in vencidos:
                print("[aviso] sem sinal do celular, soltando:", bid)
                self.acao(bid, "soltar")


# ---------------------------------------------------------------- rede
def ip_permitido(ip):
    try:
        e = ipaddress.ip_address(ip)
    except ValueError:
        return False
    return e.is_private or e.is_loopback


def ip_local():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("192.168.0.1", 80))
        return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"
    finally:
        s.close()


def anunciar(porta):
    """Grita na rede 'estou aqui' para o celular achar o PC sozinho."""
    msg = json.dumps({"app": "ditaaiclaude", "porta": porta,
                      "pc": socket.gethostname()}).encode()
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    s.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
    while True:
        ip = ip_local()
        destinos = {"255.255.255.255"}
        if ip.count(".") == 3 and not ip.startswith("127."):
            destinos.add(ip.rsplit(".", 1)[0] + ".255")
        for d in destinos:
            try:
                s.sendto(msg, (d, PORTA_ANUNCIO))
            except OSError:
                pass
        time.sleep(1.5)


def criar_handler(estado):
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, *a):
            pass

        def _enviar(self, codigo, dados, tipo="application/json"):
            corpo = dados if isinstance(dados, bytes) else json.dumps(
                dados, ensure_ascii=False).encode("utf-8")
            self.send_response(codigo)
            self.send_header("Content-Type", tipo + "; charset=utf-8")
            self.send_header("Access-Control-Allow-Origin", "*")
            self.send_header("Cache-Control", "no-store")
            self.send_header("Content-Length", str(len(corpo)))
            self.end_headers()
            self.wfile.write(corpo)

        def _bloqueado(self):
            if not ip_permitido(self.client_address[0]):
                self._enviar(403, {"erro": "só na rede local"})
                return True
            return False

        def do_OPTIONS(self):
            self.send_response(204)
            self.send_header("Access-Control-Allow-Origin", "*")
            self.send_header("Access-Control-Allow-Methods", "GET, POST")
            self.send_header("Access-Control-Allow-Headers", "Content-Type")
            self.end_headers()

        def do_GET(self):
            if self._bloqueado():
                return
            if self.path == "/ping":
                self._enviar(200, {"app": "ditaaiclaude", "versao": VERSAO,
                                   "pc": socket.gethostname()})
            elif self.path in ("/", "/index.html"):
                try:
                    with open(ARQ_PAGINA, "rb") as f:
                        self._enviar(200, f.read(), "text/html")
                except OSError:
                    self._enviar(404, {"erro": "index.html não encontrado"})
            else:
                self._enviar(404, {"erro": "não encontrado"})

        def do_POST(self):
            if self._bloqueado():
                return
            try:
                n = int(self.headers.get("Content-Length", 0))
                dados = json.loads(self.rfile.read(n) or b"{}")
            except (ValueError, json.JSONDecodeError):
                self._enviar(400, {"erro": "json inválido"})
                return
            if estado.cfg.get("exigir_pin") and str(dados.get("pin")) != str(estado.cfg.get("pin")):
                self._enviar(401, {"erro": "PIN errado"})
                return
            if self.path == "/config":
                botoes = [{k: b[k] for k in ("id", "rotulo", "modo", "lugar", "teclas")}
                          for b in estado.cfg["botoes"]]
                self._enviar(200, {"pc": socket.gethostname(), "botoes": botoes})
            elif self.path == "/acao":
                ok, msg = estado.acao(str(dados.get("id")), str(dados.get("tipo")))
                self._enviar(200 if ok else 400, {"ok": ok, "msg": msg})
            else:
                self._enviar(404, {"erro": "não encontrado"})

    return Handler


def main():
    cfg = carregar_config()
    falso = "--teste" in sys.argv
    teclado = Teclado(falso=falso)
    estado = Estado(cfg, teclado)
    threading.Thread(target=estado.vigiar, daemon=True).start()
    threading.Thread(target=anunciar, args=(cfg["porta"],), daemon=True).start()
    srv = ThreadingHTTPServer(("0.0.0.0", cfg["porta"]), criar_handler(estado))
    print("=" * 56)
    print(" DitaAíClaude (atalhos) v%s - servidor do PC" % VERSAO)
    print(" Endereço : %s:%d" % (ip_local(), cfg["porta"]))
    print(" Injetor  : %s" % (teclado.backend or "NENHUM (modo teste ou sem ydotoold)"))
    print(" Abra o app no celular: ele acha este PC sozinho.")
    print("=" * 56)
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
