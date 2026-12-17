package com.santosdumont.motion;

import android.view.View;
import android.view.ViewGroup;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

/** Painel de perfil que desliza da direita com mola sutil; conteúdo entra em cascata (30ms). */
public final class DrawerMotion {
    private DrawerMotion() {}

    public static void abrir(View painel, ViewGroup conteudo) {
        painel.setVisibility(View.VISIBLE);
        painel.post(() -> {
            if (Motion.reduced(painel.getContext())) {
                painel.setTranslationX(0f);
                painel.setAlpha(0f);
                painel.animate().alpha(1f).setDuration(150).start();
                return;
            }
            painel.setTranslationX(painel.getWidth());
            SpringAnimation s = new SpringAnimation(painel, DynamicAnimation.TRANSLATION_X, 0f);
            s.getSpring().setDampingRatio(0.85f).setStiffness(SpringForce.STIFFNESS_MEDIUM); // bounce sutil
            s.start();
            Motion.stagger(conteudo, 30);
        });
    }

    public static void fechar(View painel) {
        painel.animate().translationX(painel.getWidth()).setDuration(250).setInterpolator(Motion.EXIT)
                .withEndAction(() -> painel.setVisibility(View.GONE)).start();
    }

    /** Solta um card/painel arrastado de volta à posição com mola. */
    public static void soltar(View v) {
        SpringAnimation x = new SpringAnimation(v, DynamicAnimation.TRANSLATION_X, 0f);
        SpringAnimation y = new SpringAnimation(v, DynamicAnimation.TRANSLATION_Y, 0f);
        x.getSpring().setDampingRatio(0.75f).setStiffness(SpringForce.STIFFNESS_LOW);
        y.getSpring().setDampingRatio(0.75f).setStiffness(SpringForce.STIFFNESS_LOW);
        x.start(); y.start();
    }
}
