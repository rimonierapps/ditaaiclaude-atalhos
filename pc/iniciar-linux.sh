#!/bin/sh
# DitaAíClaude (atalhos) - servidor Linux (Wayland e X11)
# O app v5+ tem um modo Wi-Fi; este servidor recebe os toques e injeta as teclas.
cd "$(dirname "$0")" || exit 1

if ! command -v python3 >/dev/null 2>&1; then
  echo "python3 não encontrado: sudo pacman -S python" >&2
  exit 1
fi

if ! command -v ydotool >/dev/null 2>&1 && ! command -v xdotool >/dev/null 2>&1; then
  echo "Instale um injetor de teclas:" >&2
  echo "  Wayland (recomendado): sudo pacman -S ydotool" >&2
  echo "  XWayland:              sudo pacman -S xdotool" >&2
fi

if command -v ydotool >/dev/null 2>&1 && ! pgrep -x ydotoold >/dev/null 2>&1; then
  echo "Aviso: ydotoold não está rodando." >&2
  echo "  Para Wayland nativo: sudo pacman -S ydotool && systemctl --user enable --now ydotool" >&2
  echo "  (precisa de acesso ao /dev/uinput: grupo input ou regra udev)" >&2
fi

exec python3 servidor-linux.py "$@"
