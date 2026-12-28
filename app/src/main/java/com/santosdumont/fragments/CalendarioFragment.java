package com.santosdumont.fragments;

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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.santosdumont.R;
import com.santosdumont.models.TrabalhoModel;
import com.santosdumont.utils.ColorTheme;
import com.santosdumont.utils.DatePickerDialogHelper;
import com.santosdumont.utils.FeriadosHelper;
import com.santosdumont.utils.ThemePrefs;
import com.santosdumont.utils.TrabalhoAlarmeHelper;
import com.santosdumont.utils.TrabalhoStorage;

import java.util.Calendar;
import java.util.List;

public class CalendarioFragment extends Fragment {

    private GridLayout grid;
    private TextView tvMes;
    private TextView tvTituloDia;
    private LinearLayout llTrabalhos;
    private int anoAtual;
    private int mesAtual;
    private int diaSelecionado;

    private static final String[] MESES = {"JAN", "FEV", "MAR", "ABR", "MAI", "JUN",
            "JUL", "AGO", "SET", "OUT", "NOV", "DEZ"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendario, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        grid = view.findViewById(R.id.grid_calendario);
        tvMes = view.findViewById(R.id.tv_mes_atual);
        tvMes.setOnClickListener(v -> {
            DatePickerDialogHelper.mostrar(requireContext(), anoAtual, mesAtual, diaSelecionado,
                    (dia, mes, ano) -> {
                        anoAtual = ano;
                        mesAtual = mes;
                        diaSelecionado = dia;
                        desenhar();
                        mostrarTrabalhosDoDia(dia);
                    });
        });
        tvTituloDia = view.findViewById(R.id.tv_titulo_dia);
        llTrabalhos = view.findViewById(R.id.ll_trabalhos_dia);

        Calendar cal = Calendar.getInstance();
        anoAtual = cal.get(Calendar.YEAR);
        mesAtual = cal.get(Calendar.MONTH);
        diaSelecionado = cal.get(Calendar.DAY_OF_MONTH);


        view.findViewById(R.id.btnMesAnterior).setOnClickListener(v -> {
            com.santosdumont.motion.Motion.pop(v, 1.1f, 200);
            irParaMes(-1);
        });
        view.findViewById(R.id.btnProximoMes).setOnClickListener(v -> {
            com.santosdumont.motion.Motion.pop(v, 1.1f, 200);
            irParaMes(+1);
        });
        tvMes.setOnClickListener(v -> {
            com.santosdumont.motion.Motion.pop(v, 1.1f, 200);
            abrirGradeMeses();
        });
        view.findViewById(R.id.btnPesquisar).setOnClickListener(v -> {
            com.santosdumont.motion.Motion.pop(v, 1.1f, 200);
            abrirPesquisa();
        });

        aplicarTema(view);
        desenhar();
        mostrarTrabalhosDoDia(diaSelecionado);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (grid != null) {
            aplicarTema(getView());
            desenhar();
            mostrarTrabalhosDoDia(diaSelecionado);
        }
    }

    private boolean padrao() { return ThemePrefs.isPadrao(requireContext()); }
    private ColorTheme tema() { return ThemePrefs.getColorTheme(requireContext()); }

    private void aplicarTema(View view) {
        if (view == null || padrao()) return;
        ColorTheme t = tema();
        view.setBackgroundColor(t.getBackground());
        if (tvMes != null) tvMes.setTextColor(t.getPrimary());
        if (tvTituloDia != null) tvTituloDia.setTextColor(t.getTextPrimary());
    }

    private void desenhar() {
        if (tvMes == null || grid == null) return;

        boolean isPadrao = padrao();
        ColorTheme t = isPadrao ? null : tema();

        int corDiaSemana = isPadrao ? Color.WHITE : t.getTextPrimary();
        int corFimSemana = isPadrao ? Color.parseColor("#FF6B6B") : t.getPrimary();

        tvMes.setText(MESES[mesAtual].toLowerCase(java.util.Locale.ROOT) + " " + anoAtual);
        if (!isPadrao) tvMes.setTextColor(t.getTextPrimary());

        grid.removeAllViews();

        Calendar cal = Calendar.getInstance();
        cal.set(anoAtual, mesAtual, 1);
        int primeiroDia = cal.get(Calendar.DAY_OF_WEEK) - 1;
        int diasNoMes = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 0; i < primeiroDia; i++) grid.addView(new TextView(requireContext()), params());

        for (int dia = 1; dia <= diasNoMes; dia++) {
            // Container do dia (quadrado arredondado)
            LinearLayout container = new LinearLayout(requireContext());
            container.setOrientation(LinearLayout.VERTICAL);
            container.setGravity(Gravity.CENTER);
            container.setPadding(4, 4, 4, 4);

            Calendar diaCal = Calendar.getInstance();
            diaCal.set(anoAtual, mesAtual, dia);
            int diaSemana = diaCal.get(Calendar.DAY_OF_WEEK);

            String feriado = FeriadosHelper.getFeriado(anoAtual, mesAtual, dia);

            // Fundo do quadrado
            if (feriado != null) {
                container.setBackgroundColor(0xFF1B3A2A); // verde escuro (feriado)
            } else if (diaSemana == Calendar.SATURDAY || diaSemana == Calendar.SUNDAY) {
                container.setBackgroundColor(0xFF1E2A2A); // cinza-verde (fim de semana)
            } else {
                container.setBackgroundColor(0xFF1E2A2A); // fundo normal
            }

            TextView tv = new TextView(requireContext());
            tv.setText(String.valueOf(dia));
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(15);
            tv.setTypeface(null, Typeface.BOLD);

            if (feriado != null) {
                tv.setTextColor(0xFF4ADE80); // verde
            } else if (diaSemana == Calendar.SATURDAY || diaSemana == Calendar.SUNDAY) {
                tv.setTextColor(corFimSemana);
            } else {
                tv.setTextColor(corDiaSemana);
            }
            container.addView(tv);

            // Barras de eventos (feriado = verde, trabalho = azul)
            if (feriado != null) {
                View barra = new View(requireContext());
                barra.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 4));
                barra.setBackgroundColor(0xFF4ADE80);
                container.addView(barra);
            } else {
                // Verifica se tem trabalho nesse dia
                boolean temTrabalho = false;
                List<TrabalhoModel> todos = TrabalhoStorage.listar(requireContext());
                for (TrabalhoModel trab : todos) {
                    String[] partes = trab.data.split("/");
                    if (partes.length < 3) continue;
                    try {
                        int dTrab = Integer.parseInt(partes[0]);
                        int mTrab = Integer.parseInt(partes[1]) - 1;
                        int aTrab = Integer.parseInt(partes[2]);
                        if (aTrab < 100) aTrab += 2000;
                        if (dTrab == dia && mTrab == mesAtual && aTrab == anoAtual) {
                            temTrabalho = true; break;
                        }
                    } catch (Exception ignored) {}
                }
                if (temTrabalho) {
                    View barra = new View(requireContext());
                    barra.setLayoutParams(new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, 4));
                    barra.setBackgroundColor(0xFF0D99FF); // azul (trabalho)
                    container.addView(barra);
                }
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
                com.santosdumont.motion.Motion.pop(v, 1.1f, 200);
                desenhar();
                mostrarTrabalhosDoDia(d);
            });

            grid.addView(container, params());
        }
    }

    private void mostrarTrabalhosDoDia(int dia) {
        if (llTrabalhos == null) return;
        llTrabalhos.removeAllViews();
        String feriado = FeriadosHelper.getFeriado(anoAtual, mesAtual, dia);
        if (feriado != null) {
            tvTituloDia.setText("Dia " + dia + "/" + (mesAtual + 1) + "/" + anoAtual + " - " + feriado);
        } else {
            tvTituloDia.setText("Dia " + dia + "/" + (mesAtual + 1) + "/" + anoAtual);
        }

        boolean isPadrao = padrao();
        ColorTheme t = isPadrao ? null : tema();
        int corSec = isPadrao ? 0xFFAAB5B2 : t.getTextSecondary();

        List<TrabalhoModel> todos = TrabalhoStorage.listar(requireContext());
        boolean achou = false;

        for (final TrabalhoModel trab : todos) {
            String[] partes = trab.data.split("/");
            if (partes.length < 3) continue;
            try {
                int dTrab = Integer.parseInt(partes[0]);
                int mTrab = Integer.parseInt(partes[1]) - 1;
                int aTrab = Integer.parseInt(partes[2]);
                if (aTrab < 100) aTrab += 2000;
                if (dTrab == dia && mTrab == mesAtual && aTrab == anoAtual) {
                    achou = true;
                    adicionarCardTrabalho(trab);
                }
            } catch (Exception ignored) {}
        }

        if (!achou) {
            TextView tv = new TextView(requireContext());
            tv.setText("Nenhum trabalho neste dia");
            tv.setTextColor(corSec);
            tv.setTextSize(14);
            tv.setPadding(16, 16, 16, 16);
            llTrabalhos.addView(tv);
        }
    }

    private void adicionarCardTrabalho(final TrabalhoModel trab) {
        boolean isPadrao = padrao();
        ColorTheme t = isPadrao ? null : tema();

        int corTexto = isPadrao ? 0xFFFFFFFF : t.getTextPrimary();
        int corSec   = isPadrao ? 0xFFAAB5B2 : t.getTextSecondary();
        int corMuted = isPadrao ? 0xFF888888 : t.getTextMuted();

        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_editor_card);
        card.setPadding(16, 12, 16, 12);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 8);
        card.setLayoutParams(lp);

        boolean passado = false;
        try {
            long ts = TrabalhoAlarmeHelper.parseDataHora(trab.data, trab.hora);
            passado = ts < System.currentTimeMillis();
        } catch (Exception ignored) {}

        int cor = passado ? corMuted : corTexto;

        TextView tvTitulo = new TextView(requireContext());
        tvTitulo.setText(trab.nome);
        tvTitulo.setTextColor(cor);
        tvTitulo.setTextSize(15);
        tvTitulo.setTypeface(null, Typeface.BOLD);
        card.addView(tvTitulo);

        TextView tvHora = new TextView(requireContext());
        tvHora.setText(trab.hora + (passado ? " (passado)" : ""));
        tvHora.setTextColor(passado ? corMuted : corSec);
        tvHora.setTextSize(13);
        card.addView(tvHora);

        llTrabalhos.addView(card);
    }

    private GridLayout.LayoutParams params() {
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = 0;
        p.height = 70;
        p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        p.setMargins(6, 6, 6, 6);
        return p;
    }

    private int anoAntesGradeAnos = -1;

    private void abrirGradeMeses() {
        android.app.Dialog dialog = new android.app.Dialog(requireContext(), android.R.style.Theme_Translucent_NoTitleBar);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        android.view.View v = getLayoutInflater().inflate(R.layout.dialog_grade_meses, null);
        dialog.setContentView(v);
        android.widget.TextView tvAno = v.findViewById(R.id.tv_ano_meses);
        android.widget.GridLayout grid = v.findViewById(R.id.grid_meses);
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
                            desenhar();
                            grid.setTranslationX(entrada);
                            grid.animate().alpha(1f).translationX(0f).setDuration(200).start();
                        }).start();
            });
            grid.addView(tv);
        }
        tvAno.setOnClickListener(view -> {
            com.santosdumont.motion.Motion.pop(view, 1.1f, 200);
            animarSetaAno(tvAno);
            abrirGradeAnosNo(dialog);
        });
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
    }

    // Versao que reusa o dialog (sem fechar/abrir)
    private void abrirGradeAnosNo(android.app.Dialog dialog) {
        android.view.View v = getLayoutInflater().inflate(R.layout.dialog_grade_anos, null);
        dialog.setContentView(v);
        android.widget.TextView tvRange = v.findViewById(R.id.tv_ano_anos);
        android.widget.GridLayout grid = v.findViewById(R.id.grid_anos);
        android.view.View btnAnt = v.findViewById(R.id.btnDialogAnterior);
        android.view.View btnProx = v.findViewById(R.id.btnDialogProximo);
        if (btnAnt != null) btnAnt.setVisibility(android.view.View.GONE);
        if (btnProx != null) btnProx.setVisibility(android.view.View.GONE);
        anoAntesGradeAnos = anoAtual;
        int inicio = anoAtual - 1;
        int fim = anoAtual + 10;
        tvRange.setText(inicio + " - " + fim + " \u25B2");
        tvRange.setOnClickListener(view -> {
            com.santosdumont.motion.Motion.pop(view, 1.1f, 200);
            animarSetaAno(tvRange);
            v.animate().alpha(0f).translationY(-24f).setDuration(120)
                    .withEndAction(() -> {
            anoAtual = anoAntesGradeAnos;
                abrirGradeMesesNo(dialog);
            }).start();
        });
        grid.setAlpha(0f);
        grid.setTranslationY(24f);
        grid.animate().alpha(1f).translationY(0f).setDuration(500).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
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
            grid.addView(tv);
        }
    }
    private void abrirGradeAnos() {
        android.app.Dialog dialog = new android.app.Dialog(requireContext(), android.R.style.Theme_Translucent_NoTitleBar);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        android.view.View v = getLayoutInflater().inflate(R.layout.dialog_grade_anos, null);
        dialog.setContentView(v);
        android.widget.TextView tvRange = v.findViewById(R.id.tv_ano_anos);
        android.widget.GridLayout grid = v.findViewById(R.id.grid_anos);
        int inicio = anoAtual - 1;
        int fim = anoAtual + 10;
        tvRange.setText(inicio + " - " + fim + " \u25B2");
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
                dialog.dismiss();
                float dp = getResources().getDisplayMetrics().density;
                float desloc = 60 * dp;
                grid.animate().alpha(0f).translationX(-desloc).setDuration(150)
                        .withEndAction(() -> {
                            desenhar();
                            grid.setTranslationX(desloc);
                            grid.animate().alpha(1f).translationX(0f).setDuration(200).start();
                        }).start();
            });
            grid.addView(tv);
        }
        dialog.show();
    }

    private void irParaMes(int delta) {
        if (delta < 0) {
            if (mesAtual > 0) mesAtual--;
            else { mesAtual = 11; anoAtual--; }
        } else {
            if (mesAtual < 11) mesAtual++;
            else { mesAtual = 0; anoAtual++; }
        }
        // Animacao: slide + fade no grid (igual ao ViewPager2 dos Professores)
        float dp = getResources().getDisplayMetrics().density;
        float desloc = 60 * dp;
        float saida = (delta >= 0) ? -desloc : desloc;
        float entrada = -saida;
        grid.animate()
                .alpha(0f)
                .translationX(saida)
                .setDuration(150)
                .withEndAction(() -> {
                    desenhar();
                    grid.setTranslationX(entrada);
                    grid.animate().alpha(1f).translationX(0f).setDuration(200).start();
                })
                .start();
    }


    // Pesquisa de feriados/eventos (recomendacao: feriados futuros + filtro pelo texto)
    private void abrirPesquisa() {
        android.view.View v = getLayoutInflater().inflate(R.layout.dialog_pesquisa, null);
        final android.widget.EditText edtBusca = v.findViewById(R.id.edtBusca);
        final TextView tvResultado = v.findViewById(R.id.tvResultado);
        View btnFechar = v.findViewById(R.id.btnFecharPesquisa);

        final java.util.List<String> todos = new java.util.ArrayList<>();
        for (int ano = anoAtual; ano <= anoAtual + 1; ano++) {
            for (int mes = 0; mes < 12; mes++) {
                for (int dia = 1; dia <= 31; dia++) {
                    String f = FeriadosHelper.getFeriado(ano, mes, dia);
                    if (f != null) todos.add(dia + "/" + (mes + 1) + "/" + ano + " - " + f);
                }
            }
        }
        for (TrabalhoModel trab : TrabalhoStorage.listar(requireContext())) {
            todos.add(trab.data + " - " + trab.nome);
        }

        final Runnable atualizar = () -> {
            String q = edtBusca.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            StringBuilder sb = new StringBuilder();
            int count = 0;
            for (String s : todos) {
                if (q.isEmpty() || s.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                    sb.append("\u2022 ").append(s).append("\n");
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
                desenhar();
                mostrarTrabalhosDoDia(diaSelecionado);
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
