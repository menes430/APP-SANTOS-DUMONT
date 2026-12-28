package com.santosdumont.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.santosdumont.R;
import com.santosdumont.models.Aula;
import com.santosdumont.utils.DataHelper;

import java.util.Calendar;
import java.util.List;

public class FrequenciaFragment extends Fragment {

    private SharedPreferences prefs;
    private GridLayout grid;
    private TextView tvMes;
    private TextView tvTituloDia;
    private LinearLayout llAulasDia;
    private int anoAtual, mesAtual, diaSelecionado;

    private static final String[] MESES = {"JANEIRO", "FEVEREIRO", "MARCO", "ABRIL", "MAIO", "JUNHO",
            "JULHO", "AGOSTO", "SETEMBRO", "OUTUBRO", "NOVEMBRO", "DEZEMBRO"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_frequencia, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefs = requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);


        // AVISO 1a ABERTURA DA FREQUENCIA
        if (!prefs.getBoolean("aviso_frequencia_visto", false)) {
            com.santosdumont.utils.AvisoHelper.mostrarAvisoBloqueado(
                requireContext(),
                "Sobre a Frequência",
                "A sua frequência que você colocar aqui não afeta diretamente o sistema de frequência da escola. " +
                "A frequência serve para tirar dúvidas envolvendo a frequência do mês para o pé-de-meia e o Escola 10."
            );
            prefs.edit().putBoolean("aviso_frequencia_visto", true).apply();
        }
        grid = view.findViewById(R.id.gridFrequencia);
        tvMes = view.findViewById(R.id.tvMesFrequencia);
        tvTituloDia = view.findViewById(R.id.tvTituloDiaFreq);
        llAulasDia = view.findViewById(R.id.llAulasDia);

        Calendar cal = Calendar.getInstance();
        anoAtual = cal.get(Calendar.YEAR);
        mesAtual = cal.get(Calendar.MONTH);
        diaSelecionado = cal.get(Calendar.DAY_OF_MONTH);

        tvMes.setOnClickListener(v -> {
            com.santosdumont.motion.Motion.pop(v, 1.1f, 200);
            abrirGradeMeses();
        });
        android.view.View btnPesquisar = view.findViewById(R.id.btnPesquisarFrequencia);
        if (btnPesquisar != null) {
            btnPesquisar.setOnClickListener(v -> {
                com.santosdumont.motion.Motion.pop(v, 1.1f, 200);
                abrirPesquisa();
            });
        }

        configurarAccordionPercentuais(view);

        android.view.View btnAnt = view.findViewById(R.id.btnMesAnterior);
        android.view.View btnProx = view.findViewById(R.id.btnMesProximo);
        if (btnAnt != null) {
            btnAnt.setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View x) { irParaMes(-1); }
            });
        }
        if (btnProx != null) {
            btnProx.setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View x) { irParaMes(+1); }
            });
        }

        desenharCalendario();
        carregarAulasDoDia(diaSelecionado);

        aplicarTemaNaTela(view);
        atualizarPercentuais();

    }

    private void irParaMes(int delta) {
        if (delta < 0) {
            if (mesAtual > 0) mesAtual--;
            else { mesAtual = 11; anoAtual--; }
        } else {
            if (mesAtual < 11) mesAtual++;
            else { mesAtual = 0; anoAtual++; }
        }
        float dp = getResources().getDisplayMetrics().density;
        float desloc = 60 * dp;
        float saida = (delta >= 0) ? -desloc : desloc;
        float entrada = -saida;
        grid.animate()
                .alpha(0f)
                .translationX(saida)
                .setDuration(150)
                .withEndAction(() -> {
                    desenharCalendario();
                    grid.setTranslationX(entrada);
                    grid.animate().alpha(1f).translationX(0f).setDuration(200).start();
                })
                .start();
        carregarAulasDoDia(diaSelecionado);
        atualizarPercentuais();
    }

    private void desenharCalendario() {
        tvMes.setText(MESES[mesAtual].toLowerCase(java.util.Locale.ROOT) + " " + anoAtual);
        grid.removeAllViews();

        Calendar cal = Calendar.getInstance();
        cal.set(anoAtual, mesAtual, 1);
        int primeiroDia = cal.get(Calendar.DAY_OF_WEEK) - 1;
        int diasNoMes = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 0; i < primeiroDia; i++) grid.addView(new TextView(requireContext()), params());

        for (int dia = 1; dia <= diasNoMes; dia++) {
            LinearLayout container = new LinearLayout(requireContext());
            container.setOrientation(LinearLayout.VERTICAL);
            container.setGravity(Gravity.CENTER);
            container.setPadding(4, 4, 4, 4);

            Calendar diaCal = Calendar.getInstance();
            diaCal.set(anoAtual, mesAtual, dia);
            int diaSemana = diaCal.get(Calendar.DAY_OF_WEEK);
            String feriado = com.santosdumont.utils.FeriadosHelper.getFeriado(anoAtual, mesAtual, dia);

            if (feriado != null) {
                container.setBackgroundColor(0xFF1B3A2A);
            } else if (diaSemana == Calendar.SATURDAY || diaSemana == Calendar.SUNDAY) {
                container.setBackgroundColor(0xFF1E2A2A);
            } else {
                container.setBackgroundColor(0xFF1E2A2A);
            }

            TextView tv = new TextView(requireContext());
            tv.setText(String.valueOf(dia));
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(15);
            tv.setTypeface(null, Typeface.BOLD);

            if (feriado != null) {
                tv.setTextColor(0xFF4ADE80);
            } else if (diaSemana == Calendar.SATURDAY || diaSemana == Calendar.SUNDAY) {
                tv.setTextColor(0xFFFF6B6B);
            } else {
                tv.setTextColor(0xFFFFFFFF);
            }
            container.addView(tv);

            if (feriado != null) {
                View barra = new View(requireContext());
                barra.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 4));
                barra.setBackgroundColor(0xFF4ADE80);
                container.addView(barra);
            }

            if (dia == diaSelecionado) {
                android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
                gd.setColor(0xFF0D99FF);
                gd.setCornerRadius(0f);
                container.setBackground(gd);
            }

            final int d = dia;
            container.setOnClickListener(v -> {
                diaSelecionado = d;
                desenharCalendario();
                carregarAulasDoDia(d);
                atualizarPercentuais();
            });

            grid.addView(container, params());
        }
    }

    private void carregarAulasDoDia(int dia) {
        llAulasDia.removeAllViews();
        tvTituloDia.setText("Aulas do dia " + dia + "/" + (mesAtual + 1) + "/" + anoAtual);

        String turma = prefs.getString("turma_usuario", "1A MAT");

        Calendar cal = Calendar.getInstance();
        cal.set(anoAtual, mesAtual, dia);
        int diaSemana = cal.get(Calendar.DAY_OF_WEEK);

        String nomeDia;
        switch (diaSemana) {
            case Calendar.MONDAY: nomeDia = "Segunda"; break;
            case Calendar.TUESDAY: nomeDia = "Terça"; break;
            case Calendar.WEDNESDAY: nomeDia = "Quarta"; break;
            case Calendar.THURSDAY: nomeDia = "Quinta"; break;
            case Calendar.FRIDAY: nomeDia = "Sexta"; break;
            default: nomeDia = null;
        }

        if (nomeDia == null) {
            TextView tv = new TextView(requireContext());
            tv.setText("Fim de semana - sem aulas");
            tv.setTextColor(com.santosdumont.utils.ThemePrefs.isPadrao(requireContext()) ? 0xFFAAB5B2 : com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext()).getTextSecondary());
            tv.setPadding(16, 16, 16, 16);
            llAulasDia.addView(tv);
            return;
        }

        List<Aula> aulas = DataHelper.getHorarios(requireContext(), turma, nomeDia);
        if (aulas == null || aulas.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText("Sem aulas neste dia");
            tv.setTextColor(com.santosdumont.utils.ThemePrefs.isPadrao(requireContext()) ? 0xFFAAB5B2 : com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext()).getTextSecondary());
            tv.setPadding(16, 16, 16, 16);
            llAulasDia.addView(tv);
            return;
        }

        for (Aula a : aulas) {
            if (a.isSemAula()) continue;
            if (a.getDisciplina().equalsIgnoreCase("INTERVALO")) continue;
            if (a.getDisciplina().equalsIgnoreCase("SAÍDA")) continue;

            adicionarCardAula(a, dia);
        }
        adicionarBotaoSeduc(llAulasDia, R.string.seduc_botao_frequencia, R.string.seduc_url_frequencia);
    }

    private void adicionarCardAula(final Aula a, final int dia) {
        View item = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_aula_frequencia, llAulasDia, false);

        TextView tvHorario = item.findViewById(R.id.tvHorarioAulaFreq);
        TextView tvDisc = item.findViewById(R.id.tvDisciplinaAulaFreq);
        TextView tvProf = item.findViewById(R.id.tvProfessorAulaFreq);
        MaterialButton btnP = item.findViewById(R.id.btnMarcarPresenca);
        MaterialButton btnF = item.findViewById(R.id.btnMarcarFalta);
        com.santosdumont.motion.Motion.press(btnP, 0.9f);
        com.santosdumont.motion.Motion.press(btnF, 0.9f);

        tvHorario.setText(a.getHorario());
        tvDisc.setText(a.getDisciplina());
        tvProf.setText("Prof. " + a.getProfessor());

        final String chave = "freq_" + anoAtual + "-" + mesAtual + "-" + dia + "_" + a.getHorario();
        String status = prefs.getString(chave, null);

        // Estado inicial: cores
        if ("presente".equals(status)) {
            btnP.setBackgroundTintList(android.content.res.ColorStateList.valueOf(corSucesso()));
            btnF.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corErro() & 0x00FFFFFF) | 0x44000000));
        } else if ("falta".equals(status)) {
            btnP.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corSucesso() & 0x00FFFFFF) | 0x44000000));
            btnF.setBackgroundTintList(android.content.res.ColorStateList.valueOf(corErro()));
        } else {
            btnP.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corSucesso() & 0x00FFFFFF) | 0x66000000));
            btnF.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corErro() & 0x00FFFFFF) | 0x66000000));
        }

        btnP.setOnClickListener(v -> {
            String atual = prefs.getString(chave, null);
            if ("presente".equals(atual)) {
                prefs.edit().remove(chave).apply();
                btnP.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corSucesso() & 0x00FFFFFF) | 0x66000000));
                btnF.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corErro() & 0x00FFFFFF) | 0x66000000));
                Toast.makeText(requireContext(), "Desmarcado", Toast.LENGTH_SHORT).show();
            } else {
                prefs.edit().putString(chave, "presente").apply();
                btnP.setBackgroundTintList(android.content.res.ColorStateList.valueOf(corSucesso()));
                btnF.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corErro() & 0x00FFFFFF) | 0x44000000));
                Toast.makeText(requireContext(), "Presente!", Toast.LENGTH_SHORT).show();
            }
        });

        btnF.setOnClickListener(v -> {
            String atual = prefs.getString(chave, null);
            if ("falta".equals(atual)) {
                prefs.edit().remove(chave).apply();
                btnP.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corSucesso() & 0x00FFFFFF) | 0x66000000));
                btnF.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corErro() & 0x00FFFFFF) | 0x66000000));
                Toast.makeText(requireContext(), "Desmarcado", Toast.LENGTH_SHORT).show();
            } else {
                prefs.edit().putString(chave, "falta").apply();
                btnP.setBackgroundTintList(android.content.res.ColorStateList.valueOf((corSucesso() & 0x00FFFFFF) | 0x44000000));
                btnF.setBackgroundTintList(android.content.res.ColorStateList.valueOf(corErro()));
                Toast.makeText(requireContext(), "Falta registrada", Toast.LENGTH_SHORT).show();
            }
        });

        llAulasDia.addView(item);
        atualizarPercentuais();
    }

    private GridLayout.LayoutParams params() {
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = 0;
        p.height = 60;
        p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        p.setMargins(4, 4, 4, 4);
        return p;
    }

    // ============================================================
    // APLICAR TEMA NA TELA DE FREQUENCIA
    // ============================================================
    private void aplicarTemaNaTela(View view) {
        if (com.santosdumont.utils.ThemePrefs.isPadrao(requireContext())) return;
        com.santosdumont.utils.ColorTheme t = com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext());

        view.setBackgroundColor(t.getBackground());

        android.widget.TextView titulo = view.findViewById(R.id.txtTituloFrequencia);
        if (titulo != null) titulo.setTextColor(t.getTextPrimary());

        if (tvMes != null) tvMes.setTextColor(t.getPrimary());
        if (tvTituloDia != null) tvTituloDia.setTextColor(t.getTextPrimary());

        // Reconstroi o grid e a lista
        desenharCalendario();
        if (tvTituloDia != null) carregarAulasDoDia(diaSelecionado);
    }

    // Retorna cor de sucesso adaptada ao tema (ou padrao)
    private int corSucesso() {
        return com.santosdumont.utils.ThemePrefs.isPadrao(requireContext())
                ? 0xFF4ADE80
                : com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext()).getSuccess();
    }

    private int corErro() {
        return com.santosdumont.utils.ThemePrefs.isPadrao(requireContext())
                ? 0xFFF87171
                : com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext()).getError();
    }

    // ============================================================
    // M1A: PERCENTUAIS PÉ-DE-MEIA (80%) e ESCOLA 10 (90%)
    // Calculo POR AULA: % = (aulas presentes / total de aulas) * 100
    // Aula nao marcada conta como falta.
    // ============================================================
    private void atualizarPercentuais() {
        if (getView() == null) return;
        View v = getView();
        View cardPdm = v.findViewById(R.id.cardPeDeMeia);
        View cardE10 = v.findViewById(R.id.cardEscola10);
        if (cardPdm == null || cardE10 == null) return;

        int[] r = calcularPercentuaisMes();
        int total = r[0];
        int presentes = r[1];
        float pct = total == 0 ? 0f : (presentes * 100f / total);

        atualizarCard(cardPdm, "Pé-de-Meia", 80, pct, total, presentes, "Pdm");
        atualizarCard(cardE10, "Escola 10", 90, pct, total, presentes, "E10");
    }

    private int[] calcularPercentuaisMes() {
        String turma = prefs.getString("turma_usuario", "1A MAT");
        Calendar c = Calendar.getInstance();
        c.set(anoAtual, mesAtual, 1);
        int diasNoMes = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        int total = 0;
        int presentes = 0;

        for (int dia = 1; dia <= diasNoMes; dia++) {
            Calendar dc = Calendar.getInstance();
            dc.set(anoAtual, mesAtual, dia);
            int dow = dc.get(Calendar.DAY_OF_WEEK);
            if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) continue;

            String nomeDia;
            switch (dow) {
                case Calendar.MONDAY: nomeDia = "Segunda"; break;
                case Calendar.TUESDAY: nomeDia = "Terça"; break;
                case Calendar.WEDNESDAY: nomeDia = "Quarta"; break;
                case Calendar.THURSDAY: nomeDia = "Quinta"; break;
                case Calendar.FRIDAY: nomeDia = "Sexta"; break;
                default: continue;
            }

            List<Aula> aulas = DataHelper.getHorarios(requireContext(), turma, nomeDia);
            if (aulas == null) continue;
            for (Aula a : aulas) {
                if (a.isSemAula()) continue;
                String d = a.getDisciplina();
                if (d == null) continue;
                if (d.equalsIgnoreCase("INTERVALO")) continue;
                if (d.equalsIgnoreCase("SAÍDA") || d.equalsIgnoreCase("SAIDA")) continue;
                total++;
                String chave = "freq_" + anoAtual + "-" + mesAtual + "-" + dia + "_" + a.getHorario();
                String status = prefs.getString(chave, null);
                if ("presente".equals(status)) presentes++;
            }
        }
        return new int[]{total, presentes};
    }

    private void atualizarCard(View card, String nome, int limiar, float pct, int total, int presentes, String sufixo) {
        int idPct, idNome, idFrase, idFaltas;
        if ("E10".equals(sufixo)) {
            idPct = R.id.tvPercentualE10; idNome = R.id.tvNomeProgramaE10;
            idFrase = R.id.tvFraseE10; idFaltas = R.id.tvFaltasRestantesE10;
        } else {
            idPct = R.id.tvPercentualPdm; idNome = R.id.tvNomeProgramaPdm;
            idFrase = R.id.tvFrasePdm; idFaltas = R.id.tvFaltasRestantesPdm;
        }
        TextView tvPct = card.findViewById(idPct);
        TextView tvNome = card.findViewById(idNome);
        TextView tvFrase = card.findViewById(idFrase);
        TextView tvFaltas = card.findViewById(idFaltas);
        if (tvPct == null || tvNome == null || tvFrase == null || tvFaltas == null) return;

        tvNome.setText(nome);
        tvPct.setText(String.format(java.util.Locale.ROOT, "%.0f%%", pct));

        String frase;
        if (total == 0) {
            frase = getString(R.string.freq_sem_dados);
        } else if (pct < limiar - 10) {
            frase = nome.startsWith("P") ? getString(R.string.freq_pdm_muito_baixa) : getString(R.string.freq_e10_muito_baixa);
        } else if (pct < limiar) {
            frase = getString(R.string.freq_sem_dados).equals("") ? "" : (pct <= limiar + 0.5f ? (nome.startsWith("P") ? getString(R.string.freq_pdm_limite) : getString(R.string.freq_e10_limite)) : "");
            if (frase.isEmpty()) frase = nome.startsWith("P") ? getString(R.string.freq_pdm_muito_baixa) : getString(R.string.freq_e10_muito_baixa);
        } else if (pct >= 100f) {
            frase = nome.startsWith("P") ? getString(R.string.freq_pdm_excelente) : getString(R.string.freq_e10_excelente);
        } else if (pct >= 90f) {
            frase = nome.startsWith("P") ? getString(R.string.freq_pdm_boa) : getString(R.string.freq_e10_boa);
        } else {
            frase = nome.startsWith("P") ? getString(R.string.freq_pdm_ok) : getString(R.string.freq_e10_ok);
        }
        // Coloca o nome do programa no inicio da frase de risco
        if (frase != null && (frase.startsWith("Risco") || frase.startsWith("No limite"))) {
            tvFrase.setText(frase + " (" + nome + ")");
        } else {
            tvFrase.setText(frase);
        }

        int minimo = Math.round(total * limiar / 100f);
        int faltasRestantes = Math.max(0, minimo - presentes);
        tvFaltas.setText(getString(R.string.freq_faltas_restantes, faltasRestantes)
                + "  ·  " + getString(R.string.freq_minimo, limiar));

        // Cor pelo tema (ou padrao)
        int corOk, corErro, corLimite;
        if (com.santosdumont.utils.ThemePrefs.isPadrao(requireContext())) {
            corOk = 0xFF4ADE80;
            corErro = 0xFFF87171;
            corLimite = 0xFFFBBF24;
        } else {
            com.santosdumont.utils.ColorTheme t = com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext());
            corOk = t.getSuccess();
            corErro = t.getError();
            corLimite = t.getPrimary();
        }
        int cor;
        if (total == 0) cor = 0xFFB0B0B0;
        else if (pct >= limiar) cor = corOk;
        else if (pct >= limiar - 5) cor = corLimite;
        else cor = corErro;
        tvPct.setTextColor(cor);
        tvFrase.setTextColor(cor);
    }

    // ============================================================
    // ACCORDION: Pe-de-Meia e Escola 10 (abre/fecha)
    // ============================================================
    private static final String PREF_ACCORDION_ABERTO = "freq_accordion_aberto";

    private void configurarAccordionPercentuais(View view) {
        View header = view.findViewById(R.id.headerPercentuais);
        final View container = view.findViewById(R.id.containerPercentuais);
        final TextView chevron = view.findViewById(R.id.chevronPercentuais);
        if (header == null || container == null || chevron == null) return;

        boolean aberto = prefs.getBoolean(PREF_ACCORDION_ABERTO, false);
        setAccordionAberto(container, chevron, aberto);

        header.setOnClickListener(v -> {
            boolean novo = container.getVisibility() != View.VISIBLE;
            setAccordionAberto(container, chevron, novo);
            prefs.edit().putBoolean(PREF_ACCORDION_ABERTO, novo).apply();
        });
    }

    private void setAccordionAberto(final View container, final TextView chevron, boolean aberto) {
        // Gira o chevron (180 = aberto)
        chevron.animate().rotation(aberto ? 180f : 0f).setDuration(200).start();

        if (aberto) {
            container.setVisibility(View.VISIBLE);
            container.setAlpha(0f);
            container.setTranslationY(-20f * getResources().getDisplayMetrics().density);
            container.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(220)
                    .start();
        } else {
            container.animate()
                    .alpha(0f)
                    .translationY(-20f * getResources().getDisplayMetrics().density)
                    .setDuration(180)
                    .withEndAction(() -> container.setVisibility(View.GONE))
                    .start();
        }
    }


    private void abrirSeduc(int urlRes) {
        android.net.Uri uri = android.net.Uri.parse(getString(urlRes));
        boolean visto = requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .getBoolean("sigeduc_tutorial_visto", false);
        if (visto) {
            try {
                startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, uri));
            } catch (Exception e) {
                android.widget.Toast.makeText(requireContext(), "Nao foi possivel abrir o site.", android.widget.Toast.LENGTH_SHORT).show();
            }
            return;
        }
        android.view.View v = android.view.LayoutInflater.from(requireContext()).inflate(R.layout.dialog_sigeduc_tutorial, null);
        androidx.appcompat.app.AlertDialog dlg = new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setView(v)
                .create();
        v.findViewById(R.id.btnSigeducAbrir).setOnClickListener(x -> {
            requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                    .edit().putBoolean("sigeduc_tutorial_visto", true).apply();
            try {
                startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, uri));
            } catch (Exception e) {
                android.widget.Toast.makeText(requireContext(), "Nao foi possivel abrir o site.", android.widget.Toast.LENGTH_SHORT).show();
            }
            dlg.dismiss();
        });
        v.findViewById(R.id.btnSigeducFechar).setOnClickListener(x -> {
            requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                    .edit().putBoolean("sigeduc_tutorial_visto", true).apply();
            dlg.dismiss();
        });
        dlg.show();
    }

    private com.google.android.material.button.MaterialButton adicionarBotaoSeduc(android.view.ViewGroup container, int textoRes, int urlRes) {
        if (container == null) return null;
        android.view.ViewGroup alvo = container;
        if (container instanceof androidx.core.widget.NestedScrollView || container instanceof android.widget.ScrollView) {
            if (container.getChildCount() > 0 && container.getChildAt(0) instanceof android.view.ViewGroup) {
                alvo = (android.view.ViewGroup) container.getChildAt(0);
            } else {
                return null;
            }
        }
        com.google.android.material.button.MaterialButton b = new com.google.android.material.button.MaterialButton(requireContext());
        b.setText(textoRes);
        b.setAllCaps(false);
        b.setCornerRadius(24);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF0D99FF));
        b.setTextColor(0xFFFFFFFF);
        android.view.ViewGroup.LayoutParams lp = new android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> abrirSeduc(urlRes));
        alvo.addView(b);
        return b;
    }
    private int anoAntesGradeAnosFreq = -1;

    private void abrirGradeMeses() {
        android.app.Dialog dialog = new android.app.Dialog(requireContext(), android.R.style.Theme_Translucent_NoTitleBar);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        android.view.View v = getLayoutInflater().inflate(R.layout.dialog_grade_meses, null);
        dialog.setContentView(v);
        android.widget.TextView tvAno = v.findViewById(R.id.tv_ano_meses);
        android.widget.GridLayout gridMeses = v.findViewById(R.id.grid_meses);
        tvAno.setText(anoAtual + " \u25BC");
        for (int i = 0; i < 12; i++) {
            final int mesIndex = i;
            android.widget.TextView tv = new android.widget.TextView(requireContext());
            tv.setText(MESES[mesIndex]);
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setTextSize(14);
            tv.setTextColor(mesIndex == mesAtual ? 0xFFFFFFFF : 0xFFAAB5B2);
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
            gd.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            gd.setColor(mesIndex == mesAtual ? 0xFF0D99FF : 0xFF3A3A3A);
            tv.setBackground(gd);

            android.widget.GridLayout.LayoutParams p = new android.widget.GridLayout.LayoutParams();
            p.width = (int) (64 * getResources().getDisplayMetrics().density);
            p.height = (int) (64 * getResources().getDisplayMetrics().density);
            p.columnSpec = android.widget.GridLayout.spec(mesIndex % 4, 1f);
            p.rowSpec = android.widget.GridLayout.spec(mesIndex / 4);
            p.setMargins(8, 8, 8, 8);
            tv.setLayoutParams(p);

            tv.setOnClickListener(view -> {
                int delta = mesIndex - mesAtual;
                mesAtual = mesIndex;
                dialog.dismiss();
                float dp = getResources().getDisplayMetrics().density;
                float desloc = 60 * dp;
                float saida = (delta >= 0) ? -desloc : desloc;
                float entrada = -saida;
                grid.animate().alpha(0f).translationX(saida).setDuration(150)
                        .withEndAction(() -> {
                            desenharCalendario();
                            carregarAulasDoDia(diaSelecionado);
                            atualizarPercentuais();
                            grid.setTranslationX(entrada);
                            grid.animate().alpha(1f).translationX(0f).setDuration(200).start();
                        }).start();
            });
            gridMeses.addView(tv);
        }
        tvAno.setOnClickListener(view -> {
            com.santosdumont.motion.Motion.pop(view, 1.1f, 200);
            animarSetaAno(tvAno);
            abrirGradeAnosNo(dialog);
        });
        dialog.show();
    }

    private void abrirGradeAnosNo(android.app.Dialog dialog) {
        android.view.View v = getLayoutInflater().inflate(R.layout.dialog_grade_anos, null);
        dialog.setContentView(v);
        android.widget.TextView tvRange = v.findViewById(R.id.tv_ano_anos);
        android.widget.GridLayout gridAnos = v.findViewById(R.id.grid_anos);
        android.view.View btnAnt = v.findViewById(R.id.btnDialogAnterior);
        android.view.View btnProx = v.findViewById(R.id.btnDialogProximo);
        if (btnAnt != null) btnAnt.setVisibility(android.view.View.GONE);
        if (btnProx != null) btnProx.setVisibility(android.view.View.GONE);
        anoAntesGradeAnosFreq = anoAtual;
        int inicio = anoAtual - 1;
        int fim = anoAtual + 10;
        tvRange.setText(inicio + " - " + fim + " \u25B2");
        tvRange.setOnClickListener(view -> {
            com.santosdumont.motion.Motion.pop(view, 1.1f, 200);
            animarSetaAno(tvRange);
            v.animate().alpha(0f).translationY(-24f).setDuration(120)
                    .withEndAction(() -> {
            anoAtual = anoAntesGradeAnosFreq;
                abrirGradeMesesNo(dialog);
            }).start();
        });
        gridAnos.setAlpha(0f);
        gridAnos.setTranslationY(24f);
        gridAnos.animate().alpha(1f).translationY(0f).setDuration(500).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        for (int i = 0; i < 12; i++) {
            final int ano = inicio + i;
            android.widget.TextView tv = new android.widget.TextView(requireContext());
            tv.setText(String.valueOf(ano));
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setTextSize(14);
            tv.setTextColor(ano == anoAtual ? 0xFFFFFFFF : 0xFFAAB5B2);
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
            gd.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            gd.setColor(ano == anoAtual ? 0xFF0D99FF : 0xFF3A3A3A);
            tv.setBackground(gd);

            android.widget.GridLayout.LayoutParams p = new android.widget.GridLayout.LayoutParams();
            p.width = (int) (64 * getResources().getDisplayMetrics().density);
            p.height = (int) (64 * getResources().getDisplayMetrics().density);
            p.columnSpec = android.widget.GridLayout.spec(i % 4, 1f);
            p.rowSpec = android.widget.GridLayout.spec(i / 4);
            p.setMargins(8, 8, 8, 8);
            tv.setLayoutParams(p);

            tv.setOnClickListener(view -> {
                anoAtual = ano;
                abrirGradeMesesNo(dialog);
            });
            gridAnos.addView(tv);
        }
    }

    private void abrirPesquisa() {
        android.view.View v = getLayoutInflater().inflate(R.layout.dialog_pesquisa, null);
        final android.widget.EditText edtBusca = v.findViewById(R.id.edtBusca);
        final TextView tvResultado = v.findViewById(R.id.tvResultado);
        View btnFechar = v.findViewById(R.id.btnFecharPesquisa);

        final java.util.List<String> todos = new java.util.ArrayList<>();
        for (int ano = anoAtual; ano <= anoAtual + 1; ano++) {
            for (int mes = 0; mes < 12; mes++) {
                for (int dia = 1; dia <= 31; dia++) {
                    String f = com.santosdumont.utils.FeriadosHelper.getFeriado(ano, mes, dia);
                    if (f != null) todos.add(dia + "/" + (mes + 1) + "/" + ano + " - " + f);
                }
            }
        }
        for (com.santosdumont.models.TrabalhoModel trab : com.santosdumont.utils.TrabalhoStorage.listar(requireContext())) {
            todos.add(trab.data + " - " + trab.nome);
        }

        final Runnable atualizar = () -> {
            String q = edtBusca.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            StringBuilder sb = new StringBuilder();
            int count = 0;
            for (String item : todos) {
                if (q.isEmpty() || item.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                    sb.append("\u2022 ").append(item).append("\n");
                    count++;
                    if (count >= 20) break;
                }
            }
            tvResultado.setText(count == 0 ? "Nenhum resultado." : sb.toString());
        };
        edtBusca.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { atualizar.run(); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        atualizar.run();

        final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(requireContext())
                .setView(v).setCancelable(true).create();
        if (btnFechar != null) btnFechar.setOnClickListener(x -> dialog.dismiss());
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
    }



    private void abrirGradeMesesNo(android.app.Dialog dialog) {
        android.view.View v = getLayoutInflater().inflate(R.layout.dialog_grade_meses, null);
        dialog.setContentView(v);
        android.widget.TextView tvAno = v.findViewById(R.id.tv_ano_meses);
        android.widget.GridLayout gridMeses = v.findViewById(R.id.grid_meses);
        android.view.View btnAnt = v.findViewById(R.id.btnDialogAnterior);
        android.view.View btnProx = v.findViewById(R.id.btnDialogProximo);
        if (btnAnt != null) btnAnt.setVisibility(android.view.View.VISIBLE);
        if (btnProx != null) btnProx.setVisibility(android.view.View.VISIBLE);
        tvAno.setText(anoAtual + " \u25BC");
        if (btnAnt != null) {
            btnAnt.setOnClickListener(view -> {
                anoAtual--;
                animarSetaAno(btnAnt);
                gridMeses.animate().alpha(0f).translationX(30f).setDuration(250).setInterpolator(new android.view.animation.AccelerateInterpolator())
                        .withEndAction(() -> abrirGradeMesesNo(dialog)).start();
            });
        }
        if (btnProx != null) {
            btnProx.setOnClickListener(view -> {
                anoAtual++;
                animarSetaAno(btnProx);
                gridMeses.animate().alpha(0f).translationX(-30f).setDuration(250).setInterpolator(new android.view.animation.AccelerateInterpolator())
                        .withEndAction(() -> abrirGradeMesesNo(dialog)).start();
            });
        }

        for (int i = 0; i < 12; i++) {
            final int mesIndex = i;
            android.widget.TextView tv = new android.widget.TextView(requireContext());
            tv.setText(MESES[mesIndex]);
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setTextSize(14);
            tv.setTextColor(mesIndex == mesAtual ? 0xFFFFFFFF : 0xFFAAB5B2);
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
            gd.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            gd.setColor(mesIndex == mesAtual ? 0xFF0D99FF : 0xFF3A3A3A);
            tv.setBackground(gd);

            android.widget.GridLayout.LayoutParams p2 = new android.widget.GridLayout.LayoutParams();
            p2.width = (int) (64 * getResources().getDisplayMetrics().density);
            p2.height = (int) (64 * getResources().getDisplayMetrics().density);
            p2.columnSpec = android.widget.GridLayout.spec(mesIndex % 4, 1f);
            p2.rowSpec = android.widget.GridLayout.spec(mesIndex / 4);
            p2.setMargins(8, 8, 8, 8);
            tv.setLayoutParams(p2);

            tv.setOnClickListener(view -> {
                mesAtual = mesIndex;
                dialog.dismiss();
                desenharCalendario();
                carregarAulasDoDia(diaSelecionado);
                atualizarPercentuais();
            });
            gridMeses.addView(tv);
        }
        tvAno.setOnClickListener(view -> abrirGradeAnosNo(dialog));
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
    }


    private void animarSetaAno(android.view.View tv) {
        if (tv == null) return;
        tv.animate()
                .scaleY(0.6f)
                .alpha(0.5f)
                .setDuration(150)
                .withEndAction(() -> tv.animate()
                        .scaleY(1f)
                        .alpha(1f)
                        .setDuration(200)
                        .start())
                .start();
    }

}
