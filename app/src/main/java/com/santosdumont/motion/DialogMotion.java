package com.santosdumont.motion;

import android.app.Dialog;
import android.view.View;
import android.view.Window;

/** Dialogs que expandem do ponto clicado (scale + alpha). */
public final class DialogMotion {
    private DialogMotion() {}

    /**
     * Chame no lugar de dialog.show(). origem = view clicada (FAB, card, lápis). Pode ser null (expande do centro).
     * Funciona com Dialog, AlertDialog e MaterialAlertDialogBuilder.create().
     */
    public static void showFrom(Dialog dialog, View origem, int duration) {
        dialog.show();
        Window w = dialog.getWindow();
        if (w == null) return;
        w.setWindowAnimations(0); // desliga a animação padrão do sistema
        View root = w.getDecorView();
        boolean r = Motion.reduced(root.getContext());
        root.setAlpha(0f);
        root.post(() -> {
            if (origem != null) {
                int[] o = new int[2], d = new int[2];
                origem.getLocationOnScreen(o);
                root.getLocationOnScreen(d);
                root.setPivotX(o[0] + origem.getWidth() / 2f - d[0]);
                root.setPivotY(o[1] + origem.getHeight() / 2f - d[1]);
            } else {
                root.setPivotX(root.getWidth() / 2f);
                root.setPivotY(root.getHeight() / 2f);
            }
            float s = r ? 1f : 0.8f;
            root.setScaleX(s); root.setScaleY(s);
            root.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(r ? 150 : duration).setInterpolator(Motion.ENTER).start();
        });
    }

    /** Fecha com fade + leve encolhimento (ease-in, 150ms). */
    public static void dismiss(Dialog dialog) {
        Window w = dialog.getWindow();
        if (w == null || !dialog.isShowing()) { dialog.dismiss(); return; }
        View root = w.getDecorView();
        root.animate().alpha(0f).scaleX(0.92f).scaleY(0.92f).setDuration(150)
                .setInterpolator(Motion.EXIT).withEndAction(dialog::dismiss).start();
    }
}
