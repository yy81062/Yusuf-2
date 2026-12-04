package com.yusuf.kuranikerim;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.session.MediaSession;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

public class HafizPlayerService extends Service {
    public static final String ACTION_UPDATE = "com.yusuf.kuranikerim.UPDATE";
    public static final String ACTION_TOGGLE = "com.yusuf.kuranikerim.TOGGLE";
    public static final String ACTION_PREV = "com.yusuf.kuranikerim.PREV";
    public static final String ACTION_NEXT = "com.yusuf.kuranikerim.NEXT";
    public static final String ACTION_STOP = "com.yusuf.kuranikerim.STOP";
    private static final String CHANNEL = "kuran_player";
    private static final int NOTIF_ID = 4711;
    private MediaSession session;
    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;
    private String title = "Kur'an-ı Kerim";
    private String text = "";
    private boolean playing = false;
    private boolean foreground = false;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        try {
            session = new MediaSession(this, "KuranSession");
            session.setActive(true);
        } catch (Exception e) { session = null; }
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kuran:player");
            wakeLock.setReferenceCounted(false);
            wakeLock.acquire();
        } catch (Exception e) { wakeLock = null; }
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "kuran:wifi");
            wifiLock.setReferenceCounted(false);
            wifiLock.acquire();
        } catch (Exception e) { wifiLock = null; }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String act = intent != null ? intent.getAction() : null;
        if (ACTION_STOP.equals(act)) {
            emit("stop");
            shutDown();
            return START_NOT_STICKY;
        }
        if (ACTION_TOGGLE.equals(act)) {
            emit("toggle");
        } else if (ACTION_PREV.equals(act)) {
            emit("prev");
        } else if (ACTION_NEXT.equals(act)) {
            emit("next");
        } else if (ACTION_UPDATE.equals(act) && intent != null) {
            String t = intent.getStringExtra("title");
            String x = intent.getStringExtra("text");
            if (t != null) title = t;
            if (x != null) text = x;
            playing = intent.getBooleanExtra("playing", false);
        }
        showNotification();
        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        shutDown();
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        releaseAll();
        super.onDestroy();
    }

    private void emit(String a) {
        try {
            if (HafizPlayerPlugin.instance != null) {
                HafizPlayerPlugin.instance.emit(a);
            }
        } catch (Exception e) {}
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(
                CHANNEL,
                "Kur'an-ı Kerim Oynatıcı",
                NotificationManager.IMPORTANCE_LOW
            );
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }

    private PendingIntent actionIntent(String action, int code) {
        Intent i = new Intent(this, HafizPlayerService.class);
        i.setAction(action);
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getService(this, code, i, fl);
    }

    private Notification buildNotification() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL)
            : new Notification.Builder(this);
        Intent launch = new Intent(this, MainActivity.class);
        launch.setAction(Intent.ACTION_MAIN);
        launch.addCategory(Intent.CATEGORY_LAUNCHER);
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent open = PendingIntent.getActivity(
            this, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        b.setSmallIcon(playing ? android.R.drawable.ic_media_play : android.R.drawable.ic_media_pause)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(playing)
            .setAutoCancel(false)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "Önceki", actionIntent(ACTION_PREV, 1))
            .addAction(playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play, playing ? "Duraklat" : "Oynat", actionIntent(ACTION_TOGGLE, 2))
            .addAction(android.R.drawable.ic_media_next, "Sonraki", actionIntent(ACTION_NEXT, 3))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Kapat", actionIntent(ACTION_STOP, 4));
        Notification.MediaStyle style = new Notification.MediaStyle();
        if (session != null) {
            style.setMediaSession(session.getSessionToken());
        }
        style.setShowActionsInCompactView(0, 1, 2);
        b.setStyle(style);
        return b.build();
    }

    private void showNotification() {
        Notification n = buildNotification();
        try {
            if (!foreground) {
                if (Build.VERSION.SDK_INT >= 29) {
                    startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
                } else {
                    startForeground(NOTIF_ID, n);
                }
                foreground = true;
            } else {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                nm.notify(NOTIF_ID, n);
            }
        } catch (Exception e) {}
    }

    private void shutDown() {
        try {
            stopForeground(true);
        } catch (Exception e) {}
        foreground = false;
        stopSelf();
    }

    private void releaseAll() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        } catch (Exception e) {}
        try {
            if (wifiLock != null && wifiLock.isHeld()) wifiLock.release();
        } catch (Exception e) {}
        try {
            if (session != null) {
                session.setActive(false);
                session.release();
            }
        } catch (Exception e) {}
    }
}
