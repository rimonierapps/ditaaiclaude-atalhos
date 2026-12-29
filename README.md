# DitaAíClaude (atalhos) 🎙️

Controle remoto de atalhos do Claude no PC, pelo celular Android, no mesmo Wi-Fi.

- **Segurar para falar** (canto inferior direito): enquanto o dedo está no botão, o PC sente o **Caps Lock segurado**; ao soltar, solta a tecla e a mensagem é enviada, igual ao teclado físico.
- **Iniciar / Parar ditado** (centro): liga e desliga a digitação por voz (**Win + H**) sem apertar Enter, para conferir o texto.
- **Enter** (esquerda): envia.
- **No alto**: Abrir Claude (Ctrl + Alt + Espaço), Voz do Claude (Ctrl esq + Ctrl dir), Esc, Apagar palavra, Desfazer, Nova linha.


## Campo de texto (v6)

No meio da tela há um campo onde você digita ou usa o microfone do teclado do
Android. Toque em **Digitar** e o texto é enviado ao PC por Bluetooth, como se
tivesse sido digitado — inclusive acentos, que seguem o layout ABNT2 do PC.

## IAs no celular (v61)

Segure o botão azul, fale e solte: o app abre cada IA marcada, escreve e envia.
Escolha em ⚙ → **Provedores de IA (LLMs)** (padrão: ChatGPT e Claude; a lista fica em
`Provedores.java`). O botão flutuante é um serviço à parte (`ServicoBotao`), desligado por padrão. **Enviar texto** manda o que estiver no campo. Não usa o PC.

Só na primeira vez: ⚙ → **Configurar o envio no celular** e siga os três passos (serviço de acessibilidade).
O código está em `ServicoEnvio.java`; se um dos apps mudar o nome do botão de enviar, ajuste `ehEnviar`.

## Como usar (v4: Bluetooth)

O celular vira um **teclado Bluetooth** do PC. Não precisa instalar nada no computador.

1. Abra o app e permita o Bluetooth.
2. Toque em ⚙ → **Deixar o celular visível**.
3. No PC: **Configurações → Bluetooth → Adicionar dispositivo → Bluetooth** e escolha o celular. Confirme o código.
4. Pronto. Nas próximas vezes ele conecta sozinho ao abrir o app.

A pasta `pc/` é da versão antiga (Wi-Fi) e não é mais necessária.

## Trocar os atalhos

Os botões ficam em `app/src/main/assets/bt.html` (lista `BOTOES`).

| Campo | Valores |
|---|---|
| teclas | ex. `ctrl+alt+space` |
| modo | `tocar` / `segurar` |
| lugar | `topo` / `ditado` |

**Legenda:**
- **teclas**: combinação separada por `+`. Nomes: `ctrl`, `ctrl_l`, `ctrl_r`, `alt`, `alt_gr`, `shift`, `cmd` (tecla Windows), `space`, `enter`, `esc`, `backspace`, `caps_lock`, `f1`…`f12`, ou uma letra.
- **modo**: `tocar` aperta e solta na hora; `segurar` mantém apertado enquanto o dedo estiver no botão.
- **lugar**: `topo` = grade de atalhos no alto; `ditado` = coluna do meio. Os ids `caps` e `enter` são os botões fixos de baixo.
- **desligar_caps_depois** (opcional, Windows): depois de soltar o Caps Lock, deixa o Caps desligado para o texto não sair em maiúsculas.

## Segurança

- Só aceita conexões da rede local (IPs privados). Para exigir PIN, ponha `"exigir_pin": true` e `"pin": "1234"` no `config.json`.
- Se o Wi-Fi cair com o botão segurado, o PC solta a tecla sozinho em 2,5 s.

## Compilação

Cada push na `main` compila o APK no GitHub Actions, publica em **Releases** e envia pelo Telegram (segredos `TELEGRAM_TOKEN` e `TELEGRAM_CHAT_ID` da organização).
