package com.santosdumont.utils;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.santosdumont.R;

public class SobreAppDialog {

    public static void mostrar(Activity activity) {
        if (activity == null || activity.isFinishing()) return;

        View v = LayoutInflater.from(activity).inflate(R.layout.dialog_sobre_app, null);
        TextView tvVersao = v.findViewById(R.id.txtVersaoSobre);
        if (tvVersao != null) {
            tvVersao.setText("Versão " + activity.getString(R.string.app_version));
        }

        final android.app.Dialog dialog = new android.app.Dialog(activity);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        dialog.setContentView(v);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        View btnFechar = v.findViewById(R.id.btnSobreFechar);
        if (btnFechar != null) btnFechar.setOnClickListener(x -> dialog.dismiss());

        dialog.show();
        com.santosdumont.motion.Motion.enter(v, 40, 500, 0);
    }
}
