package com.santosdumont.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.santosdumont.models.TrabalhoModel;

public class TrabalhoAlarmeHelper {

    public static final String EXTRA_ID = "trabalho_id";
    public static final String EXTRA_NOME = "trabalho_nome";

    public static void agendarDiaSimDiaNao(Context ctx, TrabalhoModel t) {
        if (!t.notifDiaSimDiaNao) return;
        long[] datas = calcularDiasAlternados(t);
        for (int i = 0; i < datas.length; i++) agendarNotificacao(ctx, t, datas[i], 100 + i);
    }

    public static void agendarUltimaSemana(Context ctx, TrabalhoModel t) {
        if (!t.notifUltimaSemana) return;
        long[] datas = calcularUltimos7Dias(t);
        for (int i = 0; i < datas.length; i++) agendarNotificacao(ctx, t, datas[i], 200 + i);
    }

    public static void agendarPosAlarme(Context ctx, TrabalhoModel t) {
        if (!t.notifPosAlarme) return;
        long[] datas = calcularPosAlarme(t);
        for (int i = 0; i < datas.length; i++) agendarNotificacao(ctx, t, datas[i], 300 + i);
    }

    /** Cancela TODAS as notificacoes agendadas de um trabalho */
    public static void cancelarNotificacoes(Context ctx, TrabalhoModel t) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        // Cancela os 3 grupos (dia sim/dia nao, ultima semana, pos-alarme)
        for (int i = 0; i < 20; i++) {
            cancelarPendente(ctx, am, t.id, 100 + i);
            cancelarPendente(ctx, am, t.id, 200 + i);
            cancelarPendente(ctx, am, t.id, 300 + i);
        }
    }

    private static void cancelarPendente(Context ctx, AlarmManager am, String id, int requestCode) {
        Intent intent = new Intent(ctx, NotificationReceiver.class);
        intent.putExtra(EXTRA_ID, id);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pi = PendingIntent.getBroadcast(ctx, requestCode, intent, flags);
        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    private static void agendarNotificacao(Context ctx, TrabalhoModel t, long timestamp, int requestCode) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Intent intent = new Intent(ctx, NotificationReceiver.class);
        intent.putExtra(EXTRA_ID, t.id);
        intent.putExtra(EXTRA_NOME, t.nome);

        // Calcula os dias faltantes e monta a mensagem
        long alvo = parseDataHora(t.data, t.hora);
        int dias = (int) Math.max(0, Math.round((alvo - System.currentTimeMillis()) / (double) (24L * 60 * 60 * 1000)));
        String titulo = "Trabalho: " + t.nome;
        String mensagem;
        if (dias == 0) mensagem = "É hoje!";
        else if (dias == 1) mensagem = "Falta 1 dia.";
        else mensagem = "Faltam " + dias + " dias.";
        intent.putExtra("titulo", titulo);
        intent.putExtra("mensagem", mensagem);
        intent.putExtra("persistente", false);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, requestCode, intent, flags);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timestamp, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, timestamp, pi);
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timestamp, pi);
        }
    }

    private static long[] calcularDiasAlternados(TrabalhoModel t) {
        long alvo = parseDataHora(t.data, t.hora);
        long agora = System.currentTimeMillis();
        long intervalo = 48L * 60 * 60 * 1000;
        int total = (int) ((alvo - agora) / intervalo);
        if (total <= 0) return new long[0];
        long[] r = new long[total];
        for (int i = 0; i < total; i++) r[i] = agora + (i + 1) * intervalo;
        return r;
    }

    private static long[] calcularUltimos7Dias(TrabalhoModel t) {
        long alvo = parseDataHora(t.data, t.hora);
        long dia = 24L * 60 * 60 * 1000;
        long[] r = new long[7];
        for (int i = 0; i < 7; i++) r[i] = alvo - (7 - i) * dia;
        return r;
    }

    private static long[] calcularPosAlarme(TrabalhoModel t) {
        long alvo = parseDataHora(t.data, t.hora);
        long dia = 24L * 60 * 60 * 1000;
        int n = Math.max(1, t.diasPosAlarme);
        long[] r = new long[n];
        for (int i = 0; i < n; i++) r[i] = alvo + (i + 1) * dia;
        return r;
    }

    /** Parse "DD/MM/AAAA" (ou "DD/MM/AA") + "HH:MM" -> timestamp */
    public static long parseDataHora(String data, String hora) {
        try {
            String[] d = data.split("/");
            String[] h = hora.split(":");
            java.util.Calendar cal = java.util.Calendar.getInstance();
            int ano = Integer.parseInt(d[2]);
            if (ano < 100) ano += 2000;
            cal.set(java.util.Calendar.YEAR, ano);
            cal.set(java.util.Calendar.MONTH, Integer.parseInt(d[1]) - 1);
            cal.set(java.util.Calendar.DAY_OF_MONTH, Integer.parseInt(d[0]));
            cal.set(java.util.Calendar.HOUR_OF_DAY, Integer.parseInt(h[0]));
            cal.set(java.util.Calendar.MINUTE, Integer.parseInt(h[1]));
            cal.set(java.util.Calendar.SECOND, 0);
            cal.set(java.util.Calendar.MILLISECOND, 0);
            return cal.getTimeInMillis();
        } catch (Exception e) {
            return System.currentTimeMillis() + 86400000L;
        }
    }
}