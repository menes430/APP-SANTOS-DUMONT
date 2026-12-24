package com.santosdumont.fragments;

import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.CheckBox;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.santosdumont.R;
import com.santosdumont.adapters.ProfessorAdapter;
import com.santosdumont.models.HorarioComSala;
import com.santosdumont.models.ProfessorModel;
import com.santosdumont.utils.DataHelper;
import com.santosdumont.utils.ThemePrefs;

import java.util.Calendar;
import java.util.List;

public class ProfessoresFragment extends Fragment {

    private static final int DIAS_LEN = 5; // Seg..Sex
    private androidx.viewpager2.widget.ViewPager2 vpProf;
    private int versaoDados = -1;
    private com.google.android.material.tabs.TabLayout tabDias;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_professores, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (vpProf != null && vpProf.getAdapter() == null) {
        }
        super.onViewCreated(view, savedInstanceState);

        tabDias = view.findViewById(R.id.tab_dias_professor);
        vpProf = view.findViewById(R.id.vp_professores);

        int diaSemana = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        String diaInicial = "Segunda";
        switch (diaSemana) {
            case Calendar.MONDAY: diaInicial = "Segunda"; break;
            case Calendar.TUESDAY: diaInicial = "Terça"; break;
            case Calendar.WEDNESDAY: diaInicial = "Quarta"; break;
            case Calendar.THURSDAY: diaInicial = "Quinta"; break;
            case Calendar.FRIDAY: diaInicial = "Sexta"; break;
        }
        final int posInicial = com.santosdumont.adapters.ProfessorPagerAdapter.posicaoPorDia(diaInicial);
        final int MEIO = (Integer.MAX_VALUE / 2) - ((Integer.MAX_VALUE / 2) % 5);

        final com.santosdumont.utils.ColorTheme tema = ThemePrefs.getColorTheme(requireContext());
        final String turnoAtual = requireContext().getSharedPreferences("app_prefs", 0).getString("turno", "manha");
        com.santosdumont.adapters.ProfessorPagerAdapter pagerAdapter =
                ThemePrefs.isPadrao(requireContext())
                        ? new com.santosdumont.adapters.ProfessorPagerAdapter(vpProf,
                            (professor, dia) -> mostrarDetalhes(professor, dia, turnoAtual), turnoAtual)
                        : new com.santosdumont.adapters.ProfessorPagerAdapter(vpProf, tema,
                            (professor, dia) -> mostrarDetalhes(professor, dia, turnoAtual), turnoAtual);
        vpProf.setSaveEnabled(false);
        vpProf.setAdapter(pagerAdapter);
        versaoDados = com.santosdumont.utils.DataCache.versao();
        vpProf.setSaveEnabled(false); // Força recriação ao voltar da RAM

        final String[] ABREV = {"Seg", "Ter", "Qua", "Qui", "Sex"};
        tabDias.removeAllTabs();
        for (int i = 0; i < 5; i++) {
            tabDias.addTab(tabDias.newTab().setText(ABREV[i]));
        }
        final boolean[] sincronizando = {false};
        tabDias.addOnTabSelectedListener(new com.google.android.material.tabs.TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(com.google.android.material.tabs.TabLayout.Tab tab) {
                if (sincronizando[0]) return;
                vpProf.setCurrentItem(MEIO + tab.getPosition(), true);
            }
            @Override public void onTabUnselected(com.google.android.material.tabs.TabLayout.Tab tab) {}
            @Override public void onTabReselected(com.google.android.material.tabs.TabLayout.Tab tab) {}
        });

        sincronizando[0] = true;
        com.google.android.material.tabs.TabLayout.Tab tabInicial = tabDias.getTabAt(posInicial);
        if (tabInicial != null) tabInicial.select();
        sincronizando[0] = false;

        vpProf.registerOnPageChangeCallback(new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                int real = position % DIAS_LEN;
                if (real < 0) real += DIAS_LEN;
                com.google.android.material.tabs.TabLayout.Tab tab = tabDias.getTabAt(real);
                if (tab != null && !tab.isSelected()) {
                    sincronizando[0] = true;
                    tab.select();
                    sincronizando[0] = false;
                }
            }
        });

        vpProf.setCurrentItem(MEIO + posInicial, false);
        vpProf.setOverScrollMode(android.view.View.OVER_SCROLL_NEVER);

        
        // Carrossel (rollback via ThemePrefs.useCarousel)
        if (ThemePrefs.useCarousel(requireContext())) {
            vpProf.setPageTransformer(new com.santosdumont.utils.CarouselPageTransformer());
            vpProf.setOffscreenPageLimit(1);
        } else {
            // N17: Slide + Fade (fallback)
            vpProf.setPageTransformer((page, position) -> {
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

    // N10: carregarProf removido — agora o ProfessorPagerAdapter cuida

    private void mostrarDetalhes(ProfessorModel professor, String dia, String turno) {
        List<HorarioComSala> horarios = DataHelper.getHorariosProfessor(requireContext(), professor.getNome(), dia, turno);

        boolean padrao = ThemePrefs.isPadrao(requireContext());
        int corTexto = padrao ? 0xFFFFFFFF : ThemePrefs.getColorTheme(requireContext()).getTextPrimary();
        int corSec   = padrao ? 0xFFAAB5B2 : ThemePrefs.getColorTheme(requireContext()).getTextSecondary();

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_professor_horarios, null);
        builder.setView(view);

        TextView tvTitulo = view.findViewById(R.id.tv_professor_titulo);
        TextView tvDisciplinas = view.findViewById(R.id.tv_professor_disciplinas_dialog);
        LinearLayout container = view.findViewById(R.id.ll_horarios_container);
        View btnFechar = view.findViewById(R.id.btnFecharProfessor);

        tvTitulo.setText(professor.getNome());
        // Aplica a cor da barra (se "usar cor do tema na barra" estiver marcado)
        if (ThemePrefs.isBarraTema(requireContext())) {
            tvTitulo.setTextColor(ThemePrefs.getColorTheme(requireContext()).getPrimary());
        }
        tvDisciplinas.setText("Disciplinas: " + professor.getDisciplinasStr());

        if (!padrao) {
            tvTitulo.setTextColor(corTexto);
            tvDisciplinas.setTextColor(corSec);
        }

        if (horarios.isEmpty()) {
            TextView vazio = new TextView(requireContext());
            vazio.setText("Nenhum horário neste dia");
            vazio.setPadding(16, 16, 16, 16);
            vazio.setTextColor(corSec);
            container.addView(vazio);
        } else {
            for (HorarioComSala h : horarios) {
                // Card por aula
                com.google.android.material.card.MaterialCardView card = new com.google.android.material.card.MaterialCardView(requireContext());
                android.view.ViewGroup.LayoutParams lp = new android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
                card.setLayoutParams(lp);
                card.setRadius(16 * getResources().getDisplayMetrics().density);
                card.setCardElevation(0);
                card.setCardBackgroundColor(0xFF2A2A2A);

                LinearLayout linha = new LinearLayout(requireContext());
                linha.setOrientation(LinearLayout.HORIZONTAL);
                linha.setPadding(14, 12, 14, 12);
                linha.setGravity(android.view.Gravity.CENTER_VERTICAL);

                TextView tvHora = new TextView(requireContext());
                tvHora.setText(h.horario);
                tvHora.setTextSize(15);
                tvHora.setTypeface(null, android.graphics.Typeface.BOLD);
                tvHora.setTextColor(0xFF0D99FF);
                tvHora.setGravity(android.view.Gravity.CENTER);
                tvHora.setMinWidth((int) (64 * getResources().getDisplayMetrics().density));

                LinearLayout col = new LinearLayout(requireContext());
                col.setOrientation(LinearLayout.VERTICAL);
                col.setLayoutParams(new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvDisc = new TextView(requireContext());
                tvDisc.setText(h.disciplina);
                tvDisc.setTextSize(16);
                tvDisc.setTypeface(null, android.graphics.Typeface.BOLD);
                tvDisc.setTextColor(corTexto);

                TextView tvSala = new TextView(requireContext());
                tvSala.setText("Sala " + h.sala);
                tvSala.setTextSize(13);
                tvSala.setTextColor(corSec);

                col.addView(tvDisc);
                col.addView(tvSala);
                linha.addView(tvHora);
                linha.addView(col);
                card.addView(linha);

                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                clp.setMargins(0, 0, 0, (int) (8 * getResources().getDisplayMetrics().density));
                card.setLayoutParams(clp);
                container.addView(card);
            }
        }

        final android.app.AlertDialog dialog = builder.create();
        if (btnFechar != null) btnFechar.setOnClickListener(v -> dialog.dismiss());

        View btnEditar = view.findViewById(R.id.btnEditarProfessor);
        if (btnEditar != null) {
            btnEditar.setOnClickListener(v -> {
                dialog.dismiss();
                abrirDialogoEditarProfessor(professor);
            });
        }

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
    }

    public void onResume() {
        super.onResume();
        // NAO reposiciona: deixa o ViewPager2 restaurar sozinho (evita "volta longe")
        int versaoAtual = com.santosdumont.utils.DataCache.versao();
        if (versaoAtual != versaoDados) {
            versaoDados = versaoAtual;
            if (vpProf != null && vpProf.getAdapter() != null) {
                vpProf.getAdapter().notifyDataSetChanged();
            }
        }
        if (getView() != null) aplicarTemaNaTela(getView());
    }

    // ============================================================
    // APLICAR TEMA NA TELA DE PROFESSORES
    // ============================================================
    @Override
    public void onDestroyView() {
        // Nao limpa o adapter: o ViewPager2 recicla sozinho.
        super.onDestroyView();
    }

    private void aplicarTemaNaTela(View view) {
        if (ThemePrefs.isPadrao(requireContext())) return;
        com.santosdumont.utils.ColorTheme t = ThemePrefs.getColorTheme(requireContext());

        view.setBackgroundColor(t.getBackground());

        android.widget.TextView titulo = view.findViewById(R.id.txtTituloProfessores);
        if (titulo != null) titulo.setTextColor(t.getTextPrimary());

        // N10: TabLayout colorido com o tema
        if (tabDias != null) {
            tabDias.setSelectedTabIndicatorColor(t.getPrimary());
            tabDias.setTabTextColors(t.getTextSecondary(), t.getTextPrimary());
        }

        // N12: degradê lateral removido (páginas coladas durante o swipe)
    }

    // ============================================================
    // D1: editar professor (nome, disciplinas, horarios)
    // ============================================================


    private String getDiaSemana() {
        int dow = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK);
        switch (dow) {
            case java.util.Calendar.MONDAY: return "Segunda";
            case java.util.Calendar.TUESDAY: return "Terça";
            case java.util.Calendar.WEDNESDAY: return "Quarta";
            case java.util.Calendar.THURSDAY: return "Quinta";
            case java.util.Calendar.FRIDAY: return "Sexta";
            default: return "Segunda";
        }
    }


    // ============================================================
    // EDITAR PROFESSOR (nome + disciplinas + horarios)
    // ============================================================
    private void abrirDialogoEditarProfessor(final ProfessorModel professor) {
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_editar_professor, null);

        TextView tvTitulo = v.findViewById(R.id.tvTituloEditarProfessor);
        final EditText edtNome = v.findViewById(R.id.edtNomeProfessor);
        final LinearLayout llDisciplinas = v.findViewById(R.id.llDisciplinasProfessor);
        final LinearLayout llHorarios = v.findViewById(R.id.llHorariosProfessor);
        View btnCancelar = v.findViewById(R.id.btnCancelarEditarProfessor);
        View btnSalvar = v.findViewById(R.id.btnSalvarEditarProfessor);

        if (tvTitulo != null) tvTitulo.setText("Editar professor");
        if (edtNome != null) edtNome.setText(professor.getNome());

        // Checkboxes de disciplinas
        if (llDisciplinas != null && professor.getDisciplinas() != null) {
            for (String d : professor.getDisciplinas()) {
                CheckBox cb = new CheckBox(requireContext());
                cb.setText(d);
                cb.setChecked(true);
                cb.setTextColor(0xFFFFFFFF);
                llDisciplinas.addView(cb);
            }
        }

        // Lista de horarios
        if (llHorarios != null) {
            String dia = getDiaSemana();
            String turno = requireContext().getSharedPreferences("app_prefs", 0).getString("turno", "manha");
            List<HorarioComSala> horarios = DataHelper.getHorariosProfessor(requireContext(), professor.getNome(), dia, turno);
            for (HorarioComSala h : horarios) {
                LinearLayout linha = new LinearLayout(requireContext());
                linha.setOrientation(LinearLayout.HORIZONTAL);
                linha.setPadding(0, 8, 0, 8);

                TextView tvDisc = new TextView(requireContext());
                tvDisc.setText(h.disciplina + " (" + h.sala + ")");
                tvDisc.setTextColor(0xFFFFFFFF);
                tvDisc.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                Spinner spHora = new Spinner(requireContext());
                String[] horas = {"7:00", "8:00", "9:00", "10:10", "11:00"};
                ArrayAdapter<String> ad = new ArrayAdapter<>(requireContext(), R.layout.item_spinner, horas);
                ad.setDropDownViewResource(R.layout.item_spinner);
                spHora.setAdapter(ad);
                spHora.setPopupBackgroundDrawable(
                        androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_dropdown_turma));
                int pos = java.util.Arrays.asList(horas).indexOf(h.horario.trim());
                if (pos >= 0) spHora.setSelection(pos);

                linha.addView(tvDisc);
                linha.addView(spHora);
                llHorarios.addView(linha);
            }
        }

        final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(requireContext())
                .setView(v).setCancelable(true).create();

        if (btnCancelar != null) btnCancelar.setOnClickListener(x -> dialog.dismiss());
        if (btnSalvar != null) {
            btnSalvar.setOnClickListener(x -> {
                String novoNome = edtNome.getText().toString().trim();
                if (!novoNome.isEmpty() && !novoNome.equals(professor.getNome())) {
                    DataHelper.atualizarNomeProfessor(requireContext(), professor.getNome(), novoNome);
                }
                com.santosdumont.utils.DataCache.invalidar();
                if (vpProf != null && vpProf.getAdapter() != null) vpProf.getAdapter().notifyDataSetChanged();
                android.widget.Toast.makeText(requireContext(), "Professor atualizado", android.widget.Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        }

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
    }

    }


