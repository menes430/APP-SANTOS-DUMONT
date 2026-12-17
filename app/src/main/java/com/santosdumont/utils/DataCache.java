package com.santosdumont.utils;

import android.content.Context;
import com.santosdumont.models.Aula;
import com.santosdumont.models.CardapioItem;
import com.santosdumont.models.ProfessorModel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * D2: cache em memória para pré-carregamento global.
 * As telas leem daqui antes de chamar o DataHelper.
 * Invalidação manual via invalidar().
 */
public class DataCache {

    private static final Map<String, Object> cache = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile boolean preCarregado = false;
    private static final java.util.concurrent.atomic.AtomicInteger versao = new java.util.concurrent.atomic.AtomicInteger();

    public static int versao() { return versao.get(); }

    // ---------- HORÁRIOS ----------
    @SuppressWarnings("unchecked")
    public static List<Aula> getHorarios(Context ctx, String turma, String dia) {
        String key = "hor_" + turma + "_" + dia;
        Object o = cache.get(key);
        if (o instanceof List) return (List<Aula>) o;
        List<Aula> aulas = DataHelper.getHorarios(ctx, turma, dia);
        cache.put(key, aulas);
        return aulas;
    }

    // ---------- CARDÁPIO ----------
    @SuppressWarnings("unchecked")
    public static List<CardapioItem> getCardapio(int semana) {
        String key = "card_" + semana;
        Object o = cache.get(key);
        if (o instanceof List) return (List<CardapioItem>) o;
        List<CardapioItem> itens = DataHelper.getCardapioSemana(semana);
        cache.put(key, itens);
        return itens;
    }

    // ---------- PROFESSORES ----------
    @SuppressWarnings("unchecked")
    public static List<ProfessorModel> getProfessores(Context ctx, String dia, String turno) {
        String key = "prof_" + dia + "_" + (turno == null ? "manha" : turno);
        Object o = cache.get(key);
        if (o instanceof List) return (List<ProfessorModel>) o;
        List<ProfessorModel> lista = (turno != null)
                ? DataHelper.getProfessoresDoDia(ctx, dia, turno)
                : DataHelper.getProfessoresDoDia(ctx, dia);
        cache.put(key, lista);
        return lista;
    }

    // ---------- PRÉ-CARGA ----------
    public interface Progresso { void onProgresso(int pct); }

    public static void preCarregar(Context ctx, Progresso cbOriginal) {
        final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        final Progresso cb = pct -> main.post(() -> { if (cbOriginal != null) cbOriginal.onProgresso(pct); });
        new Thread(() -> {
            try {
                String turma = ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                        .getString("turma_usuario", "1A MAT");
                String turno = ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                        .getString("turno", "manha");
                String[] dias = {"Segunda", "Terça", "Quarta", "Quinta", "Sexta"};

                int total = 1 + 4 + 5; // cardapio + dias horarios + dias professores
                int feito = 0;

                // Cardápio
                for (int s = 1; s <= 4; s++) { getCardapio(s); feito++; }
                cb.onProgresso((int) (feito * 100.0 / total));

                // Horários
                for (String d : dias) { getHorarios(ctx, turma, d); feito++; }
                cb.onProgresso((int) (feito * 100.0 / total));

                // Professores
                for (String d : dias) { getProfessores(ctx, d, turno); feito++; }
                cb.onProgresso(100);

                preCarregado = true;
            } catch (Exception e) {
                cb.onProgresso(100);
            }
        }).start();
    }

    // ---------- INVALIDAR ----------
    public static void invalidar() {
        cache.clear();
        versao.incrementAndGet();
        preCarregado = false;
    }

    public static boolean isPreCarregado() { return preCarregado; }
}
