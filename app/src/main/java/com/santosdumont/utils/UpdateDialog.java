package com.santosdumont.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.santosdumont.R;

public class UpdateDialog {

    public static void mostrar(final Activity activity, final String novaVersao, final String urlApk, String notas) {
        mostrar(activity, novaVersao, urlApk, notas, false);
    }

    public static void mostrar(final Activity activity, final String novaVersao, final String urlApk, String notas, final boolean bloqueante) {
        if (activity.isFinishing()) return;

        View v = LayoutInflater.from(activity).inflate(R.layout.dialog_update, null);

        TextView tvVersao = v.findViewById(R.id.tvUpdateVersao);
        TextView tvNotas = v.findViewById(R.id.tvUpdateNotas);
        View btnAtualizar = v.findViewById(R.id.btnUpdateAtualizar);
        View btnDepois = v.findViewById(R.id.btnUpdateDepois);

        if (tvVersao != null) tvVersao.setText("Versão " + novaVersao + " disponível");
        if (tvNotas != null) {
            if (notas != null && !notas.trim().isEmpty()) {
                tvNotas.setText(notas.trim());
            } else {
                tvNotas.setText("Uma nova versão do app está disponível.\nBaixe agora para continuar usando os recursos mais recentes.");
            }
        }

        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(v)
                .setCancelable(false)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        if (btnAtualizar != null) {
            btnAtualizar.setOnClickListener(x -> {
                dialog.dismiss();
                UpdateChecker.baixarEInstalar(activity, urlApk, novaVersao);
            });
        }
        if (btnDepois != null) {
            if (bloqueante) {
                btnDepois.setVisibility(View.GONE);
            } else {
                btnDepois.setOnClickListener(x -> dialog.dismiss());
            }
        }

        dialog.show();
    }
}
