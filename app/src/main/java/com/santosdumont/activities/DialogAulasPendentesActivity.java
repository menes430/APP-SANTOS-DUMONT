package com.santosdumont.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.santosdumont.R;
import com.santosdumont.models.Aula;
import com.santosdumont.utils.DataHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class DialogAulasPendentesActivity extends AppCompatActivity {

    private RecyclerView rv;
    private List<Aula> pendentes;
    private boolean manha;
    private SharedPreferences prefs;
    private String dataHoje, turma;
    private PendenteAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dialog_aulas_pendentes);

        manha = getIntent().getBooleanExtra("manha", true);
        prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        turma = prefs.getString("turma_usuario", "1A MAT");

        Calendar c = Calendar.getInstance();
        dataHoje = c.get(Calendar.YEAR) + "-" + c.get(Calendar.MONTH) + "-" + c.get(Calendar.DAY_OF_MONTH);

        TextView tvTitulo = findViewById(R.id.tvTituloAulasPendentes);
        if (tvTitulo != null) {
            tvTitulo.setText(manha ? "Aulas da manhã pendentes" : "Aulas da tarde pendentes");
        }

        rv = findViewById(R.id.rvAulasPendentes);
        rv.setLayoutManager(new LinearLayoutManager(this));

        View btnFechar = findViewById(R.id.btnFecharPendentes);
        if (btnFechar != null) btnFechar.setOnClickListener(v -> finish());

        carregarPendentes();
    }

    private void carregarPendentes() {
        pendentes = new ArrayList<>();
        String diaSemana = getDiaSemana();
        List<Aula> aulas = DataHelper.getHorarios(this, turma, diaSemana);
        if (aulas != null) {
            for (Aula a : aulas) {
                if (a.isSemAula() || a.isTextoLivre()) continue;
                String disc = a.getDisciplina();
                if (disc == null) continue;
                if (disc.equalsIgnoreCase("INTERVALO") || disc.equalsIgnoreCase("SAÍDA") || disc.equalsIgnoreCase("SAIDA")) continue;
                int min = parseHora(a.getHorario());
                if (min < 0) continue;
                boolean aulaManha = min <= 12 * 60 + 30;
                if (aulaManha != manha) continue;
                String chave = "freq_" + dataHoje + "_" + a.getHorario();
                if (prefs.getString(chave, null) == null) {
                    pendentes.add(a);
                }
            }
        }
        adapter = new PendenteAdapter();
        rv.setAdapter(adapter);
        if (pendentes.isEmpty()) {
            Toast.makeText(this, "Tudo em dia!", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private String getDiaSemana() {
        int dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        switch (dow) {
            case Calendar.MONDAY: return "Segunda";
            case Calendar.TUESDAY: return "Terça";
            case Calendar.WEDNESDAY: return "Quarta";
            case Calendar.THURSDAY: return "Quinta";
            case Calendar.FRIDAY: return "Sexta";
            default: return "Segunda";
        }
    }

    private int parseHora(String h) {
        if (h == null) return -1;
        h = h.trim();
        int dash = h.indexOf("-");
        if (dash > 0) h = h.substring(0, dash).trim();
        int colon = h.indexOf(":");
        if (colon <= 0) return -1;
        try {
            int hh = Integer.parseInt(h.substring(0, colon).trim());
            int mm = Integer.parseInt(h.substring(colon + 1).trim());
            return hh * 60 + mm;
        } catch (Exception e) { return -1; }
    }

    private class PendenteAdapter extends RecyclerView.Adapter<PendenteAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_aula_pendente, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            final Aula a = pendentes.get(position);
            h.tvHorario.setText(a.getHorario());
            h.tvDisciplina.setText(DataHelper.getNomeMateriaCompleto(a.getDisciplina()));
            h.tvProfessor.setText("Prof. " + a.getProfessor());

            h.btnP.setOnClickListener(v -> {
                String chave = "freq_" + dataHoje + "_" + a.getHorario();
                prefs.edit().putString(chave, "presente").apply();
                Toast.makeText(DialogAulasPendentesActivity.this, "Presente!", Toast.LENGTH_SHORT).show();
                remover(position);
            });
            h.btnF.setOnClickListener(v -> {
                String chave = "freq_" + dataHoje + "_" + a.getHorario();
                prefs.edit().putString(chave, "falta").apply();
                Toast.makeText(DialogAulasPendentesActivity.this, "Falta registrada", Toast.LENGTH_SHORT).show();
                remover(position);
            });
        }

        @Override
        public int getItemCount() { return pendentes.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvHorario, tvDisciplina, tvProfessor;
            View btnP, btnF;
            VH(@NonNull View itemView) {
                super(itemView);
                tvHorario = itemView.findViewById(R.id.tvHorarioPendente);
                tvDisciplina = itemView.findViewById(R.id.tvDisciplinaPendente);
                tvProfessor = itemView.findViewById(R.id.tvProfessorPendente);
                btnP = itemView.findViewById(R.id.btnPendenteP);
                btnF = itemView.findViewById(R.id.btnPendenteF);
            }
        }
    }

    private void remover(int pos) {
        if (pos < 0 || pos >= pendentes.size()) return;
        pendentes.remove(pos);
        adapter.notifyItemRemoved(pos);
        if (pendentes.isEmpty()) {
            finish();
        }
    }
}
