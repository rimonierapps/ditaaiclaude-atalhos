package br.rimonier.ditaaiclaude;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Lista de IAs que podem receber o ditado e quais o usuário deixou marcadas. */
class Provedores {

    static class Ia {
        final String id;          // identifica a escolha salva
        final String nome;
        final List<String> pacotes;   // apps possíveis, em ordem de preferência
        final List<String> janelas;   // outros pacotes que podem desenhar a tela

        Ia(String nome, String pacotes, String janelas) {
            this.nome = nome;
            this.pacotes = Arrays.asList(pacotes.split(","));
            this.janelas = janelas.isEmpty()
                    ? new ArrayList<>() : Arrays.asList(janelas.split(","));
            this.id = this.pacotes.get(0);
        }

        String instalado(Context c) {
            for (String p : pacotes) {
                if (c.getPackageManager().getLaunchIntentForPackage(p) != null) return p;
            }
            return null;
        }

        boolean ehJanela(CharSequence pacote) {
            return pacote != null
                    && (pacotes.contains(pacote.toString()) || janelas.contains(pacote.toString()));
        }
    }

    static final Ia[] CONHECIDAS = {
            new Ia("ChatGPT", "com.openai.chatgpt", ""),
            new Ia("Claude", "com.anthropic.claude", ""),
            new Ia("Copilot", "com.microsoft.copilot", ""),
            new Ia("DeepSeek", "com.deepseek.chat", ""),
            // o ícone do Gemini abre uma tela que pertence ao app Google
            new Ia("Gemini", "com.google.android.apps.bard", "com.google.android.googlequicksearchbox"),
            new Ia("Grok", "ai.x.grok", ""),
            new Ia("Kimi", "com.moonshot.kimichat", ""),
            new Ia("Manus", "tech.butterfly.app", ""),
            new Ia("Meta AI", "com.facebook.stella", ""),
            new Ia("MiniMax", "com.minimax.ai", ""),
            new Ia("Mistral Vibe (ex-Le Chat)", "ai.mistral.chat", ""),
            new Ia("Perplexity", "ai.perplexity.app.android", ""),
            new Ia("Poe", "com.poe.android", ""),
            new Ia("Qwen", "ai.qwenlm.chat.android,com.tongyi.intl", ""),
    };

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("envio", Context.MODE_PRIVATE);
    }

    private static Set<String> ler(Context c, String chave, String padrao) {
        Set<String> s = new LinkedHashSet<>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString(chave, padrao));
            for (int i = 0; i < a.length(); i++) s.add(a.getString(i));
        } catch (Exception ignorado) { }
        return s;
    }

    private static void gravar(Context c, String chave, Set<String> s) {
        prefs(c).edit().putString(chave, new JSONArray(s).toString()).apply();
    }

    static Set<String> marcadas(Context c) {
        return ler(c, "ativas", "[\"com.openai.chatgpt\",\"com.anthropic.claude\"]");
    }

    static synchronized void marcar(Context c, String id, boolean ligar) {
        Set<String> s = marcadas(c);
        if (ligar) s.add(id); else s.remove(id);
        gravar(c, "ativas", s);
    }

    /** Inclui um app que não está na lista e já o deixa marcado. */
    static synchronized void adicionar(Context c, String pacote) {
        Set<String> s = ler(c, "extras", "[]");
        s.add(pacote);
        gravar(c, "extras", s);
        marcar(c, pacote, true);
    }

    static synchronized void remover(Context c, String pacote) {
        Set<String> s = ler(c, "extras", "[]");
        s.remove(pacote);
        gravar(c, "extras", s);
        marcar(c, pacote, false);
    }

    /** Todas (conhecidas + adicionadas), em ordem alfabética. */
    static List<Ia> todas(Context c) {
        List<Ia> l = new ArrayList<>(Arrays.asList(CONHECIDAS));
        PackageManager pm = c.getPackageManager();
        for (String p : ler(c, "extras", "[]")) {
            String nome = p;
            try {
                nome = pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString();
            } catch (Exception ignorado) { }
            l.add(new Ia(nome, p, ""));
        }
        l.sort((a, b) -> a.nome.compareToIgnoreCase(b.nome));
        return l;
    }

    static List<Ia> ativas(Context c) {
        Set<String> m = marcadas(c);
        List<Ia> l = new ArrayList<>();
        for (Ia i : todas(c)) if (m.contains(i.id)) l.add(i);
        return l;
    }

    static String json(Context c) {
        JSONArray a = new JSONArray();
        try {
            Set<String> m = marcadas(c);
            Set<String> extras = ler(c, "extras", "[]");
            for (Ia i : todas(c)) {
                a.put(new JSONObject().put("id", i.id).put("nome", i.nome)
                        .put("instalado", i.instalado(c) != null)
                        .put("ativo", m.contains(i.id))
                        .put("extra", extras.contains(i.id))
                        .put("ultimo", prefs(c).getString("res_" + i.id, "")));
            }
        } catch (Exception ignorado) { }
        return a.toString();
    }

    /** Apps instalados que ainda não estão na lista. */
    static String outrosJson(Context c) {
        Set<String> vistos = new HashSet<>();
        vistos.add(c.getPackageName());
        for (Ia i : todas(c)) vistos.addAll(i.pacotes);
        PackageManager pm = c.getPackageManager();
        List<String[]> l = new ArrayList<>();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(i, 0)) {
            String p = r.activityInfo.packageName;
            if (vistos.add(p)) l.add(new String[]{p, r.loadLabel(pm).toString()});
        }
        l.sort((a, b) -> a[1].compareToIgnoreCase(b[1]));
        JSONArray a = new JSONArray();
        try {
            for (String[] x : l) a.put(new JSONObject().put("id", x[0]).put("nome", x[1]));
        } catch (Exception ignorado) { }
        return a.toString();
    }
}
