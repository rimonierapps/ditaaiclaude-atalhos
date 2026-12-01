package br.rimonier.ditaaiclaude;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHidDevice;
import android.bluetooth.BluetoothHidDeviceAppSdpSettings;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * DitaAíClaude (atalhos) v4: o celular vira um TECLADO BLUETOOTH do PC.
 * Nada para instalar no computador: é só parear uma vez, como um fone.
 * A tela é a página assets/bt.html.
 */
public class MainActivity extends Activity {

    // Descritor HID de um teclado comum (report id 1: 1 byte de modificadores,
    // 1 reservado, 6 teclas; saída de 1 byte para os LEDs).
    static final byte[] DESCRITOR = {
            0x05, 0x01, 0x09, 0x06, (byte) 0xA1, 0x01, (byte) 0x85, 0x01,
            0x05, 0x07, 0x19, (byte) 0xE0, 0x29, (byte) 0xE7, 0x15, 0x00, 0x25, 0x01,
            0x75, 0x01, (byte) 0x95, 0x08, (byte) 0x81, 0x02,
            (byte) 0x95, 0x01, 0x75, 0x08, (byte) 0x81, 0x01,
            (byte) 0x95, 0x05, 0x75, 0x01, 0x05, 0x08, 0x19, 0x01, 0x29, 0x05, (byte) 0x91, 0x02,
            (byte) 0x95, 0x01, 0x75, 0x03, (byte) 0x91, 0x01,
            (byte) 0x95, 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65,
            0x05, 0x07, 0x19, 0x00, 0x29, 0x65, (byte) 0x81, 0x00,
            (byte) 0xC0,
            // Mouse (report id 2): botões, X, Y e roda
            0x05, 0x01, 0x09, 0x02, (byte) 0xA1, 0x01, (byte) 0x85, 0x02,
            0x09, 0x01, (byte) 0xA1, 0x00,
            0x05, 0x09, 0x19, 0x01, 0x29, 0x05, 0x15, 0x00, 0x25, 0x01,
            0x75, 0x01, (byte) 0x95, 0x05, (byte) 0x81, 0x02,
            (byte) 0x95, 0x01, 0x75, 0x03, (byte) 0x81, 0x01,
            0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38,
            0x15, (byte) 0x81, 0x25, 0x7F, 0x75, 0x08, (byte) 0x95, 0x03, (byte) 0x81, 0x06,
            (byte) 0xC0, (byte) 0xC0
    };

    // Caractere -> sequência de teclas no layout ABNT2 do PC (teclas mortas
    // para acentos). Cada passo é modificadores+tecla em hexadecimal.
    static final String[] TEXTO_ABNT2 = {
                " ", "002C",
                "!", "021E",
                "#", "0220",
                "$", "0221",
                "%", "0222",
                "&", "0224",
                "'", "0035",
                "(", "0226",
                ")", "0227",
                "*", "0225",
                "+", "022E",
                ",", "0036",
                "-", "002D",
                ".", "0037",
                "/", "4014",
                "0", "0027",
                "1", "001E",
                "2", "001F",
                "3", "0020",
                "4", "0021",
                "5", "0022",
                "6", "0023",
                "7", "0024",
                "8", "0025",
                "9", "0026",
                ":", "0238",
                ";", "0038",
                "<", "421D",
                "=", "002E",
                ">", "421B",
                "?", "401A",
                "@", "021F",
                "A", "0204",
                "B", "0205",
                "C", "0206",
                "D", "0207",
                "E", "0208",
                "F", "0209",
                "G", "020A",
                "H", "020B",
                "I", "020C",
                "J", "020D",
                "K", "020E",
                "L", "020F",
                "M", "0210",
                "N", "0211",
                "O", "0212",
                "P", "0213",
                "Q", "0214",
                "R", "0215",
                "S", "0216",
                "T", "0217",
                "U", "0218",
                "V", "0219",
                "W", "021A",
                "X", "021B",
                "Y", "021C",
                "Z", "021D",
                "[", "4025",
                "\\", "402D",
                "]", "4026",
                "^", "4234",
                "_", "022D",
                "`", "422F",
                "a", "0004",
                "b", "0005",
                "c", "0006",
                "d", "0007",
                "e", "0008",
                "f", "0009",
                "g", "000A",
                "h", "000B",
                "i", "000C",
                "j", "000D",
                "k", "000E",
                "l", "000F",
                "m", "0010",
                "n", "0011",
                "o", "0012",
                "p", "0013",
                "q", "0014",
                "r", "0015",
                "s", "0016",
                "t", "0017",
                "u", "0018",
                "v", "0019",
                "w", "001A",
                "x", "001B",
                "y", "001C",
                "z", "001D",
                "{", "4024",
                "|", "0264",
                "}", "4027",
                "~", "4034",
                "á", "002F,0004",
                "à", "022F,0004",
                "â", "0234,0004",
                "ã", "0034,0004",
                "ä", "0223,0004",
                "é", "002F,0008",
                "è", "022F,0008",
                "ê", "0234,0008",
                "ë", "0223,0008",
                "í", "002F,000C",
                "ì", "022F,000C",
                "î", "0234,000C",
                "ï", "0223,000C",
                "ó", "002F,0012",
                "ò", "022F,0012",
                "ô", "0234,0012",
                "õ", "0034,0012",
                "ö", "0223,0012",
                "ú", "002F,0018",
                "ù", "022F,0018",
                "û", "0234,0018",
                "ü", "0223,0018",
                "ç", "0033",
                "Á", "002F,0204",
                "À", "022F,0204",
                "Â", "0234,0204",
                "Ã", "0034,0204",
                "Ä", "0223,0204",
                "É", "002F,0208",
                "È", "022F,0208",
                "Ê", "0234,0208",
                "Ë", "0223,0208",
                "Í", "002F,020C",
                "Ì", "022F,020C",
                "Î", "0234,020C",
                "Ï", "0223,020C",
                "Ó", "002F,0212",
                "Ò", "022F,0212",
                "Ô", "0234,0212",
                "Õ", "0034,0212",
                "Ö", "0223,0212",
                "Ú", "002F,0218",
                "Ù", "022F,0218",
                "Û", "0234,0218",
                "Ü", "0223,0218",
                "Ç", "0233"
    };
    static final java.util.Map<String, int[][]> TEXTO = new java.util.HashMap<>();
    static {
        for (int i = 0; i + 1 < TEXTO_ABNT2.length; i += 2) {
            String[] passos = TEXTO_ABNT2[i + 1].split(",");
            int[][] seq = new int[passos.length][2];
            for (int p = 0; p < passos.length; p++) {
                seq[p][0] = Integer.parseInt(passos[p].substring(0, 2), 16);
                seq[p][1] = Integer.parseInt(passos[p].substring(2, 4), 16);
            }
            TEXTO.put(TEXTO_ABNT2[i], seq);
        }
    }

    WebView web;
    SharedPreferences prefs;
    BluetoothAdapter adaptador;
    volatile BluetoothHidDevice hid;
    volatile BluetoothDevice pc;
    volatile boolean registrado;
    String ultimoTipo = "aviso", ultimoTexto = "Iniciando…";

    final Handler ui = new Handler(Looper.getMainLooper());

    final android.content.BroadcastReceiver btEstado = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (!BluetoothAdapter.ACTION_STATE_CHANGED.equals(i.getAction())) return;
            int estado = i.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1);
            if (estado == BluetoothAdapter.STATE_ON) {
                status("aviso", "Bluetooth ligado; preparando o teclado…");
                prepararFala();
        iniciarBluetooth();
            } else if (estado == BluetoothAdapter.STATE_OFF) {
                status("erro", "Bluetooth desligado. Ligue para reconectar.");
            }
        }
    };

    // Ditado por voz (botão Segurar Linux)
    android.speech.SpeechRecognizer fala;
    volatile boolean ouvindo;
    volatile boolean falaCancelada;
    int tentativasReconexao;
    final ExecutorService fila = Executors.newSingleThreadExecutor();
    final ExecutorService callbacks = Executors.newSingleThreadExecutor();

    // estado atual do "teclado"
    int modificadores = 0;
    final List<Integer> teclas = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(0xFF11161D);
        getWindow().setNavigationBarColor(0xFF11161D);
        prefs = getSharedPreferences("bt", MODE_PRIVATE);
        try {
            registerReceiver(btEstado, new android.content.IntentFilter(
                    BluetoothAdapter.ACTION_STATE_CHANGED));
        } catch (Exception ignorado) { }

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#11161D"));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        web.setHapticFeedbackEnabled(false);
        web.setLongClickable(false);
        web.setOnLongClickListener(v -> true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                status(ultimoTipo, ultimoTexto);
            }
        });
        web.addJavascriptInterface(new Ponte(), "Android");
        web.loadUrl("file:///android_asset/bt.html");
        setContentView(web);

        pedirPermissoes();
    }

    // ------------------------------------------------------------ permissões
    void pedirPermissoes() {
        if (Build.VERSION.SDK_INT >= 31) {
            List<String> faltam = new ArrayList<>();
            List<String> pedir = new ArrayList<>();
            pedir.add(Manifest.permission.BLUETOOTH_CONNECT);
            pedir.add(Manifest.permission.BLUETOOTH_ADVERTISE);
            pedir.add(Manifest.permission.RECORD_AUDIO);
            if (Build.VERSION.SDK_INT >= 33) pedir.add(Manifest.permission.POST_NOTIFICATIONS);
            for (String p : pedir) {
                if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) faltam.add(p);
            }
            if (!faltam.isEmpty()) {
                status("aviso", "Permita o acesso ao Bluetooth");
                requestPermissions(faltam.toArray(new String[0]), 1);
                return;
            }
        }
        prepararFala();
        iniciarBluetooth();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == 2) {
            status("aviso", "Microfone liberado. Segure o botão vermelho de novo.");
            return;
        }
        for (int r : res) {
            if (r != PackageManager.PERMISSION_GRANTED) {
                status("erro", "Sem permissão de Bluetooth o app não funciona. Abra de novo e permita.");
                return;
            }
        }
        prepararFala();
        iniciarBluetooth();
    }

    // ------------------------------------------------------------ bluetooth
    void iniciarBluetooth() {
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        adaptador = bm != null ? bm.getAdapter() : null;
        if (adaptador == null) {
            status("erro", "Este celular não tem Bluetooth.");
            return;
        }
        if (!adaptador.isEnabled()) {
            status("erro", "Ligue o Bluetooth do celular e abra o app de novo.");
            try { startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)); } catch (Exception ignorado) { }
            return;
        }
        status("aviso", "Preparando o teclado Bluetooth…");
        boolean ok = adaptador.getProfileProxy(this, new BluetoothProfile.ServiceListener() {
            @Override
            public void onServiceConnected(int perfil, BluetoothProfile proxy) {
                hid = (BluetoothHidDevice) proxy;
                registrar();
            }

            @Override
            public void onServiceDisconnected(int perfil) {
                hid = null;
                registrado = false;
                pc = null;
                status("erro", "O Bluetooth do celular desligou o modo teclado.");
            }
        }, BluetoothProfile.HID_DEVICE);
        if (!ok) {
            status("erro", "Este celular não permite virar teclado Bluetooth (perfil HID bloqueado pelo fabricante).");
            return;
        }
        ui.postDelayed(() -> {
            if (hid == null) status("erro", "Este celular não respondeu ao modo teclado Bluetooth (HID). Talvez o fabricante tenha bloqueado.");
        }, 5000);
    }

    void registrar() {
        try {
            BluetoothHidDeviceAppSdpSettings sdp = new BluetoothHidDeviceAppSdpSettings(
                    "DitaAiClaude", "Teclado de atalhos do Claude", "rimonierapps",
                    BluetoothHidDevice.SUBCLASS1_KEYBOARD, DESCRITOR);
            boolean ok = hid.registerApp(sdp, null, null, callbacks, retorno);
            if (!ok) {
                status("erro", "O celular recusou o modo teclado. Feche outros apps de teclado/mouse Bluetooth e abra de novo.");
            } else {
                iniciarServico();
            }
        } catch (SecurityException e) {
            status("erro", "Sem permissão de Bluetooth.");
        }
    }

    final BluetoothHidDevice.Callback retorno = new BluetoothHidDevice.Callback() {
        @Override
        public void onAppStatusChanged(BluetoothDevice ligado, boolean reg) {
            registrado = reg;
            if (!reg) {
                pc = null;
                status("erro", "Modo teclado desligado. Abra o app de novo.");
                return;
            }
            if (ligado != null) {
                pc = ligado;
                status("ok", "Conectado: " + nome(ligado));
            } else {
                conectarSalvo();
            }
        }

        @Override
        public void onConnectionStateChanged(BluetoothDevice d, int estado) {
            if (estado == BluetoothProfile.STATE_CONNECTED) {
                pc = d;
                tentativasReconexao = 0;
                prefs.edit().putString("pc", d.getAddress()).apply();
                status("ok", "Conectado: " + nome(d));
            } else if (estado == BluetoothProfile.STATE_CONNECTING) {
                status("aviso", "Conectando a " + nome(d) + "…");
            } else if (estado == BluetoothProfile.STATE_DISCONNECTED) {
                if (pc != null && pc.equals(d)) pc = null;
                if (pc == null) {
                    status("aviso", "Desconectado de " + nome(d) + ". Reconectando…");
                    agendarReconexao();
                }
            }
        }

        @Override
        public void onGetReport(BluetoothDevice d, byte tipo, byte id, int tamanho) {
            try { hid.replyReport(d, tipo, id, new byte[8]); } catch (Exception ignorado) { }
        }

        @Override
        public void onSetReport(BluetoothDevice d, byte tipo, byte id, byte[] dados) {
            try { hid.reportError(d, BluetoothHidDevice.ERROR_RSP_SUCCESS); } catch (Exception ignorado) { }
        }
    };

    void conectarSalvo() {
        String end = prefs.getString("pc", "");
        if (end.isEmpty() || hid == null) {
            status("aviso", "Pronto. Falta parear com o PC: toque em ⚙.");
            return;
        }
        try {
            BluetoothDevice d = adaptador.getRemoteDevice(end);
            status("aviso", "Conectando a " + nome(d) + "…");
            hid.connect(d);
        } catch (Exception e) {
            status("aviso", "Toque em ⚙ para conectar ao PC.");
        }
    }

    String nome(BluetoothDevice d) {
        try {
            String n = d.getName();
            return n != null ? n : d.getAddress();
        } catch (SecurityException e) {
            return d.getAddress();
        }
    }

    // ------------------------------------------------------------ teclas
    /** Devolve {modificador, tecla} no padrão HID. */
    static int[] codigo(String nome) {
        String n = nome.trim().toLowerCase();
        switch (n) {
            case "ctrl": case "ctrl_l": case "control": return new int[]{0x01, 0};
            case "shift": case "shift_l": return new int[]{0x02, 0};
            case "alt": case "alt_l": return new int[]{0x04, 0};
            case "cmd": case "win": case "super": return new int[]{0x08, 0};
            case "ctrl_r": return new int[]{0x10, 0};
            case "shift_r": return new int[]{0x20, 0};
            case "alt_gr": case "alt_r": return new int[]{0x40, 0};
            case "enter": return new int[]{0, 0x28};
            case "esc": return new int[]{0, 0x29};
            case "backspace": return new int[]{0, 0x2A};
            case "tab": return new int[]{0, 0x2B};
            case "space": return new int[]{0, 0x2C};
            case "caps_lock": return new int[]{0, 0x39};
            case "delete": return new int[]{0, 0x4C};
            case "right": return new int[]{0, 0x4F};
            case "left": return new int[]{0, 0x50};
            case "down": return new int[]{0, 0x51};
            case "up": return new int[]{0, 0x52};
        }
        if (n.length() == 1) {
            char c = n.charAt(0);
            if (c >= 'a' && c <= 'z') return new int[]{0, 0x04 + (c - 'a')};
            if (c >= '1' && c <= '9') return new int[]{0, 0x1E + (c - '1')};
            if (c == '0') return new int[]{0, 0x27};
        }
        if (n.startsWith("f")) {
            try {
                int f = Integer.parseInt(n.substring(1));
                if (f >= 1 && f <= 12) return new int[]{0, 0x3A + f - 1};
            } catch (NumberFormatException ignorado) { }
        }
        return new int[]{0, 0};
    }

    /** Relatório cru de uma tecla com modificadores, sem mexer no estado global. */
    /** Relatório de mouse (report id 2): botões, dx, dy, roda. */
    boolean enviarMouse(int botoes, int dx, int dy, int roda) {
        BluetoothDevice d = pc;
        BluetoothHidDevice h = hid;
        if (d == null || h == null) return false;
        int bx = Math.max(-127, Math.min(127, dx));
        int by = Math.max(-127, Math.min(127, dy));
        int br = Math.max(-127, Math.min(127, roda));
        byte[] r = new byte[]{(byte) botoes, (byte) bx, (byte) by, (byte) br};
        try {
            return h.sendReport(d, 2, r);
        } catch (SecurityException e) {
            return false;
        }
    }

    android.os.PowerManager.WakeLock travaCpu;

    /** Mantém a CPU acordada enquanto o texto é enviado, mesmo em segundo plano. */
    void segurarCpu(boolean ligar) {
        try {
            if (travaCpu == null) {
                android.os.PowerManager pm =
                        (android.os.PowerManager) getSystemService(POWER_SERVICE);
                travaCpu = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "ditaai:envio");
                travaCpu.setReferenceCounted(false);
            }
            if (ligar) {
                if (!travaCpu.isHeld()) travaCpu.acquire(300000);
            } else if (travaCpu.isHeld()) {
                travaCpu.release();
            }
        } catch (Exception ignorado) { }
    }

    boolean enviarRaw(int mods, int usage) {
        BluetoothDevice d = pc;
        BluetoothHidDevice h = hid;
        if (d == null || h == null) return false;
        byte[] r = new byte[8];
        r[0] = (byte) mods;
        if (usage != 0) r[2] = (byte) usage;
        try {
            return h.sendReport(d, 1, r);
        } catch (SecurityException e) {
            return false;
        }
    }

    boolean enviar() {
        BluetoothDevice d = pc;
        BluetoothHidDevice h = hid;
        if (d == null || h == null) return false;
        byte[] r = new byte[8];
        r[0] = (byte) modificadores;
        for (int i = 0; i < teclas.size() && i < 6; i++) r[2 + i] = (byte) (int) teclas.get(i);
        try {
            return h.sendReport(d, 1, r);
        } catch (SecurityException e) {
            return false;
        }
    }

    void pausa(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignorado) { }
    }

    void apertar(String combo) {
        for (String p : combo.split("\\+")) {
            int[] k = codigo(p);
            if (k[0] != 0) modificadores |= k[0];
            else if (k[1] != 0 && !teclas.contains(k[1])) teclas.add(k[1]);
            enviar();
            pausa(15);
        }
    }

    void soltar(String combo) {
        String[] partes = combo.split("\\+");
        for (int i = partes.length - 1; i >= 0; i--) {
            int[] k = codigo(partes[i]);
            if (k[0] != 0) modificadores &= ~k[0];
            else teclas.remove(Integer.valueOf(k[1]));
            enviar();
            pausa(15);
        }
    }

    void soltarTudo() {
        fila.execute(() -> {
            modificadores = 0;
            teclas.clear();
            enviar();
        });
    }

    // ------------------------------------------------------------ tela
    void status(String tipo, String texto) {
        ultimoTipo = tipo;
        ultimoTexto = texto;
        ui.post(() -> {
            if (web != null) web.evaluateJavascript("window.sefStatus && window.sefStatus("
                    + JSONObject.quote(tipo) + "," + JSONObject.quote(texto) + ")", null);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (registrado && pc == null) conectarSalvo();
    }

    @Override
    protected void onPause() {
        super.onPause();
        soltarTudo(); // nunca deixa tecla presa
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(btEstado); } catch (Exception ignorado) { }
        try {
            if (hid != null) {
                if (registrado) hid.unregisterApp();
                adaptador.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid);
            }
        } catch (Exception ignorado) { }
    }

    long ultimoVoltar;

    @Override
    public void onBackPressed() {
        try {
            web.evaluateJavascript("(window.sefVoltar ? window.sefVoltar() : false) === true", valor -> {
                if (!"true".equals(valor)) sairComDoisToques();
            });
        } catch (Exception e) {
            sairComDoisToques();
        }
    }

    /** Primeiro Voltar avisa; segundo, em até 2 s, sai do app. */
    void sairComDoisToques() {
        long agora = System.currentTimeMillis();
        if (agora - ultimoVoltar < 2000) {
            moveTaskToBack(true);
            return;
        }
        ultimoVoltar = agora;
        status("aviso", "Toque em Voltar de novo para sair.");
    }

    // ------------------------------------------------------------ serviço
    void iniciarServico() {
        try {
            Intent i = new Intent(this, ServicoTeclado.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
        } catch (Exception ignorado) { }
    }

    /** Tenta reconectar sozinho, com espera crescente. */
    void agendarReconexao() {
        final String end = prefs.getString("pc", "");
        if (end.isEmpty()) return;
        tentativasReconexao++;
        long espera = tentativasReconexao <= 8 ? 5000L : 30000L;
        ui.postDelayed(() -> {
            if (hid == null || !registrado || pc != null) return;
            try {
                BluetoothDevice d = adaptador.getRemoteDevice(end);
                status("aviso", "Reconectando… (tentativa " + tentativasReconexao + ")");
                hid.connect(d);
            } catch (Exception ignorado) { }
            agendarReconexao();
        }, espera);
    }

    // ------------------------------------------------------------ voz
    String acumulado = "";
    String ultimoParcial = "";
    volatile boolean segurando;
    volatile boolean jaEnviado;

    Intent intencaoEscuta() {
        Intent i = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        i.putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        return i;
    }

    /** Cria o reconhecedor cedo, para a primeira fala não pagar o custo. */
    void prepararFala() {
        try {
            if (fala == null && android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
                fala = android.speech.SpeechRecognizer.createSpeechRecognizer(this);
                fala.setRecognitionListener(new Ouvinte());
            }
        } catch (Exception ignorado) { }
    }

    void iniciarFala() {
        ui.post(() -> {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 2);
                status("aviso", "Permita o microfone e segure de novo.");
                return;
            }
            if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
                status("erro", "Ditado do Android indisponível neste aparelho.");
                return;
            }
            if (fala == null) {
                fala = android.speech.SpeechRecognizer.createSpeechRecognizer(this);
                fala.setRecognitionListener(new Ouvinte());
            }
            acumulado = "";
            ultimoParcial = "";
            jaEnviado = false;
            falaCancelada = false;
            segurando = true;
            ouvindo = true;
            status("aviso", "Ouvindo… solte para enviar.");
            try {
                fala.startListening(intencaoEscuta());
            } catch (Exception e) {
                segurando = false;
                ouvindo = false;
                status("erro", "Não consegui ouvir: " + e.getMessage());
            }
        });
    }

    /** O reconhecedor encerra sozinho nas pausas; enquanto o dedo está preso,
        ele apenas acumula e volta a ouvir — nada é enviado. */
    void continuarOuvindo() {
        ui.postDelayed(() -> {
            if (!segurando || falaCancelada || fala == null) return;
            try {
                fala.startListening(intencaoEscuta());
            } catch (Exception ignorado) {
                segurando = false;
            }
        }, 120);
    }

    void pararFala(boolean confirmar) {
        segurando = false;
        ouvindo = false;
        try {
            web.post(() -> {
                if (web != null) web.evaluateJavascript(
                        "window.sefOuvindo && window.sefOuvindo(false)", null);
            });
        } catch (Exception ignorado) { }
        if (!confirmar) {
            falaCancelada = true;
            jaEnviado = true;
        }
        ui.post(() -> {
            if (fala == null) return;
            status("aviso", confirmar ? "Enviando o que foi falado…" : "Cancelando…");
            try { fala.stopListening(); } catch (Exception ignorado) { }
            if (confirmar) {
                enviarAcumulado();
                // se o resultado final não vier, usa o último texto parcial
                ui.postDelayed(() -> {
                    if (!jaEnviado && acumulado.trim().isEmpty() && !ultimoParcial.trim().isEmpty()) {
                        acumulado = ultimoParcial;
                        enviarAcumulado();
                    }
                }, 900);
            }
        });
    }

    /** Envia só ao soltar; o Enter vai depois de todo o texto. */
    void enviarAcumulado() {
        if (jaEnviado) return;
        String texto = acumulado.trim();
        if (texto.isEmpty()) return;
        jaEnviado = true;
        mostrarFala(texto);
        enviarTexto(texto, true);
        acumulado = "";
        ultimoParcial = "";
    }

    void resultadoFala(Bundle dados, boolean fim) {
        java.util.ArrayList<String> lista = dados.getStringArrayList(
                android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
        String texto = (lista != null && !lista.isEmpty()) ? lista.get(0) : "";
        if (falaCancelada) {
            falaCancelada = false;
            return;
        }
        if (!fim) {
            ultimoParcial = texto;
            if (!texto.isEmpty()) {
                mostrarFala(acumulado.isEmpty() ? texto : acumulado + " " + texto);
            }
            return;
        }
        ultimoParcial = "";
        if (!texto.isEmpty()) {
            acumulado = acumulado.isEmpty() ? texto : acumulado + " " + texto;
            mostrarFala(acumulado);
        }
        if (segurando) {
            continuarOuvindo();
            return;
        }
        enviarAcumulado();
    }

    void mostrarFala(String texto) {
        final String t = texto;
        web.post(() -> {
            try {
                if (web != null) web.evaluateJavascript(
                        "window.sefFala && window.sefFala(" + JSONObject.quote(t) + ")", null);
            } catch (Exception ignorado) { }
        });
    }

    class Ouvinte implements android.speech.RecognitionListener {
        public void onReadyForSpeech(Bundle b) {
            status("aviso", "Ouvindo… solte para enviar.");
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE));
            } catch (Exception ignorado) { }
            try {
                web.post(() -> {
                    if (web != null) web.evaluateJavascript(
                            "window.sefOuvindo && window.sefOuvindo(true)", null);
                });
            } catch (Exception ignorado) { }
        }
        public void onBeginningOfSpeech() { }
        public void onRmsChanged(float f) { }
        public void onBufferReceived(byte[] b) { }
        public void onEndOfSpeech() { }
        public void onEvent(int tipo, Bundle b) { }
        public void onError(int codigo) {
            if (falaCancelada) {
                falaCancelada = false;
                status("aviso", "Cancelado.");
                return;
            }
            // 6 = silêncio, 7 = não entendeu, 8 = ocupado: segue ouvindo
            if (segurando && (codigo == 6 || codigo == 7 || codigo == 8)) {
                continuarOuvindo();
                return;
            }
            segurando = false;
            ouvindo = false;
            if (jaEnviado) return;
            status("erro", "Ditado: erro " + codigo + ". Segure de novo.");
        }
        public void onResults(Bundle b) { resultadoFala(b, true); }
        public void onPartialResults(Bundle b) { resultadoFala(b, false); }
    }

    // ------------------------------------------------------------ digitar
    void digitarTexto(String texto) {
        enviarTexto(texto, false);
    }

    /** Digita o texto e, se pedido, pressiona Enter no fim. */
    void enviarTexto(String texto, boolean comEnter) {
        if (texto == null || texto.isEmpty()) return;
        String t = texto.replace("\r", "").replace("\t", " ");
        final String conteudo = t;
        fila.execute(() -> {
            segurarCpu(true);
            try {
                digitarAgora(conteudo);
                if (comEnter) {
                    pausa(120); // deixa a última tecla (e teclas mortas) assentarem
                    enviarRaw(0, 0x28); pausa(30);
                    enviarRaw(0, 0); pausa(30);
                }
                final String enviado = conteudo;
                web.post(() -> {
                    try {
                        if (web != null) web.evaluateJavascript(
                                "window.sefEnviado && window.sefEnviado(" + JSONObject.quote(enviado) + ")", null);
                    } catch (Exception ignorado) { }
                });
                status("ok", (comEnter ? "Enviado" : "Texto digitado")
                        + " (" + conteudo.length() + " caracteres)");
            } finally {
                segurarCpu(false);
            }
        });
    }

    /** Laço de digitação; roda na fila, nunca na thread da interface. */
    void digitarAgora(String conteudo) {
        for (int i = 0; i < conteudo.length(); i++) {
            char c = conteudo.charAt(i);
            if (c == '\n') {
                enviarRaw(0, 0x28); pausa(30);
                enviarRaw(0, 0); pausa(30);
                continue;
            }
            int[][] seq = TEXTO.get(String.valueOf(c));
            if (seq == null) continue;
            for (int[] passo : seq) {
                enviarRaw(passo[0], passo[1]); pausa(22);
                enviarRaw(0, 0); pausa(22);
            }
        }
    }

    class Ponte {
        /** tipo: "tocar", "apertar" (segurar) ou "soltar". */
        @JavascriptInterface
        public boolean acao(String combo, String tipo) {
            if (pc == null) return false;
            fila.execute(() -> {
                if ("tocar".equals(tipo)) {
                    apertar(combo);
                    pausa(40);
                    soltar(combo);
                } else if ("apertar".equals(tipo)) {
                    apertar(combo);
                } else if ("soltar".equals(tipo)) {
                    soltar(combo);
                }
            });
            return true;
        }

        /** Digita no PC o texto digitado/ditado no celular (layout ABNT2). */
        @JavascriptInterface
        public void digitar(String texto) {
            digitarTexto(texto);
        }

        /** Envia o texto e pressiona Enter no PC. */
        @JavascriptInterface
        public void enviar(String texto) {
            enviarTexto(texto, true);
        }

        /** Começa a ouvir; o texto reconhecido é enviado ao soltar. */
        /** Reconecta ao último PC sem passar pelas configurações. */
        @JavascriptInterface
        public void reconectar() {
            tentativasReconexao = 0;
            String end = prefs.getString("pc", "");
            if (end.isEmpty()) {
                status("aviso", "Nenhum PC salvo. Use ⚙ para parear.");
                return;
            }
            conectar(end);
        }

        @JavascriptInterface
        public void mouseMover(int dx, int dy) {
            enviarMouse(0, dx, dy, 0);
        }

        @JavascriptInterface
        public void mouseClique(int botao, boolean apertado) {
            enviarMouse(apertado ? (1 << Math.max(0, botao - 1)) : 0, 0, 0, 0);
        }

        @JavascriptInterface
        public void mouseRoda(int delta) {
            enviarMouse(0, 0, 0, delta);
        }

        @JavascriptInterface
        public void falarIniciar() {
            iniciarFala();
        }

        @JavascriptInterface
        public void falarConfirmar() {
            pararFala(true);
        }

        @JavascriptInterface
        public void falarCancelar() {
            pararFala(false);
        }

        @JavascriptInterface
        public String pareados() {
            JSONArray a = new JSONArray();
            try {
                if (adaptador != null) {
                    for (BluetoothDevice d : adaptador.getBondedDevices()) {
                        JSONObject o = new JSONObject();
                        o.put("nome", nome(d));
                        o.put("end", d.getAddress());
                        o.put("atual", pc != null && pc.equals(d));
                        a.put(o);
                    }
                }
            } catch (Exception ignorado) { }
            return a.toString();
        }

        @JavascriptInterface
        public void conectar(String end) {
            if (hid == null || adaptador == null) return;
            prefs.edit().putString("pc", end).apply();
            try {
                BluetoothDevice d = adaptador.getRemoteDevice(end);
                if (pc != null && !pc.equals(d)) hid.disconnect(pc);
                status("aviso", "Conectando a " + nome(d) + "…");
                hid.connect(d);
            } catch (Exception e) {
                status("erro", "Não consegui conectar. Pareie de novo pelo PC.");
            }
        }

        @JavascriptInterface
        public void ficarVisivel() {
            ui.post(() -> {
                try {
                    Intent i = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
                    i.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180);
                    startActivity(i);
                } catch (Exception ignorado) { }
            });
        }

        @JavascriptInterface
        public void vibrar(int ms) {
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(VibrationEffect.createOneShot(Math.max(1, ms), VibrationEffect.DEFAULT_AMPLITUDE));
            } catch (Exception ignorado) { }
        }
    }
}
