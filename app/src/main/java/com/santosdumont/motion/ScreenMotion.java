package com.santosdumont.motion;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.view.View;

import com.santosdumont.R;

/** Transições entre telas. */
public final class ScreenMotion {
    private ScreenMotion() {}

    /** Login → Home: fade + slide (300ms). Chame logo após startActivity(). */
    public static void fadeSlide(Activity a) {
        a.overridePendingTransition(R.anim.sd_enter_fade_slide, R.anim.sd_exit_fade);
    }

    /** Voltar: reverso. Chame em finish()/onBackPressed() da tela de destino. */
    public static void fadeSlideVoltar(Activity a) {
        a.overridePendingTransition(R.anim.sd_pop_enter_fade, R.anim.sd_pop_exit_fade_slide);
    }

    /** Home → detalhes com elemento compartilhado (o card cresce e vira a tela). */
    public static void abrirComCard(Activity a, Intent intent, View card, String nomeTransicao) {
        card.setTransitionName(nomeTransicao);
        ActivityOptions op = ActivityOptions.makeSceneTransitionAnimation(a, card, nomeTransicao);
        a.startActivity(intent, op.toBundle());
    }
}
