package com.santosdumont.utils;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.AsyncTask;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Verifica se ha nova versao no GitHub Releases.
 * Repo: menes430/APP-SANTOS-DUMONT
 * Cache: 1x por dia (SharedPreferences: update_ultima_verificacao)
 */
public class UpdateChecker {

    private static final String REPO = "menes430/APP-SANTOS-DUMONT";
    private static final String API_URL = "https://api.github.com/repos/" + REPO + "/releases/latest";
    private static final String PREF_ULTIMA_VERIF = "update_ultima_verificacao";
    private static final long UM_DIA_MS = 24 * 60 * 60 * 1000L;

    public interface Callback {
        void onResult(String novaVersao, String urlApk, String notas);
    }

    public static void verificar(final Activity activity) {
        final Context ctx = activity.getApplicationContext();
        final SharedPreferences prefs = ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);

        long ultima = prefs.getLong(PREF_ULTIMA_VERIF, 0);
        long agora = System.currentTimeMillis();
        if (agora - ultima < UM_DIA_MS) {
            return; // ja verificou hoje
        }

        new AsyncTask<Void, Void, String[]>() {
            @Override
            protected String[] doInBackground(Void... voids) {
                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(API_URL).openConnection();
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);
                    BufferedReader br = null;
                    StringBuilder sb = new StringBuilder();
                    try {
                        br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                        String l;
                        while ((l = br.readLine()) != null) sb.append(l);
                    } finally {
                        if (br != null) try { br.close(); } catch (Exception ignored) {}
                    }

                    JSONObject obj = new JSONObject(sb.toString());
                    String tag = obj.optString("tag_name", "").replace("v", "").trim();
                    String body = obj.optString("body", "");
                    String urlApk = null;

                    JSONArray assets = obj.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.getJSONObject(i);
                            String name = a.optString("name", "");
                            if (name.endsWith(".apk")) {
                                urlApk = a.optString("browser_download_url", null);
                                break;
                            }
                        }
                    }
                    if (tag.isEmpty() || urlApk == null) return null;
                    return new String[]{tag, urlApk, body};
                } catch (Exception e) {
                    return null;
                }
            }

            @Override
            protected void onPostExecute(String[] r) {
                if (r != null) prefs.edit().putLong(PREF_ULTIMA_VERIF, System.currentTimeMillis()).apply();
                if (r == null || activity.isFinishing()) return;
                String versaoAtual = getVersaoAtual(ctx);
                if (compararVersao(r[0], versaoAtual) > 0) {
                    UpdateDialog.mostrar(activity, r[0], r[1], r[2], true);
                }
            }
        }.execute();
    }

    private static String getVersaoAtual(Context ctx) {
        try {
            return ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0.0.0";
        }
    }

    private static int compararVersao(String v1, String v2) {
        String aNorm = normalizarVersao(v1);
        String bNorm = normalizarVersao(v2);
        String[] a = aNorm.split("[.-]");
        String[] b = bNorm.split("[.-]");
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            String xa = i < a.length ? a[i] : "0";
            String xb = i < b.length ? b[i] : "0";
            boolean xaNum = xa.matches("\\d+");
            boolean xbNum = xb.matches("\\d+");
            if (xaNum && xbNum) {
                int x = parseIntSafe(xa);
                int y = parseIntSafe(xb);
                if (x != y) return x - y;
            } else {
                int c = xa.compareToIgnoreCase(xb);
                if (c != 0) return c;
            }
        }
        return 0;
    }

    private static String normalizarVersao(String v) {
        if (v == null) return "0";
        String r = v.trim();
        if (r.startsWith("v") || r.startsWith("V")) r = r.substring(1);
        return r;
    }

    private static int parseIntSafe(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }

    // ============================================================
    // BAIXA O APK VIA DownloadManager E ABRE O INSTALADOR
    // ============================================================
    public static void baixarEInstalar(final android.app.Activity activity, final String urlApk, final String versao) {
        try {
            android.app.DownloadManager dm = (android.app.DownloadManager)
                    activity.getSystemService(android.content.Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                // fallback: abre navegador
                activity.startActivity(new android.content.Intent(
                        android.content.Intent.ACTION_VIEW, android.net.Uri.parse(urlApk)));
                return;
            }

            String nomeArquivo = "SantosDumont_" + (versao == null ? "update" : versao) + ".apk";
            // Salva em external files dir (nao precisa de permissao em Android 10+)
            java.io.File destinoFile = new java.io.File(activity.getExternalFilesDir(
                    android.os.Environment.DIRECTORY_DOWNLOADS), nomeArquivo);
            try {
                if (destinoFile.getParentFile() != null) destinoFile.getParentFile().mkdirs();
                java.io.File[] antigos = destinoFile.getParentFile().listFiles(
                        (dir, name) -> name.startsWith("SantosDumont_") && name.endsWith(".apk"));
                if (antigos != null) {
                    for (java.io.File f : antigos) {
                        if (!f.getName().equals(nomeArquivo)) f.delete();
                    }
                }
            } catch (Exception ignored) {}
            android.net.Uri destino = android.net.Uri.fromFile(destinoFile);

            android.app.DownloadManager.Request req = new android.app.DownloadManager.Request(
                    android.net.Uri.parse(urlApk));
            req.setTitle("Atualizando Santos Dumont");
            req.setDescription("Baixando nova versão...");
            req.setNotificationVisibility(
                    android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationUri(destino);
            req.setMimeType("application/vnd.android.package-archive");

            final long id = dm.enqueue(req);
            android.widget.Toast.makeText(activity, "Baixando atualização...", android.widget.Toast.LENGTH_LONG).show();

            // Polling simples: espera o download terminar e abre o instalador
            final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
            final Runnable[] poll = new Runnable[1];
            poll[0] = new Runnable() {
                int tentativas = 0;
                @Override public void run() {
                    android.app.DownloadManager dm2 = (android.app.DownloadManager)
                            activity.getSystemService(android.content.Context.DOWNLOAD_SERVICE);
                    android.database.Cursor c = dm2.query(new android.app.DownloadManager.Query().setFilterById(id));
                    if (c != null && c.moveToFirst()) {
                        int status = c.getInt(c.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_STATUS));
                        c.close();
                        if (status == android.app.DownloadManager.STATUS_SUCCESSFUL) {
                            java.io.File dirDown2 = android.os.Environment.getExternalStoragePublicDirectory(
                                    android.os.Environment.DIRECTORY_DOWNLOADS);
                            instalarApk(activity, new java.io.File(dirDown2, "SantosDumont_" + (versao == null ? "update" : versao) + ".apk"));
                            return;
                        } else if (status == android.app.DownloadManager.STATUS_FAILED) {
                            android.widget.Toast.makeText(activity, "Falha no download. Abrindo navegador...", android.widget.Toast.LENGTH_LONG).show();
                            activity.startActivity(new android.content.Intent(
                                    android.content.Intent.ACTION_VIEW, android.net.Uri.parse(urlApk)));
                            return;
                        }
                    } else if (c != null) { c.close(); }
                    tentativas++;
                    if (tentativas < 120) { // 2 minutos max
                        handler.postDelayed(poll[0], 1000);
                    }
                }
            };
            handler.postDelayed(poll[0], 1000);
        } catch (Exception e) {
            // fallback: navegador
            try {
                activity.startActivity(new android.content.Intent(
                        android.content.Intent.ACTION_VIEW, android.net.Uri.parse(urlApk)));
            } catch (Exception ignored) {}
        }
    }

    private static void instalarApk(android.app.Activity activity, java.io.File apk) {
        try {
            if (!apk.exists()) return;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                if (!activity.getPackageManager().canRequestPackageInstalls()) {
                    android.content.Intent perm = new android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            android.net.Uri.parse("package:" + activity.getPackageName()));
                    activity.startActivity(perm);
                    android.widget.Toast.makeText(activity,
                            "Permita instalar apps desconhecidos para atualizar.",
                            android.widget.Toast.LENGTH_LONG).show();
                    return;
                }
            }
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
            android.net.Uri uri;
            uri = androidx.core.content.FileProvider.getUriForFile(
                    activity, activity.getPackageName() + ".fileprovider", apk);
            intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            android.widget.Toast.makeText(activity, "Erro ao instalar. Abra o arquivo manualmente.", android.widget.Toast.LENGTH_LONG).show();
        }
    }


    // Ignora o cache e forca a verificacao (para o botao "Verificar atualizacoes")
    public static void verificarForcado(final android.app.Activity activity) {
        try {
            android.content.SharedPreferences prefs = activity.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE);
            prefs.edit().remove("update_ultima_verificacao").apply();
        } catch (Exception ignored) {}

        if (activity == null || activity.isFinishing()) return;
        new android.os.AsyncTask<Void, Void, String[]>() {
            @Override protected String[] doInBackground(Void... voids) {
                try {
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(
                            "https://api.github.com/repos/menes430/APP-SANTOS-DUMONT/releases/latest").openConnection();
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);
                    java.io.BufferedReader br = null;
                    StringBuilder sb = new StringBuilder();
                    try {
                        br = new java.io.BufferedReader(
                                new java.io.InputStreamReader(conn.getInputStream(), "UTF-8"));
                        String l;
                        while ((l = br.readLine()) != null) sb.append(l);
                    } finally {
                        if (br != null) try { br.close(); } catch (Exception ignored) {}
                    }
                    org.json.JSONObject obj = new org.json.JSONObject(sb.toString());
                    String tag = obj.optString("tag_name", "").replace("v", "").trim();
                    String body = obj.optString("body", "");
                    String urlApk = null;
                    org.json.JSONArray assets = obj.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            org.json.JSONObject a = assets.getJSONObject(i);
                            if (a.optString("name", "").endsWith(".apk")) {
                                urlApk = a.optString("browser_download_url", null);
                                break;
                            }
                        }
                    }
                    if (tag.isEmpty() || urlApk == null) return null;
                    return new String[]{tag, urlApk, body};
                } catch (Exception e) { return null; }
            }
            @Override protected void onPostExecute(String[] r) {
                if (r == null) {
                    android.widget.Toast.makeText(activity, "Não foi possível verificar. Tente novamente.", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                String versaoAtual;
                try {
                    versaoAtual = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
                } catch (Exception e) { versaoAtual = "0.0.0"; }

                if (compararVersao(r[0], versaoAtual) > 0) {
                    UpdateDialog.mostrar(activity, r[0], r[1], r[2], false); // nao bloqueante
                } else {
                    android.widget.Toast.makeText(activity, "Você já está na versão mais recente (" + versaoAtual + ")", android.widget.Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();
    }


    // Verifica atualizacao SEM Activity (notifica se houver versao nova)
    public static void verificarSemActivity(final android.content.Context ctx) {
        new android.os.AsyncTask<Void, Void, String[]>() {
            @Override protected String[] doInBackground(Void... voids) {
                try {
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(
                            "https://api.github.com/repos/menes430/APP-SANTOS-DUMONT/releases/latest").openConnection();
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setConnectTimeout(4000);
                    conn.setReadTimeout(4000);
                    java.io.BufferedReader br = null;
                    StringBuilder sb = new StringBuilder();
                    try {
                        br = new java.io.BufferedReader(
                                new java.io.InputStreamReader(conn.getInputStream(), "UTF-8"));
                        String l;
                        while ((l = br.readLine()) != null) sb.append(l);
                    } finally {
                        if (br != null) try { br.close(); } catch (Exception ignored) {}
                    }
                    org.json.JSONObject obj = new org.json.JSONObject(sb.toString());
                    String tag = obj.optString("tag_name", "").replace("v", "").trim();
                    String body = obj.optString("body", "");
                    String urlApk = null;
                    org.json.JSONArray assets = obj.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            org.json.JSONObject a = assets.getJSONObject(i);
                            if (a.optString("name", "").endsWith(".apk")) {
                                urlApk = a.optString("browser_download_url", null);
                                break;
                            }
                        }
                    }
                    if (tag.isEmpty() || urlApk == null) return null;
                    return new String[]{tag, urlApk, body};
                } catch (Exception e) { return null; }
            }
            @Override protected void onPostExecute(String[] r) {
                if (r == null) return;
                android.content.SharedPreferences prefs = ctx.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE);
                prefs.edit().putLong(PREF_ULTIMA_VERIF, System.currentTimeMillis()).apply();
                String versaoAtual;
                try {
                    versaoAtual = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName;
                } catch (Exception e) { versaoAtual = "0.0.0"; }
                if (compararVersao(r[0], versaoAtual) > 0) {
                    String jaNotificada = prefs.getString("update_versao_notificada", "");
                    if (!r[0].equals(jaNotificada)) {
                        NotificationHelper.enviarNotificacaoUpdate(ctx, r[0]);
                        prefs.edit().putString("update_versao_notificada", r[0]).apply();
                    }
                }
            }
        }.execute();
    }

}
