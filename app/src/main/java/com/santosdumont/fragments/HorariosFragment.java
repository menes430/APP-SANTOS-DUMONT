package com.santosdumont.fragments;

import android.content.SharedPreferences;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.santosdumont.R;
import com.santosdumont.adapters.HorarioAdapter;
import com.santosdumont.models.Aula;
import com.santosdumont.utils.DataHelper;

import java.util.Calendar;
import java.util.List;

public class HorariosFragment extends Fragment {

    private androidx.viewpager2.widget.ViewPager2 vpHorarios;
    private com.google.android.material.tabs.TabLayout tabDias;
    private String diaAtual;
    private int versaoDados = -1;
    private AlertDialog dialogEdicao;

    private static final String SEGUNDA = "Segunda";
    private static final String TERCA = "Terça";
    private static final String QUARTA = "Quarta";
    private static final String QUINTA = "Quinta";
    private static final String SEXTA = "Sexta";
    private static final String[] DIAS = {SEGUNDA, TERCA, QUARTA, QUINTA, SEXTA};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_horarios, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tabDias = view.findViewById(R.id.tab_dias_horario);
        vpHorarios = view.findViewById(R.id.vp_horarios);

        int diaSemana = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        if (diaAtual == null) switch (diaSemana) {
            case Calendar.MONDAY:    diaAtual = SEGUNDA; break;
            case Calendar.TUESDAY:   diaAtual = TERCA;   break;
            case Calendar.WEDNESDAY: diaAtual = QUARTA;  break;
            case Calendar.THURSDAY:  diaAtual = QUINTA;  break;
            case Calendar.FRIDAY:    diaAtual = SEXTA;   break;
            default:                 diaAtual = SEGUNDA;
        }

        final int posInicial = com.santosdumont.adapters.HorarioPagerAdapter.posicaoPorDia(diaAtual);
        // rolagem infinita: MEIO e multiplo de 5 para que MEIO+dia caia no dia certo
        final int MEIO = 1000; // perto do inicio: da espaco para rolar para os DOIS lados

        final com.santosdumont.utils.ColorTheme tema = com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext());
        com.santosdumont.adapters.HorarioPagerAdapter pagerAdapter =
                com.santosdumont.utils.ThemePrefs.isPadrao(requireContext())
                        ? new com.santosdumont.adapters.HorarioPagerAdapter(vpHorarios, turmaAtual(),
                            (aula, pos, dia) -> abrirDialogoEdicao(aula, pos, dia))
                        : new com.santosdumont.adapters.HorarioPagerAdapter(vpHorarios, tema, turmaAtual(),
                            (aula, pos, dia) -> abrirDialogoEdicao(aula, pos, dia));
        vpHorarios.setAdapter(pagerAdapter);
        versaoDados = com.santosdumont.utils.DataCache.versao();
        vpHorarios.setOverScrollMode(android.view.View.OVER_SCROLL_NEVER);

        final String[] ABREV = {"Seg", "Ter", "Qua", "Qui", "Sex"};
        // Tabs manuais (5 páginas fixas)
        tabDias.removeAllTabs();
        for (int i = 0; i < 5; i++) {
            tabDias.addTab(tabDias.newTab().setText(ABREV[i]));
        }
        final boolean[] sincronizando = {false};
        // Seleciona a aba do dia atual (sem disparar onTabSelected e sobrescrever o pager)
        sincronizando[0] = true;
        com.google.android.material.tabs.TabLayout.Tab tabInicial = tabDias.getTabAt(posInicial);
        if (tabInicial != null) tabInicial.select();
        sincronizando[0] = false;
        tabDias.addOnTabSelectedListener(new com.google.android.material.tabs.TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(com.google.android.material.tabs.TabLayout.Tab tab) {
                if (sincronizando[0]) return;
                int atualPag = vpHorarios.getCurrentItem();
                int alvoPag = atualPag - Math.floorMod(atualPag, DIAS.length) + tab.getPosition();
                vpHorarios.setCurrentItem(alvoPag, true);
            }
            @Override public void onTabUnselected(com.google.android.material.tabs.TabLayout.Tab tab) {}
            @Override public void onTabReselected(com.google.android.material.tabs.TabLayout.Tab tab) {}
        });

        vpHorarios.registerOnPageChangeCallback(new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                int real = position % DIAS.length;
                if (real < 0) real += DIAS.length;
                diaAtual = DIAS[real];
                com.google.android.material.tabs.TabLayout.Tab tab = tabDias.getTabAt(real);
                if (tab != null && !tab.isSelected()) {
                    sincronizando[0] = true;
                    tab.select();
                    sincronizando[0] = false;
                }
                // Rolagem infinita nos DOIS sentidos: se chegar perto da borda,
                // reseta silenciosamente para o MEIO (sem animacao, sem loop)
                if (position < 10 || position > Integer.MAX_VALUE - 10) {
                    vpHorarios.setCurrentItem(MEIO + real, false);
                }
            }
        });

        vpHorarios.setCurrentItem(MEIO + posInicial, false);

        // Carrossel (rollback via ThemePrefs.useCarousel)
        if (com.santosdumont.utils.ThemePrefs.useCarousel(requireContext())) {
            vpHorarios.setPageTransformer(new com.santosdumont.utils.CarouselPageTransformer());
            vpHorarios.setOffscreenPageLimit(1);
        } else {
            // N17: Slide + Fade (fallback)
            vpHorarios.setPageTransformer((page, position) -> {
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

        aplicarTemaNaTela(view);
    }

    @Override
    public void onResume() {
        super.onResume();
        // NAO reposiciona: deixa o ViewPager2 restaurar sozinho.
        // Reposicionar no onResume era a causa do "volta longe" (B1.3).
        int versaoAtual = com.santosdumont.utils.DataCache.versao();
        if (versaoAtual != versaoDados) {
            versaoDados = versaoAtual;
            if (vpHorarios != null && vpHorarios.getAdapter() != null) {
                vpHorarios.getAdapter().notifyItemRangeChanged(0, vpHorarios.getAdapter().getItemCount());
            }
        }
        if (getView() != null) aplicarTemaNaTela(getView());
    }

    private String turmaAtual() {
        SharedPreferences prefs = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE);
        return prefs.getString("turma_usuario", "1A MAT");
    }

    @Override
    public void onDestroyView() {
        // Não limpa o adapter aqui: o ViewPager2 recicla sozinho e limpar
        // forçava o onResume a tentar recriar tudo (causa do B1.3).
        if (dialogEdicao != null) { dialogEdicao.dismiss(); dialogEdicao = null; }
        super.onDestroyView();
    }






    private void abrirDialogoEdicao(final Aula aula, final int posicao, final String dia) {
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_editar_aula_sd, null);

        TextView tvTitulo = v.findViewById(R.id.tvTituloEditarAulaSD);
        final Spinner spMateria = v.findViewById(R.id.spMateriaSD);
        final Spinner spProfessor = v.findViewById(R.id.spProfessorSD);
        final android.widget.EditText edtTextoLivre = v.findViewById(R.id.edtTextoLivreSD);
        final android.widget.EditText edtProfLivre = v.findViewById(R.id.edtProfLivreSD);
        final CheckBox cbSemAula = v.findViewById(R.id.cbSemAulaSD);
        final CheckBox cbTextoLivre = v.findViewById(R.id.cbTextoLivreSD);
        final CheckBox cbMudarTodos = v.findViewById(R.id.cbMudarTodosSD);
        final View headerApar = v.findViewById(R.id.headerAparenciaAula);
        final View containerApar = v.findViewById(R.id.containerAparenciaAula);
        final TextView chevronApar = v.findViewById(R.id.chevronAparenciaAula);
        final View previewCor = v.findViewById(R.id.previewCorBarra);
        cbMudarTodos.setChecked(true);
        final com.santosdumont.utils.ColorSquareView squareCor = v.findViewById(R.id.squareCorBarra);
        final com.santosdumont.utils.BrightnessBarView barCor = v.findViewById(R.id.barCorBarra);
        View btnCancelar = v.findViewById(R.id.btnCancelarSD);
        View btnResetar = v.findViewById(R.id.btnResetarSD);
        View btnSalvar = v.findViewById(R.id.btnSalvarSD);

        if (tvTitulo != null) tvTitulo.setText("Editar aula - " + aula.getHorario());

        java.util.List<String> materias = DataHelper.getTodasMaterias();
        android.widget.ArrayAdapter<String> adMat = new android.widget.ArrayAdapter<>(
                requireContext(), R.layout.item_spinner, materias);
        adMat.setDropDownViewResource(R.layout.item_spinner);
        spMateria.setAdapter(adMat);
        spMateria.setPopupBackgroundDrawable(
                androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_dropdown_turma));
        int posMat = materias.indexOf(aula.getDisciplina());
        if (posMat >= 0) spMateria.setSelection(posMat);

        java.util.List<String> profs = DataHelper.getProfessoresDaMateria(aula.getDisciplina());
        android.widget.ArrayAdapter<String> adProf = new android.widget.ArrayAdapter<>(
                requireContext(), R.layout.item_spinner, profs);
        adProf.setDropDownViewResource(R.layout.item_spinner);
        spProfessor.setAdapter(adProf);
        spProfessor.setPopupBackgroundDrawable(
                androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_dropdown_turma));
        int posProf = profs.indexOf(aula.getProfessor());
        if (posProf >= 0) spProfessor.setSelection(posProf);

        final boolean[] primeiraSelMat = {true};
        spMateria.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String mat = (String) spMateria.getItemAtPosition(position);
                java.util.List<String> novaLista = DataHelper.getProfessoresDaMateria(mat);
                android.widget.ArrayAdapter<String> novoAd = new android.widget.ArrayAdapter<>(
                        requireContext(), R.layout.item_spinner, novaLista);
                novoAd.setDropDownViewResource(R.layout.item_spinner);
                String profSel = primeiraSelMat[0] ? aula.getProfessor() : null;
                primeiraSelMat[0] = false;
                spProfessor.setAdapter(novoAd);
                if (profSel != null) {
                    int ip = novaLista.indexOf(profSel);
                    if (ip >= 0) spProfessor.setSelection(ip);
                }
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        edtTextoLivre.setText(aula.getDisciplina());
        edtProfLivre.setText(aula.getProfessor());
        // Funcao que calcula a cor final (com cor morta e modo claro)
        final java.util.function.IntUnaryOperator aplicarEfeitos = cor -> {
            int c = cor;
            return c;
        };

        // ColorSquareView: pre-seleciona a cor atual (HSV)
        final float[] estadoCor = new float[3];
        final boolean[] corMudou = {false};
        // Inicializa com azul (210, 100, 100) se nao houver cor definida
        if (aula.corBarra != 0) {
            android.graphics.Color.colorToHSV(aula.corBarra, estadoCor);
            estadoCor[1] *= 100f;
            estadoCor[2] *= 100f;
        } else {
            estadoCor[0] = 210f; estadoCor[1] = 100f; estadoCor[2] = 70f;
        }
        // SEMPRE aplica a cor no ColorSquareView (as cores aparecem)
        squareCor.setHue(estadoCor[0]);
        squareCor.setSat(estadoCor[1]);
        squareCor.setBrilho(estadoCor[2]);
        if (barCor != null) {
            barCor.setBrightness((int) estadoCor[2]);
        }
        squareCor.setOnHueChangeListener(h -> estadoCor[0] = h);
        squareCor.setOnSatChangeListener(sat -> estadoCor[1] = sat);
        if (barCor != null) {
            barCor.setOnBrightnessChangeListener(b -> estadoCor[2] = b);
        }

        // Accordion Aparência (abre/fecha)
        final boolean[] aparAberto = {false};
        Runnable aplicarApar = () -> {
            if (containerApar != null) containerApar.setVisibility(aparAberto[0] ? View.VISIBLE : View.GONE);
            if (chevronApar != null) chevronApar.setText(aparAberto[0] ? "▲" : "▼");
        };
        if (headerApar != null) {
            headerApar.setOnClickListener(x -> {
                aparAberto[0] = !aparAberto[0];
                aplicarApar.run();
            });
        }
        aplicarApar.run();

        // syncUI: recalcula a cor (HSV) e atualiza o preview
        final Runnable syncUI = () -> {
            int cor = android.graphics.Color.HSVToColor(new float[]{
                    estadoCor[0], estadoCor[1] / 100f, estadoCor[2] / 100f});

            if (previewCor != null) {
                if (previewCor instanceof com.google.android.material.card.MaterialCardView) {
                    ((com.google.android.material.card.MaterialCardView) previewCor).setCardBackgroundColor(cor);
                } else {
                    previewCor.setBackgroundColor(cor);
                }
            }
        };

        // Listeners (igual ao ThemeEditor): atualiza o estado + syncUI
        squareCor.setOnHueChangeListener(h -> { estadoCor[0] = h; corMudou[0] = true; syncUI.run(); });
        squareCor.setOnSatChangeListener(sat -> { estadoCor[1] = sat; corMudou[0] = true; syncUI.run(); });
        if (barCor != null) {
            barCor.setOnBrightnessChangeListener(b -> { estadoCor[2] = b; corMudou[0] = true; squareCor.setBrilho(b); syncUI.run(); });
        }

        // Bloqueia o ScrollView enquanto mexe no quadrado/barra (igual ao ThemeEditor)
        squareCor.setOnTouchListener((vv, event) -> {
            vv.getParent().requestDisallowInterceptTouchEvent(true);
            if (event.getAction() == android.view.MotionEvent.ACTION_UP) {
                vv.performClick();
            }
            return false;
        });
        if (barCor != null) {
            barCor.setOnTouchListener((vv, event) -> {
                vv.getParent().requestDisallowInterceptTouchEvent(true);
                return false;
            });
        }

        if (aula.corBarra != 0) syncUI.run();

        // Listener dos CheckBoxes (cor morta, modo claro) -> atualiza o preview


        cbSemAula.setChecked(aula.isSemAula());
        cbTextoLivre.setChecked(aula.isTextoLivre());

        Runnable aplicarRegras = () -> {
            boolean semAula = cbSemAula.isChecked();
            boolean textoLivre = cbTextoLivre.isChecked();
            spMateria.setEnabled(!semAula && !textoLivre);
            spProfessor.setEnabled(!semAula && !textoLivre);
            edtTextoLivre.setVisibility(textoLivre ? View.VISIBLE : View.GONE);
            edtProfLivre.setVisibility(textoLivre ? View.VISIBLE : View.GONE);
        };
        aplicarRegras.run();
        cbSemAula.setOnCheckedChangeListener((b, c) -> {
            if (c && cbTextoLivre.isChecked()) cbTextoLivre.setChecked(false);
            aplicarRegras.run();
        });
        cbTextoLivre.setOnCheckedChangeListener((b, c) -> {
            if (c && cbSemAula.isChecked()) cbSemAula.setChecked(false);
            aplicarRegras.run();
        });

        final androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setView(v).setCancelable(true).create();

        if (btnResetar != null) {
            btnResetar.setOnClickListener(x -> {
                // Reseta o corBarra da aula para 0 (padrao)
                aula.corBarra = 0;
                DataHelper.atualizarAula(requireContext(), turmaAtual(), dia, posicao, aula);
                com.santosdumont.utils.DataCache.invalidar();
                if (vpHorarios != null && vpHorarios.getAdapter() != null) {
                    vpHorarios.getAdapter().notifyItemRangeChanged(0, vpHorarios.getAdapter().getItemCount());
                    // Forca o rebind do HorarioPagerAdapter (recria os HorarioAdapters internos)
                    vpHorarios.getAdapter().notifyItemRangeChanged(0, vpHorarios.getAdapter().getItemCount());
                }
                Toast.makeText(requireContext(), "Cor resetada", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        }
        if (btnCancelar != null) btnCancelar.setOnClickListener(x -> dialog.dismiss());
        if (btnSalvar != null) {
            btnSalvar.setOnClickListener(x -> {
                String mat, prof;
                if (cbTextoLivre.isChecked()) {
                    mat = edtTextoLivre.getText().toString().trim();
                    prof = edtProfLivre.getText().toString().trim();
                } else {
                    mat = spMateria.getSelectedItem() != null ? spMateria.getSelectedItem().toString() : "";
                    prof = spProfessor.getSelectedItem() != null ? spProfessor.getSelectedItem().toString() : "";
                }
                Aula nova = new Aula(aula.getHorario(), mat, prof, aula.getSala(),
                        cbSemAula.isChecked(), cbTextoLivre.isChecked());
                nova.corBarra = aula.corBarra;
                {
                    float[] hsv = new float[]{
                            estadoCor[0],
                            estadoCor[1] / 100f,
                            estadoCor[2] / 100f
                    };
                    int cor = android.graphics.Color.HSVToColor(hsv);
                    if (corMudou[0]) nova.corBarra = aplicarEfeitos.applyAsInt(cor);
                }
                if (cbMudarTodos.isChecked() && !cbSemAula.isChecked() && !mat.isEmpty()) {
                    DataHelper.atualizarPorId(requireContext(), aula.aulaId(), mat, prof, nova.corBarra);
                }
                DataHelper.atualizarAula(requireContext(), turmaAtual(), dia, posicao, nova);
                com.santosdumont.utils.DataCache.invalidar();
                if (vpHorarios != null && vpHorarios.getAdapter() != null) vpHorarios.getAdapter().notifyItemRangeChanged(0, vpHorarios.getAdapter().getItemCount());
                try { com.santosdumont.utils.AulaScheduler.agendarTudo(requireContext().getApplicationContext()); } catch (Exception e_sched) {}
                Toast.makeText(requireContext(), "Aula atualizada", Toast.LENGTH_SHORT).show();
                // Animacao ao salvar: fade + slide no conteudo do dialog
                android.view.View content = dialog.getWindow() != null ? dialog.getWindow().getDecorView() : null;
                if (content != null) {
                    content.animate()
                            .alpha(0f)
                            .translationY(40f * getResources().getDisplayMetrics().density)
                            .setDuration(200)
                            .withEndAction(dialog::dismiss)
                            .start();
                } else {
                    dialog.dismiss();
                }
            });
        }

        dialogEdicao = dialog;
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
    }



    // ============================================================
    // APLICAR TEMA NA TELA DE HORARIOS (degradê REMOVIDO)
    // ============================================================
    private void aplicarTemaNaTela(View view) {
        if (com.santosdumont.utils.ThemePrefs.isPadrao(requireContext())) return;
        com.santosdumont.utils.ColorTheme t = com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext());
        view.setBackgroundColor(t.getBackground());
        android.widget.TextView titulo = view.findViewById(R.id.txtTituloHorarios);
        if (titulo != null) titulo.setTextColor(t.getTextPrimary());

        if (tabDias != null) {
            tabDias.setSelectedTabIndicatorColor(t.getPrimary());
            tabDias.setTabTextColors(t.getTextSecondary(), t.getTextPrimary());
        }
    }
}
