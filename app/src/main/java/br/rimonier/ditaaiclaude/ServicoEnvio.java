package br.rimonier.ditaaiclaude;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Envia um texto ao app do ChatGPT e depois ao do Claude, no próprio celular:
 * abre o app, escreve no campo de mensagem e toca em Enviar.
 * Só age quando o usuário pede (enviarParaTodos) e só nesses dois pacotes.
 */
public class ServicoEnvio extends AccessibilityService {

    static final String[][] DESTINOS = {
            {"com.openai.chatgpt", "ChatGPT"},
            {"com.anthropic.claude", "Claude"},
    };

    static volatile ServicoEnvio instancia;

    private final ExecutorService fila = Executors.newSingleThreadExecutor();
    private final AtomicBoolean ocupado = new AtomicBoolean();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onServiceConnected() {
        instancia = this;
    }

    @Override
    public boolean onUnbind(Intent i) {
        instancia = null;
        return super.onUnbind(i);
    }

    @Override
    public void onDestroy() {
        instancia = null;
        fila.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) { }

    @Override
    public void onInterrupt() { }

    /** Devolve false se ainda houver um envio em andamento. */
    boolean enviarParaTodos(String texto) {
        if (!ocupado.compareAndSet(false, true)) return false;
        try {
            fila.execute(() -> {
                StringBuilder resumo = new StringBuilder();
                try {
                    for (String[] d : DESTINOS) {
                        String r;
                        try {
                            r = enviarPara(d[0], texto);
                        } catch (InterruptedException e) {
                            return;
                        } catch (Exception e) {
                            r = "erro (" + e.getClass().getSimpleName() + ")";
                        }
                        if (resumo.length() > 0) resumo.append("\n");
                        resumo.append(d[1]).append(": ").append(r);
                    }
                    avisar(resumo.toString());
                } finally {
                    ocupado.set(false);
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            ocupado.set(false);
            return false;
        }
        return true;
    }

    private String enviarPara(String pacote, String texto) throws InterruptedException {
        Intent abrir = getPackageManager().getLaunchIntentForPackage(pacote);
        if (abrir == null) return "app não instalado";
        abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(abrir);

        AccessibilityNodeInfo campo = esperarCampo(pacote, 6000);
        if (campo == null) {
            if (raiz(pacote) == null) {
                return "não abriu. Libere \"abrir janelas em segundo plano\"";
            }
            // O app abriu numa tela sem campo de mensagem: usa o Compartilhar.
            try {
                Intent c = new Intent(Intent.ACTION_SEND);
                c.setType("text/plain");
                c.setPackage(pacote);
                c.putExtra(Intent.EXTRA_TEXT, texto);
                c.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(c);
            } catch (Exception ignorado) { }
            campo = esperarCampo(pacote, 6000);
        }
        if (campo == null) {
            anotar(pacote, null);
            return "não achei o campo de mensagem";
        }
        Thread.sleep(400); // deixa a tela assentar antes de escrever

        if (!escrever(pacote, texto)) {
            anotar(pacote, campo);
            return "não consegui escrever o texto";
        }

        long limite = SystemClock.uptimeMillis() + 6000;
        while (SystemClock.uptimeMillis() < limite) {
            AccessibilityNodeInfo r = raiz(pacote);
            campo = r == null ? null : acharCampo(r);
            AccessibilityNodeInfo botao = campo == null ? null : acharEnviar(r, campo);
            if (botao != null && clicar(botao)) {
                // Clica uma vez só: repetir poderia mandar a mensagem em dobro.
                if (esperarCampoVazio(pacote, texto)) {
                    Thread.sleep(1200); // tempo para a mensagem sair antes de trocar de app
                    return "enviado";
                }
                anotar(pacote, campo);
                return "toquei em enviar, mas confira";
            }
            Thread.sleep(250);
        }
        anotar(pacote, campo);
        return "texto escrito, falta tocar em enviar";
    }

    // ------------------------------------------------------------ campo
    private AccessibilityNodeInfo raiz(String pacote) {
        if (Build.VERSION.SDK_INT >= 33) clearCache();
        AccessibilityNodeInfo r = getRootInActiveWindow();
        return r != null && pacote.contentEquals(r.getPackageName() == null ? "" : r.getPackageName())
                ? r : null;
    }

    private AccessibilityNodeInfo esperarCampo(String pacote, long ms) throws InterruptedException {
        long limite = SystemClock.uptimeMillis() + ms;
        while (SystemClock.uptimeMillis() < limite) {
            AccessibilityNodeInfo r = raiz(pacote);
            AccessibilityNodeInfo c = r == null ? null : acharCampo(r);
            if (c != null) return c;
            Thread.sleep(250);
        }
        return null;
    }

    private static List<AccessibilityNodeInfo> todos(AccessibilityNodeInfo raiz) {
        List<AccessibilityNodeInfo> saida = new ArrayList<>();
        ArrayDeque<AccessibilityNodeInfo> pilha = new ArrayDeque<>();
        pilha.add(raiz);
        while (!pilha.isEmpty() && saida.size() < 4000) {
            AccessibilityNodeInfo n = pilha.poll();
            saida.add(n);
            for (int i = 0; i < n.getChildCount(); i++) {
                AccessibilityNodeInfo f = n.getChild(i);
                if (f != null) pilha.add(f);
            }
        }
        return saida;
    }

    /** O campo de mensagem é o campo editável mais baixo da tela. */
    private static AccessibilityNodeInfo acharCampo(AccessibilityNodeInfo raiz) {
        AccessibilityNodeInfo melhor = null;
        int maisBaixo = -1;
        for (AccessibilityNodeInfo n : todos(raiz)) {
            if (!n.isEditable() || n.isPassword() || !n.isVisibleToUser()) continue;
            int y = area(n).bottom;
            if (y > maisBaixo) { maisBaixo = y; melhor = n; }
        }
        return melhor;
    }

    private boolean escrever(String pacote, String texto) throws InterruptedException {
        for (int tentativa = 0; tentativa < 3; tentativa++) {
            AccessibilityNodeInfo r = raiz(pacote);
            AccessibilityNodeInfo campo = r == null ? null : acharCampo(r);
            if (campo != null) {
                if (contem(campo, texto)) return true;
                campo.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
                if (tentativa < 2) {
                    Bundle b = new Bundle();
                    b.putCharSequence(
                            AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, texto);
                    campo.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
                } else {
                    ClipboardManager area = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (area != null) area.setPrimaryClip(ClipData.newPlainText("ditado", texto));
                    campo.performAction(AccessibilityNodeInfo.ACTION_PASTE);
                }
            }
            Thread.sleep(600);
            r = raiz(pacote);
            campo = r == null ? null : acharCampo(r);
            if (campo != null && contem(campo, texto)) return true;
        }
        return false;
    }

    private static String simples(CharSequence s) {
        return s == null ? "" : s.toString().replaceAll("\\s+", " ").trim();
    }

    private static boolean contem(AccessibilityNodeInfo campo, String texto) {
        String alvo = simples(texto);
        if (alvo.length() > 60) alvo = alvo.substring(0, 60).trim();
        return simples(campo.getText()).contains(alvo);
    }

    private boolean esperarCampoVazio(String pacote, String texto) throws InterruptedException {
        long limite = SystemClock.uptimeMillis() + 4000;
        while (SystemClock.uptimeMillis() < limite) {
            Thread.sleep(250);
            AccessibilityNodeInfo r = raiz(pacote);
            if (r == null) continue;
            AccessibilityNodeInfo c = acharCampo(r);
            if (c == null || !contem(c, texto)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------ botão enviar
    private static Rect area(AccessibilityNodeInfo n) {
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        return r;
    }

    static boolean ehEnviar(String rotulo, String id) {
        String t = rotulo == null ? "" : rotulo.trim().toLowerCase(Locale.ROOT);
        String i = id == null ? "" : id.toLowerCase(Locale.ROOT);
        if (i.endsWith("send") || i.contains("send_button") || i.contains("sendbutton")
                || i.contains("send-button")) return true;
        if (t.isEmpty() || t.length() > 32) return false;
        if (!(t.equals("send") || t.startsWith("send ") || t.equals("enviar")
                || t.startsWith("enviar ") || t.equals("submit"))) return false;
        for (String nao : new String[]{"feedback", "file", "arquivo", "foto", "photo", "imag"}) {
            if (t.contains(nao)) return false;
        }
        return true;
    }

    private static AccessibilityNodeInfo acharEnviar(AccessibilityNodeInfo raiz,
                                                     AccessibilityNodeInfo campo) {
        Rect rc = area(campo);
        AccessibilityNodeInfo melhor = null;
        int menor = Integer.MAX_VALUE;
        for (AccessibilityNodeInfo n : todos(raiz)) {
            if (n.isEditable() || !n.isVisibleToUser() || !n.isEnabled()) continue;
            CharSequence r = n.getContentDescription() != null ? n.getContentDescription() : n.getText();
            if (!ehEnviar(r == null ? null : r.toString(), n.getViewIdResourceName())) continue;
            Rect rn = area(n);
            // só vale na altura do campo ou abaixo dele, nunca no meio da conversa
            if (rn.isEmpty() || rn.centerY() < rc.top - rn.height()) continue;
            int distancia = Math.abs(rn.centerY() - rc.bottom);
            if (distancia < menor) { menor = distancia; melhor = n; }
        }
        return melhor;
    }

    private boolean clicar(AccessibilityNodeInfo botao) {
        AccessibilityNodeInfo n = botao;
        for (int i = 0; i < 4 && n != null; i++) {
            if (n.isClickable()) {
                if (!n.isEnabled()) return false;
                if (n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
                break;
            }
            n = n.getParent();
        }
        Rect r = area(botao);
        Path p = new Path();
        p.moveTo(r.centerX(), r.centerY());
        return dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 60)).build(), null, null);
    }

    // ------------------------------------------------------------ avisos
    private void avisar(String t) {
        ui.post(() -> Toast.makeText(this, t, Toast.LENGTH_LONG).show());
        getSharedPreferences("envio", MODE_PRIVATE).edit().putString("resumo", t).apply();
    }

    /** Guarda só os nomes dos botões perto do campo (nunca a conversa), para ajuste. */
    private void anotar(String pacote, AccessibilityNodeInfo campo) {
        StringBuilder s = new StringBuilder(pacote);
        AccessibilityNodeInfo r = raiz(pacote);
        if (r != null) {
            int topo = campo == null ? 0 : area(campo).top - 200;
            for (AccessibilityNodeInfo n : todos(r)) {
                if (n.isEditable() || !n.isVisibleToUser() || area(n).centerY() < topo) continue;
                if (n.getContentDescription() == null && n.getViewIdResourceName() == null) continue;
                String d = simples(n.getContentDescription());
                if (d.length() > 40) continue;
                s.append("\n- ").append(d).append(" | ").append(n.getViewIdResourceName())
                        .append(n.isClickable() ? " | clicável" : "")
                        .append(n.isEnabled() ? "" : " | desligado");
                if (s.length() > 4000) break;
            }
        }
        getSharedPreferences("envio", MODE_PRIVATE).edit()
                .putString("diag_" + pacote, s.toString()).apply();
    }
}
