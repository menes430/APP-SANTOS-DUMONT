package com.santosdumont.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/**
 * Calcula as janelas de aula (MAT / VES) e agenda:
 *   - Inicio do servico (INICIAR_SERVICO)
 *   - Fim da janela (PARAR_SERVICO)
 *   - Envio diario (ENVIAR_DIARIO) as 23:59
 *
 * Dias ativos: Segunda a Sexta
 * Intervalos sao ignorados (servico fica parado)
 */
public class AulaScheduler {

    public static final String ACTION_INICIAR = "com.santosdumont.INICIAR_SERVICO";
    public static final String ACTION_PARAR   = "com.santosdumont.PARAR_SERVICO";
    public static final String ACTION_ENVIAR  = "com.santosdumont.ENVIAR_DIARIO";

    public static final int REQ_INICIAR = 2001;
    public static final int REQ_PARAR   = 2002;
    public static final int REQ_ENVIAR  = 2003;

    public static final String ACTION_NOTIFICAR_PRESENCA = "com.santosdumont.NOTIFICAR_PRESENCA";
    public static final int REQ_NOTIF_PRESENCA = 3001;

    public static final String ACTION_NOTIFICAR_ESCOLA = "com.santosdumont.NOTIFICAR_ESCOLA";
    public static final int REQ_NOTIF_ESCOLA = 3002;

    public static final String ACTION_VERIFICAR_PRESENCA = "com.santosdumont.VERIFICAR_PRESENCA";
    public static final int REQ_VERIFICAR_PRESENCA = 4001;

    public static final String ACTION_REVISAR_MANHA = "com.santosdumont.REVISAR_MANHA";
    public static final int REQ_REVISAR_MANHA = 4002;

    public static final String ACTION_REVISAR_TARDE = "com.santosdumont.REVISAR_TARDE";
    public static final int REQ_REVISAR_TARDE = 4003;

    public static final String ACTION_FALTA_AUTO_MANHA = "com.santosdumont.FALTA_AUTO_MANHA";
    public static final int REQ_FALTA_AUTO_MANHA = 4004;

    public static final String ACTION_FALTA_AUTO_TARDE = "com.santosdumont.FALTA_AUTO_TARDE";
    public static final int REQ_FALTA_AUTO_TARDE = 4005;

    public static final String ACTION_VERIFICAR_UPDATE = "com.santosdumont.VERIFICAR_UPDATE";
    public static final int REQ_VERIFICAR_UPDATE = 4006;

    // Janelas em minutos desde 00:00
    private static final int[][] JANELAS_MAT = {
        {7 * 60,       9 * 60 + 40},   // 07:00 - 09:40
        {10 * 60 + 10, 11 * 60 + 50}   // 10:10 - 11:50
    };
    private static final int[][] JANELAS_VES = {
        {13 * 60,      15 * 60 + 30},  // 13:00 - 15:30
        {15 * 60 + 50, 17 * 60 + 30}   // 15:50 - 17:30
    };

    // ============================================================
    // AGENDAR TUDO (chamar ao abrir o app)
    // ============================================================
    public static void agendarTudo(Context ctx) {
        cancelarTudo(ctx);
        agendarProximosAlarmes(ctx);
    }

    // ============================================================
    // AGENDAR PROXIMOS ALARMES DO DIA
    // ============================================================
    public static void agendarProximosAlarmes(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        String turno = prefs.getString("turno", "manha");

        int[][] janelas = "tarde".equals(turno) ? JANELAS_VES : JANELAS_MAT;

        // Pega agora em minutos desde 00:00
        Calendar agora = Calendar.getInstance();
        int diaSemana = agora.get(Calendar.DAY_OF_WEEK);
        int minutoAtual = agora.get(Calendar.HOUR_OF_DAY) * 60 + agora.get(Calendar.MINUTE);

        // So agenda para Seg-Sex
        boolean diaUtil = (diaSemana >= Calendar.MONDAY && diaSemana <= Calendar.FRIDAY);

        { // agendarAlarme rola sozinho para o proximo dia util
            for (int i = 0; i < janelas.length; i++) {
                int inicio = janelas[i][0];
                int fim    = janelas[i][1];

                // INICIAR: hoje se ainda nao passou, senao proximo dia util
                {
                    agendarAlarme(ctx, ACTION_INICIAR, REQ_INICIAR + i, inicio);
                }
                // PARAR: hoje se ainda nao passou, senao proximo dia util
                {
                    agendarAlarme(ctx, ACTION_PARAR, REQ_PARAR + i, fim);
                }
            }
        }

        // ENVIAR DIARIO: sempre as 23:59
        agendarAlarme(ctx, ACTION_ENVIAR, REQ_ENVIAR, 23 * 60 + 59);

        // Notificacoes de presenca no fim de cada aula
        agendarNotificacoesDePresenca(ctx);

        // Reagenda os lembretes do NotificationScheduler (fora do app)
        try {
            NotificationScheduler.agendarNotificacoesDoDia(ctx);
        } catch (Exception ignored) {}

        // Notificacao "foi para a escola?" as 7:00
        agendarNotificacaoEscola(ctx);
        // 7:00: verifica atualizacao do app (todo dia util)
        agendarAlarme(ctx, ACTION_VERIFICAR_UPDATE, REQ_VERIFICAR_UPDATE, 7 * 60);

        // Fallback 12:30: marca falta nas aulas sem resposta
        // 12:00: notifica aulas da manha nao respondidas
        agendarAlarme(ctx, ACTION_REVISAR_MANHA, REQ_REVISAR_MANHA, 12 * 60);
        // 12:30: marca falta automatica nas aulas da manha nao respondidas
        agendarAlarme(ctx, ACTION_FALTA_AUTO_MANHA, REQ_FALTA_AUTO_MANHA, 12 * 60 + 30);
        // 17:30: notifica aulas da tarde nao respondidas
        agendarAlarme(ctx, ACTION_REVISAR_TARDE, REQ_REVISAR_TARDE, 17 * 60 + 30);
        // 18:00: marca falta automatica nas aulas da tarde nao respondidas
        agendarAlarme(ctx, ACTION_FALTA_AUTO_TARDE, REQ_FALTA_AUTO_TARDE, 18 * 60);
    }

    // ============================================================
    // AGENDAR ALARME PARA HOJE (ou amanha se ja passou)
    // ============================================================
    private static void agendarAlarme(Context ctx, String action, int requestCode, int minutoDia) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Intent i = new Intent(ctx, AulaAlarmReceiver.class);
        i.setAction(action);
        PendingIntent pi = PendingIntent.getBroadcast(
                ctx, requestCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, minutoDia / 60);
        cal.set(Calendar.MINUTE, minutoDia % 60);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        // Se ja passou, joga pra amanha
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }

        // Se for sabado/domingo, pula pro proximo dia util
        int diaSemana = cal.get(Calendar.DAY_OF_WEEK);
        while (diaSemana == Calendar.SATURDAY || diaSemana == Calendar.SUNDAY) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
            diaSemana = cal.get(Calendar.DAY_OF_WEEK);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        }
    }

    // ============================================================
    // CANCELAR TUDO
    // ============================================================
    public static void cancelarTudo(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        cancelar(ctx, am, ACTION_INICIAR, REQ_INICIAR);
        cancelar(ctx, am, ACTION_INICIAR, REQ_INICIAR + 1);
        cancelar(ctx, am, ACTION_PARAR, REQ_PARAR);
        cancelar(ctx, am, ACTION_PARAR, REQ_PARAR + 1);
        cancelar(ctx, am, ACTION_ENVIAR, REQ_ENVIAR);
        cancelar(ctx, am, ACTION_VERIFICAR_PRESENCA, REQ_VERIFICAR_PRESENCA);
        cancelar(ctx, am, ACTION_REVISAR_MANHA, REQ_REVISAR_MANHA);
        cancelar(ctx, am, ACTION_REVISAR_TARDE, REQ_REVISAR_TARDE);
        cancelar(ctx, am, ACTION_FALTA_AUTO_MANHA, REQ_FALTA_AUTO_MANHA);
        cancelar(ctx, am, ACTION_FALTA_AUTO_TARDE, REQ_FALTA_AUTO_TARDE);
        cancelar(ctx, am, ACTION_NOTIFICAR_ESCOLA, REQ_NOTIF_ESCOLA);
        // presenca: um bloco de 100 codigos por dia da semana (seg=0 ... sex=4)
        for (int d = 0; d < 5; d++) {
            for (int i = 0; i < 30; i++) {
                cancelar(ctx, am, ACTION_NOTIFICAR_PRESENCA, REQ_NOTIF_PRESENCA + (d * 100) + i);
            }
        }
    }

    // O Intent precisa ter a MESMA action usada ao agendar, senao nao casa e nao cancela.
    private static void cancelar(Context ctx, AlarmManager am, String action, int req) {
        Intent it = new Intent(ctx, AulaAlarmReceiver.class);
        it.setAction(action);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, req, it,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    // ============================================================
    // AGENDAR NOTIFICACOES DE PRESENCA (fim de cada aula)
    // ============================================================
    public static void agendarNotificacoesDePresenca(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        String turma = prefs.getString("turma_usuario", "1A MAT");
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        // Proximos 2 dias UTEIS: hoje (se for dia util) e o seguinte. Sexta -> Segunda.
        Calendar alvo = Calendar.getInstance();
        int achados = 0;
        for (int tentativa = 0; tentativa < 7 && achados < 2; tentativa++) {
            int dow = alvo.get(Calendar.DAY_OF_WEEK);
            if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) {
                int ano = alvo.get(Calendar.YEAR);
                int mes = alvo.get(Calendar.MONTH);
                int dia = alvo.get(Calendar.DAY_OF_MONTH);
                boolean feriado = FeriadosHelper.getFeriado(ano, mes, dia) != null;
                boolean recesso = FeriadosHelper.isRecesso(ano, mes, dia);
                if (!feriado && !recesso) {
                    agendarPresencaDoDia(ctx, am, turma, alvo);
                    achados++;
                }
            }
            alvo.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    private static void agendarPresencaDoDia(Context ctx, AlarmManager am, String turma, Calendar dia) {
        int dow = dia.get(Calendar.DAY_OF_WEEK);
        java.util.List<com.santosdumont.models.Aula> aulas =
                DataHelper.getHorarios(ctx, turma, nomeDoDia(dow));
        if (aulas == null || aulas.isEmpty()) return;

        String dataFreq = dia.get(Calendar.YEAR) + "-"
                + dia.get(Calendar.MONTH) + "-"
                + dia.get(Calendar.DAY_OF_MONTH);
        // mesmo dia da semana = mesmos codigos (reagendar substitui, nao duplica)
        int bloco = (dow - Calendar.MONDAY) * 100;

        for (int i = 0; i < aulas.size(); i++) {
            com.santosdumont.models.Aula a = aulas.get(i);
            String disc = a.getDisciplina() == null ? "" : a.getDisciplina().trim();
            if (disc.isEmpty() || disc.equals("-")) continue;
            if (disc.equalsIgnoreCase("INTERVALO") || disc.equalsIgnoreCase("SAÍDA") || disc.equalsIgnoreCase("SAIDA")) continue;
            if (a.isSemAula() || a.isTextoLivre()) continue;

            // Notifica 5 min apos o inicio da aula
            int inicioMin = parseHoraMinuto(a.getHorario());
            if (inicioMin <= 0) continue;
            int alarmeMin = inicioMin + 5;

            Calendar cal = (Calendar) dia.clone();
            cal.set(Calendar.HOUR_OF_DAY, alarmeMin / 60);
            cal.set(Calendar.MINUTE, alarmeMin % 60);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            if (cal.getTimeInMillis() <= System.currentTimeMillis()) continue; // ja passou: nao agenda

            Intent it = new Intent(ctx, AulaAlarmReceiver.class);
            it.setAction(ACTION_NOTIFICAR_PRESENCA);
            it.putExtra("disciplina", disc);
            it.putExtra("professor", a.getProfessor());
            it.putExtra("horario", a.getHorario());
            it.putExtra("dataFreq", dataFreq);
            PendingIntent pi = PendingIntent.getBroadcast(
                    ctx, REQ_NOTIF_PRESENCA + bloco + i, it,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            }
        }
    }

    private static String nomeDoDia(int dow) {
        switch (dow) {
            case Calendar.MONDAY:    return "Segunda";
            case Calendar.TUESDAY:   return "Terça";
            case Calendar.WEDNESDAY: return "Quarta";
            case Calendar.THURSDAY:  return "Quinta";
            case Calendar.FRIDAY:    return "Sexta";
            default:                 return "Segunda";
        }
    }

    private static int parseHoraMinuto(String h) {
        if (h == null) return -1;
        h = h.trim();
        // "9:50-10:10" -> pega o primeiro "9:50"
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

    private static String getDiaSemanaAtual() {
        int dia = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        switch (dia) {
            case Calendar.MONDAY:    return "Segunda";
            case Calendar.TUESDAY:   return "Terça";
            case Calendar.WEDNESDAY: return "Quarta";
            case Calendar.THURSDAY:  return "Quinta";
            case Calendar.FRIDAY:    return "Sexta";
            default:                 return "Segunda";
        }
    }


    // ============================================================
    // NOTIFICACAO "FOI PARA A ESCOLA?" AS 7:00
    // ============================================================
    private static void agendarNotificacaoEscola(Context ctx) {
        Calendar agora = Calendar.getInstance();
        int diaSemana = agora.get(Calendar.DAY_OF_WEEK);
        // fim de semana: o calculo abaixo rola para o proximo dia util
        int minutoAtual = agora.get(Calendar.HOUR_OF_DAY) * 60 + agora.get(Calendar.MINUTE);
        int alvo = 7 * 60; // 7:00

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, alvo / 60);
        cal.set(Calendar.MINUTE, alvo % 60);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        while (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
            dow = cal.get(Calendar.DAY_OF_WEEK);
        }

        Intent i = new Intent(ctx, AulaAlarmReceiver.class);
        i.setAction(ACTION_NOTIFICAR_ESCOLA);
        PendingIntent pi = PendingIntent.getBroadcast(
                ctx, REQ_NOTIF_ESCOLA, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        }
    }

}