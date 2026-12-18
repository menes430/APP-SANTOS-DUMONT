package com.santosdumont.utils;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.santosdumont.R;

import java.util.Calendar;
import java.util.Random;

/**
 * Alerta de atencao com o app FECHADO.
 * Ao sair do app em horario de aula, o AppLifecycleObserver chama agendar():
 * um alarme dispara em 3 min e, se o aluno nao voltou, mostra a notificacao.
 * Voltar ao app chama cancelar().
 */
public class AtencaoReceiver extends BroadcastReceiver {

    public static final long TOLERANCIA_MS = 3 * 60 * 1000L;

    private static final int REQ_ALARME = 9301;
    private static final int NOTIF_ID = 9301;
    private static final String CANAL_ID = "atencao_canal";
    private static final String EXTRA_TESTE = "teste";

    private static final String[] MENSAGENS = {
            "Ei! Voc\u00ea saiu do app. Foque na aula!",
            "Volte a prestar aten\u00e7\u00e3o na aula!",
            "O celular pode esperar. Sua nota, n\u00e3o.",
            "Cada minuto de aula faz diferen\u00e7a.",
            "Foco! O futuro agradece."
    };

    // Mesmas janelas do AppLifecycleObserver: 7h-9h40, 10h10-11h50, 13h-15h30, 15h50-17h30
    private static boolean dentroDoHorarioDeAula() {
        Calendar c = Calendar.getInstance();
        int m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        return (m >= 7 * 60 && m < 9 * 60 + 40)
                || (m >= 10 * 60 + 10 && m < 11 * 60 + 50)
                || (m >= 13 * 60 && m < 15 * 60 + 30)
                || (m >= 15 * 60 + 50 && m < 17 * 60 + 30);
    }

    // Aula, dia util, nao faltou hoje e sem Aula Vaga ativa
    private static boolean devePerturbar(Context ctx) {
        if (!dentroDoHorarioDeAula()) return false;
        if (!PresencaHelper.hojeTemAula()) return false;
        if (PresencaHelper.faltouHoje(ctx)) return false;
        long fimVaga = ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .getLong("aula_vaga_fim", 0);
        return System.currentTimeMillis() >= fimVaga;
    }

    private static PendingIntent pendingIntent(Context ctx, boolean teste) {
        Intent i = new Intent(ctx, AtencaoReceiver.class);
        i.putExtra(EXTRA_TESTE, teste);
        return PendingIntent.getBroadcast(ctx, REQ_ALARME, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Chamado ao SAIR do app. Agenda o alerta para daqui a 3 min (se fizer sentido). */
    public static void agendar(Context ctx) {
        try {
            Context app = ctx.getApplicationContext();
            // Modo teste (DevMenu): ignora horario/dia/falta e leva o aviso no proprio alarme,
            // pois a flag em memoria some se o app for fechado.
            boolean teste = PresencaHelper.MODO_TESTE;
            if (!teste && !devePerturbar(app)) {
                cancelar(app);
                return;
            }
            AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            long quando = System.currentTimeMillis() + TOLERANCIA_MS;
            PendingIntent pi = pendingIntent(app, teste);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pi);
            }
        } catch (Exception ignored) {}
    }

    /** Chamado ao VOLTAR ao app: cancela o alarme e remove a notificacao. */
    public static void cancelar(Context ctx) {
        try {
            Context app = ctx.getApplicationContext();
            AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(pendingIntent(app, false));
            NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIF_ID);
        } catch (Exception ignored) {}
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            boolean teste = intent != null && intent.getBooleanExtra(EXTRA_TESTE, false);
            if (!teste && !devePerturbar(context)) return;

            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel canal = new NotificationChannel(
                        CANAL_ID, "Aten\u00e7\u00e3o \u00e0 aula", NotificationManager.IMPORTANCE_HIGH);
                canal.setDescription("Aviso quando voc\u00ea fica 3 minutos fora do app em hor\u00e1rio de aula");
                nm.createNotificationChannel(canal);
            }

            Intent abrir = new Intent(context, com.santosdumont.activities.ShellActivity.class);
            abrir.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(context, REQ_ALARME, abrir,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            // Se saidas >= 3: notificacao FULL-SCREEN (abre o BloqueioActivity fora do app)
            int saidasAgora = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                    .getInt("saidas_consecutivas", 0);
            boolean fullScreen = saidasAgora >= 3;

            Intent abrirFull = new Intent(context, com.santosdumont.activities.BloqueioActivity.class);
            abrirFull.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent piFull = PendingIntent.getActivity(context, 9502, abrirFull,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            NotificationCompat.Builder b = new NotificationCompat.Builder(context, CANAL_ID)
                    .setSmallIcon(R.drawable.ic_book)
                    .setContentTitle("Aten\u00e7\u00e3o!")
                    .setContentText(MENSAGENS[new Random().nextInt(MENSAGENS.length)])
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setColor(ThemePrefs.getColorTheme(context).getPrimary())
                    .setAutoCancel(true)
                    .setContentIntent(pi);

            if (fullScreen) {
                b.setFullScreenIntent(piFull, true);
            }

            nm.notify(NOTIF_ID, b.build());
            // Incrementa o contador de notificacoes (saidas)
            android.content.SharedPreferences prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            int saidas = prefs.getInt("saidas_consecutivas", 0);
            prefs.edit().putInt("saidas_consecutivas", saidas + 1).apply();
        } catch (Exception ignored) {}
    }
}
