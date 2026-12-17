package com.santosdumont.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;

public class UpdateDialog {

    public static void mostrar(final Activity activity, String novaVersao, final String urlApk, String notas) {
        if (activity.isFinishing()) return;

        String msg = "Uma nova versão do app está disponível!\n\nVersão: " + novaVersao;
        if (notas != null && !notas.trim().isEmpty()) {
            msg += "\n\nO que mudou:\n" + notas.trim();
        }

        new AlertDialog.Builder(activity)
                .setTitle("Atualização disponível")
                .setMessage(msg)
                .setPositiveButton("Atualizar", (d, w) -> {
                    try {
                        activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(urlApk)));
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("Depois", null)
                .setCancelable(true)
                .show();
    }
}
