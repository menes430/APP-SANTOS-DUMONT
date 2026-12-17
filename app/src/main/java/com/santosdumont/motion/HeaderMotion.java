package com.santosdumont.motion;

import android.widget.TextView;

import androidx.core.widget.NestedScrollView;

/** Cabeçalho que encolhe ao rolar (Home, Horários, Trabalhos). Título vai de 21sp para ~16sp. */
public final class HeaderMotion {
    private HeaderMotion() {}

    public static void encolherAoRolar(NestedScrollView scroll, TextView titulo) {
        final float limite = 120 * scroll.getResources().getDisplayMetrics().density;
        titulo.setPivotX(0f);
        scroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, x, y, ox, oy) -> {
            float t = Math.min(1f, y / limite);
            float s = 1f - 0.24f * t;
            titulo.setPivotY(titulo.getHeight());
            titulo.setScaleX(s);
            titulo.setScaleY(s);
            titulo.setAlpha(1f - 0.15f * t);
        });
    }
}
