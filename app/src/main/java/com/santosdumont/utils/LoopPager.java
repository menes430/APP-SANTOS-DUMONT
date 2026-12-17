package com.santosdumont.utils;

import android.view.View;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

/**
 * Faz o ViewPager2 dar a volta: arrastar além de Sexta vai para Segunda,
 * e arrastar antes de Segunda vai para Sexta. Funciona com TabLayoutMediator.
 *
 * Uso (depois do setAdapter):
 *   LoopPager.ativar(vpHorarios);
 *   LoopPager.ativar(vpProf);
 *   LoopPager.ativar(vpCardapio);
 */
public final class LoopPager {

    private LoopPager() {}

    /** Animação de troca de dia (mesma para Horários, Professores e Merenda). */
    public static final ViewPager2.PageTransformer TRANSICAO_DIA = (page, pos) -> {
        float abs = Math.abs(pos);
        if (abs >= 1f) { page.setAlpha(0f); return; }
        page.setAlpha(1f - abs * 0.5f);
        float escala = 1f - abs * 0.06f;
        page.setScaleX(escala);
        page.setScaleY(escala);
    };

    public static void ativar(ViewPager2 vp) {
        ativar(vp, true);
    }

    /** @param aplicarTransicao false se a tela já tiver o próprio PageTransformer. */
    public static void ativar(ViewPager2 vp, boolean aplicarTransicao) {
        if (vp == null) return;
        if (aplicarTransicao) vp.setPageTransformer(TRANSICAO_DIA);

        vp.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            private boolean arrastando = false;
            private boolean mudouPagina = false;
            private float ultimoOffset = 0f;
            private int paginaInicio = 0;
            private float direcao = 0f; // >0 indo pra frente, <0 voltando

            @Override public void onPageScrollStateChanged(int state) {
                if (state == ViewPager2.SCROLL_STATE_DRAGGING) {
                    arrastando = true;
                    mudouPagina = false;
                    direcao = 0f;
                    paginaInicio = vp.getCurrentItem();
                } else if (state == ViewPager2.SCROLL_STATE_IDLE && arrastando) {
                    arrastando = false;
                    RecyclerView.Adapter<?> a = vp.getAdapter();
                    if (a == null || mudouPagina) return;
                    int ultimo = a.getItemCount() - 1;
                    if (ultimo <= 0) return;
                    int atual = vp.getCurrentItem();
                    if (atual != paginaInicio) return;
                    if (atual == ultimo && direcao >= 0f) pular(vp, 0);
                    else if (atual == 0 && direcao <= 0f) pular(vp, ultimo);
                }
            }

            @Override public void onPageScrolled(int position, float offset, int px) {
                if (!arrastando) return;
                if (offset > ultimoOffset && offset > 0f) direcao = 1f;
                else if (offset < ultimoOffset) direcao = -1f;
                ultimoOffset = offset;
                if (position != paginaInicio || offset > 0f) {
                    // houve movimento real entre páginas no meio da lista
                    if (position != paginaInicio && position + 1 != paginaInicio) mudouPagina = true;
                }
            }

            @Override public void onPageSelected(int position) {
                if (arrastando && position != paginaInicio) mudouPagina = true;
            }
        });
    }

    /** Pula para o outro extremo com o mesmo efeito de entrada (fade + leve escala). */
    private static void pular(ViewPager2 vp, int destino) {
        View alvo = vp;
        alvo.animate().cancel();
        alvo.animate().alpha(0f).setDuration(110).withEndAction(() -> {
            vp.setCurrentItem(destino, false);
            alvo.setScaleX(0.96f);
            alvo.setScaleY(0.96f);
            alvo.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(220)
                    .setInterpolator(new androidx.interpolator.view.animation.FastOutSlowInInterpolator())
                    .start();
        }).start();
    }
}
