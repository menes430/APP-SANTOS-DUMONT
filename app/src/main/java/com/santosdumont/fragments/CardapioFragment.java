package com.santosdumont.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.santosdumont.R;
import com.santosdumont.adapters.CardapioPagerAdapter;
import com.santosdumont.utils.DataHelper;

public class CardapioFragment extends Fragment {

    private TabLayout tabSemanas;
    private ViewPager2 vpCardapio;
    private SharedPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_cardapio, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefs = requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);

        // AVISO 1a ABERTURA DA MERENDA
        if (!prefs.getBoolean("aviso_merenda_visto", false)) {
            com.santosdumont.utils.AvisoHelper.mostrarAvisoBloqueado(
                requireContext(),
                "Sobre a Merenda",
                "Pode haver inconsistência no cardápio por problemas internos na gerência, " +
                "como a quantia de alunos na escola ou falta de algum material alimentar.",
                com.santosdumont.utils.AvisoHelper.SEGUNDOS_BLOQUEIO
            );
            prefs.edit().putBoolean("aviso_merenda_visto", true).apply();
        }

        tabSemanas = view.findViewById(R.id.tab_semanas);
        vpCardapio = view.findViewById(R.id.vp_cardapio);
        final int SEMANAS_LEN = 4;
        final int MEIO = (Integer.MAX_VALUE / 2) - ((Integer.MAX_VALUE / 2) % SEMANAS_LEN);
        ImageButton btnMenu = view.findViewById(R.id.btnMenuSemana);

        com.santosdumont.utils.ColorTheme t = com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext());
        CardapioPagerAdapter pagerAdapter = com.santosdumont.utils.ThemePrefs.isPadrao(requireContext())
                ? new CardapioPagerAdapter(vpCardapio)
                : new CardapioPagerAdapter(vpCardapio, t);
        vpCardapio.setAdapter(pagerAdapter);
        // Animacao de arrastar (igual ao Horarios)
        if (com.santosdumont.utils.ThemePrefs.useCarousel(requireContext())) {
            vpCardapio.setPageTransformer(new com.santosdumont.utils.CarouselPageTransformer());
            vpCardapio.setOffscreenPageLimit(1);
        } else {
            vpCardapio.setPageTransformer((page, position) -> {
                if (position < -1) {
                    page.setAlpha(0f);
                } else if (position <= 1) {
                    page.setAlpha(1f - Math.abs(position));
                    page.setTranslationX(page.getWidth() * -position);
                } else {
                    page.setAlpha(0f);
                }
            });
        }
        final boolean[] sincronizando = {false};
        tabSemanas.removeAllTabs();
        for (int i = 0; i < SEMANAS_LEN; i++) {
            tabSemanas.addTab(tabSemanas.newTab().setText((i + 1) + "°"));
        }
        tabSemanas.addOnTabSelectedListener(new com.google.android.material.tabs.TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(com.google.android.material.tabs.TabLayout.Tab tab) {
                if (sincronizando[0]) return;
                vpCardapio.setCurrentItem(MEIO + tab.getPosition(), true);
            }
            @Override public void onTabUnselected(com.google.android.material.tabs.TabLayout.Tab tab) {}
            @Override public void onTabReselected(com.google.android.material.tabs.TabLayout.Tab tab) {}
        });

        vpCardapio.registerOnPageChangeCallback(new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                int real = position % SEMANAS_LEN;
                if (real < 0) real += SEMANAS_LEN;
                com.google.android.material.tabs.TabLayout.Tab tab = tabSemanas.getTabAt(real);
                if (tab != null && !tab.isSelected()) {
                    sincronizando[0] = true;
                    tab.select();
                    sincronizando[0] = false;
                }
            }
        });

        // Rola pra semana atual (sem animacao na abertura)
        sincronizarSemana(false);

        // Botao 3 pontinhos
        if (btnMenu != null) {
            btnMenu.setOnClickListener(v -> abrirDialogoSemana());
        }
        aplicarTemaNaTela(view);

    }

    @Override
    public void onResume() {
        super.onResume();
        // Sincroniza apenas o tab selecionado (sem reposicionar o pager — evita "volta longe")
        if (vpCardapio == null || tabSemanas == null) return;
        int semanaAtual = DataHelper.getSemanaAtual(requireContext());
        int real = (semanaAtual - 1) % 4;
        if (real < 0) real += 4;
        com.google.android.material.tabs.TabLayout.Tab tab = tabSemanas.getTabAt(real);
        if (tab != null && !tab.isSelected()) {
            tab.select();
        }
    }

    private void sincronizarSemana(boolean animar) {
        if (vpCardapio == null) return;
        int semanaAtual = DataHelper.getSemanaAtual(requireContext());
        int real = (semanaAtual - 1) % 4;
        if (real < 0) real += 4;
        int MEIO = (Integer.MAX_VALUE / 2) - ((Integer.MAX_VALUE / 2) % 4);
        int alvo = MEIO + real;
        if (vpCardapio.getCurrentItem() != alvo) {
            vpCardapio.setCurrentItem(alvo, animar);
        }
    }


    // ============================================================
    // APLICAR TEMA NA TELA DE CARDAPIO
    // ============================================================
    private void aplicarTemaNaTela(View view) {
        if (com.santosdumont.utils.ThemePrefs.isPadrao(requireContext())) return;
        com.santosdumont.utils.ColorTheme t = com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext());

        view.setBackgroundColor(t.getBackground());

        android.widget.TextView titulo = view.findViewById(R.id.txtTituloCardapio);
        if (titulo != null) titulo.setTextColor(t.getTextPrimary());

        if (tabSemanas != null) {
            tabSemanas.setSelectedTabIndicatorColor(t.getPrimary());
            tabSemanas.setTabTextColors(t.getTextSecondary(), t.getTextPrimary());
        }

    }

    private void abrirDialogoSemana() {
        final android.app.Dialog dialog = new android.app.Dialog(requireContext());
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        android.view.View root = android.view.LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_semana_cardapio, null);
        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        android.widget.LinearLayout ll = root.findViewById(R.id.llSemanas);
        int semanaAtual = DataHelper.getSemanaAtual(requireContext());
        for (int i = 1; i <= 4; i++) {
            final int semana = i;
            com.google.android.material.card.MaterialCardView card =
                    new com.google.android.material.card.MaterialCardView(requireContext());
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (8 * getResources().getDisplayMetrics().density);
            card.setLayoutParams(lp);
            card.setRadius(12 * getResources().getDisplayMetrics().density);
            card.setCardElevation(0);
            card.setCardBackgroundColor(semana == semanaAtual ? 0xFF0D99FF : 0xFF2C2C2E);
            card.setClickable(true);

            android.widget.TextView tv = new android.widget.TextView(requireContext());
            tv.setText("Semana " + semana + (semana == semanaAtual ? " (atual)" : ""));
            tv.setTextColor(semana == semanaAtual ? 0xFF001A2E : 0xFFFFFFFF);
            tv.setTextSize(15);
            int pad = (int) (14 * getResources().getDisplayMetrics().density);
            tv.setPadding(pad, pad, pad, pad);

            card.addView(tv);
            card.setOnClickListener(v -> {
                DataHelper.setSemanaReferencia(requireContext(), semana);
                int meio = (Integer.MAX_VALUE / 2) - ((Integer.MAX_VALUE / 2) % 4);
                vpCardapio.setCurrentItem(meio + ((semana - 1) % 4), true);
                Toast.makeText(requireContext(),
                        "Semana " + semana + " definida como atual",
                        Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
            ll.addView(card);
        }

        android.view.View btnCancelar = root.findViewById(R.id.btnCancelarSemana);
        if (btnCancelar != null) btnCancelar.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
        com.santosdumont.motion.Motion.enter(root, 40, 600, 0);
    }

}
