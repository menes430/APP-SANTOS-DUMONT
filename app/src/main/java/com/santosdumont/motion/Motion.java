package com.santosdumont.motion;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.ProgressBar;

import androidx.interpolator.view.animation.FastOutLinearInInterpolator;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

/** Utilitários de Motion UI do Santos Dumont (Android nativo, sem bibliotecas externas). */
public final class Motion {
    private Motion() {}

    // Durações (ms)
    public static final int MICRO = 100, MICRO_MED = 150, MICRO_LONG = 200;
    public static final int SCREEN = 300, DIALOG = 250, LIST_ITEM = 250;

    // Easings
    public static final Interpolator ENTER = new FastOutSlowInInterpolator();   // ease-out
    public static final Interpolator EXIT = new FastOutLinearInInterpolator();  // ease-in
    public static final Interpolator MOVE = new AccelerateDecelerateInterpolator(); // ease-in-out

    /** "Reduzir movimento": true quando a escala de animação do sistema é 0. Nesse caso, usar só fade. */
    public static boolean reduced(Context c) {
        try {
            return Settings.Global.getFloat(c.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (Exception e) { return false; }
    }

    private static float dp(View v, float dp) { return dp * v.getResources().getDisplayMetrics().density; }

    /** Feedback de toque: encolhe ao pressionar e volta ao soltar. Não consome o clique. */
    public static void press(View v, float scale) {
        if (v == null) return;
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(scale).scaleY(scale).setDuration(MICRO).setInterpolator(ENTER).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(MICRO).setInterpolator(ENTER).start();
                    break;
            }
            return false; // o clique continua funcionando
        });
    }

    /** Entrada com fade + deslize. fromDp positivo = vem de baixo; negativo = vem de cima. */
    public static void enter(View v, float fromDp, int duration, int delay) {
        if (v == null) return;
        boolean r = reduced(v.getContext());
        v.setAlpha(0f);
        v.setTranslationY(r ? 0f : dp(v, fromDp));
        v.animate().alpha(1f).translationY(0f).setStartDelay(delay)
                .setDuration(r ? 150 : duration).setInterpolator(ENTER).start();
    }

    /** Cascata: filhos diretos do container entram um após o outro. */
    public static void stagger(ViewGroup container, int staggerMs) {
        if (container == null) return;
        for (int i = 0; i < container.getChildCount(); i++) {
            enter(container.getChildAt(i), 16, LIST_ITEM, i * staggerMs);
        }
    }

    /** Pop: escala 1 → peak → 1 (média atualizada, dia selecionado, ícone da barra). */
    public static void pop(View v, float peak, int duration) {
        if (v == null || reduced(v.getContext())) return;
        v.animate().cancel();
        v.setScaleX(1f); v.setScaleY(1f);
        v.animate().scaleX(peak).scaleY(peak).setDuration(duration / 2).setInterpolator(ENTER)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f)
                        .setDuration(duration / 2).setInterpolator(MOVE).start())
                .start();
    }

    /** Barra de progresso crescendo até o valor (0–100). */
    public static void progress(ProgressBar bar, int value, int duration) {
        if (bar == null) return;
        if (reduced(bar.getContext())) { bar.setProgress(value); return; }
        ObjectAnimator a = ObjectAnimator.ofInt(bar, "progress", 0, value);
        a.setDuration(duration); a.setInterpolator(ENTER); a.start();
    }

    /** Remove um item de um LinearLayout: sai com fade + slide; os outros se reorganizam com ease-in-out. */
    public static void removeFromList(ViewGroup list, View item, Runnable afterRemove) {
        if (list == null || item == null) return;
        android.animation.LayoutTransition lt = new android.animation.LayoutTransition();
        lt.setDuration(250);
        lt.setInterpolator(android.animation.LayoutTransition.CHANGE_DISAPPEARING, MOVE);
        lt.setAnimator(android.animation.LayoutTransition.DISAPPEARING, null);
        list.setLayoutTransition(lt);
        boolean r = reduced(item.getContext());
        item.animate().alpha(0f).translationX(r ? 0f : dp(item, 48)).setDuration(200).setInterpolator(EXIT)
                .withEndAction(() -> {
                    list.removeView(item);
                    if (afterRemove != null) afterRemove.run();
                    list.postDelayed(() -> list.setLayoutTransition(null), 300);
                }).start();
    }

    /** Animação de sucesso: escala 0.5 → 1.0 → 1.2 → 1.0 em 300ms, e some depois. */
    public static void success(View check) {
        if (check == null) return;
        check.setVisibility(View.VISIBLE);
        check.setAlpha(0f);
        check.setScaleX(0.5f); check.setScaleY(0.5f);
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(300);
        a.setInterpolator(MOVE);
        a.addUpdateListener(an -> {
            float t = (float) an.getAnimatedValue();
            float s = t < 0.4f ? 0.5f + (t / 0.4f) * 0.5f          // 0.5 → 1.0
                    : t < 0.7f ? 1f + ((t - 0.4f) / 0.3f) * 0.2f    // 1.0 → 1.2
                    : 1.2f - ((t - 0.7f) / 0.3f) * 0.2f;           // 1.2 → 1.0
            check.setScaleX(s); check.setScaleY(s);
            check.setAlpha(Math.min(1f, t * 3f));
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                check.animate().alpha(0f).setStartDelay(600).setDuration(150).setInterpolator(EXIT)
                        .withEndAction(() -> check.setVisibility(View.GONE)).start();
            }
        });
        a.start();
    }

    /** Erro de formulário: tremida curta e sutil (sem bounce exagerado). */
    public static void error(View v) {
        if (v == null) return;
        if (reduced(v.getContext())) { v.setAlpha(0.4f); v.animate().alpha(1f).setDuration(150).start(); return; }
        float d = dp(v, 6);
        ObjectAnimator a = ObjectAnimator.ofFloat(v, "translationX", 0, -d, d, -d / 2, d / 2, 0);
        a.setDuration(250); a.setInterpolator(MOVE); a.start();
    }

    /** Muda a cor de fundo com animação (botões P/F da Frequência). */
    public static void tint(View v, int fromColor, int toColor) {
        if (v == null) return;
        ValueAnimator a = ValueAnimator.ofObject(new ArgbEvaluator(), fromColor, toColor);
        a.setDuration(MICRO_LONG); a.setInterpolator(MOVE);
        a.addUpdateListener(an -> v.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf((int) an.getAnimatedValue())));
        a.start();
    }

    /** Pulse contínuo e leve (feriados). Retorna o animador para cancelar em onDestroyView. */
    public static ObjectAnimator pulse(View v) {
        if (v == null || reduced(v.getContext())) return null;
        android.animation.PropertyValuesHolder sx = android.animation.PropertyValuesHolder.ofFloat("scaleX", 1f, 1.05f, 1f);
        android.animation.PropertyValuesHolder sy = android.animation.PropertyValuesHolder.ofFloat("scaleY", 1f, 1.05f, 1f);
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v, sx, sy);
        a.setDuration(1000); a.setRepeatCount(ValueAnimator.INFINITE); a.setInterpolator(MOVE);
        a.start();
        return a;
    }

    /** Troca de conteúdo ao mudar de aba (Seg–Sex, semanas, turmas): slide + fade em 250ms. */
    public static void swapContent(View content, boolean forward, Runnable updateContent) {
        if (content == null) { if (updateContent != null) updateContent.run(); return; }
        boolean r = reduced(content.getContext());
        float off = r ? 0f : dp(content, 24) * (forward ? 1 : -1);
        content.animate().cancel();
        content.animate().alpha(0f).translationX(-off).setDuration(100).setInterpolator(EXIT)
                .withEndAction(() -> {
                    if (updateContent != null) updateContent.run();
                    content.setTranslationX(off);
                    content.animate().alpha(1f).translationX(0f).setDuration(150).setInterpolator(ENTER).start();
                }).start();
    }
}
