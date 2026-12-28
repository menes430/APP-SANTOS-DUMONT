package com.santosdumont.utils;

import java.util.HashMap;
import java.util.Map;

/**
 * Lista de feriados nacionais, estaduais (AL) e municipais (Maceió).
 * Formato da chave: "MM-DD" (mês-dia, com zero à esquerda).
 * Para feriados móveis, a chave é calculada pelo ano.
 */
public class FeriadosHelper {

    // Feriados fixos (MM-DD)
    private static final Map<String, String> FIXOS = new HashMap<>();
    static {
        // Nacionais
        FIXOS.put("01-01", "Ano Novo");
        FIXOS.put("04-21", "Tiradentes");
        FIXOS.put("05-01", "Dia do Trabalho");
        FIXOS.put("09-07", "Independência");
        FIXOS.put("10-12", "N. S. Aparecida");
        FIXOS.put("11-02", "Finados");
        FIXOS.put("11-15", "Proclamação da República");
        FIXOS.put("12-25", "Natal");
        // Estaduais (AL)
        FIXOS.put("09-16", "Emancipação de AL");
        FIXOS.put("06-24", "São João");
        FIXOS.put("06-29", "São Pedro");
        FIXOS.put("07-13", "Emancipação de Rio Largo");
        FIXOS.put("11-20", "Consciência Negra");
        FIXOS.put("11-30", "Dia Estadual do Evangélico");
        FIXOS.put("12-08", "Nossa Senhora da Conceição");
        // Municipais (Maceió)
        FIXOS.put("12-05", "N. S. dos Prazeres");
    }

    // Feriados móveis por ano (MM-DD)
    private static final Map<Integer, Map<String, String>> MOVEIS = new HashMap<>();
    static {
        // 2026
        Map<String, String> m2026 = new HashMap<>();
        m2026.put("02-17", "Carnaval");
        m2026.put("04-03", "Sexta-feira Santa");
        m2026.put("06-04", "Corpus Christi");
        MOVEIS.put(2026, m2026);
        // 2027
        Map<String, String> m2027 = new HashMap<>();
        m2027.put("02-08", "Carnaval (ponto facultativo)");
        m2027.put("02-09", "Carnaval");
        m2027.put("02-10", "Cinzas");
        m2027.put("03-25", "Quinta-feira Santa");
        m2027.put("03-26", "Sexta-feira Santa");
        m2027.put("05-27", "Corpus Christi");
        MOVEIS.put(2027, m2027);
        // 2028
        Map<String, String> m2028 = new HashMap<>();
        m2028.put("02-29", "Carnaval");
        m2028.put("04-14", "Sexta-feira Santa");
        m2028.put("06-15", "Corpus Christi");
        MOVEIS.put(2028, m2028);
    }

    /**
     * Retorna o nome do feriado para a data, ou null se não for feriado.
     */
    // Recesso escolar 2027: 21/06 a 05/07
    public static boolean isRecesso(int ano, int mes, int dia) {
        if (ano == 2027 && mes == 5) { // junho (0-index)
            return dia >= 21 && dia <= 30;
        }
        if (ano == 2027 && mes == 6) { // julho
            return dia >= 1 && dia <= 5;
        }
        return false;
    }

    public static String getFeriado(int ano, int mes, int dia) {
        String chave = String.format(java.util.Locale.ROOT, "%02d-%02d", mes + 1, dia);
        // Verifica os móveis primeiro (podem sobrescrever)
        Map<String, String> moveisAno = MOVEIS.get(ano);
        if (moveisAno != null && moveisAno.containsKey(chave)) {
            return moveisAno.get(chave);
        }
        return FIXOS.get(chave);
    }
}
