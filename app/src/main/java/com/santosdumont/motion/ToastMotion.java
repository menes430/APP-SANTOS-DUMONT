package com.santosdumont.motion;

import android.app.Activity;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.santosdumont.R;

/** Toast próprio: entra com fade + slide de baixo (200ms) e sai com fade (150ms). Não bloqueia toques. */
public final class ToastMotion {
    private ToastMotion() {}

    public static void mostrar(Activity a, String texto) {
        ViewGroup raiz = a.findViewById(android.R.id.content);
        View v = LayoutInflater.from(a).inflate(R.layout.view_toast, raiz, false);
        ((TextView) v.findViewById(R.id.tvToast)).setText(texto);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = (int) (120 * a.getResources().getDisplayMetrics().density); // acima da barra
        raiz.addView(v, lp);
        Motion.enter(v, 24, 200, 0);
        v.postDelayed(() -> v.animate().alpha(0f).setDuration(150).setInterpolator(Motion.EXIT)
                .withEndAction(() -> raiz.removeView(v)).start(), 2200);
    }
}
