package com.santosdumont.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.santosdumont.utils.PresencaHelper;

public class DialogPresencaActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // B3: permite aparecer sobre a tela de bloqueio e acender a tela
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }

        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        String turma = prefs.getString("turma_usuario", "1A MAT");

        mostrarDialogo(turma);
    }

    private void mostrarDialogo(final String turma) {
        android.view.View v = android.view.LayoutInflater.from(this)
                .inflate(com.santosdumont.R.layout.dialog_presenca_escola, null);

        com.santosdumont.utils.ColorTheme t = com.santosdumont.utils.ThemePrefs.getColorTheme(this);
        boolean padrao = com.santosdumont.utils.ThemePrefs.isPadrao(this);
        int fundo = padrao ? 0xFF1E1E1E : t.getSurface();
        int textoP = padrao ? 0xFFFFFFFF : t.getTextPrimary();
        int textoS = padrao ? 0xFFB0B0B0 : t.getTextSecondary();
        int cor = t.getPrimary();
        float dp = getResources().getDisplayMetrics().density;

        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(fundo);
        bg.setCornerRadius(24 * dp);
        v.setBackground(bg);

        ((android.widget.TextView) v.findViewById(com.santosdumont.R.id.txtPresencaTitulo)).setTextColor(textoP);
        ((android.widget.TextView) v.findViewById(com.santosdumont.R.id.txtPresencaMensagem)).setTextColor(textoS);
        ((android.widget.ImageView) v.findViewById(com.santosdumont.R.id.imgPresencaIcone)).setColorFilter(cor);
        ((android.widget.TextView) v.findViewById(com.santosdumont.R.id.txtPresencaNao)).setTextColor(textoP);
        ((android.widget.ImageView) v.findViewById(com.santosdumont.R.id.imgPresencaNao)).setColorFilter(textoP);

        android.view.View btnSim = v.findViewById(com.santosdumont.R.id.btnPresencaSim);
        android.view.View btnNao = v.findViewById(com.santosdumont.R.id.btnPresencaNao);

        android.graphics.drawable.GradientDrawable bgSim = new android.graphics.drawable.GradientDrawable();
        bgSim.setColor(cor);
        bgSim.setCornerRadius(16 * dp);
        btnSim.setBackground(bgSim);

        android.graphics.drawable.GradientDrawable bgNao = new android.graphics.drawable.GradientDrawable();
        bgNao.setColor(android.graphics.Color.TRANSPARENT);
        bgNao.setCornerRadius(16 * dp);
        bgNao.setStroke((int) (1.5f * dp), textoS);
        btnNao.setBackground(bgNao);

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(v)
                .setCancelable(false)
                .create();

        btnSim.setOnClickListener(x -> {
            PresencaHelper.salvarResposta(this, false);
            dialog.dismiss();
            irParaShell();
        });
        btnNao.setOnClickListener(x -> {
            PresencaHelper.salvarResposta(this, true);
            PresencaHelper.marcarFaltaNasRestantes(this, turma);
            dialog.dismiss();
            irParaShell();
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
    }

    private void irParaShell() {
        startActivity(new Intent(this, ShellActivity.class));
        finish();
    }

    @Override
    @android.annotation.SuppressLint("MissingSuperCall")
    public void onBackPressed() {
        // Nao permite voltar sem responder
    }
}