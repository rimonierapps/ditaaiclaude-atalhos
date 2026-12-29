package br.rimonier.ditaaiclaude;

import android.accessibilityservice.AccessibilityButtonController;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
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
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Envia um texto, no próprio celular, a cada IA marcada em Provedores:
 * abre o app, escreve no campo de mensagem e toca em Enviar.
 * Só age quando o usuário pede (enviarParaTodos) e só nos apps marcados.
 */
public class ServicoEnvio extends AccessibilityService {

    static volatile ServicoEnvio instancia;

    private final ExecutorService fila = Executors.newSingleThreadExecutor();
    private final AtomicBoolean ocupado = new AtomicBoolean();
    private volatile boolean cancelar;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onServiceConnected() {
        instancia = this;
        limitarApps();
        try {
            getAccessibilityButtonController().registerAccessibilityButtonCallback(
                    new AccessibilityButtonController.AccessibilityButtonCallback() {
                        @Override
                        public void onClicked(AccessibilityButtonController c) {
                            botaoFlutuante();
                        }
                    });
        } catch (Exception ignorado) { }
    }

    /** O Android só entrega a este serviço os eventos dos apps marcados. */
    private void limitarApps() {
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) return;
        Set<String> p = new LinkedHashSet<>();
        p.add(getPackageName());
        for (Provedores.Ia i : Provedores.ativas(this)) {
            p.addAll(i.pacotes);
            p.addAll(i.janelas);
        }
        info.packageNames = p.toArray(new String[0]);
        setServiceInfo(info);
    }

    /** Toque: começa a ouvir; outro toque: envia; durante o envio: interrompe. */
    private void botaoFlutuante() {
        if (ocupado.get()) {
            cancelar = true;
            Toast.makeText(this, "Parando o envio…", Toast.LENGTH_SHORT).show();
            return;
        }
        MainActivity tela = MainActivity.naFrente;
        if (tela != null) {
            tela.alternarDitadoCelular();
            return;
        }
        startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("ditar", true));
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
        cancelar = false;
        limitarApps();
        final List<Provedores.Ia> destinos = Provedores.ativas(this);
        try {
            fila.execute(() -> {
                List<String> foram = new ArrayList<>();
                List<String> falharam = new ArrayList<>();
                PowerManager.WakeLock tela = manterTela();
                try {
                    for (Provedores.Ia d : destinos) {
                        if (cancelar) break;
                        String r;
                        try {
                            r = enviarPara(d, texto);
                        } catch (InterruptedException e) {
                            return;
                        } catch (Exception e) {
                            r = "erro (" + e.getClass().getSimpleName() + ")";
                        }
                        if ("enviado".equals(r)) foram.add(d.nome); else falharam.add(d.nome);
                        Provedores.prefs(this).edit().putString("res_" + d.id, r).apply();
                    }
                    String resumo = foram.isEmpty() ? "" : "Enviado: " + String.join(", ", foram);
                    if (!falharam.isEmpty()) {
                        resumo += (resumo.isEmpty() ? "" : "\n")
                                + "Confira: " + String.join(", ", falharam);
                    }
                    if (cancelar) resumo += (resumo.isEmpty() ? "" : "\n") + "Envio interrompido";
                    avisar(resumo);
                } finally {
                    if (tela != null && tela.isHeld()) tela.release();
                    ocupado.set(false);
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            ocupado.set(false);
            return false;
        }
        return true;
    }

    /** Com várias IAs o envio demora; a tela não pode apagar no meio. */
    @SuppressWarnings("deprecation")
    private PowerManager.WakeLock manterTela() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            PowerManager.WakeLock w = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK, "ditaai:envio");
            w.acquire(5 * 60 * 1000L);
            return w;
        } catch (Exception e) {
            return null;
        }
    }

    private String enviarPara(Provedores.Ia ia, String texto) throws InterruptedException {
        String pacote = ia.instalado(this);
        if (pacote == null) return "app não instalado";
        Intent abrir = getPackageManager().getLaunchIntentForPackage(pacote);
        if (abrir == null) return "app não instalado";
        abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(abrir);

        AccessibilityNodeInfo campo = esperarCampo(ia, 8000);
        if (campo == null) {
            if (raiz(ia) == null) {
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
            campo = esperarCampo(ia, 8000);
        }
        if (campo == null) {
            anotar(ia, null);
            return "não achei o campo de mensagem";
        }
        Thread.sleep(400); // deixa a tela assentar antes de escrever

        if (!escrever(ia, texto)) {
            anotar(ia, campo);
            return "não consegui escrever o texto";
        }

        long inicio = SystemClock.uptimeMillis();
        long limite = inicio + 7000;
        while (SystemClock.uptimeMillis() < limite) {
            AccessibilityNodeInfo r = raiz(ia);
            campo = r == null ? null : acharCampo(r);
            AccessibilityNodeInfo botao = campo == null ? null : acharEnviar(r, campo);
            // alguns apps não dão nome ao botão: depois de 2,5 s, vai pela posição
            if (botao == null && campo != null && contem(campo, texto)
                    && SystemClock.uptimeMillis() - inicio > 2500) {
                botao = acharPelaPosicao(r, campo);
            }
            if (botao != null && clicar(botao)) {
                // Clica uma vez só: repetir poderia mandar a mensagem em dobro.
                if (esperarCampoVazio(ia, texto)) {
                    Thread.sleep(1200); // tempo para a mensagem sair antes de trocar de app
                    return "enviado";
                }
                anotar(ia, campo);
                return "toquei em enviar, mas confira";
            }
            Thread.sleep(250);
        }
        anotar(ia, campo);
        return "texto escrito, falta tocar em enviar";
    }

    // ------------------------------------------------------------ campo
    private AccessibilityNodeInfo raiz(Provedores.Ia ia) {
        if (Build.VERSION.SDK_INT >= 33) clearCache();
        AccessibilityNodeInfo r = getRootInActiveWindow();
        return r != null && ia.ehJanela(r.getPackageName()) ? r : null;
    }

    private AccessibilityNodeInfo esperarCampo(Provedores.Ia ia, long ms) throws InterruptedException {
        long limite = SystemClock.uptimeMillis() + ms;
        while (SystemClock.uptimeMillis() < limite) {
            AccessibilityNodeInfo r = raiz(ia);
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

    private boolean escrever(Provedores.Ia ia, String texto) throws InterruptedException {
        for (int tentativa = 0; tentativa < 3; tentativa++) {
            AccessibilityNodeInfo r = raiz(ia);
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
            r = raiz(ia);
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

    private boolean esperarCampoVazio(Provedores.Ia ia, String texto) throws InterruptedException {
        long limite = SystemClock.uptimeMillis() + 4000;
        while (SystemClock.uptimeMillis() < limite) {
            Thread.sleep(250);
            AccessibilityNodeInfo r = raiz(ia);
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
                || i.contains("send-button") || i.contains("submit_button")) return true;
        if (t.isEmpty() || t.length() > 32) return false;
        if (!(t.equals("send") || t.startsWith("send ") || t.equals("enviar")
                || t.startsWith("enviar ") || t.equals("submit")
                || t.equals("发送"))) return false;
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

    private static boolean semNome(AccessibilityNodeInfo n) {
        for (AccessibilityNodeInfo f : todos(n)) {
            if (!simples(f.getContentDescription()).isEmpty() || !simples(f.getText()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Botão sem nome mais à direita, na faixa do campo: com texto escrito, é o Enviar.
        Botões com nome (microfone, voz, anexo) nunca entram aqui. */
    private static AccessibilityNodeInfo acharPelaPosicao(AccessibilityNodeInfo raiz,
                                                          AccessibilityNodeInfo campo) {
        Rect tela = area(raiz);
        Rect rc = area(campo);
        AccessibilityNodeInfo melhor = null;
        int direita = tela.left + tela.width() * 3 / 4;
        for (AccessibilityNodeInfo n : todos(raiz)) {
            if (n.isEditable() || !n.isClickable() || !n.isEnabled() || !n.isVisibleToUser()) continue;
            Rect r = area(n);
            if (r.isEmpty() || r.width() > tela.width() / 4 || r.height() > r.width() * 2) continue;
            if (r.centerY() < rc.top || r.top > rc.bottom + tela.height() / 8) continue;
            if (r.centerX() <= direita || !semNome(n)) continue;
            direita = r.centerX();
            melhor = n;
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
    private void anotar(Provedores.Ia ia, AccessibilityNodeInfo campo) {
        StringBuilder s = new StringBuilder(ia.nome);
        AccessibilityNodeInfo r = raiz(ia);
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
                .putString("diag_" + ia.id, s.toString()).apply();
    }
}
