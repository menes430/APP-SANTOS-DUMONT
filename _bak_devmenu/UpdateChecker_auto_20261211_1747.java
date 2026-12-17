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
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String l;
                    while ((l = br.readLine()) != null) sb.append(l);
                    br.close();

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
                prefs.edit().putLong(PREF_ULTIMA_VERIF, System.currentTimeMillis()).apply();
                if (r == null || activity.isFinishing()) return;
                String versaoAtual = getVersaoAtual(ctx);
                if (compararVersao(r[0], versaoAtual) > 0) {
                    UpdateDialog.mostrar(activity, r[0], r[1], r[2]);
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
        String[] a = v1.split("\\.");
        String[] b = v2.split("\\.");
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? parseIntSafe(a[i]) : 0;
            int y = i < b.length ? parseIntSafe(b[i]) : 0;
            if (x != y) return x - y;
        }
        return 0;
    }

    private static int parseIntSafe(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }
}
