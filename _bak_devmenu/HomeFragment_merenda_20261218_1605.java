package com.santosdumont.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.santosdumont.R;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;
import com.santosdumont.adapters.CardHomeAdapter;
import com.santosdumont.models.CardHomeModel;
import java.util.ArrayList;
import java.util.Collections;
import com.santosdumont.adapters.IdeiaAdapter;
import com.santosdumont.models.Aula;
import com.santosdumont.models.IdeiaModel;
import com.santosdumont.models.Sala;
import com.santosdumont.utils.DataHelper;
import com.santosdumont.utils.ThemeHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

public class HomeFragment extends Fragment {

    private TextView txtNomeAluno, txtTurma;
    private TextView txtMateriaProxima, txtProfessorProxima, txtHorarioAula;
    private TextView txtTituloProxima;
    private TextView txtFrequencia;
    private SharedPreferences prefs;

    // Animacao Proxima Aula <-> Merenda
    private final Handler handlerAula = new Handler();
    private final Handler handlerProgresso = new Handler();
    private Runnable runnableAula;
    private int idxInfo = 0;

    private static final String PREF_NOTIF_PEDIDA = "notif_permission_asked";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefs = requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);

        // Pede permissao de notificacao (Android 13+) so 1 vez, ao abrir a Home
        pedirPermissaoNotificacao();

        txtNomeAluno = view.findViewById(R.id.txtNomeAluno);
        txtTurma = view.findViewById(R.id.txtTurma);
        txtMateriaProxima = view.findViewById(R.id.txtMateriaProxima);
        txtProfessorProxima = view.findViewById(R.id.txtProfessorProxima);
        txtHorarioAula = view.findViewById(R.id.txtHorarioAula);
        txtFrequencia = view.findViewById(R.id.txtFrequencia);
        txtTituloProxima = view.findViewById(R.id.txtTituloProxima);

        String nome = prefs.getString("nome_usuario", "Visitante");
        String turma = prefs.getString("turma_usuario", "1A MAT");
        txtNomeAluno.setText(nome);
        txtTurma.setText(turma);

        // Frequencia (mostra "?" se ainda nao marcou nada)
        atualizarFrequencia(view);

        // Card Proxima Aula clicavel -> Horarios
        View cardProxima = view.findViewById(R.id.cardProximaAula);
        if (cardProxima != null) {
            cardProxima.setOnClickListener(v -> {
                if (getActivity() instanceof com.santosdumont.activities.ShellActivity) {
                    androidx.fragment.app.Fragment destino;
                    if (idxInfo == 1) {
                        destino = new CardapioFragment();
                    } else {
                        destino = new HorariosFragment();
                    }
                    ((com.santosdumont.activities.ShellActivity) getActivity())
                            .trocarFragment(destino, true);
                }
            });
        }

        // Card Frequencia clicavel
        View cardFreq = view.findViewById(R.id.cardFrequencia);
        if (cardFreq != null) {
            cardFreq.setOnClickListener(v -> trocar(new FrequenciaFragment()));
        }

        FrameLayout btnPerfil = view.findViewById(R.id.btnPerfil);
        if (btnPerfil != null) {
            btnPerfil.setOnClickListener(v -> {
                if (getActivity() instanceof com.santosdumont.activities.ShellActivity) {
                    ((com.santosdumont.activities.ShellActivity) getActivity()).abrirMenuPerfil();
                } else {
                    abrirDialogoEditarPerfil();
                }
            });
        }

        // Cards da Home -> trocar fragment
        configurarCardsHome(view);

        // Animacao dos cards
        // animarCards(view); // desativado - RecyclerView tem sua propria animacao

        atualizarProximaAula();

        final Runnable runnableProgresso = new Runnable() {
            @Override public void run() {
                atualizarProgressoAula();
                atualizarMerendaNoCard();
                handlerProgresso.postDelayed(this, 60000);
            }
        };
        handlerProgresso.post(runnableProgresso);

        // ===== NOVO: Animacao Proxima Aula <-> Merenda =====
        iniciarAnimacaoInfo(view);

        // ===== NOVO: Secao Em breve =====
        configurarSecaoEmBreve(view);
        aplicarTemaNaHome(view);
    }

    // ============================================================
    // ANIMACAO PROXIMA AULA <-> MERENDA
    // ============================================================
    private void iniciarAnimacaoInfo(View view) {
        if (txtMateriaProxima == null || txtTituloProxima == null) return;

        idxInfo = 0;
        configurarSwipeInfo(view);

        runnableAula = new Runnable() {
            @Override
            public void run() {
                mostrarInfo((idxInfo + 1) % 2, -1);
                handlerAula.postDelayed(this, 3000);
            }
        };
        handlerAula.postDelayed(runnableAula, 3000);
    }

    private void mostrarInfo(final int novoIdx) {
        mostrarInfo(novoIdx, -1);
    }

    private void mostrarInfo(final int novoIdx, final int direcao) {
        if (txtMateriaProxima == null || txtTituloProxima == null) return;
        final float dp = getResources().getDisplayMetrics().density;
        final float desloc = 40 * dp;
        final float saida = (direcao >= 0) ? desloc : -desloc;
        final float entrada = -saida;
        idxInfo = novoIdx;

        txtTituloProxima.animate().alpha(0f).translationX(saida).setDuration(180)
                .withEndAction(() -> {
                    if (idxInfo == 0) {
                        txtTituloProxima.setText("Pr\u00f3xima Aula");
                        atualizarHorarioInfo();
                    } else {
                        txtTituloProxima.setText("Merenda de Hoje");
                        if (txtHorarioAula != null) txtHorarioAula.setText("Hoje");
                    }
                    txtTituloProxima.setTranslationX(entrada);
                    txtTituloProxima.animate().alpha(1f).translationX(0f).setDuration(220).start();
                }).start();

        txtMateriaProxima.animate().alpha(0f).translationX(saida).setDuration(220)
                .withEndAction(() -> {
                    if (idxInfo == 0) {
                        atualizarProximaAula();
                    } else {
                        txtMateriaProxima.setText(getMerendaDoDia());
                    }
                    txtMateriaProxima.setTranslationX(entrada);
                    txtMateriaProxima.animate().alpha(1f).translationX(0f).setDuration(260).start();
                }).start();
    }

    private void atualizarHorarioInfo() {
        if (txtHorarioAula == null) return;
        if (idxInfo == 1) { txtHorarioAula.setText("Hoje"); return; }
        txtHorarioAula.setText(proximaHora());
    }

    private String proximaHora() {
        try {
            java.util.Calendar c = java.util.Calendar.getInstance();
            int dow = c.get(java.util.Calendar.DAY_OF_WEEK);
            if (dow < java.util.Calendar.MONDAY || dow > java.util.Calendar.FRIDAY) return "--:--";
            String turma = prefs.getString("turma_usuario", "1A MAT");
            String[] dias = {"Segunda", "Ter\u00e7a", "Quarta", "Quinta", "Sexta"};
            String dia = dias[dow - java.util.Calendar.MONDAY];
            java.util.List<Aula> aulas = com.santosdumont.utils.DataCache.getHorarios(requireContext(), turma, dia);
            if (aulas == null) return "--:--";
            int agora = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE);
            for (Aula a : aulas) {
                if (a.isSemAula() || a.isTextoLivre()) continue;
                String disc = a.getDisciplina();
                if (disc == null) continue;
                if (disc.equalsIgnoreCase("INTERVALO") || disc.equalsIgnoreCase("SA\u00cdDA") || disc.equalsIgnoreCase("SAIDA")) continue;
                int m = parseHora(a.getHorario());
                if (m < 0) continue;
                if (m >= agora) return a.getHorario();
            }
        } catch (Exception ignored) {}
        return "--:--";
    }

    private int parseHora(String h) {
        if (h == null) return -1;
        h = h.trim().replace("h", ":").replace("H", ":");
        int dash = h.indexOf("-");
        if (dash > 0) h = h.substring(0, dash).trim();
        int colon = h.indexOf(":");
        if (colon <= 0) return -1;
        try {
            int hh = Integer.parseInt(h.substring(0, colon).trim());
            String mmStr = h.substring(colon + 1).trim();
            int mm = mmStr.isEmpty() ? 0 : Integer.parseInt(mmStr);
            return hh * 60 + mm;
        } catch (Exception e) { return -1; }
    }

    private void configurarSwipeInfo(View view) {
        final View card = view.findViewById(R.id.cardProximaAula);
        if (card == null) return;
        final android.widget.TextView alvoMateria = txtMateriaProxima;
        final android.widget.TextView alvoTitulo = txtTituloProxima;
        if (alvoMateria == null || alvoTitulo == null) return;

        final float limiar = 100 * getResources().getDisplayMetrics().density;
        final float[] downX = {0f};
        final float[] downY = {0f};
        final float[] startTxM = {0f};
        final float[] startTxT = {0f};
        final boolean[] arrastando = {false};
        final boolean[] decidido = {false};

        card.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    downX[0] = event.getX();
                    downY[0] = event.getY();
                    startTxM[0] = alvoMateria.getTranslationX();
                    startTxT[0] = alvoTitulo.getTranslationX();
                    arrastando[0] = false;
                    decidido[0] = false;
                    return true;

                case android.view.MotionEvent.ACTION_MOVE: {
                    float dX = event.getX() - downX[0];
                    float dY = event.getY() - downY[0];
                    if (!decidido[0] && (Math.abs(dX) > 16 || Math.abs(dY) > 16)) {
                        decidido[0] = true;
                        arrastando[0] = Math.abs(dX) > Math.abs(dY);
                    }
                    if (arrastando[0]) {
                        float novoM = startTxM[0] + dX;
                        float novoT = startTxT[0] + dX;
                        alvoMateria.setTranslationX(novoM);
                        alvoTitulo.setTranslationX(novoT);
                        float fade = 1f - Math.min(0.6f, Math.abs(novoM) / (limiar * 2.5f));
                        alvoMateria.setAlpha(fade);
                        alvoTitulo.setAlpha(fade);
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        return true;
                    }
                    return true;
                }

                case android.view.MotionEvent.ACTION_UP: {
                    float dX = event.getX() - downX[0];
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    if (arrastando[0] && Math.abs(dX) > limiar) {
                        handlerAula.removeCallbacks(runnableAula);
                        int novoIdx = (idxInfo == 0) ? 1 : 0;
                        int direcao = (dX < 0) ? -1 : +1;
                        alvoMateria.animate().translationX(0f).alpha(1f).setDuration(150).start();
                        alvoTitulo.animate().translationX(0f).alpha(1f).setDuration(150).start();
                        mostrarInfo(novoIdx, direcao);
                        handlerAula.postDelayed(runnableAula, 8000);
                    } else if (arrastando[0]) {
                        alvoMateria.animate().translationX(0f).alpha(1f).setDuration(200).start();
                        alvoTitulo.animate().translationX(0f).alpha(1f).setDuration(200).start();
                    } else {
                        v.performClick();
                    }
                    arrastando[0] = false;
                    decidido[0] = false;
                    return true;
                }

                case android.view.MotionEvent.ACTION_CANCEL:
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    alvoMateria.animate().translationX(0f).alpha(1f).setDuration(200).start();
                    alvoTitulo.animate().translationX(0f).alpha(1f).setDuration(200).start();
                    arrastando[0] = false;
                    decidido[0] = false;
                    return true;
            }
            return false;
        });
    }

    private void configurarSecaoEmBreve(View view) {
        RecyclerView rvIdeias = view.findViewById(R.id.rvIdeias);
        if (rvIdeias == null) return;

        rvIdeias.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        rvIdeias.setHasFixedSize(true);

        List<IdeiaModel> ideias = new ArrayList<>();
        ideias.add(new IdeiaModel("[\uD83D\uDDFA\uFE0F]", getString(R.string.ideia_mapa),       getString(R.string.ideia_mapa_desc)));
        ideias.add(new IdeiaModel("[\uD83D\uDD14]", getString(R.string.ideia_sons),       getString(R.string.ideia_sons_desc)));
        ideias.add(new IdeiaModel("[\uD83C\uDFC6]", getString(R.string.ideia_creditos),   getString(R.string.ideia_creditos_desc)));
        ideias.add(new IdeiaModel("[\uD83D\uDCC5]", getString(R.string.ideia_eventos),    getString(R.string.ideia_eventos_desc)));
        ideias.add(new IdeiaModel("[\uD83D\uDC68\u200D\uD83C\uDFEB]", getString(R.string.ideia_bio_prof),   getString(R.string.ideia_bio_prof_desc)));
        ideias.add(new IdeiaModel("[\uD83D\uDCD6]", getString(R.string.ideia_quadrinho),  getString(R.string.ideia_quadrinho_desc)));
        ideias.add(new IdeiaModel("[\uD83D\uDCDD]", getString(R.string.ideia_prova),      getString(R.string.ideia_prova_desc)));
        ideias.add(new IdeiaModel("[\uD83D\uDCCC]", getString(R.string.ideia_marcacoes),  getString(R.string.ideia_marcacoes_desc)));
        ideias.add(new IdeiaModel("[\uD83D\uDCE1]", getString(R.string.ideia_bluetooth),  getString(R.string.ideia_bluetooth_desc)));
        ideias.add(new IdeiaModel("[\uD83D\uDCDA]", getString(R.string.ideia_materiais),  getString(R.string.ideia_materiais_desc)));
        ideias.add(new IdeiaModel("[\uD83C\uDF10]", getString(R.string.ideia_sync),       getString(R.string.ideia_sync_desc)));

        rvIdeias.setAdapter(new IdeiaAdapter(requireContext(), ideias));

        // N7: accordion - abre/fecha ao clicar no cabecalho
        View header = view.findViewById(R.id.header_embreve);
        final View conteudo = view.findViewById(R.id.container_embreve_conteudo);
        final View chevron = view.findViewById(R.id.iv_chevron_embreve);
        if (header != null && conteudo != null) {
            header.setOnClickListener(v -> {
                boolean abrindo = conteudo.getVisibility() != View.VISIBLE;
                conteudo.setVisibility(abrindo ? View.VISIBLE : View.GONE);
                if (chevron != null) {
                    chevron.animate().rotation(abrindo ? 180f : 0f).setDuration(200).start();
                }
            });
        }
    }

    // ============================================================
    // METODOS EXISTENTES
    // ============================================================
    private void configurarCardsHome(View view) {
        RecyclerView rv = view.findViewById(R.id.rvCardsHome);
        if (rv == null) return;

        // Monta a lista de cards
        ArrayList<CardHomeModel> cards = new ArrayList<>();
        cards.add(new CardHomeModel("trabalhos", "Trabalhos", "N\u00e3o esque\u00e7a seus trabalhos escolares",
                0xFF167B55, 0xFFFFFFFF, "ic_book"));
        cards.add(new CardHomeModel("horarios", "Hor\u00e1rios", "Confira suas aulas",
                0xFF3167D9, 0xFFFFFFFF, "ic_clock"));
        cards.add(new CardHomeModel("cardapio", "Merenda", "Veja a refei\u00e7\u00e3o",
                0xFFD96827, 0xFFFFFFFF, "fork_and_knife"));
        cards.add(new CardHomeModel("professores", "Professores", "Veja seus professores",
                0xFF51439A, 0xFFFFFFFF, "ic_person"));
        cards.add(new CardHomeModel("notas", "Notas", "Suas notas bimestrais",
                0xFF3167D9, 0xFFFFFFFF, "nota"));
        cards.add(new CardHomeModel("calendario", "Calend\u00e1rio", "Eventos e provas",
                0xFF147A78, 0xFFFFFFFF, "calendar"));
        cards.add(new CardHomeModel("instagram", "Instagram", "Acompanhe as redes sociais da escola",
                0xFFA84068, 0xFFFFFFFF, "ic_instagram"));

        // Ordena conforme SharedPreferences
        String ordemSalva = prefs.getString("home_ordem_cards", "");
        if (!ordemSalva.isEmpty()) {
            String[] ids = ordemSalva.split(",");
            ArrayList<CardHomeModel> ordenados = new ArrayList<>();
            for (String id : ids) {
                for (CardHomeModel cm : cards) {
                    if (cm.getId().equals(id)) {
                        ordenados.add(cm);
                        break;
                    }
                }
            }
            // Adiciona os que faltaram
            for (CardHomeModel cm : cards) {
                if (!ordenados.contains(cm)) ordenados.add(cm);
            }
            cards = ordenados;
        }

        final ArrayList<CardHomeModel> listaFinal = cards;
        rv.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(requireContext(), 2));
        rv.setHasFixedSize(true);
        rv.setItemViewCacheSize(20);

        CardHomeAdapter adapter = new CardHomeAdapter(requireContext(), listaFinal, card -> {
            Fragment destino = null;
            switch (card.getId()) {
                case "trabalhos":    destino = new TrabalhosFragment(); break;
                case "horarios":     destino = new HorariosFragment(); break;
                case "cardapio":     destino = new CardapioFragment(); break;
                case "professores":  destino = new ProfessoresFragment(); break;
                case "notas":        destino = new NotasFragment(); break;
                case "calendario":   destino = new CalendarioFragment(); break;
                case "instagram":    destino = new InstagramFragment(); break;
            }
            if (destino != null) trocar(destino);
        });
        rv.setAdapter(adapter);
        rv.postDelayed(() -> com.santosdumont.motion.Motion.stagger(rv, 40), 100);

        // ItemTouchHelper: drag & drop
        ItemTouchHelper.SimpleCallback callback = new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN | ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT, 0) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv,
                                  @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                int from = vh.getAdapterPosition();
                int to = target.getAdapterPosition();
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false;
                Collections.swap(listaFinal, from, to);
                adapter.notifyItemMoved(from, to);
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) { }

            @Override
            public void clearView(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
                super.clearView(rv, vh);
                // Salva a nova ordem
                StringBuilder sb = new StringBuilder();
                for (CardHomeModel cm : listaFinal) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(cm.getId());
                }
                prefs.edit().putString("home_ordem_cards", sb.toString()).apply();
            }
        };
        new ItemTouchHelper(callback).attachToRecyclerView(rv);
    }

    private void trocar(Fragment fragment) {
        if (getActivity() instanceof com.santosdumont.activities.ShellActivity) {
            ((com.santosdumont.activities.ShellActivity) getActivity())
                    .trocarFragment(fragment, true);
        }
    }

    public void abrirDialogoEditarPerfilPublico() {
        abrirDialogoEditarPerfil();
    }

    private void abrirDialogoEditarPerfil() {
        String nomeAtual = prefs.getString("nome_usuario", "");
        String turmaAtualStr = prefs.getString("turma_usuario", "");

        // Infla o layout
        android.view.View root = android.view.LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_editar_perfil, null);

        final com.google.android.material.textfield.TextInputEditText edtNome =
                root.findViewById(R.id.edtNomePerfil);
        final com.google.android.material.textfield.MaterialAutoCompleteTextView spTurma =
                root.findViewById(R.id.spTurmaPerfil);

        edtNome.setText(nomeAtual);

        String turnoAtual = prefs.getString("turno", "manha");
        List<Sala> turmas = DataHelper.getTurmasPorTurno(turnoAtual);
        List<String> nomesTurmas = new ArrayList<>();
        for (Sala s : turmas) nomesTurmas.add(s.getNome());
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(
                requireContext(), android.R.layout.simple_dropdown_item_1line, nomesTurmas) {
            @Override
            public android.widget.Filter getFilter() {
                return new android.widget.Filter() {
                    @Override
                    protected android.widget.Filter.FilterResults performFiltering(CharSequence constraint) {
                        android.widget.Filter.FilterResults results = new android.widget.Filter.FilterResults();
                        results.values = nomesTurmas;
                        results.count = nomesTurmas.size();
                        return results;
                    }
                    @Override
                    protected void publishResults(CharSequence constraint, android.widget.Filter.FilterResults results) {
                        clear();
                        addAll(nomesTurmas);
                        notifyDataSetChanged();
                    }
                };
            }
        };
        spTurma.setAdapter(adapter);
        spTurma.setText(turmaAtualStr, false);

        final android.app.Dialog dialog = new android.app.Dialog(requireContext());
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        android.view.View btnSalvar = root.findViewById(R.id.btnSalvarPerfil);
        android.view.View btnCancelar = root.findViewById(R.id.btnCancelarPerfil);

        if (btnCancelar != null) btnCancelar.setOnClickListener(v -> dialog.dismiss());
        if (btnSalvar != null) {
            btnSalvar.setOnClickListener(v -> {
                String novoNome = edtNome.getText().toString().trim();
                String turmaSelecionada = spTurma.getText().toString();
                Sala novaTurma = null;
                for (Sala s : turmas) {
                    if (s.getNome().equals(turmaSelecionada)) { novaTurma = s; break; }
                }
                final Sala turmaFinal = novaTurma;
                if (novoNome.isEmpty() || turmaFinal == null) return;

                // MODO DESENVOLVEDOR
                if (novoNome.equals("Tavin1945")) {
                    prefs.edit()
                            .putBoolean("modo_dev", true)
                            .putString("nome_usuario", novoNome)
                            .putString("turma_usuario", "DEV")
                            .commit();
                    startActivity(new android.content.Intent(
                            requireContext(),
                            com.santosdumont.activities.DevMenuActivity.class));
                    requireActivity().finish();
                    return;
                }

                // FIX: se o nome NAO mudou (so a turma), pula a verificacao de nome duplicado
                String nomeAntigo = prefs.getString("nome_usuario", "");
                if (novoNome.equals(nomeAntigo)) {
                    com.santosdumont.utils.FirebaseUploader.atualizarNome(
                            requireContext(), novoNome, turmaFinal.getNome(),
                            sucesso -> {
                                if (sucesso) {
                                    txtNomeAluno.setText(novoNome);
                                    prefs.edit().putString("turma_usuario", turmaFinal.getNome()).apply();
                                    if (getActivity() != null) getActivity().recreate();
                                    txtTurma.setText(turmaFinal.getNome());
                                    atualizarProximaAula();
                                    android.widget.Toast.makeText(requireContext(),
                                            "Perfil atualizado!",
                                            android.widget.Toast.LENGTH_SHORT).show();
                                } else {
                                    android.widget.Toast.makeText(requireContext(),
                                            "Erro ao atualizar. Tente novamente.",
                                            android.widget.Toast.LENGTH_SHORT).show();
                                }
                            });
                    dialog.dismiss();
                    return;
                }

                // Verifica nome duplicado + atualiza Firebase
                com.santosdumont.utils.FirebaseUploader.verificarNomeExistente(
                        requireContext(), novoNome, turmaFinal.getNome(),
                        (existeOutro, deviceIdExistente) -> {
                            if (existeOutro) {
                                android.widget.Toast.makeText(requireContext(),
                                        "Nome ja existe. Escolha outro.",
                                        android.widget.Toast.LENGTH_LONG).show();
                                return;
                            }

                            com.santosdumont.utils.FirebaseUploader.atualizarNome(
                                    requireContext(), novoNome, turmaFinal.getNome(),
                                    sucesso -> {
                                        if (sucesso) {
                                            txtNomeAluno.setText(novoNome);
                                            prefs.edit().putString("turma_usuario", turmaFinal.getNome()).apply();
                                            if (getActivity() != null) getActivity().recreate();
                                            txtTurma.setText(turmaFinal.getNome());
                                            atualizarProximaAula();
                                            android.widget.Toast.makeText(requireContext(),
                                                    "Perfil atualizado!",
                                                    android.widget.Toast.LENGTH_SHORT).show();
                                        } else {
                                            android.widget.Toast.makeText(requireContext(),
                                                    "Erro ao atualizar. Tente novamente.",
                                                    android.widget.Toast.LENGTH_SHORT).show();
                                        }
                                    });
                        });
                dialog.dismiss();
            });
        }

        dialog.show();
    }





    private void atualizarProximaAula() {
        String turma = prefs.getString("turma_usuario", "1A MAT");
        String diaSemana = getDiaSemana();
        if (diaSemana == null) {
            if (txtTituloProxima != null) txtTituloProxima.setText("Pr\u00f3xima Aula");
            txtMateriaProxima.setText("Sem aulas hoje");
            txtProfessorProxima.setText("Bom descanso!");
            txtHorarioAula.setText("--:--");
            return;
        }
        List<Aula> aulas = com.santosdumont.utils.DataCache.getHorarios(requireContext(), turma, diaSemana);

        if (aulas == null || aulas.isEmpty()) {
            if (txtTituloProxima != null) txtTituloProxima.setText("Pr\u00f3xima Aula");
            txtMateriaProxima.setText("Sem aulas hoje");
            txtProfessorProxima.setText("Bom descanso!");
            txtHorarioAula.setText("--:--");
            return;
        }

        // N20: Pega a próxima aula com base no horário atual e dia da semana
        Aula proxima = null;
        java.util.Calendar agora = java.util.Calendar.getInstance();
        int diaDaSemana = agora.get(java.util.Calendar.DAY_OF_WEEK);
        int horaAtual = agora.get(java.util.Calendar.HOUR_OF_DAY);
        int minAtual = agora.get(java.util.Calendar.MINUTE);

        // Se for sábado ou domingo, já ignora todas as aulas de hoje
        boolean fimDeSemana = (diaDaSemana == java.util.Calendar.SATURDAY || diaDaSemana == java.util.Calendar.SUNDAY);

        if (!fimDeSemana) {
            for (Aula a : aulas) {
                try {
                    String disc = a.getDisciplina();
                    if (a.isSemAula() || a.isTextoLivre() || disc == null
                            || disc.equalsIgnoreCase("INTERVALO") || disc.equalsIgnoreCase("SAIDA")
                            || disc.equalsIgnoreCase("SA\u00cdDA")) continue;
                    int minAula = parseHora(a.getHorario());
                    if (minAula < 0) continue;
                    int hAula = minAula / 60;
                    int mAula = minAula % 60;

                    // Se a aula for depois do horário atual, ela é a próxima
                    if (hAula > horaAtual || (hAula == horaAtual && mAula >= minAtual)) {
                        proxima = a;
                        break;
                    }
                } catch (Exception ignored) {}
            }
        }

        // Se não achou nenhuma aula hoje (ou é fim de semana), mostra a mensagem dinâmica
        if (proxima == null) {
            if (txtTituloProxima != null) txtTituloProxima.setText("Aulas encerradas");
            txtMateriaProxima.setText(getMensagemProximoDia());
            txtProfessorProxima.setText("Bom descanso!");
            txtHorarioAula.setText("--:--");
            return;
        }

        Aula primeira = proxima;
        if (txtTituloProxima != null) txtTituloProxima.setText("Pr\u00f3xima Aula");
        txtMateriaProxima.setText(DataHelper.getNomeMateriaCompleto(primeira.getDisciplina()));
        txtProfessorProxima.setText("Prof. " + primeira.getProfessor());
        txtHorarioAula.setText(primeira.getHorario());
    }

    private String getMensagemProximoDia() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int dia = cal.get(java.util.Calendar.DAY_OF_WEEK);
        
        // Descobre qual é o próximo dia útil
        int proximoDia = dia + 1;
        if (proximoDia > 7) proximoDia = 1; // domingo -> segunda
        if (proximoDia == java.util.Calendar.SATURDAY) proximoDia = java.util.Calendar.MONDAY;
        if (proximoDia == java.util.Calendar.SUNDAY) proximoDia = java.util.Calendar.MONDAY;

        switch (proximoDia) {
            case java.util.Calendar.MONDAY: return "Até segunda-feira";
            case java.util.Calendar.TUESDAY: return "Até terça-feira";
            case java.util.Calendar.WEDNESDAY: return "Até quarta-feira";
            case java.util.Calendar.THURSDAY: return "Até quinta-feira";
            case java.util.Calendar.FRIDAY: return "Até sexta-feira";
            default: return "Até segunda-feira"; // fallback
        }
    }

    private void atualizarProgressoAula() {
        View v = getView();
        if (v == null || !isAdded()) return;
        android.widget.ProgressBar pb = v.findViewById(R.id.progressProxima);
        if (pb == null) return;
        pb.setMax(100);

        String turma = prefs.getString("turma_usuario", "1A MAT");
        String dia = getDiaSemana();
        if (dia == null) { pb.setProgress(0); return; }

        List<Aula> aulas = com.santosdumont.utils.DataCache.getHorarios(requireContext(), turma, dia);
        if (aulas == null || aulas.isEmpty()) { pb.setProgress(0); return; }

        java.util.Calendar c = java.util.Calendar.getInstance();
        int agora = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE);
        int pct = 0;
        for (Aula a : aulas) {
            try {
                String hor = a.getHorario();
                if (hor == null || !hor.contains("-")) continue;
                String[] partes = hor.split("-");
                int ini = parseHora(partes[0]);
                int fim = parseHora(partes[1]);
                if (ini < 0 || fim <= ini) continue;
                if (agora >= ini && agora < fim) {
                    pct = (int) ((agora - ini) * 100.0 / (fim - ini));
                    break;
                }
            } catch (Exception ignored) {}
        }
        com.santosdumont.motion.Motion.progress(pb, Math.max(0, Math.min(100, pct)), 600);
    }

    private void atualizarMerendaNoCard() {
        if (!isAdded() || getContext() == null) return;
        if (txtTituloProxima == null || txtMateriaProxima == null) return;
        if (!"Merenda de Hoje".equals(txtTituloProxima.getText().toString())) return;
        String nova = getMerendaDoDia();
        if (!nova.equals(txtMateriaProxima.getText().toString())) {
            txtMateriaProxima.setText(nova);
        }
    }

    private String getDiaSemana() {
        int dia = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        switch (dia) {
            case Calendar.MONDAY:    return "Segunda";
            case Calendar.TUESDAY:   return "Terça";
            case Calendar.WEDNESDAY: return "Quarta";
            case Calendar.THURSDAY:  return "Quinta";
            case Calendar.FRIDAY:    return "Sexta";
            case Calendar.SATURDAY:  return null;
            case Calendar.SUNDAY:    return null;
            default:                 return null;
        }
    }

    private void animarCards(View view) {
        android.view.View[] cards = {
                view.findViewById(R.id.cardProximaAula),
                view.findViewById(R.id.cardFrequencia),
                view.findViewById(R.id.cardHorarios),
                view.findViewById(R.id.cardCardapio),
                view.findViewById(R.id.cardTrabalhos),
                view.findViewById(R.id.cardCalendario),
                view.findViewById(R.id.cardProfessores),
                view.findViewById(R.id.cardNotas),
                view.findViewById(R.id.cardInstagram)
        };
        long delay = 60;
        for (int i = 0; i < cards.length; i++) {
            if (cards[i] == null) continue;
            cards[i].setAlpha(0f);
            cards[i].setTranslationY(40f);
            cards[i].animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(i * delay)
                    .setDuration(400)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
        }
    }



    // ============================================================
    // FREQUENCIA - calcula ou mostra "?" se ainda nao marcou nada
    // ============================================================
    private void atualizarFrequencia(android.view.View rootView) {
        android.widget.TextView tv = rootView.findViewById(R.id.txtFrequencia);
        android.widget.TextView tvDesc = rootView.findViewById(R.id.txtDescricaoFrequencia);
        android.view.View card = rootView.findViewById(R.id.cardFrequencia);
        if (tv == null) return;

        int[] r = calcularPercentualMes();
        int total = r[0];
        int presentes = r[1];
        float pct = total == 0 ? 0f : (presentes * 100f / total);
        int pctInt = Math.round(pct);

        tv.setText(pctInt + "%");

        String frase;
        int cor;
        if (total == 0) {
            frase = "Marque presenças para calcular";
            cor = 0xFFAAB5B2;
        } else if (pct >= 90f) {
            frase = "Dentro da meta — Pé-de-Meia e Escola 10 garantidos";
            cor = 0xFF4ADE80;
        } else if (pct >= 80f) {
            frase = "Cuidado: pode perder o Escola 10";
            cor = 0xFFFBBF24;
        } else {
            frase = "Risco: pode perder os dois";
            cor = 0xFFF87171;
        }
        if (tvDesc != null) {
            tvDesc.setText(frase);
            tvDesc.setTextColor(cor);
        }
        if (card != null) {
            int corFundo;
            if (total == 0) corFundo = 0xFF1E1E1E;
            else if (pct >= 90f) corFundo = 0xFF1B3A2A;
            else if (pct >= 80f) corFundo = 0xFF3A2F1B;
            else corFundo = 0xFF3A1B1B;
            if (card instanceof com.google.android.material.card.MaterialCardView) {
                ((com.google.android.material.card.MaterialCardView) card).setCardBackgroundColor(corFundo);
            }
        }
    }

    private int[] calcularPercentualMes() {
        try {
            android.content.SharedPreferences prefs2 = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE);
            String turma = prefs2.getString("turma_usuario", "1A MAT");
            java.util.Calendar c = java.util.Calendar.getInstance();
            int ano = c.get(java.util.Calendar.YEAR);
            int mes = c.get(java.util.Calendar.MONTH);
            c.set(ano, mes, 1);
            int diasNoMes = c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
            int total = 0, presentes = 0;
            java.util.Calendar agoraCal = java.util.Calendar.getInstance();
            final int hojeDia = agoraCal.get(java.util.Calendar.DAY_OF_MONTH);
            final int agoraMin = agoraCal.get(java.util.Calendar.HOUR_OF_DAY) * 60
                    + agoraCal.get(java.util.Calendar.MINUTE);

            for (int dia = 1; dia <= Math.min(diasNoMes, hojeDia); dia++) {
                java.util.Calendar dc = java.util.Calendar.getInstance();
                dc.set(ano, mes, dia);
                int dow = dc.get(java.util.Calendar.DAY_OF_WEEK);
                if (dow == java.util.Calendar.SATURDAY || dow == java.util.Calendar.SUNDAY) continue;

                String nomeDia;
                switch (dow) {
                    case java.util.Calendar.MONDAY: nomeDia = "Segunda"; break;
                    case java.util.Calendar.TUESDAY: nomeDia = "Terça"; break;
                    case java.util.Calendar.WEDNESDAY: nomeDia = "Quarta"; break;
                    case java.util.Calendar.THURSDAY: nomeDia = "Quinta"; break;
                    case java.util.Calendar.FRIDAY: nomeDia = "Sexta"; break;
                    default: continue;
                }
                java.util.List<com.santosdumont.models.Aula> aulas = com.santosdumont.utils.DataCache.getHorarios(requireContext(), turma, nomeDia);
                if (aulas == null) continue;
                for (com.santosdumont.models.Aula a : aulas) {
                    if (a.isSemAula() || a.isTextoLivre()) continue;
                    String disc = a.getDisciplina();
                    if (disc == null) continue;
                    if (disc.equalsIgnoreCase("INTERVALO") || disc.equalsIgnoreCase("SAÍDA") || disc.equalsIgnoreCase("SAIDA")) continue;
                    if (dia == hojeDia) {
                        int iniAula = parseHora(a.getHorario());
                        if (iniAula < 0 || iniAula > agoraMin) continue;
                    }
                    total++;
                    String chave = "freq_" + ano + "-" + mes + "-" + dia + "_" + a.getHorario();
                    String status = prefs2.getString(chave, null);
                    if ("presente".equals(status)) presentes++;
                }
            }
            return new int[]{total, presentes};
        } catch (Exception e) {
            return new int[]{0, 0};
        }
    }

    
    private String getMerendaDoDia() {
        if (!isAdded() || getContext() == null) return "Sem merenda hoje";
        String merenda = DataHelper.getMerendaDoDia(requireContext());
        if (merenda == null) return "Sem merenda hoje";
        return merenda;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (handlerAula != null && runnableAula != null) {
            handlerAula.removeCallbacks(runnableAula);
        }
        // FIX: cancela tambem o handlerProgresso (evita crash pos-destroy)
        if (handlerProgresso != null) {
            handlerProgresso.removeCallbacksAndMessages(null);
        }
    }

    // ============================================================
    // Titulo customizado do dialog Perfil (Perfil + botao "i")
    // ============================================================
    private android.view.View criarTituloComBotao() {
        // Container horizontal
        android.widget.LinearLayout linha = new android.widget.LinearLayout(requireContext());
        linha.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        linha.setGravity(android.view.Gravity.CENTER_VERTICAL);
        int pad = (int)(20 * getResources().getDisplayMetrics().density);
        linha.setPadding(pad, pad, pad, (int)(8 * getResources().getDisplayMetrics().density));

        // TextView "Perfil"
        android.widget.TextView titulo = new android.widget.TextView(requireContext());
        titulo.setText("Perfil");
        titulo.setTextColor(0xFFFFFFFF);
        titulo.setTextSize(20f);
        titulo.setTypeface(null, android.graphics.Typeface.BOLD);
        android.widget.LinearLayout.LayoutParams paramsTitulo =
                new android.widget.LinearLayout.LayoutParams(0,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titulo.setLayoutParams(paramsTitulo);
        linha.addView(titulo);

        // ImageButton "i"
        android.widget.ImageButton btn = new android.widget.ImageButton(requireContext());
        int tam = (int)(36 * getResources().getDisplayMetrics().density);
        android.widget.LinearLayout.LayoutParams paramsBtn =
                new android.widget.LinearLayout.LayoutParams(tam, tam);
        btn.setLayoutParams(paramsBtn);
        btn.setImageResource(android.R.drawable.ic_menu_info_details);
        btn.setBackgroundColor(0x33FFFFFF);
        btn.setOnClickListener(v -> {
            android.content.Intent it = new android.content.Intent(
                    requireContext(),
                    com.santosdumont.activities.TutorialActivity.class);
            it.putExtra("aberto_pelo_botao", true);
            startActivity(it);
        });
        linha.addView(btn);

        return linha;
    }

    // ============================================================
    // PERMISSAO DE NOTIFICACAO (Android 13+)
    // Pedida apenas ao abrir a Home, so 1 vez
    // ============================================================
    private void pedirPermissaoNotificacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                boolean jaPediu = prefs.getBoolean(PREF_NOTIF_PEDIDA, false);
                if (jaPediu) return;

                ActivityResultLauncher<String> launcher = registerForActivityResult(
                        new ActivityResultContracts.RequestPermission(),
                        granted -> {
                            prefs.edit().putBoolean(PREF_NOTIF_PEDIDA, true).apply();
                            if (granted) {
                                if (!prefs.getBoolean("boas_vindas_mostrada", false)) {
                                    com.santosdumont.utils.NotificationScheduler.enviarBoasVindas(requireContext());
                                    prefs.edit().putBoolean("boas_vindas_mostrada", true).apply();
                                }
                            }
                        });

                launcher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    // ============================================================
    // APLICAR TEMA DINAMICO NA HOME
    // ============================================================
    private void aplicarTemaNaHome(View view) {
        if (com.santosdumont.utils.ThemePrefs.isPadrao(requireContext())) return;

        com.santosdumont.utils.ColorTheme t =
                com.santosdumont.utils.ThemePrefs.getColorTheme(requireContext());

        // Fundo da tela
        view.setBackgroundColor(t.getBackground());

        // Textos
        if (txtNomeAluno != null) txtNomeAluno.setTextColor(t.getTextPrimary());
        if (txtTurma != null) txtTurma.setTextColor(t.getTextSecondary());
        if (txtMateriaProxima != null) txtMateriaProxima.setTextColor(t.getTextPrimary());
        if (txtProfessorProxima != null) txtProfessorProxima.setTextColor(t.getTextSecondary());
        if (txtHorarioAula != null) txtHorarioAula.setTextColor(t.getTextPrimary());
        if (txtTituloProxima != null) txtTituloProxima.setTextColor(t.getTextSecondary());
        if (txtFrequencia != null) txtFrequencia.setTextColor(t.getTextPrimary());

        // Cards principais
        View cardProx = view.findViewById(R.id.cardProximaAula);
        if (cardProx instanceof com.google.android.material.card.MaterialCardView) {
            ((com.google.android.material.card.MaterialCardView) cardProx)
                    .setCardBackgroundColor(t.getSurface());
        }

        View cardFr = view.findViewById(R.id.cardFrequencia);
        if (cardFr instanceof com.google.android.material.card.MaterialCardView) {
            ((com.google.android.material.card.MaterialCardView) cardFr)
                    .setCardBackgroundColor(t.getSurface());
        }

        // Botao Perfil (circulo no topo)
        FrameLayout btnP = view.findViewById(R.id.btnPerfil);
        if (btnP != null) {
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            g.setColor(t.getSurface());
            btnP.setBackground(g);
        }
    }


    // NOVO: espera o AvisoHelper fechar antes de abrir o DialogPresenca
    private void abrirDialogPresencaQuandoPossivel() {
        if (!isAdded()) return;
        if (com.santosdumont.utils.AvisoHelper.estahAtivo()) {
            // Tem um aviso na tela; tenta de novo em 500ms
            new android.os.Handler(android.os.Looper.getMainLooper())
                    .postDelayed(this::abrirDialogPresencaQuandoPossivel, 500);
        } else {
            startActivity(new android.content.Intent(requireContext(),
                    com.santosdumont.activities.DialogPresencaActivity.class));
        }
    }

    // NOVO 3: pergunta presenca DEPOIS do app carregar (1x/dia)
    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null && prefs != null) {
            atualizarFrequencia(getView());
            if (idxInfo == 0) atualizarProximaAula();
        }
        try {
            android.content.SharedPreferences p = requireContext()
                    .getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE);
            String hoje = new java.text.SimpleDateFormat("yyyy-MM-dd",
                    java.util.Locale.US).format(new java.util.Date());
            String chave = "presenca_ja_aberta_" + hoje;
            if (!p.getBoolean(chave, false)
                    && com.santosdumont.utils.PresencaHelper.hojeTemAula()
                    && com.santosdumont.utils.PresencaHelper.dentroDoHorarioEscolar()
                    && !com.santosdumont.utils.PresencaHelper.jaRespondeuHoje(requireContext())) {
                p.edit().putBoolean(chave, true).apply();
                abrirDialogPresencaQuandoPossivel();
            }
        } catch (Exception ignored) {}
    }

}
