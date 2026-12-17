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
        switch (diaSemana) {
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
                            (aula, pos, dia) -> abrirMenuAula(aula, pos, dia))
                        : new com.santosdumont.adapters.HorarioPagerAdapter(vpHorarios, tema, turmaAtual(),
                            (aula, pos, dia) -> abrirMenuAula(aula, pos, dia));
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
                vpHorarios.setCurrentItem(MEIO + tab.getPosition(), true);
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

    public void onResume() {
        super.onResume();
        // NAO reposiciona: deixa o ViewPager2 restaurar sozinho.
        // Reposicionar no onResume era a causa do "volta longe" (B1.3).
        int versaoAtual = com.santosdumont.utils.DataCache.versao();
        if (versaoAtual != versaoDados) {
            versaoDados = versaoAtual;
            if (vpHorarios != null && vpHorarios.getAdapter() != null) {
                vpHorarios.getAdapter().notifyDataSetChanged();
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
        super.onDestroyView();
    }

    private void abrirMenuAula(Aula aula, int posicao, String dia) {
        String titulo = aula.isSemAula()
                ? aula.getHorario() + " - Sem aula"
                : aula.getHorario() + " - " + aula.getDisciplina();
        new AlertDialog.Builder(requireContext())
                .setTitle(titulo)
                .setItems(new String[]{"Editar", "Resetar"}, (d, w) -> {
                    if (w == 0) abrirDialogoEdicao(aula, posicao, dia);
                    else resetarAula(aula, posicao, dia);
                })
                .show();
    }

    private void abrirDialogoEdicao(final Aula aula, final int posicao, final String dia) {
        android.view.ContextThemeWrapper themedCtx = new android.view.ContextThemeWrapper(
                requireContext(), com.google.android.material.R.style.Theme_MaterialComponents_DayNight_NoActionBar);
        View v = LayoutInflater.from(themedCtx).inflate(R.layout.dialog_editar_aula, null);

        TextView tvTitulo = v.findViewById(R.id.tvTituloEditarAula);
        if (tvTitulo != null) tvTitulo.setText("Editar aula - " + aula.getHorario());

        final com.google.android.material.textfield.MaterialAutoCompleteTextView acMateria = v.findViewById(R.id.acMateria);
        final com.google.android.material.textfield.MaterialAutoCompleteTextView acProfessor = v.findViewById(R.id.acProfessor);
        final com.google.android.material.textfield.TextInputLayout tilMateria = v.findViewById(R.id.tilMateria);
        final com.google.android.material.textfield.TextInputLayout tilProfessor = v.findViewById(R.id.tilProfessor);
        final CheckBox cbSemAula = v.findViewById(R.id.cbSemAula);
        final CheckBox cbTextoLivre = v.findViewById(R.id.cbTextoLivre);
        com.google.android.material.button.MaterialButton btnCancelar = v.findViewById(R.id.btnCancelar);
        com.google.android.material.button.MaterialButton btnSalvar = v.findViewById(R.id.btnSalvar);

        // Materias
        java.util.List<String> materias = DataHelper.getTodasMaterias();
        if (materias != null && !materias.isEmpty()) {
            android.widget.ArrayAdapter<String> adMateria = new android.widget.ArrayAdapter<>(
                    requireContext(), android.R.layout.simple_dropdown_item_1line, materias);
            acMateria.setAdapter(adMateria);
            acMateria.setThreshold(0);
            acMateria.setText(aula.getDisciplina(), false);
        }

        // Atualiza professores quando a materia muda
        Runnable atualizarProfs = () -> {
            String mat = acMateria.getText().toString().trim();
            java.util.List<String> profs = DataHelper.getProfessoresDaMateria(mat);
            if (profs != null && !profs.isEmpty()) {
                android.widget.ArrayAdapter<String> adProf = new android.widget.ArrayAdapter<>(
                        requireContext(), android.R.layout.simple_dropdown_item_1line, profs);
                acProfessor.setAdapter(adProf);
                acProfessor.setThreshold(0);
            }
        };
        acMateria.setOnItemClickListener((parent, view1, position1, id) -> atualizarProfs.run());
        atualizarProfs.run();
        acProfessor.setText(aula.getProfessor(), false);

        cbSemAula.setChecked(aula.isSemAula());
        cbTextoLivre.setChecked(aula.isTextoLivre());

        Runnable aplicarRegras = () -> {
            boolean semAula = cbSemAula.isChecked();
            boolean textoLivre = cbTextoLivre.isChecked();
            if (tilMateria != null) tilMateria.setVisibility(semAula ? View.GONE : View.VISIBLE);
            if (tilProfessor != null) tilProfessor.setVisibility(semAula ? View.GONE : View.VISIBLE);
            acMateria.setEnabled(!semAula);
            acProfessor.setEnabled(!semAula && !textoLivre);
            // Texto livre: permite digitar matéria e professor livremente
            if (textoLivre) {
                acMateria.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
                acProfessor.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
            } else {
                acMateria.setInputType(android.text.InputType.TYPE_NULL);
                acProfessor.setInputType(android.text.InputType.TYPE_NULL);
            }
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

        final androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(themedCtx)
                .setView(v).setCancelable(true).create();

        btnCancelar.setOnClickListener(x -> dialog.dismiss());
        btnSalvar.setOnClickListener(x -> {
            String mat = acMateria.getText().toString().trim();
            String prof = acProfessor.getText().toString().trim();
            Aula nova = new Aula(
                    aula.getHorario(), mat, prof, aula.getSala(),
                    cbSemAula.isChecked(), cbTextoLivre.isChecked());
            DataHelper.atualizarAula(requireContext(), turmaAtual(), dia, posicao, nova);
            com.santosdumont.utils.DataCache.invalidar();
            if (vpHorarios != null && vpHorarios.getAdapter() != null) vpHorarios.getAdapter().notifyDataSetChanged();
            android.widget.Toast.makeText(requireContext(), "Aula atualizada", android.widget.Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
    }
    private void resetarAula(Aula aula, int posicao, String dia) {
        Aula padrao = DataHelper.getAulaPadrao(turmaAtual(), dia, posicao);

        String detalhes;
        if (padrao != null) {
            if (padrao.isSemAula()) detalhes = "Sem aula";
            else if (padrao.getProfessor() == null || padrao.getProfessor().isEmpty() || padrao.getProfessor().equals("-"))
                detalhes = padrao.getDisciplina();
            else detalhes = padrao.getDisciplina() + " - " + padrao.getProfessor();
        } else {
            detalhes = "Sem padrao definido";
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Resetar aula?")
                .setMessage("\"" + aula.getHorario() + "\"\n" + detalhes + "\n\nVoltar ao padrao?")
                .setPositiveButton("Sim", (d, w) -> {
                    DataHelper.resetarAula(requireContext(), turmaAtual(), dia, posicao);
                    com.santosdumont.utils.DataCache.invalidar();
                    if (vpHorarios != null && vpHorarios.getAdapter() != null) vpHorarios.getAdapter().notifyDataSetChanged();
                    Toast.makeText(requireContext(), "Aula resetada", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Nao", null)
                .show();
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
