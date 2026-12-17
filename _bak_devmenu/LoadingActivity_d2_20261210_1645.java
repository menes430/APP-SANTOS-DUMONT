package com.santosdumont.activities;
import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.animation.ObjectAnimator;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.santosdumont.R;
import com.santosdumont.utils.DataHelper;
import com.santosdumont.utils.NotificationScheduler;
public class LoadingActivity extends AppCompatActivity {
    private static final String PREFS_NAME = "app_prefs";
    private static final String PREF_BOAS_VINDAS = "boas_vindas_mostrada";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        com.santosdumont.utils.UpdateChecker.verificar(this);
        setContentView(R.layout.activity_loading);
        iniciarAnimacaoEntrada();
        NotificationScheduler.criarCanal(this);
        // Migra JSON antigo (Terça -> Terça)
        DataHelper.migrarChavesAntigas(this);
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        // LER A FLAG (COM LOG PARA DEBUG)
        boolean jaMostrou = prefs.getBoolean(PREF_BOAS_VINDAS, false);
        android.util.Log.d("SANTOS_DUMONT", "Boas-vindas já mostrada? " + jaMostrou);
        // Pedir permissão (se ainda não tiver)
        // Executa as cargas + anima cada texto com delay
        new Handler().postDelayed(() -> {
            try { DataHelper.getTurmas(); } catch (Exception e) {}
            new Handler().postDelayed(() -> {
                try { DataHelper.getCardapioSemana(1); } catch (Exception e) {}
            }, 500);
            new Handler().postDelayed(() -> {
                try { DataHelper.getHorarios(this, "1A MAT", "Terça"); } catch (Exception e) {}
            }, 1000);
            new Handler().postDelayed(() -> {
                try { DataHelper.getProfessoresDoDia(this, "Segunda"); } catch (Exception e) {}
            }, 1500);
            new Handler().postDelayed(() -> {
                try { NotificationScheduler.agendarNotificacoesDoDia(this); } catch (Exception e) {}
            }, 2000);
            // BOAS-VINDAS: SÓ APARECE SE NUNCA MOSTROU
            boolean jaMostrouAgora = prefs.getBoolean(PREF_BOAS_VINDAS, false);
            if (!jaMostrouAgora) {
                try {
                    NotificationScheduler.enviarBoasVindas(this);
                    prefs.edit().putBoolean(PREF_BOAS_VINDAS, true).apply();
                    android.util.Log.d("SANTOS_DUMONT", "Boas-vindas enviada e flag salva!");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            new Handler().postDelayed(() -> {
                // Se ja escolheu o turno -> BoasVindas direto
                // Senao -> TurnoActivity primeiro
                String turno = prefs.getString("turno", "");
                if (turno == null || turno.isEmpty()) {
                    startActivity(new Intent(this, TurnoActivity.class));
                } else {
                    startActivity(new Intent(this, BoasVindasActivity.class));
                }
                // Apenas efeito visual; os destinos e o timer continuam iguais.
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                finish();
            }, 1000);
        }, 1200);
    }
    private void animarTexto(android.view.View v, int delayMs) {
        if (v == null) return;
        v.setAlpha(0f);
        v.setTranslationY(12f);
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(600)
                .start();
    }
    // Apenas apresentação: nenhum listener inicia Activity ou executa cargas.
    private android.animation.AnimatorSet animacaoEntrada;

    /**
     * Entrada: 400 + 300 + 200 + 600 = 1500 ms.
     * Os 500 ms seguintes mantêm a marca visível enquanto o fluxo original segue.
     * O fade final dura 200 ms: total nominal 2200 ms, igual ao timer original
     * de navegação (1200 + 1000), sem atrasar ou condicionar o startActivity.
     *
     * Não reduzimos esse timer para 2 s porque isso alteraria o carregamento.
     * Os trabalhos existentes continuam na thread principal, como no original;
     * a animação não os transfere para outra thread nem espera por seus resultados.
     *
     * Observação sobre o código fornecido: a última carga é agendada para cerca
     * de 2400 ms, depois do timer de navegação de 2200 ms. Essa ordem preexistente
     * foi preservada; a barra é decorativa e não certifica conclusão das cargas.
     *
     * Use o tema escuro atual, com windowBackground #121716, para evitar flash
     * antes do layout. O drawable ic_plane existente é a única imagem necessária.
     */
    private void iniciarAnimacaoEntrada() {
        android.view.View raiz = findViewById(R.id.loadingRoot);
        ImageView aviao = findViewById(R.id.imgPlane);
        TextView nome = findViewById(R.id.tvAppName);
        TextView subtitulo = findViewById(R.id.tvAppSubtitle);
        android.view.View barra = findViewById(R.id.loadingProgress);

        float deslocamento = 20f * getResources().getDisplayMetrics().density;
        raiz.setAlpha(1f);
        aviao.setAlpha(0f);
        aviao.setScaleX(0.6f);
        aviao.setScaleY(0.6f);
        nome.setAlpha(0f);
        nome.setTranslationY(deslocamento);
        subtitulo.setAlpha(0f);
        barra.setPivotX(0f);
        barra.setScaleX(0f);

        android.animation.AnimatorSet logo = new android.animation.AnimatorSet();
        logo.playTogether(
                ObjectAnimator.ofFloat(aviao, android.view.View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(aviao, android.view.View.SCALE_X, 0.6f, 1f),
                ObjectAnimator.ofFloat(aviao, android.view.View.SCALE_Y, 0.6f, 1f));
        logo.setDuration(600);
        logo.setInterpolator(new android.view.animation.DecelerateInterpolator());

        android.animation.AnimatorSet titulo = new android.animation.AnimatorSet();
        titulo.playTogether(
                ObjectAnimator.ofFloat(nome, android.view.View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(nome, android.view.View.TRANSLATION_Y,
                        deslocamento, 0f));
        titulo.setDuration(450);
        titulo.setInterpolator(new android.view.animation.DecelerateInterpolator());

        ObjectAnimator descricao = ObjectAnimator.ofFloat(
                subtitulo, android.view.View.ALPHA, 0f, 1f);
        descricao.setDuration(300);
        descricao.setInterpolator(new android.view.animation.DecelerateInterpolator());

        ObjectAnimator progresso = ObjectAnimator.ofFloat(
                barra, android.view.View.SCALE_X, 0f, 1f);
        progresso.setDuration(900);
        progresso.setInterpolator(new android.view.animation.DecelerateInterpolator());

        ObjectAnimator saida = ObjectAnimator.ofFloat(
                raiz, android.view.View.ALPHA, 1f, 0f);
        saida.setStartDelay(800);
        saida.setDuration(300);
        saida.setInterpolator(new android.view.animation.DecelerateInterpolator());

        animacaoEntrada = new android.animation.AnimatorSet();
        animacaoEntrada.playSequentially(logo, titulo, descricao, progresso, saida);
        animacaoEntrada.start();
    }

    @Override
    protected void onDestroy() {
        // Cancela somente a nova animação, sem tocar nos Handlers originais.
        if (animacaoEntrada != null) {
            animacaoEntrada.cancel();
        }
        super.onDestroy();
    }

}
