package br.rimonier.ditaaiclaude;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

/**
 * Mantém o processo vivo em primeiro plano enquanto o teclado Bluetooth está
 * registrado. Sem isso o Android (HyperOS) pode matar o app ao sair da tela, e
 * o PC perde o teclado.
 */
public class ServicoTeclado extends Service {

    static final String CANAL = "ditaai-teclado";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager gerenciador =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && gerenciador != null) {
            NotificationChannel canal = new NotificationChannel(
                    CANAL, "Teclado Bluetooth", NotificationManager.IMPORTANCE_LOW);
            canal.setShowBadge(false);
            gerenciador.createNotificationChannel(canal);
        }
        Notification.Builder construtor = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CANAL)
                : new Notification.Builder(this);
        construtor.setContentTitle("DitaAíClaude")
                .setContentText("Teclado Bluetooth ativo")
                .setSmallIcon(R.drawable.ic_mic)
                .setOngoing(true)
                .setShowWhen(false);
        startForeground(1, construtor.build());
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
