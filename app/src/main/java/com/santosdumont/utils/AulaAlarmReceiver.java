package com.santosdumont.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Recebe alarmes do AulaScheduler:
 *   - INICIAR_SERVICO -> inicia AulaForegroundService
 *   - PARAR_SERVICO   -> para AulaForegroundService
 *   - ENVIAR_DIARIO   -> envia dados pro Firebase (23:59)
 *
 * Sempre reagenda o proximo alarme no fim.
 */
public class AulaAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (action == null) return;

        try {
            switch (action) {
                case AulaScheduler.ACTION_INICIAR:
                    iniciarServico(context);
                    break;

                case AulaScheduler.ACTION_PARAR:
                    pararServico(context);
                    // Envia ao Firebase ao fim de cada aula
                    try {
                        FirebaseUploader.enviarAgora(context);
                    } catch (Exception ignored) {}
                    break;

                case AulaScheduler.ACTION_ENVIAR:
                    enviarDiario(context);
                    break;

                case AulaScheduler.ACTION_NOTIFICAR_PRESENCA:
                    if (!PresencaHelper.podeNotificarPresenca(context)) break;
                    String disc = intent.getStringExtra("disciplina");
                    String prof = intent.getStringExtra("professor");
                    String horario = intent.getStringExtra("horario");
                    // Recalcula dataFreq com a data REAL do disparo (nao a do agendamento)
                    java.util.Calendar cDisp = java.util.Calendar.getInstance();
                    String dataFreq = cDisp.get(java.util.Calendar.YEAR) + "-"
                            + cDisp.get(java.util.Calendar.MONTH) + "-"
                            + cDisp.get(java.util.Calendar.DAY_OF_MONTH);
                    NotificationHelper.enviarNotificacaoComAcoes(context, disc, prof, horario, dataFreq);
                    break;

                case AulaScheduler.ACTION_NOTIFICAR_ESCOLA:
                    if (PresencaHelper.podeNotificarPresenca(context)) {
                        NotificationHelper.enviarNotificacaoEscola(context);
                    }
                    break;

                case AulaScheduler.ACTION_VERIFICAR_UPDATE:
                    try {
                        android.app.Activity dummy = null;
                        // Verifica atualizacao sem Activity (so notifica se houver)
                        UpdateChecker.verificarSemActivity(context);
                    } catch (Exception ignored) {}
                    break;

                case AulaScheduler.ACTION_VERIFICAR_PRESENCA:
                    verificarPresencasSemResposta(context, true);
                    verificarPresencasSemResposta(context, false);
                    break;

                case AulaScheduler.ACTION_REVISAR_MANHA:
                    notificarAulasNaoRespondidas(context, true);
                    break;

                case AulaScheduler.ACTION_REVISAR_TARDE:
                    notificarAulasNaoRespondidas(context, false);
                    break;

                case AulaScheduler.ACTION_FALTA_AUTO_MANHA:
                    verificarPresencasSemResposta(context, true);
                    break;

                case AulaScheduler.ACTION_FALTA_AUTO_TARDE:
                    verificarPresencasSemResposta(context, false);
                    break;
            }
        } catch (Exception ignored) {}

        // Reagenda os proximos alarmes.
        // Para NOTIFICAR_PRESENCA, reagenda so amanha (evita loop no mesmo dia).
        if (AulaScheduler.ACTION_NOTIFICAR_PRESENCA.equals(action)) {
            try {
                AulaScheduler.agendarNotificacoesDePresenca(context);
            } catch (Exception ignored) {}
        } else {
            try {
                AulaScheduler.agendarProximosAlarmes(context);
            } catch (Exception ignored) {}
        }
    }

    // ============================================================
    // FALLBACK 12:30: marca falta nas aulas da manha sem resposta
    // ============================================================
    private void verificarPresencasSemResposta(Context ctx, boolean manha) {
        try {
            android.content.SharedPreferences prefs =
                    ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            String turma = prefs.getString("turma_usuario", "1A MAT");
            String diaSemana = getDiaSemanaAtual();
            java.util.List<com.santosdumont.models.Aula> aulas =
                    DataHelper.getHorarios(ctx, turma, diaSemana);
            if (aulas == null || aulas.isEmpty()) return;

            java.util.Calendar c = java.util.Calendar.getInstance();
            String dataHoje = c.get(java.util.Calendar.YEAR) + "-"
                    + c.get(java.util.Calendar.MONTH) + "-"
                    + c.get(java.util.Calendar.DAY_OF_MONTH);

            boolean marcou = false;
            for (com.santosdumont.models.Aula a : aulas) {
                if (a.isSemAula() || a.isTextoLivre()) continue;
                String disc = a.getDisciplina();
                if (disc == null) continue;
                if (disc.equalsIgnoreCase("INTERVALO") || disc.equalsIgnoreCase("SAÍDA") || disc.equalsIgnoreCase("SAIDA")) continue;
                int min = parseHoraMinuto(a.getHorario());
                if (min < 0) continue;
                boolean aulaManha = min <= 12 * 60 + 30;
                if (aulaManha != manha) continue;

                String chaveFreq = "freq_" + dataHoje + "_" + a.getHorario();
                String chaveProf = "presenca_professor_faltou_" + dataHoje;
                String resp = prefs.getString(chaveFreq, null);
                boolean profFaltou = prefs.getBoolean(chaveProf, false);
                if (resp == null && !profFaltou) {
                    prefs.edit().putString(chaveFreq, "falta").apply();
                    DataCollector.registrar(ctx, "FALTA_AUTO", disc + " | " + a.getHorario());
                    marcou = true;
                }
            }
            if (marcou) {
                FirebaseUploader.enviarAgora(ctx);
            }
        } catch (Exception ignored) {}
    }

    private static int parseHoraMinuto(String h) {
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

    private static String getDiaSemanaAtual() {
        int dia = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK);
        switch (dia) {
            case java.util.Calendar.MONDAY:    return "Segunda";
            case java.util.Calendar.TUESDAY:   return "Terça";
            case java.util.Calendar.WEDNESDAY: return "Quarta";
            case java.util.Calendar.THURSDAY:  return "Quinta";
            case java.util.Calendar.FRIDAY:    return "Sexta";
            default:                           return "Segunda";
        }
    }

    // ============================================================
    // INICIAR SERVICO EM PRIMEIRO PLANO
    // ============================================================
    private void iniciarServico(Context ctx) {
        Intent i = new Intent(ctx, AulaForegroundService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(i);
        } else {
            ctx.startService(i);
        }
    }

    // ============================================================
    // PARAR SERVICO
    // ============================================================
    private void pararServico(Context ctx) {
        Intent i = new Intent(ctx, AulaForegroundService.class);
        ctx.stopService(i);
    }

    // ============================================================
    // ENVIAR DIARIO PRO FIREBASE (23:59)
    // So envia se o app foi usado no dia (flag)
    // ============================================================
    private void enviarDiario(Context ctx) {
        try {
            android.content.SharedPreferences prefs =
                    ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            boolean usouHoje = prefs.getBoolean("usou_hoje_" + DataCollector.dataHoje(), false);
            if (!usouHoje) return;

            FirebaseUploader.enviarAgora(ctx);
        } catch (Exception ignored) {}
    }

    private void notificarAulasNaoRespondidas(Context ctx, boolean manha) {
        try {
            android.content.SharedPreferences prefs =
                    ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            String turma = prefs.getString("turma_usuario", "1A MAT");
            String diaSemana = getDiaSemanaAtual();
            java.util.List<com.santosdumont.models.Aula> aulas =
                    DataHelper.getHorarios(ctx, turma, diaSemana);
            if (aulas == null || aulas.isEmpty()) return;

            java.util.Calendar c = java.util.Calendar.getInstance();
            String dataHoje = c.get(java.util.Calendar.YEAR) + "-"
                    + c.get(java.util.Calendar.MONTH) + "-"
                    + c.get(java.util.Calendar.DAY_OF_MONTH);

            int pendentes = 0;
            for (com.santosdumont.models.Aula a : aulas) {
                if (a.isSemAula() || a.isTextoLivre()) continue;
                String disc = a.getDisciplina();
                if (disc == null) continue;
                if (disc.equalsIgnoreCase("INTERVALO") || disc.equalsIgnoreCase("SAÍDA") || disc.equalsIgnoreCase("SAIDA")) continue;
                int min = parseHoraMinuto(a.getHorario());
                if (min < 0) continue;
                boolean aulaManha = min <= 12 * 60 + 30;
                if (aulaManha != manha) continue;
                String chave = "freq_" + dataHoje + "_" + a.getHorario();
                String status = prefs.getString(chave, null);
                if (status == null) pendentes++;
            }
            if (pendentes > 0) {
                NotificationHelper.enviarNotificacaoRevisar(ctx, pendentes, manha);
            }
        } catch (Exception ignored) {}
    }

}