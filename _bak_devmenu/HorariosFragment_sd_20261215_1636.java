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
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 32, 48, 32);

        // Spinner de materia
        TextView tvMat = new TextView(requireContext());
        tvMat.setText("Matéria");
        tvMat.setPadding(0, 0, 0, 4);
        layout.addView(tvMat);

        final Spinner spMateria = new Spinner(requireContext());
        java.util.List<String> materias = DataHelper.getTodasMaterias();
        android.widget.ArrayAdapter<String> adMat = new android.widget.ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, materias);
        adMat.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMateria.setAdapter(adMat);
        int posMat = materias.indexOf(aula.getDisciplina());
        if (posMat >= 0) spMateria.setSelection(posMat);
        layout.addView(spMateria);

        // Spinner de professor
        TextView tvProf = new TextView(requireContext());
        tvProf.setText("Professor");
        tvProf.setPadding(0, 16, 0, 4);
        layout.addView(tvProf);

        final Spinner spProfessor = new Spinner(requireContext());
        java.util.List<String> profs = DataHelper.getProfessoresDaMateria(aula.getDisciplina());
        android.widget.ArrayAdapter<String> adProf = new android.widget.ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, profs);
        adProf.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spProfessor.setAdapter(adProf);
        int posProf = profs.indexOf(aula.getProfessor());
        if (posProf >= 0) spProfessor.setSelection(posProf);
        layout.addView(spProfessor);

        spMateria.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String mat = (String) spMateria.getItemAtPosition(position);
                java.util.List<String> novaLista = DataHelper.getProfessoresDaMateria(mat);
                android.widget.ArrayAdapter<String> novoAd = new android.widget.ArrayAdapter<>(
                        requireContext(), android.R.layout.simple_spinner_item, novaLista);
                novoAd.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spProfessor.setAdapter(novoAd);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        // CheckBoxes
        final CheckBox cbSemAula = new CheckBox(requireContext());
        cbSemAula.setText("Sem aula");
        cbSemAula.setChecked(aula.isSemAula());
        layout.addView(cbSemAula);

        final CheckBox cbTextoLivre = new CheckBox(requireContext());
        cbTextoLivre.setText("Texto livre (sem professor)");
        cbTextoLivre.setChecked(aula.isTextoLivre());
        layout.addView(cbTextoLivre);

        // CheckBox "Mudar em todos"
        final CheckBox cbMudarTodos = new CheckBox(requireContext());
        cbMudarTodos.setText("Mudar em todos (trocar matéria/professor em todas as aulas)");
        cbMudarTodos.setChecked(false);
        layout.addView(cbMudarTodos);

        // EditTexts para texto livre (ocultos por padrao)
        final android.widget.EditText edtTextoLivre = new android.widget.EditText(requireContext());
        edtTextoLivre.setHint("Digite a matéria");
        edtTextoLivre.setText(aula.getDisciplina());
        edtTextoLivre.setVisibility(aula.isTextoLivre() ? View.VISIBLE : View.GONE);
        layout.addView(edtTextoLivre);

        final android.widget.EditText edtProfLivre = new android.widget.EditText(requireContext());
        edtProfLivre.setHint("Digite o professor (opcional)");
        edtProfLivre.setText(aula.getProfessor());
        edtProfLivre.setVisibility(aula.isTextoLivre() ? View.VISIBLE : View.GONE);
        layout.addView(edtProfLivre);

        // Regras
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

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Editar aula - " + aula.getHorario())
                .setView(layout)
                .setPositiveButton("Salvar", (d, w) -> {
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
                    DataHelper.atualizarAula(requireContext(), turmaAtual(), dia, posicao, nova);
                    if (cbMudarTodos.isChecked()) {
                        DataHelper.atualizarEmTodos(requireContext(), aula.getDisciplina(), aula.getProfessor(), mat, prof);
                    }
                    com.santosdumont.utils.DataCache.invalidar();
                    if (vpHorarios != null && vpHorarios.getAdapter() != null) vpHorarios.getAdapter().notifyDataSetChanged();
                    Toast.makeText(requireContext(), "Aula atualizada", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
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
